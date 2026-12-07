package com.evcharge.tracker.ui.common

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/**
 * Seçilen fotoğrafı, uygulamanın kendi dahili depolamasına kopyalar. Photo Picker'ın
 * döndürdüğü URI'lerin erişim izni uygulama süreci yeniden başladığında garanti kalıcı
 * olmadığı için, dosyayı kendi alanımıza kopyalayıp o yerel kopyanın yolunu saklıyoruz.
 */
fun copyImageToInternalStorage(context: Context, sourceUri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "vehicle_photos").apply { mkdirs() }
        val destFile = File(dir, "${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            destFile.outputStream().use { output -> input.copyTo(output) }
        }
        destFile.absolutePath
    } catch (e: Exception) {
        null
    }
}

/** Kamera ile çekilecek fotoğraf için, FileProvider üzerinden paylaşılabilir geçici bir URI oluşturur. */
fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "captures").apply { mkdirs() }
    val tempFile = File(dir, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
}

fun deleteInternalImage(path: String?) {
    if (path.isNullOrBlank()) return
    try {
        File(path).delete()
    } catch (e: Exception) {
        // Yoksayılabilir — en kötü ihtimalle kullanılmayan bir dosya kalır.
    }
}
