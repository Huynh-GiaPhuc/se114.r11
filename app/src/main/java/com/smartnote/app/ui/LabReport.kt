package com.smartnote.app.ui

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.smartnote.app.domain.model.Note
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.io.OutputStream

private enum class Shape(val title: String) {
    Oval("Elip"), Box("Chữ nhật"), Arrow("Mũi tên"), Pen("Tự do")
}

private data class Mark(val start: Offset, val end: Offset, val shape: Shape,
    val label: String = "", val points: List<Offset> = listOf(start)) {
    val valid get() = when (shape) {
        Shape.Arrow -> (end-start).getDistance() > .02f
        Shape.Pen -> points.any { (it-start).getDistance() > .01f }
        else -> kotlin.math.abs(start.x-end.x) > .02f && kotlin.math.abs(start.y-end.y) > .02f
    }

    fun draw(canvas: android.graphics.Canvas, w: Float, h: Float) {
        val rect = RectF(start.x*w, start.y*h, end.x*w, end.y*h).apply { sort() }
        val unit = minOf(w,h)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 30, 47)
            style = Paint.Style.STROKE
            strokeWidth = unit * .009f
        }
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        when (shape) {
            Shape.Oval -> canvas.drawOval(rect, paint)
            Shape.Box -> canvas.drawRect(rect, paint)
            Shape.Pen -> {
                val path = Path().apply {
                    moveTo(start.x*w, start.y*h)
                    points.forEach { lineTo(it.x*w, it.y*h) }
                }
                path.computeBounds(rect, true)
                canvas.drawPath(path, paint)
            }
            Shape.Arrow -> {
                val x = end.x*w
                val y = end.y*h
                val dx = x-start.x*w
                val dy = y-start.y*h
                val length = kotlin.math.hypot(dx, dy)
                if (length == 0f) return
                val scale = minOf(.4f, .06f*unit/length)
                canvas.drawLine(start.x*w,start.y*h,x,y,paint)
                for (side in listOf(-.5f,.5f)) {
                    canvas.drawLine(x,y,x-scale*(dx+side*dy),y-scale*(dy-side*dx),paint)
                }
            }
        }
        if (label.isBlank()) return
        paint.style = Paint.Style.FILL
        paint.isFakeBoldText = true
        paint.textSize = unit * .047f
        val pad = unit * .014f
        val width = paint.measureText(label)
        if (width > w - 2*pad) paint.textSize *= (w-2*pad)/width
        val boxWidth = paint.measureText(label) + 2*pad
        val boxHeight = paint.descent()-paint.ascent()+2*pad
        val x = rect.left.coerceAtMost(w-boxWidth).coerceAtLeast(0f)
        val y = if (rect.top >= boxHeight) rect.top-boxHeight else minOf(rect.bottom,h-boxHeight)
        canvas.drawRoundRect(x,y,x+boxWidth,y+boxHeight,pad,pad,paint)
        paint.color = Color.WHITE
        canvas.drawText(label,x+pad,y+pad-paint.ascent(),paint)
    }
}

