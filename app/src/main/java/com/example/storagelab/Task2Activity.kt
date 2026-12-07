package com.example.storagelab

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.storagelab.databinding.ActivityTask2Binding
import java.io.File
import java.io.FileNotFoundException
import java.util.Scanner

class Task2Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask2Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask2Binding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Run + Modify A: append timestamped line to note.txt in internal storage
        b.btnWrite.setOnClickListener {
            val text = b.etInput.text.toString()
            openFileOutput("note.txt", MODE_APPEND).use {
                it.write(("${System.currentTimeMillis()}: $text\n").toByteArray())
            }
            show("Written: $text")
        }

        // Run + Modify B: read note.txt line by line with line numbers
        b.btnRead.setOnClickListener {
            try {
                openFileInput("note.txt").bufferedReader().use { br ->
                    var n = 1
                    br.forEachLine { show("${n++}. $it") }
                }
            } catch (_: FileNotFoundException) {
                show("note.txt does not exist yet")
            }
        }

        // Investigate: report internal and cache locations + file info
        b.btnInfo.setOnClickListener {
            val f = File(filesDir, "note.txt")
            show("filesDir = ${filesDir.absolutePath}")
            show("cacheDir = ${cacheDir.absolutePath}")
            show("exists = ${f.exists()}")
            show("length = ${f.length()} bytes")
        }

        // Investigate: write temp.txt to cacheDir
        b.btnCache.setOnClickListener {
            File(cacheDir, "temp.txt").writeText("temporary data")
        }

        // Investigate: write ext.txt to external app-specific storage
        b.btnCache.setOnClickListener {
            File(cacheDir, "temp.txt").writeText("temporary data")
            show("Written to cacheDir")
        }
        b.btnExternal.setOnClickListener {
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                val dir = getExternalFilesDir(null)
                File(dir, "ext.txt").writeText("external app-specific data")
                show("Written to: ${dir?.absolutePath}")
            } else {
                show("External storage is not available")
            }
        }

        // Modify C: read res/raw/sample.txt with Scanner
        b.btnRaw.setOnClickListener {
            Scanner(resources.openRawResource(R.raw.sample)).use { sc ->
                while (sc.hasNextLine()) show(sc.nextLine())
            }
        }

        // Make: launch Mini Note Manager
        b.btnMiniNote.setOnClickListener {
            startActivity(Intent(this, MiniNoteActivity::class.java))
        }
    }
}
