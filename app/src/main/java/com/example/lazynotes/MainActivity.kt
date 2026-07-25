package com.example.lazynotes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.speech.RecognizerIntent
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var etConvertedText: EditText
    private lateinit var btnMic: Button
    private lateinit var btnCreatePdf: Button

    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val spokenResults = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = spokenResults?.get(0) ?: ""

            val currentText = etConvertedText.text.toString()
            if (currentText.isEmpty()) {
                etConvertedText.setText(spokenText)
            } else {
                etConvertedText.setText("$currentText $spokenText")
            }
        }
    }

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            startSpeechToText()
        } else {
            Toast.makeText(this, "Microphone permission needed for talking!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnMic = findViewById(R.id.btnMic)
        etConvertedText = findViewById(R.id.etConvertedText)
        btnCreatePdf = findViewById(R.id.btnCreatePdf)

        btnMic.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startSpeechToText()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        btnCreatePdf.setOnClickListener {
            val textToSave = etConvertedText.text.toString().trim()
            if (textToSave.isNotEmpty()) {
                generatePdf(textToSave)
            } else {
                Toast.makeText(this, "Please tell before!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startSpeechToText() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "I am hearing, Please say")
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Not supporting!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun generatePdf(text: String) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)

        val canvas = page.canvas

        val titlePaint = TextPaint().apply {
            color = Color.parseColor("#1A73E8")
            textSize = 20f
            isFakeBoldText = true
        }
        canvas.drawText("Voice to Text Note Document", 40f, 50f, titlePaint)

        val textPaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 14f
        }

        val printableWidth = 515

        val staticLayout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, textPaint, printableWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1f)
                .setIncludePad(false)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(text, textPaint, printableWidth, Layout.Alignment.ALIGN_NORMAL, 1.0f, 0.0f, false)
        }

        canvas.save()
        canvas.translate(40f, 80f)
        staticLayout.draw(canvas)
        canvas.restore()

        pdfDocument.finishPage(page)

        val fileName = "VoiceNote_${System.currentTimeMillis()}.pdf"
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

        try {
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(this, "🎉 PDF সেভ হয়েছে:\nDocuments/$fileName", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Problem to create pdf!", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }
}