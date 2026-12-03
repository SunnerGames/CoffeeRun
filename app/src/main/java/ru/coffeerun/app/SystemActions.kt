package ru.coffeerun.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AtomicFile
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

@Composable
fun ProfileScreen(pickup: PickupPoint, selectPickup: (Int) -> Unit, showMessage: (String) -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val photoFile = remember(context) { AtomicFile(File(context.filesDir, "profile-photo.jpg")) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var saving by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCamera by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(photoFile) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                photoFile.openRead().use { BitmapFactory.decodeStream(it) }
            } catch (_: IOException) {
                null
            }
        }
    }

    fun storePhoto(load: () -> Bitmap) {
        saving = true
        scope.launch {
            try {
                bitmap = withContext(Dispatchers.IO) {
                    val photo = load()
                    saveProfilePhoto(photoFile, photo)
                    photo
                }
                showMessage("Фото сохранено")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showMessage("Не удалось сохранить фото")
            } finally {
                saving = false
            }
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) storePhoto { loadProfilePhoto(context, uri) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            showCamera = true
        } else if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)) {
            showSettings = true
        } else {
            showMessage("Разрешите доступ к камере, чтобы сделать фото")
        }
    }

    Page {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.extraLarge) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val photo = bitmap
                if (photo != null) {
                    Image(photo.asImageBitmap(), "Фото профиля", Modifier.size(112.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop)
                } else {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(52.dp))
                        }
                    }
                }
                Text("Фото профиля", style = MaterialTheme.typography.headlineMedium)
                Button(
                    enabled = !saving,
                    onClick = {
                        try {
                            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } catch (_: ActivityNotFoundException) {
                            showMessage("Галерея недоступна на этом устройстве")
                        }
                    }
                ) { Text("Загрузить фото из галереи") }
                OutlinedButton(
                    enabled = !saving,
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            showCamera = true
                        } else {
                            permission.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) { Text("Сделать фото") }
                if (photo != null) {
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            saving = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { photoFile.delete() }
                                    bitmap = null
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    ) { Text("Удалить фото") }
                }
            }
        }
        PickupSelector(pickup, selectPickup)
        OutlinedButton(onClick = { openDirections(context, pickup.address, showMessage) }, modifier = Modifier.fillMaxWidth()) {
            Text("Маршрут в Яндекс Картах")
        }
    }

    if (showCamera) {
        ProfileCamera(
            close = { showCamera = false },
            takePhoto = { photo ->
                showCamera = false
                storePhoto { photo }
            }
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Доступ к камере") },
            text = { Text("Доступ можно включить в разрешениях CoffeeRun в настройках Android.") },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Закрыть") } },
            confirmButton = {
                TextButton(onClick = {
                    showSettings = false
                    launchExternal(
                        context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        "Настройки приложения недоступны", showMessage
                    )
                }) { Text("Открыть настройки") }
            }
        )
    }
}

private fun saveProfilePhoto(file: AtomicFile, photo: Bitmap) {
    val output = file.startWrite()
    try {
        if (!photo.compress(Bitmap.CompressFormat.JPEG, 90, output)) throw IOException("Could not encode photo")
        file.finishWrite(output)
    } catch (failure: Exception) {
        file.failWrite(output)
        throw failure
    }
}

private const val profilePhotoSize = 512

private fun loadProfilePhoto(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > profilePhotoSize) {
                val scale = profilePhotoSize.toFloat() / largest
                decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1))
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Could not read photo dimensions")
    val options = BitmapFactory.Options()
    while (maxOf(bounds.outWidth, bounds.outHeight) / options.inSampleSize.coerceAtLeast(1) > profilePhotoSize * 2) {
        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
    }
    val photo = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Could not decode photo")
    val transform = Matrix()
    when (runCatching {
        resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
    }.getOrNull()) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { transform.setRotate(90f); transform.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> { transform.setRotate(270f); transform.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(270f)
    }
    return if (transform.isIdentity) photo else Bitmap.createBitmap(photo, 0, 0, photo.width, photo.height, transform, true)
}

fun openDirections(context: Context, address: String, showMessage: (String) -> Unit) {
    val point = pickupPoints.firstOrNull { it.address == address }
    val map = "https://yandex.ru/maps/".toUri().buildUpon().apply {
        if (point != null) {
            appendQueryParameter("mode", "routes")
            appendQueryParameter("rtext", "~${point.coordinates}")
        } else {
            appendQueryParameter("text", address)
        }
    }.build()
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, map).setPackage("ru.yandex.yandexmaps"))
    } catch (_: ActivityNotFoundException) {
        launchExternal(context, Intent(Intent.ACTION_VIEW, map), "Яндекс Карты и браузер недоступны", showMessage)
    } catch (_: SecurityException) {
        showMessage("Не удалось открыть карты")
    }
}

suspend fun shareReceipt(context: Context, details: OrderDetails, showMessage: (String) -> Unit) {
    val order = details.order
    try {
        val file = withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "receipts")
            if (!folder.mkdirs() && !folder.isDirectory) throw IOException("Could not create receipt directory")
            val image = renderReceipt(details)
            val destination = File(folder, "CoffeeRun-${order.id}.png")
            try {
                destination.outputStream().use { output ->
                    if (!image.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        throw IOException("Could not encode receipt")
                    }
                }
            } finally {
                image.recycle()
            }
            destination
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.receipts", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Чек CoffeeRun", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchExternal(context, Intent.createChooser(send, "Поделиться чеком"), "Отправка недоступна", showMessage)
    } catch (_: IOException) {
        showMessage("Не удалось создать файл чека")
    }
}

private fun renderReceipt(details: OrderDetails): Bitmap {
    val order = details.order
    val body = buildString {
        appendLine("Учебный чек №${order.id}")
        appendLine("Самовывоз: ${pickupDate(order.pickupAt)}")
        appendLine(order.pickupAddress)
        appendLine()
        details.lines.sortedWith(compareBy(OrderLine::productId, OrderLine::variant)).forEach { line ->
            appendLine("${line.name} × ${line.quantity} — ${rubles(line.price * line.quantity)}")
            line.configuration?.let { appendLine("  $it") }
        }
        appendLine()
        append("К оплате при получении: ${rubles(order.total)}")
    }
    val width = 840
    val margin = 44
    val bodyTop = 118
    val textStyle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(40, 26, 22)
        textSize = 30f
    }
    val layout = StaticLayout.Builder.obtain(body, 0, body.length, textStyle, width - margin * 2)
        .setLineSpacing(9f, 1f)
        .build()
    val titleStyle = Paint(textStyle).apply {
        textSize = 54f
        typeface = Typeface.DEFAULT_BOLD
        color = Color.rgb(109, 56, 36)
    }
    return Bitmap.createBitmap(width, bodyTop + layout.height + margin, Bitmap.Config.ARGB_8888).also { bitmap ->
        Canvas(bitmap).apply {
            drawColor(Color.rgb(255, 248, 243))
            drawText("CoffeeRun", margin.toFloat(), 76f, titleStyle)
            translate(margin.toFloat(), bodyTop.toFloat())
            layout.draw(this)
        }
    }
}

private fun launchExternal(context: Context, intent: Intent, failure: String, showMessage: (String) -> Unit) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        showMessage(failure)
    } catch (_: SecurityException) {
        showMessage(failure)
    }
}
