package uk.sotsog.werschreibt.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.SchafkopfCsvExporter
import java.io.File

object CsvExportHelper {

    fun shareSessionCsv(
        context: Context,
        session: GameSession,
        playerNames: List<String>
    ) {
        runCatching {
            val csv = SchafkopfCsvExporter.exportSessionToCsv(session, playerNames)
            val fileName = SchafkopfCsvExporter.suggestedFileName(session)
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            file.writeText(csv, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Schafkopf: ${session.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "CSV exportieren & teilen"))
        }.onFailure {
            Toast.makeText(context, "Export fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareBackupJson(context: Context, backupJson: String, fileName: String) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            file.writeText(backupJson, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Wer schreibt? Datensicherung")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Backup teilen"))
        }.onFailure {
            Toast.makeText(context, "Backup fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String, successMessage: String) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(context, successMessage, Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Speichern fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun readTextFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("Datei konnte nicht gelesen werden.")
    }

    fun shareSessionPackage(context: Context, sessionJson: String, sessionTitle: String, fileName: String) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            file.writeText(sessionJson, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Wer schreibt? Spiel: $sessionTitle")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Spiel an Freunde teilen"))
        }.onFailure {
            Toast.makeText(context, "Teilen fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun sharePdfFile(context: Context, pdfFile: File, sessionTitle: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Schafkopf-Zettel: $sessionTitle")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "PDF-Zettel teilen"))
        }.onFailure {
            Toast.makeText(context, "PDF-Export fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun writeCsvToUri(
        context: Context,
        uri: Uri,
        session: GameSession,
        playerNames: List<String>
    ) {
        runCatching {
            val csv = SchafkopfCsvExporter.exportSessionToCsv(session, playerNames)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(context, "CSV erfolgreich gespeichert", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Speichern fehlgeschlagen: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
