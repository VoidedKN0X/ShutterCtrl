package com.vknxworks.shutterctrl.data.crypto

/** Opens [sealed] with the data key, or with one from before a new start ([DataKeyStore.older]). Null: none of them does. */
fun DataKeyStore.openSealed(sealed: ByteArray): ByteArray? {
    get(create = false)?.let { key -> runCatching { SealedFile.open(key, sealed) }.onSuccess { return it } }
    older().forEach { key -> runCatching { SealedFile.open(key, sealed) }.onSuccess { return it } }
    return null
}

/** [sealed] opens with the data key of today. */
fun DataKeyStore.isCurrent(sealed: ByteArray): Boolean = get(create = false)?.let { runCatching { SealedFile.open(it, sealed) }.isSuccess } == true

/**
 * [plain] sealed with the data key, or null when there is none to be had now (the phone's secure storage is busy); never
 * a reason to write it unencrypted. A key that is really lost makes way for a new one and is kept, so what was sealed
 * with it opens again if it ever comes back. Whoever calls this keeps the files that don't open.
 */
fun DataKeyStore.sealNew(plain: ByteArray): ByteArray? = keyForNew()?.let { SealedFile.sealChecked(it, plain) }

/** The key [sealNew] seals with. */
fun DataKeyStore.keyForNew(): ByteArray? = get(create = true) ?: if (state == DataKeyStore.State.LOST) startNew() else null
