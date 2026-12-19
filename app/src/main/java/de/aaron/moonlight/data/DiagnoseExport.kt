/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import de.aaron.moonlight.R
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Packt Nächte (WAVs + session.json) als ZIP und teilt sie über den Android-Teilen-Dialog. */
object DiagnoseExport {
    /** @param ids Nächte; leer = alle */
    fun buildZip(ctx: Context, ids: List<String>): File {
        val dir = File(ctx.cacheDir, "export").apply {
            deleteRecursively()
            mkdirs()
        }
        val name = if (ids.size == 1) "moonlight_${ids[0]}.zip" else "moonlight_diagnose.zip"
        val zip = File(dir, name)
        val sessions = if (ids.isEmpty()) SessionStore.list().map { it.id } else ids
        ZipOutputStream(zip.outputStream().buffered()).use { z ->
            z.setLevel(1)
            for (id in sessions) {
                val d = SessionStore.dir(id)
                d.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }?.forEach { f ->
                    z.putNextEntry(ZipEntry("$id/${f.name}"))
                    f.inputStream().use { it.copyTo(z) }
                    z.closeEntry()
                }
            }
        }
        return zip
    }

    fun share(ctx: Context, zip: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", zip)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, zip.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.diag_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
