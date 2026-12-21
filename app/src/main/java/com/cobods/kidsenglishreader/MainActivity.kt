package com.cobods.kidsenglishreader

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var speech: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speech = TextToSpeech(this, this)
        setContent { ReaderApp(onSpeak = { speak(it) }) }
    }
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            speech?.language = Locale.US
            speech?.setSpeechRate(1.0f)
        }
    }
    private fun speak(text: String) {
        if (text.isNotBlank()) speech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reader-" + System.nanoTime())
    }
    override fun onDestroy() {
        speech?.stop()
        speech?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun ReaderApp(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var book by remember { mutableStateOf<BookData?>(null) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var selectedSegmentId by remember { mutableStateOf<String?>(null) }
    var selectedWord by remember { mutableStateOf<WordData?>(null) }
    var showTranslation by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("导入绘本 ZIP，开始阅读") }
    var importing by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var lastRecording by remember { mutableStateOf<File?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingRecording by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf<SpeechSettings?>(null) }
    var provider by remember { mutableStateOf<AzureSpeechProvider?>(null) }
    var assessmentResult by remember { mutableStateOf<PronunciationResult?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val s = SpeechSettingsStore.get(context)
        settings = s
        provider = AzureSpeechProvider(s)
    }

    val page = book?.pages?.getOrNull(pageIndex)
    val selectedSegment = page?.segments?.firstOrNull { it.id == selectedSegmentId }
    val targetText = selectedSegment?.text ?: page?.segments?.joinToString(" ") { it.text }.orEmpty()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            try {
                val imported = kotlinx.coroutines.withContext(Dispatchers.IO) { BookPackageImporter.import(context, uri) }
                book = imported
                pageIndex = context.getSharedPreferences("reader_progress", 0).getInt("page_" + imported.id, 0).coerceIn(0, imported.pages.lastIndex)
                selectedSegmentId = null
                status = "导入成功 · " + imported.pages.size + " 页"
            } catch (e: Exception) {
                status = "导入失败：" + (e.message ?: "素材包格式不正确")
            } finally { importing = false }
        }
    }

    fun stopPlayback() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
        playingRecording = false
    }
    fun cancelRecording() {
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        recordingFile?.delete()
        recordingFile = null
        recording = false
        status = "已取消录音"
    }
    fun finishRecording() {
        val file = recordingFile
        try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            recording = false
            if (file != null && file.exists() && file.length() > 1024) {
                lastRecording = file
                status = "录音已自动保存，可回放或重录"
            } else {
                file?.delete()
                status = "录音时间太短，未保存"
            }
        } catch (_: Exception) {
            file?.delete()
            status = "录音未能完成，请重新录制"
            recording = false
            recorder = null
        }
    }
    fun playRecording() {
        val file = lastRecording ?: return
        stopPlayback()
        try {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopPlayback() }
                prepare()
                start()
            }
            playingRecording = true
        } catch (e: Exception) {
            status = "录音无法播放：" + (e.message ?: "文件异常")
            stopPlayback()
        }
    }

    fun playBytes(bytes: ByteArray) {
        stopPlayback()
        try {
            val tmp = File(context.cacheDir, "ref-${System.nanoTime()}.wav")
            tmp.writeBytes(bytes)
            player = MediaPlayer().apply {
                setDataSource(tmp.absolutePath)
                setOnCompletionListener { stopPlayback() }
                prepare()
                start()
            }
        } catch (e: Exception) {
            status = "音频无法播放：" + (e.message ?: "文件异常")
            stopPlayback()
        }
    }

    fun handleSpeak(text: String) {
        val p = provider
        if (p == null || !p.settings.isConfigured) {
            onSpeak(text)
            return
        }
        scope.launch {
            p.synthesize(text, SpeechVoice()).onSuccess { playBytes(it) }
                .onFailure { e ->
                    status = "云端朗读不可用，改用本机朗读：" + (e.message ?: "")
                    onSpeak(text)
                }
        }
    }

    fun runAssessment() {
        val file = lastRecording ?: run { status = "先录一段再打分"; return }
        val p = provider ?: run { status = "评测服务尚未配置"; return }
        scope.launch {
            status = "正在评测…"
            p.assess(file.readBytes(), targetText).onSuccess {
                assessmentResult = it
                status = "评测完成"
            }.onFailure {
                assessmentResult = null
                status = "评测失败：" + (it.message ?: "服务不可用")
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val safeBook = book
        val safePage = safeBook?.pages?.getOrNull(pageIndex)
        if (granted && safeBook != null && safePage != null) {
            val dir = File(context.filesDir, "recordings/" + safeBook.id + "/" + safePage.id).apply { mkdirs() }
            val file = File(dir, (selectedSegmentId ?: "page") + "-" + System.currentTimeMillis() + ".m4a")
            try {
                val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                r.setAudioSource(MediaRecorder.AudioSource.MIC)
                r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                r.setAudioEncodingBitRate(128000)
                r.setAudioSamplingRate(44100)
                r.setOutputFile(file.absolutePath)
                r.prepare()
                r.start()
                recorder = r
                recordingFile = file
                lastRecording = null
                recording = true
                status = "正在录音…"
            } catch (e: Exception) {
                file.delete()
                status = "无法开始录音：" + (e.message ?: "请检查麦克风权限")
            }
        } else status = "未获得麦克风权限，仍可继续阅读和播放"
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF78D8C0), secondary = Color(0xFFFFC36B), background = Color(0xFF101316), surface = Color(0xFF20262A))) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF101316)) {
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier.width(88.dp).fillMaxHeight().background(Color(0xE6151B20)).padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ReaderPill("▶", "播放", Color(0xFF2563A8), page != null) { if (targetText.isNotBlank()) handleSpeak(targetText) }
                    ReaderPill(if (recording) "×" else "●", if (recording) "取消" else "录音", Color(0xFF9B4545), page != null) {
                        if (recording) cancelRecording() else permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    if (recording) ReaderPill("■", "完成", Color(0xFF238A68)) { finishRecording() }
                    if (lastRecording != null && !recording) ReaderPill(if (playingRecording) "Ⅱ" else "♫", if (playingRecording) "停止" else "回放", Color(0xFF267E70)) {
                        if (playingRecording) stopPlayback() else playRecording()
                    }
                    ReaderPill("★", "打分", Color(0xFF267C59), lastRecording != null && !recording) {
                        runAssessment()
                    }
                    ReaderPill("⚙", "设置", Color(0xFF5A6470), true) { showSettings = true }
                    ReaderPill("文", "翻译", Color(0xFF7550A4), selectedSegment != null) { showTranslation = !showTranslation }
                    Spacer(Modifier.weight(1f))
                    Text(if (book == null) "未载入" else (pageIndex + 1).toString() + "/" + book!!.pages.size, color = Color.White, fontSize = 12.sp)
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val bitmap = remember(page?.imageFile) { page?.imageFile?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) } }
                    if (bitmap != null) Image(bitmap.asImageBitmap(), "绘本插画", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Box(Modifier.fillMaxSize().background(Color(0xFF263B37)), contentAlignment = Alignment.Center) { Text("导入绘本 ZIP 后开始阅读", color = Color.White, fontSize = 22.sp) }

                    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0x990B1013)).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(book?.title ?: "英语绘本阅读", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }, enabled = !importing) { Text(if (importing) "导入中…" else "导入绘本", color = Color.White) }
                    }

                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.43f).background(Color(0xB8000000)).padding(horizontal = 24.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (page == null) Text("等待导入绘本素材", color = Color.White, modifier = Modifier.align(Alignment.CenterHorizontally))
                        else {
                            Text(page.title, color = Color(0xFFFFD38A), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                page.segments.forEach { segment ->
                                    val selected = segment.id == selectedSegmentId
                                    Text(segment.text, color = if (selected) Color(0xFFFFE18A) else Color.White, fontSize = if (selected) 21.sp else 18.sp, lineHeight = 27.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().background(if (selected) Color(0x553D6B61) else Color.Transparent, RoundedCornerShape(8.dp)).clickable { selectedSegmentId = if (selected) null else segment.id; showTranslation = false }.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            Text(if (selectedSegment == null) "未选中句子 · 播放整页" else "已选中句子 · 播放当前句", color = Color(0xFFD8E5E0), fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                    }

                    Row(Modifier.align(Alignment.BottomEnd).padding(10.dp).background(Color(0xAA101619), RoundedCornerShape(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (pageIndex > 0) { pageIndex--; selectedSegmentId = null; showTranslation = false; context.getSharedPreferences("reader_progress", 0).edit().putInt("page_" + (book?.id ?: ""), pageIndex).apply() } }, enabled = book != null && pageIndex > 0) { Text("‹ 上一页", color = Color.White) }
                        Text((pageIndex + 1).toString() + " / " + (book?.pages?.size ?: 0), color = Color.White, fontSize = 12.sp)
                        TextButton(onClick = { if (book != null && pageIndex < book!!.pages.lastIndex) { pageIndex++; selectedSegmentId = null; showTranslation = false; context.getSharedPreferences("reader_progress", 0).edit().putInt("page_" + (book?.id ?: ""), pageIndex).apply() } }, enabled = book != null && pageIndex < (book?.pages?.lastIndex ?: -1)) { Text("下一页 ›", color = Color.White) }
                    }
                    Text(status, color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 44.dp).background(Color(0x88000000), RoundedCornerShape(8.dp)).padding(6.dp))
                }
            }
        }
    }

    if (showTranslation && selectedSegment != null) {
        AlertDialog(onDismissRequest = { showTranslation = false }, title = { Text("整句翻译") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(selectedSegment.text, fontWeight = FontWeight.SemiBold)
                Text(selectedSegment.translation.ifBlank { "暂无中文翻译" }, color = Color(0xFF247B72))
                Text("点击单词查看释义并单独播放", fontSize = 12.sp, color = Color.Gray)
                FlowRowWords(selectedSegment.words) { selectedWord = it; showTranslation = false }
            } },
            confirmButton = { TextButton(onClick = { showTranslation = false }) { Text("关闭") } })
    }
    selectedWord?.let { word ->
        AlertDialog(onDismissRequest = { selectedWord = null }, title = { Text(word.text, fontWeight = FontWeight.Bold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(word.translation.ifBlank { "暂无词义" }, color = Color(0xFF247B72), fontSize = 18.sp)
                Text("美式英语 · 单词练习", color = Color.Gray, fontSize = 12.sp)
            } },
            confirmButton = { TextButton(onClick = { handleSpeak(word.text) }) { Text("▶ 播放") } },
            dismissButton = { TextButton(onClick = { selectedWord = null }) { Text("关闭") } })
    }

    assessmentResult?.let { result ->
        AlertDialog(onDismissRequest = { assessmentResult = null }, title = { Text("发音评测") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val overall = result.overallScore
                Text(
                    if (overall == null) "总分：暂无" else "总分：%.1f / 100".format(overall),
                    fontWeight = FontWeight.Bold, fontSize = 18.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    result.words.forEach { w ->
                        val bad = w.errorType != null && w.errorType != "None"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(w.word, fontWeight = FontWeight.Medium, color = if (bad) Color(0xFFB44545) else Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(w.accuracyScore?.let { "%.1f".format(it) } ?: "—", color = Color.Gray, fontSize = 12.sp)
                            if (bad) Text(" · " + w.errorType, color = Color(0xFFB44545), fontSize = 11.sp)
                        }
                    }
                }
                Text("红色标出的词需要再练一练。", fontSize = 12.sp, color = Color.Gray)
            } },
            confirmButton = { TextButton(onClick = { assessmentResult = null }) { Text("关闭") } })
    }

    if (showSettings) {
        val s = settings ?: SpeechSettings()
        var key by remember { mutableStateOf(s.key) }
        var region by remember { mutableStateOf(s.region) }
        var endpoint by remember { mutableStateOf(s.endpoint) }
        var voice by remember { mutableStateOf(s.voiceName) }
        var rate by remember { mutableStateOf(s.rate.toString()) }
        AlertDialog(onDismissRequest = { showSettings = false }, title = { Text("语音设置") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Azure 密钥") }, singleLine = true)
                OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("区域（如 southeastasia）") }, singleLine = true)
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("终结点（可选）") }, singleLine = true)
                OutlinedTextField(value = voice, onValueChange = { voice = it }, label = { Text("音色 ID") }, singleLine = true)
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("语速（1.0）") }, singleLine = true)
                Text("保存后本机生效；密钥只存在本机，不提交仓库。", fontSize = 11.sp, color = Color.Gray)
            } },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    val updated = SpeechSettings(
                        key = key, region = region, endpoint = endpoint, voiceName = voice,
                        rate = rate.toFloatOrNull() ?: 1.0f
                    )
                    SpeechSettingsStore.save(context, updated)
                    settings = updated
                    provider = AzureSpeechProvider(updated)
                    showSettings = false
                }
            }) { Text("保存") } },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("取消") } })
    }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.stop() } catch (_: Exception) {}
            try { recorder?.release() } catch (_: Exception) {}
            try { player?.stop() } catch (_: Exception) {}
            try { player?.release() } catch (_: Exception) {}
        }
    }
}

@Composable
private fun ReaderPill(label: String, title: String, color: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.width(70.dp).background(if (enabled) color else Color(0xFF41474A), RoundedCornerShape(18.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FlowRowWords(words: List<WordData>, onWord: (WordData) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        words.forEach { word ->
            Text(word.text, color = Color(0xFF247B72), fontSize = 15.sp, modifier = Modifier.background(Color(0xFFEAF4F0), RoundedCornerShape(6.dp)).clickable { onWord(word) }.padding(horizontal = 5.dp, vertical = 3.dp))
        }
    }
}
