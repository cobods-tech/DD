package com.cobods.kidsenglishreader

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        if (status == TextToSpeech.SUCCESS) speech?.language = Locale.US
    }
    private fun speak(text: String) {
        speech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reader-${System.nanoTime()}")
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
    var selectedWord by remember { mutableStateOf<WordData?>(null) }
    var status by remember { mutableStateOf("导入绘本 ZIP 素材包，开始阅读") }
    var importing by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                status = "正在校验并导入素材包…"
                try {
                    val imported = kotlinx.coroutines.withContext(Dispatchers.IO) {
                        BookPackageImporter.import(context, uri)
                    }
                    book = imported
                    pageIndex = 0
                    selectedWord = null
                    status = "导入成功 · ${imported.pages.size} 页"
                } catch (e: Exception) {
                    status = "导入失败：${e.message ?: "素材包格式不正确"}"
                } finally { importing = false }
            }
        }
    }
    val currentBook = book
    val page = currentBook?.pages?.getOrNull(pageIndex)
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF247B72), secondary = Color(0xFFFFA94D),
            background = Color(0xFFFFF8ED), surface = Color(0xFFFFFDF8)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFFFF8ED)) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.weight(1.35f).fillMaxHeight()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(currentBook?.title ?: "英语绘本阅读", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF26433F), modifier = Modifier.weight(1f))
                        TextButton(onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }, enabled = !importing) {
                            Text(if (importing) "导入中…" else "导入绘本")
                        }
                    }
                    Box(
                        Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)
                            .background(Color(0xFFE7F1E8), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val bitmap = remember(page?.imageFile) {
                            page?.imageFile?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
                        }
                        if (bitmap != null) {
                            Image(bitmap.asImageBitmap(), contentDescription = "绘本插画", modifier = Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("📖", fontSize = 56.sp)
                                Text(if (currentBook == null) "等待导入绘本素材" else "本页暂无插画", color = Color(0xFF54736A), fontSize = 18.sp)
                                Text("插画将由每本书的素材包提供", color = Color(0xFF789087), fontSize = 12.sp)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(status, color = Color(0xFF648078), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(if (currentBook != null) "${pageIndex + 1} / ${currentBook.pages.size}" else "— / —", color = Color(0xFF54736A), fontWeight = FontWeight.SemiBold)
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("READ TOGETHER", color = Color(0xFFDF9142), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(page?.title ?: "Let's read!", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF294A43))
                        if (page == null) {
                            Text("导入 ZIP 绘本后，这里会自动显示英文句子。点击单词可查看中文释义并单独朗读。", color = Color(0xFF64756F), fontSize = 16.sp, lineHeight = 25.sp)
                        } else {
                            page.segments.forEach { segment ->
                                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(segment.text, color = Color(0xFF263D38), fontSize = 17.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { onSpeak(segment.text) })
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { onSpeak(segment.text) }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("▶ 朗读句子", fontSize = 12.sp) }
                                        Text(segment.translation, color = Color(0xFF81908A), fontSize = 12.sp)
                                    }
                                    FlowWords(segment.words, onWord = { selectedWord = it; onSpeak(it.text) })
                                }
                            }
                        }
                        selectedWord?.let { word ->
                            Surface(color = Color(0xFFFFF0D8), shape = RoundedCornerShape(12.dp)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(word.text, fontWeight = FontWeight.Bold, color = Color(0xFF6E4A1D))
                                        Text(word.translation.ifBlank { "暂无词义" }, color = Color(0xFF8B6A3B), fontSize = 13.sp)
                                    }
                                    TextButton(onClick = { onSpeak(word.text) }) { Text("▶ 单词") }
                                    TextButton(onClick = { selectedWord = null }) { Text("关闭") }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0); selectedWord = null }, enabled = currentBook != null && pageIndex > 0, modifier = Modifier.weight(1f)) { Text("上一页") }
                        Button(onClick = { page?.segments?.joinToString(" ") { it.text }?.takeIf { it.isNotBlank() }?.let(onSpeak) }, enabled = page != null, modifier = Modifier.weight(1.2f)) { Text("▶ 朗读本页") }
                        Button(onClick = { pageIndex = (pageIndex + 1).coerceAtMost((currentBook?.pages?.size ?: 1) - 1); selectedWord = null }, enabled = currentBook != null && pageIndex < currentBook.pages.lastIndex, modifier = Modifier.weight(1f)) { Text("下一页") }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FlowWords(words: List<WordData>, onWord: (WordData) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        words.forEach { word ->
            Text(
                word.text + " ",
                color = Color(0xFF287B70),
                fontSize = 15.sp,
                modifier = Modifier.clickable { onWord(word) }.padding(vertical = 2.dp)
            )
        }
    }
}
