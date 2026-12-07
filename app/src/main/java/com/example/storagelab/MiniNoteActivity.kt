package com.example.storagelab

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.storagelab.databinding.ActivityMiniNoteBinding
import java.io.File

class MiniNoteActivity : AppCompatActivity() {
    private lateinit var b: ActivityMiniNoteBinding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun validFileNameOrNull(): String? {
        val name = b.etFileName.text.toString().trim()
        if (name.isBlank()) {
            show("Error: file name cannot be blank")
            return null
        }
        if (name.contains('/') || name.contains('\\')) {
            show("Error: file name cannot contain path separators")
            return null
        }
        return name
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityMiniNoteBinding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        b.btnSave.setOnClickListener {
            val name = validFileNameOrNull() ?: return@setOnClickListener
            val content = b.etContent.text.toString()
            File(filesDir, name).writeText(content)
            show("Saved '$name' (${content.toByteArray().size} bytes)")
        }

        b.btnList.setOnClickListener {
            val files = fileList()
            if (files.isEmpty()) {
                show("No files in filesDir")
            } else {
                show("--- ${files.size} file(s) in filesDir ---")
                files.forEach { fileName ->
                    val size = File(filesDir, fileName).length()
                    show("- $fileName ($size bytes)")
                }
            }
        }

        b.btnDelete.setOnClickListener {
            val name = validFileNameOrNull() ?: return@setOnClickListener
            val deleted = deleteFile(name)
            if (deleted) {
                show("Deleted '$name'")
            } else {
                show("Could not delete '$name' (not found)")
            }
        }
    }
}
