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

    @Test fun quietSpeechIsNotDiscardedAndIsAmplified() {
        var peak = 0
        val gate = SpeechGate(true) { a,n ->
            repeat(n) { peak = maxOf(peak,kotlin.math.abs(a[it].toInt())) }
        }
        val distantVoice = ShortArray(16000) { (sin(it*0.12)*60).toInt().toShort() }
        gate.feed(ShortArray(16000),16000)
        gate.feed(distantVoice,distantVoice.size)
        gate.finish()
        assertTrue(gate.sent >= distantVoice.size)
        assertTrue("Weak speech should be amplified",peak > 180)
    }

    @Test fun continuousLectureKeepsEverySampleIncludingPartialFrame() {
        val gate = SpeechGate(true) { _,_ -> }
        val voice = ShortArray(4000) { (sin(it*0.1)*1000).toInt().toShort() }
        repeat(4*60*30) { gate.feed(voice,voice.size) }
        gate.feed(voice,123)
        gate.finish()
        assertEquals(30L*60*16000+123,gate.total)
        assertEquals(gate.total,gate.sent)
    }

    @Test fun gainDoesNotOverflowWhenLoudVoiceFollowsQuietVoice() {
        val output = mutableListOf<Short>()
        val gate = SpeechGate(true) { a,n -> repeat(n) { output.add(a[it]) } }
        val quiet = ShortArray(16000) { (sin(it*0.12)*60).toInt().toShort() }
        val loud = ShortArray(320) { if (it < 160) 28000 else -28000 }
        gate.feed(quiet,quiet.size)
        gate.feed(loud,loud.size)
        gate.finish()
        val tail = output.takeLast(320)
        assertTrue(tail.first() > 0)
        assertTrue(tail[160] < 0)
        assertEquals(16320L,gate.sent)
    }
}
