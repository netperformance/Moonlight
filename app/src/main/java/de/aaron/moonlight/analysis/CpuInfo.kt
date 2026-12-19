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
     * Number of "performance" cores (max frequency within 25 % of the fastest core).
     * Using only these avoids the slow efficiency cores dragging matrix multiplications down.
     */
    val performanceCores: Int by lazy {
        val f = maxFreqs
        if (f.isEmpty()) {
            (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(2)
        } else {
            val top = f.max()
            f.count { it >= top * 0.75 }.coerceIn(2, 8)
        }
    }
}
