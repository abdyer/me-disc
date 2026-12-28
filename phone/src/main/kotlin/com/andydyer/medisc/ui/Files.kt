package com.andydyer.medisc.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.andydyer.medisc.platform.BackupState
import com.andydyer.medisc.shared.ImportCheck
import com.andydyer.medisc.shared.PhoneView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The export, the import, the safety copy and the state of the automatic backup. */
class Files(
    private val ui: Ui,
    private val context: Context,
    private val scope: CoroutineScope,
    private val pickFile: () -> Unit,
) {
    lateinit var view: PhoneView
    val backup: BackupState = BackupState.read(context)
    val backupWarning: String? = run {
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        when {
            backup.tooLarge -> "The data is too large for the automatic backup. Make an export."
            backup.isOld(System.currentTimeMillis(), installed) ->
                "Android did not ask for the data for more than 14 days. Examine the backup in the phone settings, and make an export."
            else -> null
        }
    }
    private var check by mutableStateOf<ImportCheck?>(null)
    private var askGoBack by mutableStateOf(false)

    val export: () -> Unit = {
        ui.ask({ exportText() }) { text -> scope.launch { share(text) } }
    }
    val import: () -> Unit = {
        if (view.live == null) pickFile() else check = ImportCheck.NotDuringARound
    }
    val goBack: () -> Unit = { askGoBack = true }

    private suspend fun share(text: String) {
        val file = withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "exports").apply { deleteRecursively(); mkdirs() }
            val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            File(folder, "me-disc-$day.json").apply { writeText(text) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // The chooser gives the permission to read the file only if ClipData contains the file.
        send.clipData = android.content.ClipData.newRawUri(file.name, uri)
        context.startActivity(Intent.createChooser(send, null))
        ui.run { onExported() }
    }

    fun read(uri: Uri) {
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                }.getOrDefault("")
            }
            ui.ask({ checkImport(text) }) { result ->
                if (result is ImportCheck.Ready && result.phoneIsEmpty) replace(result) else check = result
            }
        }
    }

    private fun replace(ready: ImportCheck.Ready) {
        check = null
        ui.ask({ import(ready.file) }) {
            ui.only(Screen.Home)
            ui.toast = "The app has the data of the file."
        }
    }

    @Composable
    fun Sheets() {
        val close = { check = null }
        when (val open = check) {
            null -> Unit
            is ImportCheck.Ready -> Sheet(close) {
                SheetTitle("Replace all data?")
                Panel(null) {
                    Fact("In the file", count(open.roundsInFile, "round"))
                    Fact("On the phone", count(open.roundsOnPhone, "round"))
                }
                val missing = open.missingRounds
                if (missing.isNotEmpty()) {
                    val verb = if (missing.size == 1) "is" else "are"
                    val dates = missing.sortedBy { it.startedAtMs }.joinToString { date(it.startedAtMs) }
                    Text("${count(missing.size, "round")} on the phone $verb not in the file: $dates.", fontWeight = FontWeight.Bold)
                }
                val again = if (view.hasSafetyCopy) " This replaces the copy from the import before." else ""
                Text("The app keeps one copy of the old data. You can go back to it in the settings.$again")
                Tap("Replace all data", { replace(open) }, Modifier.wide(), Look.PENALTY, height = 60.dp)
                Tap("Cancel", close, Modifier.wide(), height = 56.dp)
            }
            ImportCheck.UpdateTheAppFirst ->
                Notice("Update the app first", "A newer app version made this file. Nothing changed on the phone.", close)
            ImportCheck.NotAnExport ->
                Notice("The app cannot read this file", "It is not an export file of me-disc, or it is damaged. Nothing changed on the phone.", close)
            ImportCheck.NotDuringARound ->
                Notice("Finish the round first", "You cannot replace the data during a round.", close)
        }
        if (askGoBack) Sheet({ askGoBack = false }) {
            SheetTitle("Go back to the old data?")
            Text(
                "The app has ${count(view.data.rounds.size, "round")} now. The old data and the present data exchange " +
                    "places, thus you can reverse this.",
            )
            Tap("Go back to the old data", {
                askGoBack = false
                ui.ask({ goBackToOldData() }) { ui.toast = if (it) "The app has the old data." else "The app cannot read the old data." }
            }, Modifier.wide(), Look.PRIMARY, height = 60.dp)
            Tap("Cancel", { askGoBack = false }, Modifier.wide(), height = 56.dp)
        }
    }

    @Composable
    private fun Notice(title: String, text: String, onClose: () -> Unit) = Sheet(onClose) {
        SheetTitle(title)
        Text(text)
        Tap("OK", onClose, Modifier.wide(), Look.PRIMARY)
    }
}

@Composable
fun rememberFiles(ui: Ui, view: PhoneView): Files {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val holder = remember { arrayOfNulls<Files>(1) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) holder[0]?.read(uri)
    }
    val files = remember {
        // Some file apps do not know the JSON type.
        Files(ui, context, scope) { picker.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }
            .also { holder[0] = it }
    }
    files.view = view
    return files
}

@Composable
fun SettingsScreen(ui: Ui, view: PhoneView) {
    val files = rememberFiles(ui, view)
    Page("Settings", ui::back) {
        Panel("Export file") {
            Fact("Last export", view.device.lastExportMs?.let(::date) ?: "–")
            Fact("Finished rounds since then", "${view.roundsSinceExport}")
            Tap("Export all data", files.export, Modifier.wide(), Look.PRIMARY)
            Tap("Import a file", files.import, Modifier.wide())
            if (view.hasSafetyCopy && view.live == null) Tap("Go back to the old data", files.goBack, Modifier.wide(), Look.TEXT)
        }
        Panel("Automatic backup") {
            Fact("Android last asked for the data", files.backup.lastAskedMs?.let(::date) ?: "–")
            files.backupWarning?.let { Text("! $it", fontWeight = FontWeight.Bold, color = Colors.penaltyInk) }
            Small("This date does not prove that the copy arrived. Thus also make an export.")
        }
        Panel("About") {
            val context = LocalContext.current
            Text("me-disc, version ${context.packageManager.getPackageInfo(context.packageName, 0).versionName}")
            Small(
                "The satellite map uses Google Maps. When you use it, the Google Maps/Google Earth Additional Terms of Service " +
                    "(maps.google.com/help/terms_maps) and the Google Privacy Policy (policies.google.com/privacy) apply.",
            )
        }
    }
    files.Sheets()
}
