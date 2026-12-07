package com.example.storagelab

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.storagelab.databinding.ActivityTask3CopyGalleryBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Task3CopyGalleryActivity : AppCompatActivity() {
    private lateinit var b: ActivityTask3CopyGalleryBinding

    private var pendingName: String = ""
    private var lastCopiedName: String? = null
    private var lastCopiedBytes: Long = 0L

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private val pickAndCopy = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { sourceUri ->
        if (sourceUri == null) {
            show("No image picked")
            return@registerForActivityResult
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            copyImageToGallery(sourceUri, pendingName)
        } else {
            show("Requires Android 10 or higher")
        }
    }

    private val exportSummary = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { docUri ->
        if (docUri == null) {
            show("Export cancelled")
            return@registerForActivityResult
        }
        val name = lastCopiedName ?: return@registerForActivityResult
        val summary = "Copied image name: $name\nSize: $lastCopiedBytes bytes\n"
        contentResolver.openOutputStream(docUri)?.use { os ->
            os.write(summary.toByteArray())
        }
        show("Exported summary to: $docUri")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask3CopyGalleryBinding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        b.btnPickAndCopy.setOnClickListener {
            val typed = b.etCopyName.text.toString().trim()
            if (typed.isBlank()) {
                show("Error: please enter a file name first")
                return@setOnClickListener
            }
            pendingName = typed
            pickAndCopy.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        b.btnExportSummary.setOnClickListener {
            val name = lastCopiedName
            if (name == null) {
                show("Error: copy an image to gallery first")
                return@setOnClickListener
            }
            val baseName = name.substringBeforeLast('.')
            exportSummary.launch("${baseName}_summary.txt")
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun copyImageToGallery(sourceUri: Uri, rawName: String) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val mimeType = contentResolver.getType(sourceUri) ?: "image/jpeg"
                val ext = when (mimeType) {
                    "image/png" -> ".png"
                    "image/webp" -> ".webp"
                    else -> ".jpg"
                }
                val displayName = if (rawName.contains('.')) rawName else "$rawName$ext"

                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/StorageLab"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }

                val destUri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext null

                var copiedBytes = 0L
                contentResolver.openInputStream(sourceUri)?.use { input ->
                    contentResolver.openOutputStream(destUri)?.use { output ->
                        copiedBytes = input.copyTo(output)
                    }
                }

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(destUri, values, null, null)

                Triple(displayName, copiedBytes, destUri)
            }

            if (result == null) {
                show("Failed to create MediaStore entry")
                return@launch
            }
            val (displayName, copiedBytes, destUri) = result
            lastCopiedName = displayName
            lastCopiedBytes = copiedBytes
            b.ivPreview.setImageURI(destUri)
            show("Copied '$displayName' ($copiedBytes bytes) -> $destUri")
        }
    }
}
