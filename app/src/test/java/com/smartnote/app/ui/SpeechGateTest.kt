package com.smartnote.app.ui

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.sin

class SpeechGateTest {
    @Test fun noSpeechDoesNotLoadDecoder() {
        val gate = SpeechGate(true) { _,_ -> fail("silence forwarded") }
        repeat(80) { gate.feed(ShortArray(4000),4000) }
        gate.finish()
        assertEquals(320000L,gate.total)
        assertEquals(0L,gate.sent)
    }
    @Test fun preservesBoundaryContextAndSkipsLongPause() {
        val gate = SpeechGate(true) { _,_ -> }
        val voice = ShortArray(16000) { (sin(it*0.1)*4000).toInt().toShort() }
        gate.feed(ShortArray(16000),16000)
        gate.feed(voice,voice.size)
        gate.feed(ShortArray(64000),64000)
        gate.finish()
        assertTrue(gate.sent in 27000L..29000L)
    }
    @Test fun disabledIsBitExact() {
        val input = ShortArray(501) { it.toShort() }
        val gate = SpeechGate(false) { a,n -> assertArrayEquals(input,a.copyOf(n)) }
        gate.feed(input,input.size)
        gate.finish()
        assertEquals(gate.total,gate.sent)
    }
}
