package com.smartnote.app.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration

internal val typeTools = listOf("Đậm", "Nghiêng", "Gạch chân", "Gạch ngang", "Mã")

private val listItem = Regex("""([ \t]*)(?:(\d{1,9})\.(?!\d)|([-–•]))([ \t]*)(.*)""")

internal fun continueList(old: TextFieldValue, next: TextFieldValue): TextFieldValue {
    val at = old.selection.start
    if (!old.selection.collapsed || !next.selection.collapsed || next.selection.start != at + 1 ||
        next.text.length != old.text.length + 1 || next.text[at] != '\n' ||
        !next.text.regionMatches(0,old.text,0,at) ||
        !next.text.regionMatches(at+1,old.text,at,old.text.length-at)) return next

    val start = old.text.lastIndexOf('\n',at-1)+1
    val line = old.text.substring(start,at)
    val (indent,number,dash,space,content) = listItem.matchEntire(line)?.destructured ?: return next
    if (dash.isNotEmpty() && space.isEmpty() && content.isNotEmpty()) return next
    // Enter on an empty generated item ends the list without adding another blank line.
    if (space.isNotEmpty() && content.isBlank() && (at == old.text.length || old.text[at] == '\n')) {
        return TextFieldValue(old.text.removeRange(start,at),TextRange(start))
    }
    val marker = if (number.isEmpty()) dash else "${number.toLong()+1}."
    val prefix = "$indent$marker "
    return TextFieldValue(next.text.replaceRange(at+1,at+1,prefix),TextRange(at+1+prefix.length))
}
private val tags = listOf("b", "i", "u", "s", "code")
private val legacy = Regex("""\*\*([^\r\n]*?)\*\*|(?<![\p{L}\p{N}_])_([^_\r\n]*)_(?![\p{L}\p{N}_])|~~([^\r\n]*?)~~|`([^`\r\n]*)`|<(b|i|u|s|code)>([^\r\n]*?)</\5>""")

// One style mask per UTF-16 position keeps IME and selection offsets identical.
internal data class StyledBody(val text: String, val masks: String) {
    companion object {
        fun read(raw: String): StyledBody {
            val plain = StringBuilder()
            val styles = StringBuilder()
            fun add(value: String, mask: Int) {
                plain.append(value)
                repeat(value.length) { styles.append(mask.toChar()) }
            }
            fun parse(value: String, mask: Int, depth: Int) {
                if (depth >= 8) return add(value,mask)
                var offset = 0
                for (match in legacy.findAll(value)) {
                    add(value.substring(offset,match.range.first),mask)
                    val index = when {
                        match.groups[1] != null -> 0
                        match.groups[2] != null -> 1
                        match.groups[3] != null -> 3
                        match.groups[4] != null -> 4
                        else -> tags.indexOf(match.groupValues[5])
                    }
                    val inner = (match.groups[6] ?: (1..4).firstNotNullOf { match.groups[it] }).value
                    val combined = mask or (1 shl index)
                    if (index == 4) add(inner,combined) else parse(inner,combined,depth+1)
                    offset = match.range.last+1
                }
                add(value.substring(offset),mask)
            }
            parse(raw,0,0)
            return StyledBody(plain.toString(),styles.toString())
        }
    }

    private inline fun runs(block: (Int,Int,Int) -> Unit) {
        var start = 0
        while (start < text.length) {
            var end = start+1
            while (end < text.length && masks[end] == masks[start] && text[end] != '\n' && text[start] != '\n') end++
            block(start,end,if (text[start] == '\n') 0 else masks[start].code)
            start = end
        }
    }

    fun display(): AnnotatedString = buildAnnotatedString {
        append(this@StyledBody.text)
        runs { start,end,m ->
            if (m != 0) addStyle(SpanStyle(
                fontWeight = if (m and 1 != 0) FontWeight.Bold else null,
                fontStyle = if (m and 2 != 0) FontStyle.Italic else null,
                fontFamily = if (m and 16 != 0) FontFamily.Monospace else null,
                textDecoration = when (m and 12) {
                    4 -> TextDecoration.Underline
                    8 -> TextDecoration.LineThrough
                    12 -> TextDecoration.Underline + TextDecoration.LineThrough
                    else -> null
                }
            ),start,end)
        }
    }

    fun encode(): String = buildString {
        runs { start,end,m ->
            for (i in tags.indices) if (m and (1 shl i) != 0) append("<${tags[i]}>")
            append(text,start,end)
            for (i in tags.indices.reversed()) if (m and (1 shl i) != 0) append("</${tags[i]}>")
        }
    }

    fun edit(old: TextFieldValue, next: TextFieldValue, active: Int): String {
        val newText = next.text
        if (text == newText) return masks
        var start = 0
        val limit = minOf(old.selection.min, newText.length)
        while (start < limit && text[start] == newText[start]) start++
        var tail = 0
        while (tail < text.length-old.selection.max && tail < newText.length-start &&
            text[text.lastIndex-tail] == newText[newText.lastIndex-tail]) tail++
        return masks.take(start) + active.toChar().toString().repeat(newText.length-start-tail) + masks.takeLast(tail)
    }
}
