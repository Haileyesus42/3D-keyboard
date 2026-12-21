package et.fidel.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

/**
 * Sends a sticker through the input connection when the editor supports rich
 * content, and otherwise opens the Android share sheet with the same file.
 */
object StickerCommitter {
    fun send(service: FidelInputMethodService, item: StickerItem) {
        val uri = copyToCache(service, item.file) ?: return
        val label = "${item.nameAm} (${item.nameEn})"
        val contentInfo = InputContentInfoCompat(
            uri,
            ClipDescription(label, arrayOf("image/webp")),
            null,
        )
        val inputConnection = service.currentInputConnection
        val editorInfo = service.currentInputEditorInfo
        val committed = inputConnection != null && editorInfo != null &&
            InputConnectionCompat.commitContent(
                inputConnection,
                editorInfo,
                contentInfo,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null,
            )
        if (!committed) share(service, uri, label)
    }

    private fun copyToCache(service: FidelInputMethodService, file: String): Uri? {
        return runCatching {
            val directory = File(service.cacheDir, "fidel_stickers").apply { mkdirs() }
            val target = File(directory, file)
            if (!target.exists() || target.length() == 0L) {
                service.assets.open("stickers/$file").use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
            FileProvider.getUriForFile(service, "${service.packageName}.fidel.fileprovider", target)
        }.getOrNull()
    }

    private fun share(service: FidelInputMethodService, uri: Uri, label: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/webp"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(service.contentResolver, label, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, label).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { service.startActivity(chooser) }
    }
}
