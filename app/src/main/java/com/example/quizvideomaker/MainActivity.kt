package com.example.quizvideomaker

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.Color as GColor
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class QuizQuestion(
    val question: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QuizMakerScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizMakerScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val questions = remember { mutableStateListOf(QuizQuestion()) }
    var ratio by remember { mutableStateOf("9:16") }
    var timer by remember { mutableIntStateOf(10) }
    var reveal by remember { mutableIntStateOf(3) }
    var title by remember { mutableStateOf("Botany Quiz") }
    var theme by remember { mutableStateOf("Botanical Green") }
    var status by remember { mutableStateOf("Add your questions to get started.") }
    var busy by remember { mutableStateOf(false) }

    var importing by remember { mutableStateOf(false) }

val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
) { uri ->
    if (uri != null) {
        importing = true
        scope.launch {
            try {
                val imported = withContext(Dispatchers.IO) {
                    val fileName = uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfterLast(':')
                        ?: ""

                    val extension = fileName.substringAfterLast('.', "").lowercase()

                    val bytes = context.contentResolver
                        .openInputStream(uri)
                        ?.use { it.readBytes() }
                        ?: error("Cannot read selected file")

                    when (extension) {
                        "csv" -> parseCsvQuestions(bytes)
                        "xlsx" -> parseXlsxQuestions(bytes)
                        else -> error("Please select a CSV or XLSX file")
                    }
                }

                require(imported.isNotEmpty()) {
                    "No valid questions found in the file"
                }

                require(imported.size <= 100) {
                    "Maximum 100 questions allowed. Found ${imported.size}."
                }

                questions.clear()
                questions.addAll(imported)

                status = "${imported.size} questions imported successfully!"
            } catch (e: Exception) {
                status = "Import failed: ${e.message ?: "Invalid file"}"
            } finally {
                importing = false
            }
        }
    }
}
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF55D6BE),
        secondary = Color(0xFFFFC857),
        background = Color(0xFF081426),
        surface = Color(0xFF11243D)
    )) {
        Scaffold(containerColor = Color(0xFF081426)) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("QUIZ VIDEO MAKER", color = Color(0xFF55D6BE), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Create your quiz video", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Add questions, set the countdown and export a YouTube-ready MP4.", color = Color.LightGray)

                OutlinedTextField(
                    value = title, onValueChange = { title = it }, label = { Text("Video title") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = ratio == "9:16", onClick = { ratio = "9:16" }, label = { Text("9:16 Shorts") })
                    FilterChip(selected = ratio == "16:9", onClick = { ratio = "16:9" }, label = { Text("16:9 Landscape") })
                }
                Text("Video Background Theme", color = Color.White,
    fontWeight = FontWeight.SemiBold)

val themes = listOf(
    "Botanical Green",
    "Midnight Blue",
    "Royal Purple",
    "Sunset Orange",
    "Rose Pink",
    "Ocean Teal"
)

themes.chunked(2).forEach { themeRow ->
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        themeRow.forEach { item ->
            FilterChip(
                selected = theme == item,
                onClick = { theme = item },
                label = { Text(item) }
            )
        }
    }
}
                Text("Hindi + English text is supported using your Android system fonts.", color = Color.LightGray, fontSize = 12.sp)
                Card(
    colors = CardDefaults.cardColors(
        containerColor = Color(0xFF173A42)
    )
) {
    Column(
        Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "BULK QUESTION IMPORT",
            color = Color(0xFF55D6BE),
            fontWeight = FontWeight.Bold
        )

        Text(
            "Import up to 100 questions from a CSV or Excel file.",
            color = Color.White,
            fontSize = 13.sp
        )

        Button(
            onClick = {
                importLauncher.launch(arrayOf("*/*"))
            },
            enabled = !importing && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (importing) {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("IMPORTING...")
            } else {
                Text("IMPORT CSV / EXCEL FILE")
            }
        }

        Text(
            "Required columns: Question, Option A, Option B, Option C, Option D, Correct",
            color = Color.LightGray,
            fontSize = 11.sp
        )
    }
                }
                Text("Countdown: ${timer}s", color = Color.White, fontWeight = FontWeight.SemiBold)
                Slider(value = timer.toFloat(), onValueChange = { timer = it.toInt() }, valueRange = 5f..30f, steps = 24)
                Text("Answer reveal duration: ${reveal}s", color = Color.White, fontWeight = FontWeight.SemiBold)
                Slider(value = reveal.toFloat(), onValueChange = { reveal = it.toInt() }, valueRange = 2f..8f, steps = 5)

                questions.forEachIndexed { index, q ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11243D))) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Question ${index + 1}", color = Color(0xFF55D6BE), fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                if (questions.size > 1) TextButton(onClick = { questions.removeAt(index) }) { Text("Remove") }
                            }
                            OutlinedTextField(
                                value = q.question,
                                onValueChange = { questions[index] = q.copy(question = it) },
                                label = { Text("Enter question", fontSize = 16.sp) },
textStyle = androidx.compose.ui.text.TextStyle(
    fontSize = 18.sp
),
modifier = Modifier.fillMaxWidth()
                            )
                            q.options.forEachIndexed { optIndex, option ->
                                OutlinedTextField(
                                    value = option,
                                    onValueChange = { value ->
                                        val updated = q.options.toMutableList()
                                        updated[optIndex] = value
                                        questions[index] = q.copy(options = updated)
                                    },
                                    label = { Text("Option ${'A' + optIndex}", fontSize = 16.sp) },
textStyle = androidx.compose.ui.text.TextStyle(
    fontSize = 17.sp
),
modifier = Modifier.fillMaxWidth(),
singleLine = true
                                )
                            }
                            Text("Correct answer", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                q.options.indices.forEach { optIndex ->
                                    FilterChip(
                                        selected = q.correctIndex == optIndex,
                                        onClick = { questions[index] = q.copy(correctIndex = optIndex) },
                                        label = { Text("${'A' + optIndex}") }
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { questions.add(QuizQuestion()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ Add another question") }

                Button(
                    enabled = !busy && questions.isNotEmpty() && questions.all { it.question.isNotBlank() && it.options.all(String::isNotBlank) },
                    onClick = {
                        busy = true
                        status = "Rendering video… Keep the app open."
                        val snapshot = questions.toList()
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching { Mp4QuizRenderer(context).render(snapshot, title, ratio, timer, reveal, theme) }
                            }
                            status = result.fold(
                                onSuccess = { "Video saved to Movies/QuizVideoMaker." },
                                onFailure = { "Export failed: ${it.message ?: "Unknown error"}" }
                            )
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF55D6BE), contentColor = Color(0xFF061522))
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("GENERATE MP4 VIDEO", fontWeight = FontWeight.Bold)
                }
                Text(status, color = Color(0xFFFFC857), fontSize = 13.sp)
                Text("Export: MP4 • H.264 • 30 FPS • 1080p", color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

/**
 * Creates a silent H.264 MP4 from Canvas-rendered quiz scenes.
 * Each question shows the prompt/options, a visible countdown, then the correct answer highlighted.
 */
class Mp4QuizRenderer(private val context: android.content.Context) {
    fun render(questions: List<QuizQuestion>, title: String, ratio: String, timerSeconds: Int, revealSeconds: Int, theme: String): Uri {
        val width = if (ratio == "9:16") 1080 else 1920
        val height = if (ratio == "9:16") 1920 else 1080
        val fps = 30
        val framesPerQuestion = (timerSeconds + revealSeconds + 3) * fps
        val totalFrames = framesPerQuestion * questions.size
        val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Quiz_${date}.mp4"

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/QuizVideoMaker")
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create video file")
        val pfd = context.contentResolver.openFileDescriptor(uri, "w") ?: error("Could not open output file")

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }
            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()
            val muxer = MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val info = MediaCodec.BufferInfo()
            var track = -1
            var muxerStarted = false
            var frameIndex = 0
            val canvasBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(canvasBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            fun drawFrame(q: QuizQuestion, qIndex: Int, elapsed: Int, isReveal: Boolean) {
               
fun drawFrame(q: QuizQuestion, qIndex: Int, elapsed: Int, isReveal: Boolean) {

    val botanical = theme == "Botanical Green"

    val palette = when (theme) {
        "Botanical Green" -> intArrayOf(
            GColor.rgb(8, 62, 48),
            GColor.rgb(13, 39, 49),
            GColor.rgb(5, 25, 24)
        )

        "Midnight Blue" -> intArrayOf(
            GColor.rgb(12, 38, 72),
            GColor.rgb(18, 28, 57),
            GColor.rgb(8, 19, 38)
        )

        "Royal Purple" -> intArrayOf(
            GColor.rgb(72, 30, 110),
            GColor.rgb(42, 22, 75),
            GColor.rgb(20, 12, 42)
        )

        "Sunset Orange" -> intArrayOf(
            GColor.rgb(150, 65, 35),
            GColor.rgb(90, 35, 35),
            GColor.rgb(35, 15, 30)
        )

        "Rose Pink" -> intArrayOf(
            GColor.rgb(120, 35, 75),
            GColor.rgb(70, 25, 55),
            GColor.rgb(30, 12, 35)
        )

        else -> intArrayOf(
            GColor.rgb(6, 76, 91),
            GColor.rgb(8, 45, 65),
            GColor.rgb(5, 22, 40)
        )
    }

    canvas.drawColor(palette[2])

    paint.shader = LinearGradient(
        0f, 0f,
        width.toFloat(), height.toFloat(),
        palette,
        null,
        Shader.TileMode.CLAMP
    )

    canvas.drawRect(
        0f, 0f,
        width.toFloat(), height.toFloat(),
        paint
    )

    paint.shader = null


canvas.drawColor(palette[2])

paint.shader = LinearGradient(
    0f, 0f,
    width.toFloat(), height.toFloat(),
    palette,
    null,
    Shader.TileMode.CLAMP
)
canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
paint.shader = null
                paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
                    if (botanical) intArrayOf(GColor.rgb(8, 62, 48), GColor.rgb(13, 39, 49), GColor.rgb(5, 25, 24)) else intArrayOf(GColor.rgb(12, 38, 72), GColor.rgb(18, 28, 57), GColor.rgb(8, 19, 38)),
                    null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = null
                val scale = width / 1080f
                fun text(value: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) {
                    paint.color = color
                    paint.textSize = size * scale
                    paint.typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
                    paint.textAlign = align
                    paint.setShadowLayer(5f * scale, 0f, 2f * scale, GColor.BLACK)
                    canvas.drawText(value, x, y, paint)
                    paint.clearShadowLayer()
                }
                val centerX = width / 2f
                text(title.ifBlank { "QUIZ TIME" }.uppercase().take(38), centerX, height * .105f, 32f, if (botanical) GColor.rgb(126, 245, 170) else GColor.rgb(85, 214, 190), true, Paint.Align.CENTER)
                text(
    "QUESTION ${qIndex + 1} / ${questions.size}",
    centerX,
    height * .15f,
    24f,
    GColor.LTGRAY,
    true,
    Paint.Align.CENTER
)
                
// Automatically adjust question font size to fit the available space
var questionFont = 43f
var questionLines: List<String>

while (true) {
    questionLines = wrapText(
        q.question,
        paint,
        width * .86f,
        questionFont * scale
    )

    val lineHeight = questionFont * scale * 1.18f
    val availableHeight = height * .225f

    if (questionLines.size * lineHeight <= availableHeight ||
        questionFont <= 14f) {
        break
    }

    questionFont -= 1f
}

// Move question higher and display all wrapped lines
var y = height * .235f

questionLines.forEach { line ->
    text(
        line,
        centerX,
        y,
        questionFont,
        GColor.WHITE,
        true,
        Paint.Align.CENTER
    )

    y += questionFont * scale * 1.18f
}


                val cardW = width * .82f
                val cardH = height * .082f
                val gap = height * .018f
                val startY = height * .45f
                q.options.forEachIndexed { i, option ->
                    val top = startY + i * (cardH + gap)
                    val correct = isReveal && i == q.correctIndex
                    paint.color = if (correct) GColor.rgb(20, 135, 91) else if (botanical) GColor.rgb(20, 65, 58) else GColor.rgb(25, 48, 77)
                    canvas.drawRoundRect(width / 2f - cardW / 2f, top, width / 2f + cardW / 2f, top + cardH,
                        22f * scale, 22f * scale, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = if (correct) 5f * scale else 2f * scale
                    paint.color = if (correct) GColor.rgb(94, 255, 174) else GColor.rgb(74, 105, 139)
                    canvas.drawRoundRect(width / 2f - cardW / 2f, top, width / 2f + cardW / 2f, top + cardH,
                        22f * scale, 22f * scale, paint)
fun drawFrame(q: QuizQuestion, qIndex: Int, elapsed: Int, isReveal: Boolean) {

    val botanical = theme == "Botanical Green"

    val palette = when (theme) {
        "Botanical Green" -> intArrayOf(
            GColor.rgb(8, 62, 48),
            GColor.rgb(13, 39, 49),
            GColor.rgb(5, 25, 24)
        )
        "Midnight Blue" -> intArrayOf(
            GColor.rgb(12, 38, 72),
            GColor.rgb(18, 28, 57),
            GColor.rgb(8, 19, 38)
        )
        "Royal Purple" -> intArrayOf(
            GColor.rgb(72, 30, 110),
            GColor.rgb(42, 22, 75),
            GColor.rgb(20, 12, 42)
        )
        "Sunset Orange" -> intArrayOf(
            GColor.rgb(150, 65, 35),
            GColor.rgb(90, 35, 35),
            GColor.rgb(35, 15, 30)
        )
        "Rose Pink" -> intArrayOf(
            GColor.rgb(120, 35, 75),
            GColor.rgb(70, 25, 55),
            GColor.rgb(30, 12, 35)
        )
        else -> intArrayOf(
            GColor.rgb(6, 76, 91),
            GColor.rgb(8, 45, 65),
            GColor.rgb(5, 22, 40)
        )
    }

    canvas.drawColor(palette[2])

    paint.shader = LinearGradient(
        0f, 0f,
        width.toFloat(), height.toFloat(),
        palette,
        null,
        Shader.TileMode.CLAMP
    )

    canvas.drawRect(
        0f, 0f,
        width.toFloat(), height.toFloat(),
        paint
    )
    paint.shader = null

    val scale = width / 1080f

    fun text(
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ) {
        paint.color = color
        paint.textSize = size * scale
        paint.typeface = if (bold)
            Typeface.create("sans-serif", Typeface.BOLD)
        else
            Typeface.create("sans-serif", Typeface.NORMAL)

        paint.textAlign = align
        paint.setShadowLayer(5f * scale, 0f, 2f * scale, GColor.BLACK)
        canvas.drawText(value, x, y, paint)
        paint.clearShadowLayer()
    }

    val centerX = width / 2f

    text(
        title.ifBlank { "QUIZ TIME" }.uppercase().take(38),
        centerX,
        height * .105f,
        32f,
        if (botanical) GColor.rgb(126, 245, 170)
        else GColor.rgb(85, 214, 190),
        true,
        Paint.Align.CENTER
    )

    text(
        "QUESTION ${qIndex + 1} / ${questions.size}",
        centerX,
        height * .15f,
        24f,
        GColor.LTGRAY,
        true,
        Paint.Align.CENTER
    )

    var questionFont = 43f
    var questionLines: List<String>

    while (true) {
        questionLines = wrapText(
            q.question,
            paint,
            width * .86f,
            questionFont * scale
        )

        val lineHeight = questionFont * scale * 1.18f
        val availableHeight = height * .225f

        if (
            questionLines.size * lineHeight <= availableHeight ||
            questionFont <= 14f
        ) {
            break
        }

        questionFont -= 1f
    }

    var y = height * .235f

    questionLines.forEach { line ->
        text(
            line,
            centerX,
            y,
            questionFont,
            GColor.WHITE,
            true,
            Paint.Align.CENTER
        )
        y += questionFont * scale * 1.18f
    }

    val cardW = width * .82f
    val cardH = height * .082f
    val gap = height * .018f
    val startY = height * .45f

    q.options.forEachIndexed { i, option ->

        val top = startY + i * (cardH + gap)
        val correct = isReveal && i == q.correctIndex

        paint.color = if (correct)
            GColor.rgb(20, 135, 91)
        else if (botanical)
            GColor.rgb(20, 65, 58)
        else
            GColor.rgb(25, 48, 77)

        canvas.drawRoundRect(
            width / 2f - cardW / 2f,
            top,
            width / 2f + cardW / 2f,
            top + cardH,
            22f * scale,
            22f * scale,
            paint
        )

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = if (correct) 5f * scale else 2f * scale
        paint.color = if (correct)
            GColor.rgb(94, 255, 174)
        else
            GColor.rgb(74, 105, 139)

        canvas.drawRoundRect(
            width / 2f - cardW / 2f,
            top,
            width / 2f + cardW / 2f,
            top + cardH,
            22f * scale,
            22f * scale,
            paint
        )

        paint.style = Paint.Style.FILL

        val label = "${'A' + i}. $option"

        text(
            label.take(58),
            width / 2f - cardW / 2f + 28f * scale,
            top + cardH * .63f,
            29f,
            if (correct) GColor.WHITE
            else GColor.rgb(235, 242, 250),
            correct
        )

        if (correct) {
            text(
                "✓",
                width / 2f + cardW / 2f - 45f * scale,
                top + cardH * .66f,
                34f,
                GColor.WHITE,
                true,
                Paint.Align.CENTER
            )
        }
    }

    if (isReveal) {
        text(
            "CORRECT ANSWER",
            centerX,
            height * .94f,
            27f,
            GColor.rgb(94, 255, 174),
            true,
            Paint.Align.CENTER
        )
    } else {
        val remaining = max(0, timerSeconds - elapsed)
        val ringRadius = 42f * scale

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f * scale
        paint.color = GColor.argb(90, 255, 255, 255)

        canvas.drawCircle(
            centerX,
            height * .91f,
            ringRadius,
            paint
        )

        paint.color = GColor.rgb(255, 200, 87)

        canvas.drawArc(
            centerX - ringRadius,
            height * .91f - ringRadius,
            centerX + ringRadius,
            height * .91f + ringRadius,
            -90f,
            360f * (
                remaining.toFloat() /
                timerSeconds.coerceAtLeast(1)
            ),
            false,
            paint
        )

        paint.style = Paint.Style.FILL

        text(
            remaining.toString(),
            centerX,
            height * .94f,
            48f,
            GColor.rgb(255, 200, 87),
            true,
            Paint.Align.CENTER
        )
    }
}

            val surfaceCanvas = inputSurface.lockCanvas(null)
            // Frames are submitted one at a time below; use a reusable bitmap-backed drawing canvas.
            inputSurface.unlockCanvasAndPost(surfaceCanvas)

            val presentationTimeNs = 1_000_000_000L / fps
            for (qIndex in questions.indices) {
                for (localFrame in 0 until framesPerQuestion) {
                    val elapsedSeconds = localFrame / fps
                    val isReveal = elapsedSeconds >= timerSeconds + 1
                    drawFrame(questions[qIndex], qIndex, elapsedSeconds, isReveal)
                    val c = inputSurface.lockCanvas(null)
                    c.drawBitmap(canvasBitmap, 0f, 0f, null)
                    inputSurface.unlockCanvasAndPost(c)
                    Thread.sleep(1000L / fps)
                    frameIndex++
                    while (true) {
                        val outIndex = encoder.dequeueOutputBuffer(info, 10_000)
                        if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
                        if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (muxerStarted) error("Encoder format changed twice")
                            track = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        } else if (outIndex >= 0) {
                            val buffer = encoder.getOutputBuffer(outIndex) ?: error("Encoder output buffer unavailable")
                            if (info.size > 0 && muxerStarted) {
                                buffer.position(info.offset)
                                buffer.limit(info.offset + info.size)
                                info.presentationTimeUs = (frameIndex * presentationTimeNs) / 1000L
                                muxer.writeSampleData(track, buffer, info)
                            }
                            encoder.releaseOutputBuffer(outIndex, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }
            encoder.signalEndOfInputStream()
            var done = false
            while (!done) {
                val outIndex = encoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            track = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val buffer = encoder.getOutputBuffer(outIndex)!!
                        if (info.size > 0 && muxerStarted) {
                            buffer.position(info.offset); buffer.limit(info.offset + info.size)
                            muxer.writeSampleData(track, buffer, info)
                        }
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) done = true
                        encoder.releaseOutputBuffer(outIndex, false)
                    }
                }
            }
            canvasBitmap.recycle()
            encoder.stop(); encoder.release()
            muxer.stop(); muxer.release()
            inputSurface.release()
        } catch (e: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw e
        } finally {
            pfd.close()
        }
        return uri
    }

    private fun wrapText(value: String, paint: Paint, maxWidth: Float, textSize: Float): List<String> {
        paint.textSize = textSize
        paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        val result = mutableListOf<String>()
        var line = ""
        value.trim().split(Regex("\\s+")).forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (line.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                result.add(line)
                line = word
            } else line = candidate
        }
        if (line.isNotEmpty()) result.add(line)
        return result
    }
}
private fun parseCsvQuestions(bytes: ByteArray): List<QuizQuestion> {
    val content = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val cell = StringBuilder()
    var quoted = false
    var i = 0

    while (i < content.length) {
        val ch = content[i]

        when {
            ch == '"' && quoted && i + 1 < content.length &&
                content[i + 1] == '"' -> {
                cell.append('"')
                i++
            }

            ch == '"' -> quoted = !quoted

            ch == ',' && !quoted -> {
                row.add(cell.toString().trim())
                cell.clear()
            }

            (ch == '\n' || ch == '\r') && !quoted -> {
                row.add(cell.toString().trim())
                cell.clear()
                if (row.any { it.isNotBlank() }) rows.add(row.toList())
                row.clear()
                if (ch == '\r' && i + 1 < content.length &&
                    content[i + 1] == '\n') i++
            }

            else -> cell.append(ch)
        }
        i++
    }

    row.add(cell.toString().trim())
    if (row.any { it.isNotBlank() }) rows.add(row.toList())

    return rowsToQuestions(rows)
}

private fun parseXlsxQuestions(bytes: ByteArray): List<QuizQuestion> {
    val entries = mutableMapOf<String, ByteArray>()

    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (!entry.isDirectory) {
                entries[entry.name] = zip.readBytes()
            }
            zip.closeEntry()
        }
    }

    val sharedStrings = mutableListOf<String>()
    entries["xl/sharedStrings.xml"]?.let { xml ->
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")

        var inString = false
        val text = StringBuilder()

        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG ->
                    if (parser.name == "si") {
                        inString = true
                        text.clear()
                    }

                XmlPullParser.TEXT ->
                    if (inString) text.append(parser.text)

                XmlPullParser.END_TAG ->
                    if (parser.name == "si") {
                        sharedStrings.add(text.toString())
                        inString = false
                    }
            }
        }
    }

    val sheet = entries["xl/worksheets/sheet1.xml"]
        ?: error("First worksheet not found in Excel file")

    val parser = Xml.newPullParser()
    parser.setInput(ByteArrayInputStream(sheet), "UTF-8")

    val rows = mutableListOf<List<String>>()
    var currentRow = mutableMapOf<Int, String>()
    var columnIndex = -1
    var cellType = ""
    var cellText = StringBuilder()
    var inCell = false

    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> {
                when (parser.name) {
                    "row" -> currentRow = mutableMapOf()

                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r") ?: ""
                        columnIndex = ref.takeWhile { it.isLetter() }
                            .uppercase()
                            .fold(0) { acc, c -> acc * 26 + (c - 'A' + 1) } - 1

                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        cellText = StringBuilder()
                        inCell = true
                    }
                }
            }

            XmlPullParser.TEXT -> {
                if (inCell) cellText.append(parser.text)
            }

            XmlPullParser.END_TAG -> {
                when (parser.name) {
                    "c" -> {
                        val raw = cellText.toString()
                        val value = if (cellType == "s") {
                            sharedStrings.getOrNull(raw.toIntOrNull() ?: -1) ?: ""
                        } else raw

                        if (columnIndex >= 0) {
                            currentRow[columnIndex] = value.trim()
                        }
                        inCell = false
                    }

                    "row" -> {
                        if (currentRow.isNotEmpty()) {
                            val maxColumn = currentRow.keys.maxOrNull() ?: -1
                            rows.add((0..maxColumn).map {
                                currentRow[it] ?: ""
                            })
                        }
                    }
                }
            }
        }
    }

    return rowsToQuestions(rows)
}

