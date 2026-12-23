package com.example.ringkaskuyalin

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private val serverUrl = "http://192.168.1.7:3000/chat"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val inputMateri = findViewById<EditText>(R.id.inputMateri)
        val btnRingkas = findViewById<Button>(R.id.btnRingkas)
        val btnTanya = findViewById<Button>(R.id.btnTanya)
        val hasilAI = findViewById<TextView>(R.id.hasilAI)

        btnRingkas.setOnClickListener {
            val materi = inputMateri.text.toString().trim()

            if (materi.isEmpty()) {
                inputMateri.error = "Masukkan materi terlebih dahulu"
            } else {
                kirimKeAI(
                    "Tolong ringkas materi kuliah berikut menjadi poin-poin penting yang mudah dipahami:\n\n$materi",
                    hasilAI,
                    btnRingkas,
                    btnTanya
                )
            }
        }

        btnTanya.setOnClickListener {
            val pertanyaan = inputMateri.text.toString().trim()

            if (pertanyaan.isEmpty()) {
                inputMateri.error = "Masukkan pertanyaan terlebih dahulu"
            } else {
                kirimKeAI(
                    pertanyaan,
                    hasilAI,
                    btnRingkas,
                    btnTanya
                )
            }
        }
    }

    private fun kirimKeAI(
        pesan: String,
        hasilAI: TextView,
        btnRingkas: Button,
        btnTanya: Button
    ) {
        btnRingkas.isEnabled = false
        btnTanya.isEnabled = false
        hasilAI.text = "RingkasKuyAlin sedang memproses..."

        Thread {
            var koneksi: HttpURLConnection? = null

            try {
                koneksi = URL(serverUrl).openConnection() as HttpURLConnection
                koneksi.requestMethod = "POST"
                koneksi.connectTimeout = 15000
                koneksi.readTimeout = 60000
                koneksi.doOutput = true
                koneksi.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                val data = JSONObject()
                data.put("message", pesan)

                koneksi.outputStream.use {
                    it.write(data.toString().toByteArray(Charsets.UTF_8))
                }

                val status = koneksi.responseCode

                val stream = if (status in 200..299) {
                    koneksi.inputStream
                } else {
                    koneksi.errorStream
                }

                val hasil = stream?.bufferedReader()?.use {
                    it.readText()
                } ?: ""

                val jsonHasil = JSONObject(hasil)

                val jawaban = if (status in 200..299) {
                    jsonHasil.optString(
                        "reply",
                        "AI belum memberikan jawaban."
                    )
                } else {
                    "Gagal: " + jsonHasil.optString(
                        "error",
                        "Terjadi kesalahan pada server."
                    )
                }

                runOnUiThread {
                    hasilAI.text = jawaban
                    btnRingkas.isEnabled = true
                    btnTanya.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    hasilAI.text = "Gagal menghubungi server: ${e.message}"
                    btnRingkas.isEnabled = true
                    btnTanya.isEnabled = true
                }
            } finally {
                koneksi?.disconnect()
            }
        }.start()
    }
}