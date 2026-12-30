package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.ui.components.buildOrderReceiptText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

const val MAX_PHOTO_BASE64_LENGTH = 185_000

private fun photosDir(context: Context): File {
    val dir = File(context.cacheDir, "order_photos")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

fun createTempCaptureUri(context: Context, prefix: String): Uri {
    val file = File(photosDir(context), "${prefix}_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}

suspend fun compressUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver

        // 1. Read bounds only to calculate safe downsampling factor
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxTarget = 640
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxTarget * 2 || bounds.outHeight / sampleSize > maxTarget * 2) {
            sampleSize *= 2
        }

        // 2. Decode downsampled bitmap
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        // 3. Apply EXIF orientation if available
        val rotated = rotateByExif(context, uri, rawBitmap)

        // 4. Scale precisely to max 640px longest edge
        val maxDim = maxOf(rotated.width, rotated.height)
        val scaled = if (maxDim > maxTarget) {
            val ratio = maxTarget.toFloat() / maxDim.toFloat()
            val targetW = (rotated.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (rotated.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                if (it !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }

        // 5. Compress JPEG to fit safely inside Firestore 1MB document limit
        val baos = ByteArrayOutputStream()
        var quality = 68
        var encoded: String
        do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            quality -= 12
        } while (encoded.length > MAX_PHOTO_BASE64_LENGTH && quality >= 24)

        scaled.recycle()
        if (encoded.length <= MAX_PHOTO_BASE64_LENGTH) encoded else null
    }.getOrNull()
}

private fun rotateByExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return bitmap

    val matrix = Matrix().apply { postRotate(degrees) }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}

fun decodeBase64ToBitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

fun writeBase64ToCacheUri(context: Context, base64: String, fileName: String): Uri? {
    if (base64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        val file = File(photosDir(context), fileName)
        FileOutputStream(file).use { it.write(bytes) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

fun shareOrderPhotosWithReceipt(
    context: Context,
    order: RepairOrder,
    profile: WorkshopProfile?,
    preferWhatsApp: Boolean = true
) {
    val safeFolio = order.folio.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifEmpty { "orden" }
    val uris = ArrayList<Uri>()
    writeBase64ToCacheUri(context, order.frontPhoto, "${safeFolio}_frontal.jpg")?.let { uris.add(it) }
    writeBase64ToCacheUri(context, order.rearPhoto, "${safeFolio}_trasera.jpg")?.let { uris.add(it) }

    if (uris.isEmpty()) {
        com.example.ui.components.openWhatsAppWithOrder(context, order, profile)
        return
    }

    val text = buildOrderReceiptText(order, profile)
    val baseIntent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/jpeg"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    if (preferWhatsApp) {
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val waIntent = Intent(baseIntent).apply { setPackage(pkg) }
            if (runCatching { context.startActivity(waIntent) }.isSuccess) return
        }
    }

    runCatching {
        context.startActivity(Intent.createChooser(baseIntent, "Enviar fotos y comprobante"))
    }
}
