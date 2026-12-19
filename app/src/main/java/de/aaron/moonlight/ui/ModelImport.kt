/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import de.aaron.moonlight.R
import de.aaron.moonlight.data.Prefs
import java.io.File

fun importModel(ctx: Context, uri: Uri): String {
    return try {
        var name = "import.bin"
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        name = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = File(ctx.filesDir, "models").apply { mkdirs() }
        val tmp = File(dir, "$name.tmp")
        ctx.contentResolver.openInputStream(uri)!!.use { inp -> tmp.outputStream().use { inp.copyTo(it, 1 shl 20) } }
        val magic = tmp.inputStream().use {
            val b = ByteArray(4)
            it.read(b)
            b
        }
        // ggml-Dateien beginnen mit 0x67676d6c ("lmgg" little endian)
        if (!(magic[0] == 'l'.code.toByte() && magic[1] == 'm'.code.toByte() && magic[2] == 'g'.code.toByte() && magic[3] == 'g'.code.toByte())) {
            tmp.delete()
            return ctx.getString(R.string.model_invalid)
        }
        val dst = File(dir, "custom_$name")
        Prefs.customModelPath?.let { if (it != dst.absolutePath) File(it).delete() }
        dst.delete()
        tmp.renameTo(dst)
        Prefs.customModelPath = dst.absolutePath
        ctx.getString(R.string.model_imported, name, (dst.length() / 1_000_000).toInt())
    } catch (e: Exception) {
        ctx.getString(R.string.model_failed, e.message ?: e.javaClass.simpleName)
    }
}
