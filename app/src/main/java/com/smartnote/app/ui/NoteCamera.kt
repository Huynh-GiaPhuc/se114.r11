package com.smartnote.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.util.Size
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.smartnote.app.MainActivity
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun NoteCamera(activity: MainActivity, onClose: () -> Unit, onPhoto: (ByteArray) -> Unit) {
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var filters by rememberSaveable(stateSaver = PhotoFilterSettings.Saver) {
        mutableStateOf(PhotoFilterSettings())
    }
    val matrix = remember(filters) { filters.selected.matrix(filters.strength) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onClose)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(onClick = onClose) { Text("Quay lại ghi chú") }
        Text("CameraX", style = MaterialTheme.typography.headlineSmall)
        val captured = photo
        when {
            !allowed -> {
                Text("Cho phép SafeNote sử dụng camera để chụp ảnh.")
                Button(onClick = { permission.launch(Manifest.permission.CAMERA) }) { Text("Cho phép camera") }
            }
            captured == null -> CameraPreview(
                activity, Modifier.weight(1f), matrix, busy, { busy = it }, {
                    photo = it
                    error = null
                }, { error = it },
                controls = { CameraFilterControls(filters, busy) { filters = it } }
            )
            else -> {
                Image(
                    captured.asImageBitmap(), "Ảnh đã chụp",
                    Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix(matrix))
                )
                CameraFilterControls(filters, busy) { filters = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !busy, onClick = { photo = null; error = null }) { Text("Chụp lại") }
                    Button(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val jpeg = withContext(Dispatchers.Default) { encodePhoto(captured, matrix) }
                                onPhoto(jpeg)
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (_: Exception) {
                                error = "Không thể xử lý ảnh. Hãy thử chụp lại."
                            } finally {
                                busy = false
                            }
                        }
                    }) { Text("Chèn ảnh") }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun CameraFilterControls(settings: PhotoFilterSettings, busy: Boolean, onChange: (PhotoFilterSettings) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PhotoFilter.entries.forEach { option ->
            FilterChip(settings.selected == option, { onChange(settings.select(option)) }, enabled = !busy,
                label = { Text(option.label) })
        }
    }
    if (settings.selected != PhotoFilter.ORIGINAL) {
        Text("Cường độ ${(settings.strength * 100).roundToInt()}%")
        Slider(settings.strength, { onChange(settings.adjust(it)) }, enabled = !busy)
    }
}

@Composable
private fun CameraPreview(
    activity: MainActivity, modifier: Modifier, matrix: FloatArray, busy: Boolean, setBusy: (Boolean) -> Unit,
    onPhoto: (Bitmap) -> Unit, onError: (String) -> Unit,
    controls: @Composable () -> Unit
) {
    val previewView = remember(activity) {
        PreviewView(activity).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }
    val capture = remember {
        val resolution = ResolutionStrategy(Size(1280, 960), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
        ImageCapture.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setResolutionStrategy(resolution).build())
            .build()
    }
    val executor = remember(activity) { ContextCompat.getMainExecutor(activity) }
    val scope = rememberCoroutineScope()
    val reportError by rememberUpdatedState(onError)
    val currentMatrix by rememberUpdatedState(matrix)
    val liveFilter = remember(previewView) { LivePreviewFilter() }
    var ready by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }
    DisposableEffect(activity, previewView, capture) {
        active = true
        // COMPATIBLE uses a TextureView, whose layer paint can filter the live stream
        // without restarting the camera or allocating a bitmap for each frame.
        val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
            liveFilter.apply(previewView, currentMatrix)
        }
        previewView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        val future = ProcessCameraProvider.getInstance(activity)
        val preview = Preview.Builder().build().apply { surfaceProvider = previewView.surfaceProvider }
        var provider: ProcessCameraProvider? = null
        future.addListener({
            if (active) {
                try {
                    provider = future.get().also {
                        val camera = if (it.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        } else CameraSelector.DEFAULT_FRONT_CAMERA
                        it.bindToLifecycle(activity, camera, preview, capture)
                    }
                    ready = true
                } catch (_: Exception) {
                    reportError("Không mở được camera trên thiết bị này.")
                }
            }
        }, executor)
        onDispose {
            active = false
            previewView.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
            provider?.unbind(preview, capture)
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier.fillMaxWidth(), update = {
        liveFilter.apply(it, matrix)
    })
    controls()
    Button(enabled = ready && !busy, onClick = {
        setBusy(true)
        capture.targetRotation = previewView.display?.rotation ?: Surface.ROTATION_0
        capture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                if (!active) {
                    image.close()
                    return
                }
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        val bitmap = image.use {
                            withContext(Dispatchers.Default) {
                                preparePhoto(it.toBitmap(), it.imageInfo.rotationDegrees)
                            }
                        }
                        onPhoto(bitmap)
                    } catch (failure: CancellationException) {
                        throw failure
                    } catch (_: Exception) {
                        reportError("Không đọc được ảnh vừa chụp.")
                    } finally {
                        setBusy(false)
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                if (active) {
                    setBusy(false)
                    reportError("Không chụp được ảnh. Hãy thử lại.")
                }
            }
        })
    }) { Text(if (busy) "Đang xử lý…" else "Chụp ảnh") }
}

