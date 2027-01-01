package com.smartnote.app.ui

import org.junit.Assert.*
import org.junit.Test

class LocalAssistantTest {
    @Test fun lectureCanBeSummarizedWithoutBoardPhoto() {
        val speech = "Voltage is measured in volts.\nCurrent is measured in amperes."
        val result = LocalAssistant.lecture("",speech)
        for (line in speech.lines()) assertTrue(result.contains(line))
    }

    @Test fun summaryOnlyUsesEvidence() {
        val lines = listOf("Lắp mạch điện.", "Đo điện áp của mạch điện.", "Ghi điện áp.", "Tắt nguồn.")
        val summary = LocalAssistant.summary(lines.joinToString("\n")).lines()
        assertEquals(2,summary.size)
        assertTrue(lines.containsAll(summary))
        assertTrue(lines.indexOf(summary.first()) < lines.indexOf(summary.last()))
    }

    @Test fun labClassifiesObservationsAndDoesNotInventConclusion() {
        val report = LocalAssistant.report("Mục tiêu xác định điện áp.\nChuẩn bị đồng hồ vạn năng.\nTiến hành lắp mạch.\nKết quả thu được 4.8 V.",1)
        assertTrue(report,report.contains("1. Mục tiêu\nMục tiêu xác định"))
        assertTrue(report,report.contains("2. Dụng cụ và vật liệu\nChuẩn bị"))
        assertTrue(report,report.contains("3. Các bước thực hiện\nTiến hành"))
        assertTrue(report,report.contains("4. Kết quả và nhận xét\nKết quả thu được 4.8 V."))
        assertTrue(report.contains("5. Kết luận\n[Cần bổ sung]"))
        assertTrue(report.endsWith("đính kèm: 1"))
    }

    @Test fun keepsUnknownTextAndExistingSections() {
        val report = LocalAssistant.report("XYZ123\n1. Mục tiêu\nABC\n4. Kết quả và nhận xét\n12,5 V",0)
        assertTrue(report.contains("cần phân loại\nXYZ123"))
        assertTrue(report.contains("1. Mục tiêu\nABC"))
        assertTrue(report.contains("4. Kết quả và nhận xét\n12,5 V"))
    }

    @Test fun tidyPreservesMeasurements() {
        assertEquals("Giá trị: 3,5 V",LocalAssistant.tidy("Giá trị  :  3,5 V   "))
    }
}
