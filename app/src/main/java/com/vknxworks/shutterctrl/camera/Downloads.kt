package com.vknxworks.shutterctrl.camera

import com.vknxworks.shutterctrl.ptp.NotOnCardException
import com.vknxworks.shutterctrl.ptp.CutShortException
import com.vknxworks.shutterctrl.R
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vknxworks.shutterctrl.ptp.ObjectInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Which new photos are downloaded by themselves while you shoot. */
enum class AutoDownload { OFF, JPEG, RAW, ALL;

    fun wants(info: ObjectInfo): Boolean = when (this) {
        OFF -> false
        JPEG -> info.isJpeg
        RAW -> info.isRaw
        ALL -> info.isImage
    }
}

/**
 * A finished download of [info], as the camera listed it when it started. [whole] is false when the camera doesn't say how
 * big the file is, so it can't be checked, or when it was still writing it.
 */
class Saved(val uri: Uri, val whole: Boolean, val info: ObjectInfo)

/**
 * The download queue: one file at a time, in the order asked. Used by the Card tab (one file, or a batch) and by
 * auto-download. The state is read by the Card tab: what is done, what is downloading and how far,
 * and how the current run is going.
 */
class Downloads(private val context: Context, private val session: CameraSession, private val scope: CoroutineScope) {
    /**
     * By [ObjectInfo.key]. Files downloaded while ShutterCtrl runs, known to be whole and still on this phone when last looked
     * ([look]), so "Open in LumenCtrl" works without downloading twice.
     */
    val done = mutableStateMapOf<String, Uri>()

    /** Files queued or downloading, with how far they are (0..1). */
    val progress = mutableStateMapOf<String, Float>()

    /** The current run: files finished, failed and queued in all since the queue was last empty. */
    var runDone by mutableIntStateOf(0)
        private set
    var runFailed by mutableIntStateOf(0)
        private set
    var runTotal by mutableIntStateOf(0)
        private set

    /** The last failure's message, for the Card tab. */
    var lastError by mutableStateOf<String?>(null)
        private set

    private class Job(val info: ObjectInfo, val onDone: ((Result<Saved>) -> Unit)?)
    private val queue = Channel<Job>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (job in queue) {
                val h = job.info.key
                val result = runCatching { session.download(job.info) { f -> scope.launch { if (progress.containsKey(h)) progress[h] = f } } }
                progress.remove(h)
                result.onSuccess { if (it.whole) done[it.info.key] = it.uri; runDone++ }.onFailure { runFailed++; lastError = said(it) }
                job.onDone?.invoke(result)
                if (progress.isEmpty()) {
                    // The queue is empty: the next file starts a new run.
                    runTotal = 0; runDone = 0; runFailed = 0
                }
            }
        }
    }

    /** What went wrong, for the user. */
    fun said(e: Throwable): String = when (e) {
        is NotOnCardException -> context.getString(R.string.not_on_card, e.fileName)
        is CutShortException -> context.getString(R.string.cut_short, e.fileName)
        else -> e.message.orEmpty()
    }

    /** Queues [info] unless it's already downloaded or queued. [onDone] is called when it finishes or fails. */
    fun enqueue(info: ObjectInfo, onDone: ((Result<Saved>) -> Unit)? = null): Boolean {
        val h = info.key
        if (done.containsKey(h) || progress.containsKey(h)) return false
        if (progress.isEmpty()) { runTotal = 0; runDone = 0; runFailed = 0; lastError = null }
        progress[h] = 0f
        runTotal++
        queue.trySend(Job(info, onDone))
        return true
    }

    /** Queues every file of [items] that isn't downloaded or queued yet; returns how many were added. */
    fun enqueueAll(items: List<ObjectInfo>): Int = items.count { enqueue(it) }

    /** Takes the mark away from files that aren't on this phone any more: removed, in the bin, or it can't be told. */
    suspend fun look() {
        val gone = withContext(Dispatchers.IO) {
            done.toMap().filterValues { uri ->
                runCatching {
                    context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)?.use { it.moveToFirst() }
                }.getOrNull() != true
            }
        }
        for ((key, uri) in gone) if (done[key] == uri) done.remove(key)
    }

    /** Files of the last delete that are still on the card, or of which the camera didn't confirm that they're gone. */
    var notDeleted by mutableStateOf<List<String>>(emptyList())

    /** A file was deleted from the card: forget it here too (the copy on the phone stays). */
    fun forget(info: ObjectInfo) {
        done.remove(info.key)
    }
}
