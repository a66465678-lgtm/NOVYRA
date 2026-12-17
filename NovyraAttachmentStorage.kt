package com.example.novyra

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.util.UUID

data class NovyraAttachmentDraft(
    val uri: Uri? = null,
    val bitmap: Bitmap? = null,
    val name: String,
    val mimeType: String,
    val type: String
)

data class NovyraAttachmentInfo(
    val url: String,
    val name: String,
    val mimeType: String,
    val type: String
)

private const val NOVYRA_ATTACHMENT_PREFIX = "__NOVYRA_ATTACHMENT__:"

fun encodeNovyraAttachmentMessage(info: NovyraAttachmentInfo): String {
    val raw = listOf(info.url, info.name, info.mimeType, info.type).joinToString("\n")
    return NOVYRA_ATTACHMENT_PREFIX + Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
}

fun decodeNovyraAttachmentMessage(value: String): NovyraAttachmentInfo? {
    if (!value.startsWith(NOVYRA_ATTACHMENT_PREFIX)) return null
    return try {
        val raw = String(
            Base64.decode(value.removePrefix(NOVYRA_ATTACHMENT_PREFIX), Base64.DEFAULT),
            Charsets.UTF_8
        )
        val parts = raw.split("\n", limit = 4)
        if (parts.size != 4 || parts[0].isBlank()) null
        else NovyraAttachmentInfo(parts[0], parts[1], parts[2], parts[3])
    } catch (_: Exception) {
        null
    }
}

fun attachmentDisplayName(context: Context, uri: Uri): String {
    var name: String? = null
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index)
            }
        }
    return name?.takeIf { it.isNotBlank() } ?: "Вложение"
}

fun uploadNovyraAttachment(
    context: Context,
    draft: NovyraAttachmentDraft,
    storageFolder: String,
    onResult: (Result<NovyraAttachmentInfo>) -> Unit
) {
    try {
        val safeName = draft.name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(90)
            .ifBlank { "attachment" }
        val objectName = "${UUID.randomUUID()}_$safeName"
        val reference = FirebaseStorage.getInstance().reference
            .child("$storageFolder/$objectName")
        val metadata = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType(draft.mimeType.ifBlank { "application/octet-stream" })
            .build()

        val task = if (draft.bitmap != null) {
            val output = ByteArrayOutputStream()
            draft.bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)
            reference.putBytes(output.toByteArray(), metadata)
        } else {
            val uri = draft.uri ?: throw IllegalArgumentException("Файл недоступен.")
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Не удалось открыть выбранный файл.")
            val uploadTask = reference.putStream(stream, metadata)
            uploadTask.addOnCompleteListener { stream.close() }
            uploadTask
        }

        task.addOnSuccessListener {
            reference.downloadUrl
                .addOnSuccessListener { download ->
                    onResult(Result.success(
                        NovyraAttachmentInfo(
                            url = download.toString(),
                            name = draft.name,
                            mimeType = draft.mimeType,
                            type = draft.type
                        )
                    ))
                }
                .addOnFailureListener { onResult(Result.failure(it)) }
        }.addOnFailureListener { onResult(Result.failure(it)) }
    } catch (error: Exception) {
        onResult(Result.failure(error))
    }
}
