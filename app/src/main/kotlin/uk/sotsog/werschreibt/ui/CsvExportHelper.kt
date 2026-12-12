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
