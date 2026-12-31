package com.haushaltsapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.haushaltsapp.data.BackupCodec
import com.haushaltsapp.data.HouseholdStore
import com.haushaltsapp.domain.AppState

class SettingsActivity : AppCompatActivity() {
    private lateinit var store: HouseholdStore
    private lateinit var nameFields: List<EditText>
    private lateinit var bathRotationSpinner: Spinner
    private lateinit var dishwasherRotationSpinner: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        store = HouseholdStore(this)
        nameFields = listOf(
            findViewById(R.id.name_0),
            findViewById(R.id.name_1),
            findViewById(R.id.name_2),
            findViewById(R.id.name_3)
        )
        bathRotationSpinner = findViewById(R.id.bath_rotation_spinner)
        dishwasherRotationSpinner = findViewById(R.id.dishwasher_rotation_spinner)

        val state = store.loadState()
        nameFields.forEachIndexed { index, field ->
            field.setText(state.names.getOrElse(index) { AppState.defaultPeople[index].name })
            field.hint = AppState.defaultPeople[index].name
        }
        setupSpinner(bathRotationSpinner, state.people().map { it.name }, state.bathRotationStart)
        setupSpinner(dishwasherRotationSpinner, state.people().map { it.name }, state.dishwasherRotationStart)

        findViewById<Button>(R.id.back_button).setOnClickListener { finish() }
        findViewById<Button>(R.id.save_settings_button).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.export_backup_button).setOnClickListener { exportBackup() }
        findViewById<Button>(R.id.import_backup_button).setOnClickListener { importBackup() }
    }

    private fun setupSpinner(spinner: Spinner, names: List<String>, selected: Int) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.setSelection(selected)
    }

    private fun saveSettings() {
        val names = nameFields.map { it.text.toString().trim() }
        if (names.any { it.isEmpty() }) {
            Toast.makeText(this, "Bitte alle Namen ausfüllen.", Toast.LENGTH_SHORT).show()
            return
        }
        val latest = store.loadState()
        val bathRotationStart = bathRotationSpinner.selectedItemPosition
        val dishwasherRotationStart = dishwasherRotationSpinner.selectedItemPosition
        var updated = latest.copy(
            names = names,
            bathRotationStart = bathRotationStart,
            dishwasherRotationStart = dishwasherRotationStart
        )
        if (latest.dishwasherRotationStart != dishwasherRotationStart) {
            updated = updated.copy(dishwasherCurrentPersonId = dishwasherRotationStart)
        }
        store.saveState(updated)
        Toast.makeText(this, "Einstellungen gespeichert.", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun exportBackup() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "haushalts-app-backup.json")
        }
        startActivityForResult(intent, REQUEST_EXPORT)
    }

    private fun importBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, REQUEST_IMPORT)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_EXPORT -> exportBackup(uri)
            REQUEST_IMPORT -> importBackup(uri)
        }
    }

    private fun exportBackup(uri: Uri) {
        try {
            val json = BackupCodec.toJson(store.loadState())
            val output = contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Datei nicht geöffnet")
            output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            Toast.makeText(this, "Datensicherung exportiert.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Export fehlgeschlagen.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun importBackup(uri: Uri) {
        try {
            val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Datei nicht geöffnet")
            store.saveState(BackupCodec.fromJson(json))
            Toast.makeText(this, "Daten wiederhergestellt.", Toast.LENGTH_SHORT).show()
            finish()
        } catch (_: Exception) {
            Toast.makeText(this, "Ungültige Sicherungsdatei.", Toast.LENGTH_SHORT).show()
        }
    }

    private companion object {
        const val REQUEST_EXPORT = 1001
        const val REQUEST_IMPORT = 1002
    }
}
