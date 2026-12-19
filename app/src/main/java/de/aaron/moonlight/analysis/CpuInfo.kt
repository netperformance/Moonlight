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
     * Number of cores worth using for inference: max frequency at least 60 % of the fastest core.
     * Measured on a Dimensity 9400 (1×3.73 + 3×3.3 + 4×2.4 GHz): Whisper turbo 19 s with all
     * 8 cores vs. 29 s with the 4 fastest – but true efficiency cores (< 60 %) are left out.
     */
    val performanceCores: Int by lazy {
        val f = maxFreqs
        if (f.isEmpty()) {
            (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(2)
        } else {
            val top = f.max()
            f.count { it >= top * 0.6 }.coerceIn(2, 8)
        }
    }
}
