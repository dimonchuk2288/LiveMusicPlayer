package com.example.offlineplayer

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sin

/*
 * The "fingerprint" of a sound in the form Shazam's server understands: the loudest points of the
 * spectrogram and nothing else, so the sound itself never leaves the phone. The method is the one
 * worked out by the open projects SongRec and ShazamAPI. It is not an official interface and Shazam
 * may change it at any time.
 */

private const val WINDOW = 2048
private const val STEP = 128
private const val BINS = 1025
private const val HISTORY = 256
const val SHAZAM_RATE = 16000

private class Peak(val pass: Int, val magnitude: Int, val bin: Int)

private val hann = DoubleArray(WINDOW) { 0.5 - 0.5 * cos(2.0 * PI * (it + 1) / 2049.0) }
private val cosines = DoubleArray(WINDOW / 2) { cos(-2.0 * PI * it / WINDOW) }
private val sines = DoubleArray(WINDOW / 2) { sin(-2.0 * PI * it / WINDOW) }

/** Fast Fourier transform of exactly [WINDOW] values, in place. */
private fun fft(re: DoubleArray, im: DoubleArray) {
    var j = 0
    for (i in 1 until WINDOW) {
        var bit = WINDOW shr 1
        while (j and bit != 0) {
            j = j xor bit
            bit = bit shr 1
        }
        j = j or bit
        if (i < j) {
            val r = re[i]; re[i] = re[j]; re[j] = r
            val m = im[i]; im[i] = im[j]; im[j] = m
        }
    }
    var size = 2
    while (size <= WINDOW) {
        val half = size / 2
        val stride = WINDOW / size
        for (start in 0 until WINDOW step size) {
            for (k in 0 until half) {
                val a = start + k
                val b = a + half
                val r = re[b] * cosines[k * stride] - im[b] * sines[k * stride]
                val m = re[b] * sines[k * stride] + im[b] * cosines[k * stride]
                re[b] = re[a] - r
                im[b] = im[a] - m
                re[a] += r
                im[a] += m
            }
        }
        size *= 2
    }
}

/** [samples] are mono, 16 bit, [SHAZAM_RATE] per second. Returns the signature in Shazam's binary form. */
fun shazamSignature(samples: ShortArray): ByteArray {
    val ring = IntArray(WINDOW)
    var ringAt = 0
    val spectra = Array(HISTORY) { DoubleArray(BINS) }
    val spread = Array(HISTORY) { DoubleArray(BINS) }
    var written = 0
    val bands = Array(4) { ArrayList<Peak>() }
    val re = DoubleArray(WINDOW)
    val im = DoubleArray(WINDOW)
    fun back(n: Int) = ((written + n) % HISTORY + HISTORY) % HISTORY

    var processed = 0
    while (samples.size - processed >= STEP) {
        for (i in 0 until STEP) ring[(ringAt + i) % WINDOW] = samples[processed + i].toInt()
        ringAt = (ringAt + STEP) % WINDOW
        processed += STEP

        for (i in 0 until WINDOW) {
            re[i] = ring[(ringAt + i) % WINDOW] * hann[i]
            im[i] = 0.0
        }
        fft(re, im)
        val spectrum = spectra[written % HISTORY]
        for (i in 0 until BINS) spectrum[i] = maxOf((re[i] * re[i] + im[i] * im[i]) / (1 shl 17), 1e-10)

        // Spread every loud point to its neighbours in frequency and in time.
        val wide = spectrum.copyOf()
        for (p in 0 until BINS) {
            if (p < BINS - 2) wide[p] = maxOf(wide[p], wide[p + 1], wide[p + 2])
            var top = wide[p]
            for (former in intArrayOf(-1, -3, -6)) {
                val row = spread[back(former)]
                top = maxOf(row[p], top)
                row[p] = top
            }
        }
        wide.copyInto(spread[written % HISTORY])
        written++
        if (written < 46) continue

        // A point is a peak if nothing around it, earlier or later, is louder.
        val now = spectra[back(-46)]
        val near = spread[back(-49)]
        for (bin in 10 until 1015) {
            val value = now[bin]
            if (value < 1.0 / 64 || value < near[bin - 1]) continue
            var around = 0.0
            for (offset in intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)) around = maxOf(near[bin + offset], around)
            if (value <= around) continue
            for (offset in intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)) {
                around = maxOf(spread[back(offset)][bin - 1], around)
            }
            if (value <= around) continue

            fun loudness(v: Double) = ln(maxOf(1.0 / 64, v)) * 1477.3 + 6144
            val middle = loudness(value)
            val before = loudness(now[bin - 1])
            val after = loudness(now[bin + 1])
            val sharpness = middle * 2 - before - after
            if (sharpness <= 0) continue
            val exact = bin * 64 + (after - before) * 32 / sharpness
            val hz = exact * (SHAZAM_RATE / 2.0 / 1024 / 64)
            val band = when {
                hz < 250 -> continue
                hz < 520 -> 0
                hz < 1450 -> 1
                hz < 3500 -> 2
                hz <= 5500 -> 3
                else -> continue
            }
            bands[band].add(Peak(written - 46, middle.toInt(), exact.toInt()))
        }
    }
    return encode(bands, processed)
}

