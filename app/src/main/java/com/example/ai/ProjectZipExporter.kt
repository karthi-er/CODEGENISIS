package com.example.ai

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.ProjectFile
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ProjectZipExporter {
    fun exportAndShareZip(
        context: Context,
        projectName: String,
        files: List<ProjectFile>
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val slug = projectName.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "codegenesis_project" }
            val zipFile = File(exportDir, "${slug}.zip")

            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                val seenPaths = mutableSetOf<String>()
                files.forEach { file ->
                    val entryPath = file.path.trimStart('/').ifBlank { file.name }
                    if (seenPaths.add(entryPath)) {
                        zos.putNextEntry(ZipEntry(entryPath))
                        zos.write(file.content.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()
                    }
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                zipFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$projectName — CodeGenesis Project")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export $projectName (.zip)")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            Result.success(zipFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