@Composable
internal fun AnnotatePhoto(bytes: ByteArray, cancel: () -> Unit, apply: (ByteArray) -> Unit) {
    val source = remember(bytes) { BitmapFactory.decodeByteArray(bytes,0,bytes.size) }
    val marks = remember { mutableStateListOf<Mark>() }
    var shape by remember { mutableStateOf(Shape.Oval) }
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    BackHandler { if (!saving) cancel() }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(enabled = !saving, onClick = cancel) { Text("Hủy") }
            TextButton(enabled = !saving && marks.isNotEmpty(), onClick = { marks.removeAt(marks.lastIndex) }) { Text("Hoàn tác") }
            Button(enabled = !saving && marks.any { it.valid }, onClick = {
                saving = true
                val snapshot = marks.filter { it.valid }
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.Default) {
                            val bitmap = source.copy(Bitmap.Config.ARGB_8888,true)
                            try {
                                val canvas = android.graphics.Canvas(bitmap)
                                snapshot.forEach { it.draw(canvas,bitmap.width.toFloat(),bitmap.height.toFloat()) }
                                ByteArrayOutputStream().also { check(bitmap.compress(Bitmap.CompressFormat.JPEG,90,it)) }.toByteArray()
                            } finally { bitmap.recycle() }
                        }
                        apply(result)
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                    finally { saving = false }
                }
            }) { Text("Áp dụng") }
        }
        if (source == null || failed) Text("Không xử lý được ảnh.")
        if (source == null) return@Column
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Shape.entries.forEach { tool ->
                FilterChip(shape == tool, { shape = tool }, label = { Text(tool.title) }, enabled = !saving)
            }
        }
        Text("Kéo trên ảnh rồi nhập chú thích. Khi lưu, dấu sẽ gắn vào ảnh.")
        Canvas(Modifier.heightIn(max = 390.dp).aspectRatio(source.width.toFloat()/source.height)
            .pointerInput(saving, shape) {
                if (saving) return@pointerInput
                fun relative(p: Offset) = Offset((p.x/size.width).coerceIn(0f,1f),(p.y/size.height).coerceIn(0f,1f))
                detectDragGestures(
                    onDragStart = { marks.add(Mark(relative(it),relative(it),shape)) },
                    onDragCancel = { marks.removeAt(marks.lastIndex) },
                    onDragEnd = { if (!marks.last().valid) marks.removeAt(marks.lastIndex) }
                ) { change, _ ->
                    change.consume()
                    val mark = marks.last()
                    val point = relative(change.position)
                    marks[marks.lastIndex] = mark.copy(end = point,
                        points = if (mark.shape == Shape.Pen) mark.points + point else mark.points)
                }
            }) {
            val canvas = drawContext.canvas.nativeCanvas
            canvas.drawBitmap(source,null,RectF(0f,0f,size.width,size.height),Paint(Paint.FILTER_BITMAP_FLAG))
            marks.forEach { it.draw(canvas,size.width,size.height) }
        }
        marks.lastOrNull()?.let { mark ->
            OutlinedTextField(mark.label, { if (it.length <= 40) marks[marks.lastIndex] = mark.copy(label = it) },
                Modifier.fillMaxWidth(), enabled = !saving, singleLine = true, label = { Text("Chú thích vùng ${marks.size}") })
        }
    }
}

internal fun writeReport(out: OutputStream, note: Note, photos: List<ByteArray>) {
    val doc = PdfDocument()
    try {
        var number = 0
        fun page() = doc.startPage(PdfDocument.PageInfo.Builder(595,842,++number).create()).also {
            it.canvas.drawText("SafeNote   /   $number", 480f,815f,Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=10f })
        }
        var current = page()
        var y = 44f
        fun next() {
            doc.finishPage(current)
            current = page()
            y = 44f
        }
        fun paragraph(text: String, font: Float, bold: Boolean = false) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = font; isFakeBoldText = bold }
            val layout = StaticLayout.Builder.obtain(text,0,text.length,paint,507)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(3f,1f).build()
            var line = 0
            while (line < layout.lineCount) {
                val top = layout.getLineTop(line)
                if (y+layout.getLineBottom(line)-top > 790) next()
                while (line < layout.lineCount && y+layout.getLineBottom(line)-top <= 790) line++
                val height = layout.getLineTop(line)-top
                current.canvas.apply {
                    save()
                    clipRect(44f,y,551f,y+height)
                    translate(44f,y-top)
                    layout.draw(this)
                    restore()
                }
                y += height
            }
            y += 10
        }
        try {
            paragraph(note.title.ifBlank { "Không tiêu đề" },20f,true)
            paragraph(formatNote(note.content).text,13f)
            photos.forEachIndexed { i, bytes ->
                val image = checkNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
                val scale = minOf(507f/image.width,700f/image.height)
                val height = image.height*scale
                val left = (595-image.width*scale)/2
                if (y+height+32 > 790) next()
                paragraph("Hình ${i+1}",12f,true)
                current.canvas.drawBitmap(image,null,RectF(left,y,595-left,y+height),Paint(Paint.FILTER_BITMAP_FLAG))
                y += height+18
            }
        } finally { doc.finishPage(current) }
        doc.writeTo(out)
    } finally {
        doc.close()
    }
}
