package com.vknxworks.shutterctrl.geo

import com.vknxworks.shutterctrl.data.crypto.DataKeyStore
import com.vknxworks.shutterctrl.data.crypto.SealedFile
import com.vknxworks.shutterctrl.data.crypto.openSealed
import com.vknxworks.shutterctrl.data.crypto.sealNew
import java.io.File

/**
 * The location log on disk (`location-log.csv` in [dir]), encrypted at rest with the app's data key ([keys],
 * [SealedFile]). Slow the first time (it asks the phone's secure hardware for the key): never call it on the
 * main thread.
 *
 * - A sealed log is opened with the data key. An ordinary log left by a version before encryption is read
 *   as it is and then sealed where it lies ([SealedFile.sealInPlace]: checked copy, then one rename).
 * - Without a usable data key nothing is written: positions are never saved unencrypted.
 * - While the phone's secure storage only doesn't answer, a sealed log stays as it is ([waiting]).
 * - A sealed log that can't be opened (the key is lost, or the file is damaged) is set aside and a new log starts.
 *   If it opens within a day its positions come back; after that they are too old to use, and it is deleted.
 */
class LocationLogFile(private val dir: File, private val keys: DataKeyStore, private val now: () -> Long = System::currentTimeMillis) {
    private val file = File(dir, NAME)
    private val tmp = File(dir, "$NAME.tmp")

    /** Set aside, and opened by the last [read]: they go once their positions are saved in the log. */
    private var back: List<File> = emptyList()

    /** There is a log that couldn't be opened yet: [read] it before writing over it. */
    var waiting = false
        private set

    /** The saved log's text, or null when there is none (or it can't be opened, see [waiting]). */
    fun read(): String? {
        val own = readLog()
        val open = asides().mapNotNull { f ->
            if (now() - f.lastModified() > DAY) f.delete()
            runCatching { keys.openSealed(f.readBytes()) }.getOrNull()?.let { f to it.decodeToString() }
        }
        back = open.map { it.first }
        return (listOfNotNull(own) + open.map { it.second }).takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun asides() = dir.listFiles().orEmpty().filter { it.name.startsWith(ASIDE) }

    private fun setAside(): Boolean {
        var time = now()
        while (File(dir, ASIDE + time).exists()) time++
        return file.renameTo(File(dir, ASIDE + time))
    }

    private fun readLog(): String? {
        waiting = false
        if (!file.exists()) return null
        val bytes = try {
            file.readBytes()
        } catch (e: Exception) {
            waiting = true
            return null
        }
        if (SealedFile.isSealed(bytes)) {
            val plain = keys.openSealed(bytes)
            if (plain == null) {
                waiting = keys.state == DataKeyStore.State.BUSY || !setAside()
                return null
            }
            return plain.decodeToString()
        }
        // From before encryption, or from a version that wrote it without a key.
        runCatching { keys.sealNew(bytes)?.let { SealedFile.writeAtomic(file, tmp, it) } }
        return bytes.decodeToString()
    }

    /** Saves [text] (with everything the last [read] gave) as the log, sealed. False: there is no key now, or an earlier log is [waiting]; nothing was written. */
    fun write(text: String): Boolean {
        if (waiting) return false
        val sealed = keys.sealNew(text.toByteArray(Charsets.UTF_8)) ?: return false
        SealedFile.writeAtomic(file, tmp, sealed)
        back.forEach { it.delete() }
        back = emptyList()
        return true
    }

    /** Forgets the log (the option was turned off). False when something of it is still there. */
    fun delete(): Boolean {
        waiting = false
        file.delete()
        tmp.delete()
        asides().forEach { it.delete() }
        back = emptyList()
        return !file.exists() && !tmp.exists() && asides().isEmpty()
    }

    /** "Forgot PIN?": the log goes, and then the key, which encrypts nothing else. False when something is still there. */
    fun forget(): Boolean = delete() && keys.forget()

    companion object {
        const val NAME = "location-log.csv"
        private const val ASIDE = "$NAME.unreadable-"
        private const val DAY = 24 * 60 * 60_000L
    }
}
