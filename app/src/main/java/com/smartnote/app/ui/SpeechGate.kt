package com.smartnote.app.ui

import kotlin.math.sqrt

/** 16 kHz mono. Keep 240 ms before and 480 ms after speech. */
internal class SpeechGate(private val enabled: Boolean, private val output: (ShortArray,Int)->Unit) {
    private val frame = ShortArray(320)
    private val history = Array(12) { ShortArray(frame.size) }
    private var head = 0
    private var pending = 0
    private var left = 0
    private var size = 0
    private var previous = 0f
    private var highPass = 0f
    private var noise = 25.0
    var sent = 0L
        private set
    var total = 0L
        private set

    fun feed(samples: ShortArray, count: Int) {
        total += count
        if (!enabled) {
            output(samples,count)
            sent += count
            return
        }
        for (i in 0 until count) {
            val x = samples[i].toFloat()
            highPass = 0.974f * (highPass + x - previous)
            previous = x
            frame[size++] = highPass.coerceIn(-32768f,32767f).toInt().toShort()
            if (size == frame.size) process()
        }
    }

    private fun process() {
        var energy = 0L
        for (i in 0 until size) energy += frame[i].toLong()*frame[i]
        val rms = sqrt(energy.toDouble()/size)
        val voiced = rms >= (noise * 2.6).coerceIn(48.0,240.0)
        if (!voiced) noise += (rms-noise)*0.06
        if (voiced) left = 25
        if (left > 0) {
            while (pending > 0) {
                output(history[(head+history.size-pending)%history.size],frame.size)
                sent += frame.size
                pending--
            }
            output(frame,size)
            sent += size
            left--
        } else if (size == frame.size) {
            frame.copyInto(history[head])
            head = (head+1)%history.size
            pending = minOf(history.size,pending+1)
        }
        size = 0
    }

    fun finish() { if (size > 0) process() }
}
