/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import java.io.File

/** CPU topology helpers for choosing thread counts for native inference. */
object CpuInfo {
    /** Max frequency (kHz) per core, from sysfs; empty if not readable. */
    private val maxFreqs: List<Long> by lazy {
        (0 until Runtime.getRuntime().availableProcessors()).mapNotNull { i ->
            runCatching { File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toLong() }.getOrNull()
        }
    }

    /**
     * Number of cores worth using for inference right now: cores this process may run on
     * (HyperOS moves a background app to the 4 efficiency cores) whose max frequency is at least
     * 60 % of the fastest allowed core.
     *
     * Measured on a Dimensity 9400 (1×3.73 + 3×3.3 + 4×2.4 GHz): Whisper turbo 19 s with all
     * 8 cores vs. 29 s with the 4 fastest. Asking for more threads than allowed cores is far worse:
     * ggml threads wait for each other, so 8 threads on 4 cores made one clip take ~50 s.
     */
    val performanceCores: Int get() = threadsFor(allowedCores(), maxFreqs)

    /** Pure rule behind [performanceCores] (unit-tested) */
    fun threadsFor(allowed: Set<Int>?, freqs: List<Long>): Int {
        val usable = freqs.indices.filter { allowed == null || it in allowed }
        if (usable.isEmpty()) return ((allowed?.size ?: Runtime.getRuntime().availableProcessors()) / 2).coerceAtLeast(1)
        val top = usable.maxOf { freqs[it] }
        return usable.count { freqs[it] >= top * 0.6 }.coerceIn(1, 8)
    }

    /** CPUs from "Cpus_allowed_list" in /proc/self/status, e.g. "0-3" or "0-3,6"; null if unknown */
    fun allowedCores(): Set<Int>? = runCatching {
        File("/proc/self/status").useLines { lines ->
            lines.firstOrNull { it.startsWith("Cpus_allowed_list:") }?.substringAfter(':')?.trim()?.let(::parseCpuList)
        }
    }.getOrNull()

    fun parseCpuList(s: String): Set<Int> = s.split(',').filter { it.isNotBlank() }.flatMap { part ->
        val (a, b) = part.trim().split('-').let { it[0].toInt() to (it.getOrNull(1)?.toInt() ?: it[0].toInt()) }
        (a..b).toList()
    }.toSet()
}
