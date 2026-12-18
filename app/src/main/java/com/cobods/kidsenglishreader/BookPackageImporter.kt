package com.cobods.kidsenglishreader

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream

data class BookData(val id: String, val title: String, val pages: List<PageData>)
data class PageData(val id: String, val title: String, val imageFile: File?, val segments: List<SegmentData>)
data class SegmentData(val id: String, val text: String, val translation: String, val words: List<WordData>)
data class WordData(val id: String, val text: String, val translation: String)

object BookPackageImporter {
    private const val MAX_ENTRIES = 600
    private const val MAX_TOTAL_BYTES = 120L * 1024L * 1024L
    private const val MAX_ENTRY_BYTES = 24L * 1024L * 1024L

    fun import(context: Context, uri: Uri): BookData {
        val root = File(context.filesDir, "books").apply { mkdirs() }
        val staging = File(root, "import-${System.currentTimeMillis()}").apply { mkdirs() }
        var total = 0L
        var entries = 0
        try {
            context.contentResolver.openInputStream(uri).use { raw ->
                requireNotNull(raw) { "无法读取所选文件" }
                ZipInputStream(raw.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entries++
                        require(entries <= MAX_ENTRIES) { "素材文件数量超出限制" }
                        val name = entry.name.replace('\\\\', '/').trimEnd('/')
                        require(name.isNotBlank() && !name.startsWith("/") && !name.split('/').any { it == ".." || it.isBlank() }) { "素材包包含不安全路径" }
                        if (!entry.isDirectory) {
                            val out = File(staging, name)
                            require(out.canonicalPath.startsWith(staging.canonicalPath + File.separator)) { "素材路径越界" }
                            out.parentFile?.mkdirs()
                            var written = 0L
                            out.outputStream().buffered().use { sink ->
                                val buffer = ByteArray(8192)
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    written += count
                                    total += count
                                    require(written <= MAX_ENTRY_BYTES && total <= MAX_TOTAL_BYTES) { "素材包体积超出限制" }
                                    sink.write(buffer, 0, count)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }
            val manifest = File(staging, "book.json")
            require(manifest.isFile) { "找不到根目录 book.json" }
            val json = JSONObject(manifest.readText(Charsets.UTF_8))
            require(json.optInt("schemaVersion") == 1) { "暂不支持该素材包版本" }
            val bookJson = json.getJSONObject("book")
            val bookId = bookJson.getString("id")
            require(bookId.matches(Regex("[a-zA-Z0-9_-]{1,80}"))) { "绘本 ID 格式不正确" }
            val pagesJson = json.getJSONArray("pages")
            require(pagesJson.length() in 1..300) { "页面数量必须为 1–300 页" }
            val ids = mutableSetOf<String>()
            val pages = (0 until pagesJson.length()).map { index ->
                val p = pagesJson.getJSONObject(index)
                val pageId = p.getString("id")
                require(ids.add(pageId)) { "页面或内容 ID 重复：$pageId" }
                val imagePath = p.optString("image").takeIf { it.isNotBlank() }
                val image = imagePath?.let { safeFile(staging, it) }
                if (imagePath != null) require(image?.isFile == true) { "第 ${index + 1} 页插画文件不存在" }
                val segmentsJson = p.optJSONArray("segments")
                val segments = (0 until (segmentsJson?.length() ?: 0)).map { si ->
                    val s = segmentsJson!!.getJSONObject(si)
                    val segmentId = s.getString("id")
                    require(ids.add(segmentId)) { "内容 ID 重复：$segmentId" }
                    val wordsJson = s.optJSONArray("words")
                    val words = if (wordsJson != null) (0 until wordsJson.length()).map { wi ->
                        val w = wordsJson.getJSONObject(wi)
                        val wordId = w.getString("id")
                        require(ids.add(wordId)) { "单词 ID 重复：$wordId" }
                        WordData(wordId, w.getString("text"), w.optString("translation"))
                    } else {
                        s.getString("text").split(Regex("\\s+")).filter { it.isNotBlank() }.mapIndexed { wi, token ->
                            WordData("$segmentId-auto-$wi", token, "")
                        }
                    }
                    SegmentData(segmentId, s.getString("text"), s.optString("translation"), words)
                }
                PageData(pageId, p.optString("title"), image, segments)
            }
            val version = bookJson.optInt("version", 1).coerceAtLeast(1)
            val destination = File(root, "$bookId-v$version")
            val backup = File(root, "$bookId-v$version-backup")
            if (backup.exists()) backup.deleteRecursively()
            if (destination.exists()) require(destination.renameTo(backup)) { "无法更新已有绘本" }
            if (!staging.renameTo(destination)) {
                if (backup.exists()) backup.renameTo(destination)
                error("无法安装绘本素材")
            }
            backup.deleteRecursively()
            val installedPages = pages.map { page ->
                val imagePath = (0 until pagesJson.length()).map { pagesJson.getJSONObject(it) }.first { it.getString("id") == page.id }.optString("image")
                page.copy(imageFile = imagePath.takeIf { it.isNotBlank() }?.let { File(destination, it) })
            }
            return BookData(bookId, bookJson.optString("title", bookId), installedPages)
        } catch (e: Exception) {
            staging.deleteRecursively()
            throw e
        }
    }

    private fun safeFile(root: File, relative: String): File {
        require(!relative.startsWith("/") && !relative.split('/').any { it == ".." || it.isBlank() }) { "资源路径不安全" }
        val file = File(root, relative)
        require(file.canonicalPath.startsWith(root.canonicalPath + File.separator)) { "资源路径越界" }
        return file
    }
}
