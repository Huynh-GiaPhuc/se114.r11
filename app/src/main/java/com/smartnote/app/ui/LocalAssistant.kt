package com.smartnote.app.ui

import java.text.Normalizer
import kotlin.math.ln
import kotlin.math.sqrt

/** Extractive assistant. All evidence stays in the note. */
internal object LocalAssistant {
    private val titles = listOf("Mục tiêu", "Dụng cụ và vật liệu", "Các bước thực hiện", "Kết quả và nhận xét", "Kết luận")
    private val training = listOf(
        "mục tiêu tìm hiểu khảo sát xác định kiểm chứng nghiên cứu nhằm học cách thực hành nhận biết mục đích kiểm tra khả năng nắm vững",
        "dụng cụ chuẩn bị thiết bị vật liệu hóa chất linh kiện cần dùng gồm đồng hồ vạn năng máy tính dây dẫn nguồn điện điện trở cảm biến phần mềm",
        "bước thực hiện đầu tiên sau đó tiếp theo tiến hành lắp nối đo ghi lại cắm bật mở cài đặt thao tác chạy lần lượt thêm vào khuấy quy trình",
        "kết quả thu được quan sát thấy nhận xét hiển thị giá trị bằng đạt xuất hiện thay đổi đo được sai số ghi nhận đọc được hiện tượng nhiệt độ tăng giảm",
        "kết luận rút ra chứng tỏ cho thấy có thể kết luận bài học kinh nghiệm cần cải thiện nguyên nhân hạn chế qua đó suy ra"
    )
    private val separators = Regex("[^a-z0-9]+")
    private fun fold(s: String) = Normalizer.normalize(s.lowercase().replace('đ','d'), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
    private fun tokens(s: String): List<String> {
        val words = fold(s).split(separators).filter { it.isNotBlank() }
        return words + words.zipWithNext { a,b -> "$a $b" }
    }
    private val counts = training.map { tokens(it).groupingBy { word -> word }.eachCount() }
    private val vocab = counts.flatMap { it.keys }.toSet()
    private val totals = counts.map { it.values.sum() + vocab.size }
    // Multinomial Naive Bayes with Laplace smoothing. Abstain on weak evidence.
    private fun classify(sentence: String): Int {
        val features = tokens(sentence).filter { it in vocab }
        if (features.isEmpty()) return -1
        val scores = counts.indices.map { i ->
            features.sumOf { ln((1.0 + (counts[i][it] ?: 0)) / totals[i]) }
        }
        val order = scores.indices.sortedByDescending { scores[it] }
        return if (scores[order[0]]-scores[order[1]] < .55) -1 else order[0]
    }

    private val breaks = Regex("(?<=[.!?])\\s+(?=[^0-9])|\\n+")
    private fun sentences(text: String) = text.split(breaks).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    // TextRank over a cosine similarity graph, keeping source order in the result.
    fun summary(input: String): String {
        val lines = sentences(input)
        if (lines.size < 2) return lines.joinToString("\n")
        if (lines.size > 120) return summary(lines.chunked(60).joinToString("\n") { summary(it.joinToString("\n")) })
        val words = lines.map { tokens(it).toSet() }
        val graph = Array(lines.size) { i -> DoubleArray(lines.size) { j ->
            if (i == j || words[i].isEmpty() || words[j].isEmpty()) 0.0
            else words[i].count { it in words[j] } / sqrt(words[i].size.toDouble()*words[j].size)
        } }
        val weights = graph.map { it.sum().coerceAtLeast(1e-9) }
        var score = DoubleArray(lines.size) { 1.0 }
        repeat(16) {
            score = DoubleArray(lines.size) { i ->
                .15 + .85 * lines.indices.sumOf { j -> graph[j][i]*score[j]/weights[j] }
            }
        }
        return lines.indices.sortedByDescending { score[it] }.take(((lines.size+1)/2).coerceAtMost(5))
            .sorted().joinToString("\n") { lines[it] }
    }

    fun tidy(input: String) = input.lines().joinToString("\n") { line ->
        line.trimEnd().replace(Regex("[ \\t]+([,;:!?])"), "$1")
            .replace(Regex("([,;:!?])(?=\\p{L})"), "$1 ")
            .replace(Regex("(?<=\\S)[ \\t]{2,}"), " ")
    }.replace(Regex("\\n{3,}"), "\n\n").trimEnd()

    fun lecture(board: String, speech: String): String {
        val topics = sentences(board)
        val spoken = speech.lines().flatMap { line ->
            sentences(line).flatMap { it.split(Regex("\\s+")).chunked(36).map { words -> words.joinToString(" ") } }
        }.distinct()
        val groups = topics.map { mutableListOf<String>() }
        val rest = mutableListOf<String>()
        val index = mutableMapOf<String,MutableList<Int>>()
        topics.forEachIndexed { i,topic ->
            tokens(topic).distinct().filter { it.length >= 3 }.forEach { word ->
                index.getOrPut(word) { mutableListOf() }.add(i)
            }
        }
        for (line in spoken) {
            val scores = mutableMapOf<Int,Double>()
            tokens(line).distinct().forEach { word ->
                val matches = index[word] ?: return@forEach
                if (matches.size <= 30) matches.forEach { i ->
                    scores[i] = (scores[i] ?: 0.0) + (if (' ' in word) 3.0 else 1.0)/matches.size
                }
            }
            val best = scores.maxByOrNull { it.value }
            if (best == null || best.value < 1.0) rest.add(line)
            else if (!line.equals(topics[best.key],true)) groups[best.key].add(line)
        }
        return buildString {
            appendLine("GHI CHÚ BÀI GIẢNG")
            appendLine("\nÝ chính")
            appendLine(summary((topics+spoken).joinToString("\n")))
            if (topics.isNotEmpty()) appendLine("\nNội dung trên bảng và lời giải thích")
            topics.forEachIndexed { i,topic ->
                appendLine("${i+1}. $topic")
                groups[i].forEach { appendLine("- $it") }
            }
            if (rest.isNotEmpty()) {
                appendLine(if (topics.isEmpty()) "\nNội dung lời giảng" else "\nLời giảng bổ sung")
                rest.forEach { appendLine("- $it") }
            }
        }.trimEnd()
    }

    fun report(input: String, photoCount: Int): String {
        val groups = List(titles.size) { mutableListOf<String>() }
        val metadata = mutableListOf<String>()
        val unknown = mutableListOf<String>()
        var section = -1
        for (raw in input.lines()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val heading = line.substringBefore(':').replaceFirst(Regex("^\\d+[.)]\\s*"), "").trim()
            val index = titles.indexOfFirst { it.equals(heading,true) }
            if (index >= 0) {
                section = index
                line.substringAfter(':',"").trim().takeIf { it.isNotEmpty() }?.let { groups[index].add(it) }
            } else if (line.startsWith("Họ tên") || line.startsWith("Môn học") || line.startsWith("MSSV")) {
                metadata.add(line)
            } else if (section >= 0) groups[section].add(line)
            else for (sentence in sentences(line)) {
                val target = classify(sentence)
                if (target < 0) unknown.add(sentence) else groups[target].add(sentence)
            }
        }
        return buildString {
            appendLine("BÁO CÁO THỰC HÀNH")
            metadata.forEach { appendLine(it) }
            titles.forEachIndexed { i, title ->
                appendLine()
                appendLine("${i+1}. $title")
                appendLine(groups[i].joinToString("\n").ifBlank { "[Cần bổ sung]" })
            }
            if (unknown.isNotEmpty()) {
                appendLine("\nThông tin cần phân loại")
                appendLine(unknown.joinToString("\n"))
            }
            if (photoCount > 0) appendLine("\nẢnh minh họa đính kèm: $photoCount")
        }.trimEnd()
    }
}
