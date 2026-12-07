package com.example.storagelab

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
import com.example.storagelab.databinding.ActivityTask3Binding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Task3Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask3Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // Step 1: Photo Picker (no permission required)
    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            b.ivPreview.setImageURI(uri)
            show("Picked: $uri")
        } else {
            show("No image picked")
        }
    }

    // Step 2: SAF CreateDocument & OpenDocument
    private val createDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let {
            contentResolver.openOutputStream(it)?.use { os ->
                os.write("Receipt #001\nTotal: RM25.00\n".toByteArray())
            }
            show("Saved: $it")
        }
    }

    private val openDoc = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val text = contentResolver.openInputStream(it)
                ?.bufferedReader()?.use { r -> r.readText() }
            show(text ?: "Could not be read")
        }
    }

    // Step 5: Runtime permission request for READ_MEDIA_IMAGES (API 33+)
    private val askPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        show("READ_MEDIA_IMAGES granted = $granted")
        listImages()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask3Binding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        b.btnPick.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        b.btnSaveDoc.setOnClickListener {
            createDoc.launch("receipt.txt")
        }

        b.btnOpenDoc.setOnClickListener {
            openDoc.launch(arrayOf("text/plain"))
        }

        b.btnSaveMedia.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveBitmapToPictures()
            } else {
                show("Requires Android 10 or higher")
            }
        }

        b.btnQueryMedia.setOnClickListener {
            listImages()
        }

        b.btnPermission.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askPerm.launch(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                show("READ_MEDIA_IMAGES requires API 33 or higher")
            }
        }

        b.btnCopyGallery.setOnClickListener {
            startActivity(Intent(this, Task3CopyGalleryActivity::class.java))
        }
    }

    // Step 3: Save image to shared Pictures/StorageLab via MediaStore (no permission required)
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveBitmapToPictures() {
        lifecycleScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                val bmp = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawColor(Color.CYAN)

                val values = ContentValues().apply {
                    put(
                        MediaStore.Images.Media.DISPLAY_NAME,
                        "task3_${System.currentTimeMillis()}.png"
                    )
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/StorageLab"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }

                val uri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext null

                contentResolver.openOutputStream(uri)?.use {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                }

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(uri, values, null, null)
                uri
            }
            if (savedUri == null) {
                show("Failed to create MediaStore entry")
            } else {
                show("Saved: $savedUri")
            }
        }
    }

    // Step 4: Query MediaStore images
    private fun listImages() {
        val proj = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )
        contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            proj,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            show("Visible images: ${c.count}")
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            var n = 0
            while (c.moveToNext() && n < 5) {
                show(" - ${c.getString(nameIdx)}")
                n++
            }
        }
    }
}
