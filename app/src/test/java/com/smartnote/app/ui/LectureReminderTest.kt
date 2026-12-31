package com.smartnote.app.ui

import com.smartnote.app.ReminderTime
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class LectureReminderTest {
    private val now = LocalDateTime.of(2026,12,10,8,0)
    private fun parse(s: String) = ReminderTime.detect(s,now)

    @Test fun recognizesExamAndDisplaysNextYear() {
        assertEquals(LocalDateTime.of(2026,12,16,7,0),parse("Ngày 16/12 7h thi"))
        assertEquals(LocalDateTime.of(2027,1,2,19,30),parse("2/1 lúc 7h30 tối họp"))
    }
    @Test fun rejectsInvalidOrPast() {
        for (s in listOf("31/2 7h","16/12 24h","16/12 07:65","16/12/2025 7h","7h thi","16/12 thi"))
            assertNull(s,parse(s))
    }
    @Test fun relativeAndExplicit() {
        assertEquals(now.plusDays(1).withHour(17),parse("Mai 5h chiều"))
        assertEquals(now.plusHours(1),parse("hôm nay 09:00"))
        assertEquals(now.plusDays(1),parse("11/12/2026 8 giờ sáng"))
    }
    @Test fun matchesSharedConceptsAcrossSources() {
        val note = LocalAssistant.lecture("Dòng điện\nĐiện áp", "công thức điện áp bằng năm vôn\nngày mai thi")
        assertTrue(note,note.contains("2. Điện áp\n- công thức điện áp bằng năm vôn"))
        assertTrue(note.contains("Lời giảng bổ sung\n- ngày mai thi"))
    }
}