private class LivePreviewFilter {
    private var texture: TextureView? = null
    private var appliedMatrix: FloatArray? = null

    fun apply(preview: PreviewView, matrix: FloatArray) {
        val target = findTexture(preview) ?: return
        if (target === texture && appliedMatrix?.contentEquals(matrix) == true) return
        target.setLayerPaint(Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(matrix) })
        texture = target
        appliedMatrix = matrix.copyOf()
    }

    private fun findTexture(view: View): TextureView? {
        if (view is TextureView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findTexture(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }
}

internal data class PhotoFilterSettings(
    val selected: PhotoFilter = PhotoFilter.ORIGINAL,
    private val strengths: List<Float> = List(PhotoFilter.entries.size) { 1f }
) {
    val strength: Float get() = strengths[selected.ordinal]

    fun select(filter: PhotoFilter) = copy(selected = filter)

    fun adjust(value: Float): PhotoFilterSettings = if (selected == PhotoFilter.ORIGINAL) this else
        copy(strengths = strengths.mapIndexed { index, old ->
            if (index == selected.ordinal) value.coerceIn(0f, 1f) else old
        })

    companion object {
        val Saver = listSaver<PhotoFilterSettings, Any>(
            save = { listOf(it.selected.name) + it.strengths },
            restore = { PhotoFilterSettings(PhotoFilter.valueOf(it.first() as String), it.drop(1).map { value -> value as Float }) }
        )
    }
}

internal enum class PhotoFilter(val label: String, val values: FloatArray) {
    ORIGINAL("Gốc", identityMatrix()),
    MONO("Đen trắng", floatArrayOf(
        .213f,.715f,.072f,0f,0f, .213f,.715f,.072f,0f,0f,
        .213f,.715f,.072f,0f,0f, 0f,0f,0f,1f,0f
    )),
    WARM("Ấm", floatArrayOf(
        1.14f,0f,0f,0f,8f, 0f,1.03f,0f,0f,2f,
        0f,0f,.86f,0f,0f, 0f,0f,0f,1f,0f
    )),
    COOL("Lạnh", floatArrayOf(
        .88f,0f,0f,0f,0f, 0f,1f,0f,0f,4f,
        0f,0f,1.15f,0f,8f, 0f,0f,0f,1f,0f
    ));

    fun matrix(strength: Float): FloatArray {
        val original = ORIGINAL.values
        return FloatArray(original.size) { original[it] + (values[it] - original[it]) * strength }
    }
}

private fun identityMatrix() = floatArrayOf(
    1f,0f,0f,0f,0f, 0f,1f,0f,0f,0f,
    0f,0f,1f,0f,0f, 0f,0f,0f,1f,0f
)

private fun preparePhoto(bitmap: Bitmap, rotation: Int): Bitmap {
    val scale = minOf(1f, 1280f / maxOf(bitmap.width, bitmap.height))
    val transform = Matrix().apply { setScale(scale, scale); postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        .also { if (it !== bitmap) bitmap.recycle() }
}

private fun encodePhoto(bitmap: Bitmap, matrix: FloatArray): ByteArray {
    val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    try {
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(matrix)
        }
        Canvas(output).drawBitmap(bitmap, 0f, 0f, paint)
        return ByteArrayOutputStream().use { buffer ->
            check(output.compress(Bitmap.CompressFormat.JPEG, 82, buffer))
            buffer.toByteArray()
        }
    } finally {
        output.recycle()
    }
}

internal suspend fun importNotePhoto(activity: MainActivity, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val resolver = activity.contentResolver
    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val scale = minOf(1f, 1280f / maxOf(info.size.width, info.size.height))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSize(
                (info.size.width * scale).roundToInt().coerceAtLeast(1),
                (info.size.height * scale).roundToInt().coerceAtLeast(1)
            )
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0)
        val options = BitmapFactory.Options().apply {
            while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize.coerceAtLeast(1) > 1920) {
                inSampleSize = inSampleSize.coerceAtLeast(1) * 2
            }
        }
        checkNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) })
    }
    try {
        encodePhoto(bitmap, identityMatrix())
    } finally {
        bitmap.recycle()
    }
}

@Composable
internal fun NotePhotoPreview(jpeg: ByteArray) {
    val bitmap by produceState<Bitmap?>(null, jpeg) {
        value = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }
    }
    bitmap?.let {
        Image(it.asImageBitmap(), "Ảnh đính kèm", Modifier.fillMaxWidth().heightIn(max = 320.dp),
            contentScale = ContentScale.Fit)
    }
}
