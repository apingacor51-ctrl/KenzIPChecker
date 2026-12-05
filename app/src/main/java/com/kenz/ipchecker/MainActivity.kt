package com.kenz.ipchecker

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var music: MusicController
    private var pendingExport = ""

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) {
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(pendingExport.toByteArray()) }
                    Toast.makeText(this, "File TXT tersimpan", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        music = MusicController(applicationContext)
        setContent {
            KenzApp(music) { name, text ->
                pendingExport = text
                exportLauncher.launch(name)
            }
        }
    }

    override fun onStart() { super.onStart(); music.onForeground() }
    override fun onStop() { music.onBackground(); super.onStop() }
    override fun onDestroy() { music.release(); super.onDestroy() }
}
