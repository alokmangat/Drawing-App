package com.example.drawingapp

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import yuku.ambilwarna.AmbilWarnaDialog
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class MainActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var drawingView: DrawingView
    private lateinit var brushButton: ImageButton
    private lateinit var purpleButton: ImageButton
    private lateinit var greenButton: ImageButton
    private lateinit var blueButton: ImageButton
    private lateinit var orangeButton: ImageButton
    private lateinit var redButton: ImageButton
    private lateinit var saveButton: ImageButton
    private lateinit var galleryButton: ImageButton
    private lateinit var undoButton: ImageButton
    private lateinit var colorButton: ImageButton

    // Permission launcher
    private lateinit var requestPermission: ActivityResultLauncher<Array<String>>

    // Gallery launcher
    private lateinit var openGalleryLauncher: ActivityResultLauncher<Intent>

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Initialize Views
        brushButton = findViewById(R.id.brush_button)
        drawingView = findViewById(R.id.drawing_view)
        purpleButton = findViewById(R.id.purple_button)
        greenButton = findViewById(R.id.green_button)
        blueButton = findViewById(R.id.blue_button)
        orangeButton = findViewById(R.id.orange_button)
        redButton = findViewById(R.id.red_button)
        saveButton = findViewById(R.id.save_button)
        galleryButton = findViewById(R.id.gallery_button)
        undoButton = findViewById(R.id.undo_button)
        colorButton = findViewById(R.id.colors_button)

        // Gallery launcher
        openGalleryLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val uri = result.data?.data
                findViewById<ImageView>(R.id.gallery_image).setImageURI(uri)
            }
        }

        // Permission launcher
        requestPermission =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
                permissions.entries.forEach {
                    val permissionName = it.key
                    val granted = it.value

                    if (granted) {
                        if (permissionName == android.Manifest.permission.READ_MEDIA_IMAGES ||
                            permissionName == android.Manifest.permission.READ_EXTERNAL_STORAGE
                        ) {
                            val pickIntent = Intent(
                                Intent.ACTION_PICK,
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                            )
                            openGalleryLauncher.launch(pickIntent)
                        } else if (permissionName == android.Manifest.permission.WRITE_EXTERNAL_STORAGE) {
                            saveImageToGallery()
                        }
                    } else {
                        Toast.makeText(this, "Permission Denied", Toast.LENGTH_SHORT).show()
                    }
                }
            }

        // Default brush size
        drawingView.changeBrushSize(10f)

        // Edge to edge padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Button click listeners
        brushButton.setOnClickListener { setupBrush() }
        purpleButton.setOnClickListener(this)
        greenButton.setOnClickListener(this)
        blueButton.setOnClickListener(this)
        orangeButton.setOnClickListener(this)
        redButton.setOnClickListener(this)
        undoButton.setOnClickListener(this)
        colorButton.setOnClickListener(this)
        galleryButton.setOnClickListener(this)
        saveButton.setOnClickListener(this)
    }

    private fun setupBrush() {
        val brushDialog = Dialog(this@MainActivity)
        brushDialog.setContentView(R.layout.dialogueview)

        val seekBar = brushDialog.findViewById<SeekBar>(R.id.seekBar)
        val progressText = brushDialog.findViewById<TextView>(R.id.textview_progress)

        seekBar.progress = drawingView.getBrushSize().toInt()
        progressText.text = drawingView.getBrushSize().toInt().toString()

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val brushSize = (progress + 5).toFloat()
                progressText.text = brushSize.toInt().toString()
                drawingView.changeBrushSize(brushSize)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        brushDialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        brushDialog.show()
    }

    private fun setupColorPicker() {
        val dialog = AmbilWarnaDialog(this, Color.BLACK, object : AmbilWarnaDialog.OnAmbilWarnaListener {
            override fun onCancel(dialog: AmbilWarnaDialog?) {}
            override fun onOk(dialog: AmbilWarnaDialog?, color: Int) {
                drawingView.setColor(color)
            }
        })
        dialog.show()
    }

    private fun requestStoragePermission(forSaving: Boolean = false) {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            if (forSaving) {
                arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        requestPermission.launch(permissions)
    }

    private fun hasStoragePermission(forSaving: Boolean = false): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(
                this,
                android.Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            val permission = if (forSaving)
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            else
                android.Manifest.permission.READ_EXTERNAL_STORAGE

            ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun saveImageToGallery() {
        val bitmap = drawingView.getBitmapFromView()
        val filename = "Drawing_${System.currentTimeMillis()}.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/DrawingApp")
                }

                val imageUri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                )

                imageUri?.let { uri ->
                    contentResolver.openOutputStream(uri)?.use { fos ->
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
                        Toast.makeText(this, "Image Saved Successfully", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                val imagesDir = Environment
                    .getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                    .toString()
                val image = File(imagesDir, filename)
                FileOutputStream(image).use { fos ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
                }
                Toast.makeText(this, "Image Saved Successfully", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to Save Image", Toast.LENGTH_SHORT).show()
        }

    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.purple_button -> drawingView.setColor("#E60AE6")
            R.id.red_button -> drawingView.setColor("#F10606")
            R.id.blue_button -> drawingView.setColor("#0C04F4")
            R.id.orange_button -> drawingView.setColor("#FD6F41")
            R.id.green_button -> drawingView.setColor("#32E60A")
            R.id.undo_button -> drawingView.undo()
            R.id.colors_button -> setupColorPicker()
            R.id.gallery_button -> {
                if (!hasStoragePermission()) {
                    requestStoragePermission()
                } else {
                    val pickIntent = Intent(
                        Intent.ACTION_PICK,
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    )
                    openGalleryLauncher.launch(pickIntent)
                }
            }
            R.id.save_button -> {
                if (!hasStoragePermission(forSaving = true) && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    requestStoragePermission(forSaving = true)
                } else {
                    saveImageToGallery()
                }
            }
        }
    }
}
