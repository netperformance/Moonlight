/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import de.aaron.moonlight.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Download / share a saved moment (its recording + transcript). Nothing leaves the phone unless the user does it. */
object ClipExport {
    const val FOLDER = "Moonlight"

    /** "Moonlight_2026-12-19_1159_Gesprochen" – stable, sortable, no spaces */
    fun baseName(ctx: Context, startMs: Long, category: Category): String {
        val ts = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.ROOT).format(Date(startMs))
        val cat = ctx.getString(category.pastTense).replace(Regex("[^\\p{L}\\p{N}]+"), "")
        return "${FOLDER}_${ts}_$cat"
    }

    private fun mime(file: File) = if (file.name.endsWith(".m4a")) "audio/mp4" else "audio/wav"

    /** Needs WRITE_EXTERNAL_STORAGE only below Android 10 */
    val needsLegacyPermission: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    /**
     * Saves the clip (and the transcript as .txt) to Downloads/Moonlight.
     * @return the displayed target folder
     */
    fun download(ctx: Context, sessionId: String, seg: Segment, ev: Event): String {
        val src = File(SessionStore.dir(sessionId), seg.file)
        val base = baseName(ctx, seg.startMs + ev.startOffsetMs, ev.category)
        val ext = src.extension
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            insert(ctx, "$base.$ext", mime(src)) { out -> src.inputStream().use { it.copyTo(out) } }
            ev.text?.let { t -> insert(ctx, "$base.txt", "text/plain") { out -> out.write(t.toByteArray()) } }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER).apply { mkdirs() }
            src.copyTo(File(dir, "$base.$ext"), overwrite = true)
            ev.text?.let { File(dir, "$base.txt").writeText(it) }
        }
        return "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER"
    }

    /** Copies any file to Downloads/Moonlight; returns the displayed folder */
    fun saveToDownloads(ctx: Context, file: File, mime: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            insert(ctx, file.name, mime) { out -> file.inputStream().use { it.copyTo(out) } }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER).apply { mkdirs() }
            file.copyTo(File(dir, file.name), overwrite = true)
        }
        return "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER"
    }

    /** Only called on Android 10+ (see [needsLegacyPermission]) */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun insert(ctx: Context, name: String, mime: String, write: (java.io.OutputStream) -> Unit) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("MediaStore insert failed")
        try {
            resolver.openOutputStream(uri)!!.use(write)
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    /** Opens the Android share sheet with the recording and the transcript as text. */
    fun share(ctx: Context, sessionId: String, seg: Segment, ev: Event) {
        val src = File(SessionStore.dir(sessionId), seg.file)
        val dir = File(ctx.cacheDir, "export").apply { mkdirs() }
        val copy = File(dir, baseName(ctx, seg.startMs + ev.startOffsetMs, ev.category) + "." + src.extension)
        src.copyTo(copy, overwrite = true)
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", copy)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime(src)
            putExtra(Intent.EXTRA_STREAM, uri)
            ev.text?.let { putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.quote, it)) }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.share_moment)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
