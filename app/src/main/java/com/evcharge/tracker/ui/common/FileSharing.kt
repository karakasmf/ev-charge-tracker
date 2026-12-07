package com.evcharge.tracker.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** [uri], SAF (Storage Access Framework) ile kullanıcının seçtiği bir hedeftir. */
fun writeTextToUri(context: Context, uri: Uri, content: String) {
    context.contentResolver.openOutputStream(uri)?.use { output ->
        output.write(content.toByteArray(Charsets.UTF_8))
    }
}

/**
 * [content]'i uygulamanın önbelleğine geçici bir dosya olarak yazıp, WhatsApp/Gmail gibi
 * başka uygulamalarla paylaşılabilecek bir paylaşım Intent'i döndürür.
 */
fun buildShareIntentForText(context: Context, content: String, fileName: String, mimeType: String): Intent {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, fileName)
    file.writeText(content, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(sendIntent, "Yedeği Paylaş")
}
