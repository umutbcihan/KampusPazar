package com.kampuspazar.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.kampuspazar.app.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * İlan fotoğraflarını küçültüp sıkıştırır ve saklar. Saklama yeri AppConfig.USE_FIREBASE_STORAGE
 * ile seçilir; dönen değerler her iki durumda da ilanın imageUrls listesine yazılacak metinlerdir.
 */
class ImageRepository(
    private val context: Context,
    private val storage: Lazy<FirebaseStorage>,
) {
    /** En fazla [AppConfig.MAX_PHOTOS] fotoğrafı sırayla yükler; ilki kapak fotoğrafı olur. */
    suspend fun uploadAll(uris: List<Uri>, uid: String): List<String> =
        uris.take(AppConfig.MAX_PHOTOS).map { upload(it, uid, count = uris.size.coerceAtMost(AppConfig.MAX_PHOTOS)) }

    private suspend fun upload(uri: Uri, uid: String, count: Int): String = withContext(Dispatchers.IO) {
        if (AppConfig.USE_FIREBASE_STORAGE) {
            val bytes = compress(decode(uri, maxDim = 1280), maxBytes = 900_000)
            val ref = storage.value.reference.child("listing_images/$uid/${UUID.randomUUID()}.jpg")
            ref.putBytes(bytes, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
            ref.downloadUrl.await().toString()
        } else {
            // Firestore belgesi en fazla 1 MiB olabilir; Base64 ~%33 büyüttüğü için tüm fotoğraflara
            // toplam ~600 KB ayrılır ve fotoğraf sayısına bölünür (4 fotoğrafta her biri 150 KB).
            val bytes = compress(decode(uri, maxDim = 720), maxBytes = 600_000 / count.coerceAtLeast(1))
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }

    /** İlan silinirken Storage'daki fotoğrafı da siler (gömülü fotoğraflar için gerek yok). */
    suspend fun deleteIfStored(url: String?) {
        if (url == null || !url.startsWith("http")) return
        runCatching { storage.value.getReferenceFromUrl(url).delete().await() }
    }

    private fun decode(uri: Uri, maxDim: Int): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder, EXIF yönünü (dikey/yatay çekim) kendiliğinden uygular.
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val scale = minOf(1f, maxDim / max(info.size.width, info.size.height).toFloat())
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val bitmap = resolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Fotoğraf okunamadı.")
        val scale = minOf(1f, maxDim / max(bitmap.width, bitmap.height).toFloat())
        return if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap, (bitmap.width * scale).roundToInt(), (bitmap.height * scale).roundToInt(), true
            )
        } else bitmap
    }

    private fun compress(bitmap: Bitmap, maxBytes: Int): ByteArray {
        var quality = 85
        while (true) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (out.size() <= maxBytes || quality <= 30) return out.toByteArray()
            quality -= 10
        }
    }
}
