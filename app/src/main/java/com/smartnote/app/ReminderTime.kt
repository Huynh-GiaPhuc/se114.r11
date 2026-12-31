package com.smartnote.app

import java.time.*

object ReminderTime {
    private val date = Regex("""(?<![\d/])(\d{1,2})[/.-](\d{1,2})(?:[/.-](\d{4}))?(?![\d/])""")
    private val hour = Regex("""(?<![\d:/])(\d{1,2})\s*(?:h(?!\p{L})|giờ|:(?=\d{2}))\s*(\d{1,2})?(?!\d)\s*(sáng|trưa|chiều|tối)?""",RegexOption.IGNORE_CASE)
    private val relative = Regex("""\b(hôm nay|ngày mai|mai)\b""",RegexOption.IGNORE_CASE)

    fun detect(input: String, now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        for (line in input.lines()) {
            val match = hour.find(line) ?: continue
            val (hours, minutes, period) = match.destructured
            var h = hours.toInt()
            val m = minutes.toIntOrNull() ?: 0
            if (h !in 0..23 || m !in 0..59) continue
            if (period.lowercase() in listOf("chiều","tối","trưa") && h in 1..11) h += 12
            if (period.lowercase()=="sáng" && h==12) h=0
            val d = date.find(line)
            val day = relative.find(line)?.value?.lowercase()
            val explicit = d?.groupValues?.get(3)?.toIntOrNull()
            val target = try {
                when {
                    d != null -> LocalDate.of(explicit ?: now.year,d.groupValues[2].toInt(),d.groupValues[1].toInt())
                    day != null -> now.toLocalDate().plusDays(if(day=="hôm nay") 0 else 1)
                    else -> continue
                }.atTime(h,m)
            } catch (_: DateTimeException) { continue }
            if (target.isAfter(now)) return target
            if (d != null && explicit == null) return target.plusYears(1)
        }
        return null
    }
}