private fun ByteArrayOutputStream.number(value: Int, bytes: Int) {
    for (i in 0 until bytes) write((value ushr (8 * i)) and 0xFF)
}

private fun encode(bands: Array<ArrayList<Peak>>, sampleCount: Int): ByteArray {
    val body = ByteArrayOutputStream()
    bands.forEachIndexed { band, peaks ->
        if (peaks.isEmpty()) return@forEachIndexed
        val data = ByteArrayOutputStream()
        var pass = 0
        for (peak in peaks) {
            if (peak.pass - pass >= 255) {
                data.write(0xFF)
                data.number(peak.pass, 4)
                pass = peak.pass
            }
            data.write(peak.pass - pass)
            data.number(peak.magnitude, 2)
            data.number(peak.bin, 2)
            pass = peak.pass
        }
        body.number(0x60030040 + band, 4)
        body.number(data.size(), 4)
        data.writeTo(body)
        repeat((4 - data.size() % 4) % 4) { body.write(0) }
    }
    val content = body.toByteArray()
    val out = ByteBuffer.allocate(48 + 8 + content.size).order(ByteOrder.LITTLE_ENDIAN)
    out.putInt(0xcafe2580.toInt())
    out.putInt(0) // the checksum, written last
    out.putInt(content.size + 8)
    out.putInt(0x94119c00.toInt())
    out.putInt(0).putInt(0).putInt(0)
    out.putInt(3 shl 27) // 16000 samples a second
    out.putInt(0).putInt(0)
    out.putInt((sampleCount + SHAZAM_RATE * 0.24).toInt())
    out.putInt((15 shl 19) + 0x40000)
    out.putInt(0x40000000)
    out.putInt(content.size + 8)
    out.put(content)
    val bytes = out.array()
    val crc = CRC32().apply { update(bytes, 8, bytes.size - 8) }
    out.putInt(4, crc.value.toInt())
    return bytes
}

/**
 * Brings mono sound from [rate] to [SHAZAM_RATE] samples a second, filtering out what the new rate cannot
 * hold. [speed] above 1 plays it faster, which undoes a "slowed" edit.
 */
fun toShazamRate(input: ShortArray, rate: Int, speed: Double = 1.0): ShortArray {
    val step = rate * speed / SHAZAM_RATE
    if (abs(step - 1.0) < 1e-9) return input
    val cutoff = min(1.0, 1.0 / step) * 0.95
    val reach = 8.0 / cutoff
    // The filter is worked out once, in fine steps, and then looked up.
    val fine = 256
    val kernel = DoubleArray((reach * fine).toInt() + 2) {
        val x = it.toDouble() / fine
        if (x >= reach) 0.0 else {
            val angle = PI * cutoff * x
            val sinc = if (x == 0.0) 1.0 else sin(angle) / angle
            sinc * (0.5 + 0.5 * cos(PI * x / reach))
        }
    }
    val out = ShortArray((input.size / step).toInt())
    for (i in out.indices) {
        val centre = i * step
        var sum = 0.0
        var weight = 0.0
        val from = maxOf(0, (centre - reach).toInt() + 1)
        val to = min(input.size - 1, (centre + reach).toInt())
        for (j in from..to) {
            val w = kernel[(abs(j - centre) * fine).toInt()]
            sum += input[j] * w
            weight += w
        }
        out[i] = if (weight == 0.0) 0 else (sum / weight).coerceIn(-32768.0, 32767.0).toInt().toShort()
    }
    return out
}