private fun rowsToQuestions(rows: List<List<String>>): List<QuizQuestion> {
    require(rows.isNotEmpty()) { "File is empty" }

    val header = rows.first().map { it.trim().lowercase() }

    val expectedHeaders = listOf(
        "question", "option a", "option b",
        "option c", "option d", "correct"
    )

    val hasHeader = expectedHeaders.all { it in header }

    val indexes = if (hasHeader) {
        expectedHeaders.map { header.indexOf(it) }
    } else {
        listOf(0, 1, 2, 3, 4, 5)
    }

    val dataRows = if (hasHeader) rows.drop(1) else rows

    val result = dataRows.mapNotNull { row ->
        if (row.all { it.isBlank() }) return@mapNotNull null

        val values = indexes.map { row.getOrElse(it) { "" }.trim() }

        require(values.size == 6 && values.all { it.isNotBlank() }) {
            "Every question must have a question, four options and a correct answer."
        }

        val correct = when (values[5].uppercase()) {
            "A", "1" -> 0
            "B", "2" -> 1
            "C", "3" -> 2
            "D", "4" -> 3
            else -> error("Invalid correct answer: ${values[5]}")
        }

        QuizQuestion(
            question = values[0],
            options = values.subList(1, 5),
            correctIndex = correct
        )
    }

    require(result.size <= 100) {
        "Maximum 100 questions allowed."
    }

    return result
}
