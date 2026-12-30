package com.android.calc.helper

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class SecretActivity : AppCompatActivity() {
    private lateinit var adapter: TargetAdapter
    private val apps = mutableListOf<TargetApp>()
    private var pendingApp: TargetApp? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val app = pendingApp ?: return@registerForActivityResult
        if (uri == null) { app.selected = false; adapter.notifyDataSetChanged(); return@registerForActivityResult }
        val path = copyToStorage(uri, app.packageName)
        if (path != null) { app.imagePath = path; app.selected = true }
        adapter.notifyDataSetChanged()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_secret)
        val rv = findViewById<RecyclerView>(R.id.rvApps)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = TargetAdapter(apps) { app ->
            if (!app.selected) { pendingApp = app; pickImage.launch("image/*") }
            else { app.selected = false; adapter.notifyDataSetChanged() }
        }
        rv.adapter = adapter
        loadInstalledApps()
        findViewById<Button>(R.id.btnApply).setOnClickListener { applyConfig() }
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        apps.clear()
        apps.addAll(installed.filter { it.packageName != packageName }.map { info ->
            TargetApp(info.packageName, pm.getApplicationLabel(info).toString(),
                pm.getApplicationIcon(info), (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
        }.sortedBy { it.label.lowercase() })
        adapter.notifyDataSetChanged()
    }

    private fun copyToStorage(uri: Uri, pkg: String): String? {
        return try {
            val dir = File(filesDir, "images").apply { mkdirs() }
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val w = bmp.width and 0x7FFFFFFE; val h = bmp.height and 0x7FFFFFFE
            val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
            val yuv = bitmapToYuv420(scaled)
            val out = File(dir, "${pkg.replace('.', '_')}.yuv")
            out.outputStream().use { it.write(yuv) }
            File(dir, "${pkg.replace('.', '_')}.meta").writeText("$w $h")
            out.absolutePath
        } catch (e: Exception) { Log.e("CalcMask", "copy failed", e); null }
    }

    private fun bitmapToYuv420(bmp: Bitmap): ByteArray {
        val w = bmp.width; val h = bmp.height
        val pixels = IntArray(w * h); bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val ySize = w * h; val uvSize = w * h / 4
        val out = ByteArray(ySize + uvSize * 2)
        for (i in 0 until ySize) {
            val p = pixels[i]; val r = (p shr 16) and 0xFF; val g = (p shr 8) and 0xFF; val b = p and 0xFF
            out[i] = clamp((0.299 * r + 0.587 * g + 0.114 * b).toInt())
        }
        var uIdx = ySize; var vIdx = ySize + uvSize
        for (y in 0 until h step 2) for (x in 0 until w step 2) {
            var rS = 0; var gS = 0; var bS = 0
            for (dy in 0..1) for (dx in 0..1) {
                val p = pixels[(y + dy) * w + (x + dx)]
                rS += (p shr 16) and 0xFF; gS += (p shr 8) and 0xFF; bS += p and 0xFF
            }
            val r = rS / 4.0; val g = gS / 4.0; val b = bS / 4.0
            out[uIdx++] = clamp(((-0.169 * r - 0.331 * g + 0.5 * b) + 128).toInt())
            out[vIdx++] = clamp(((0.5 * r - 0.419 * g - 0.081 * b) + 128).toInt())
        }
        return out
    }

    private fun clamp(v: Int) = v.coerceIn(0, 255)

    private fun applyConfig() {
        val selected = apps.filter { it.selected && it.imagePath != null }
        if (selected.isEmpty()) { Toast.makeText(this, "Ничего не выбрано", Toast.LENGTH_SHORT).show(); return }
        val json = buildString {
            append("{\"targets\":[")
            selected.forEachIndexed { i, app ->
                if (i > 0) append(",")
                append("{\"pkg\":\"${app.packageName}\",\"image\":\"${app.imagePath}\"}")
            }
            append("]}")
        }
        val ok = CompanionClient.sendConfig(json)
        Toast.makeText(this, if (ok) "Применено: ${selected.size}" else "Ошибка", Toast.LENGTH_SHORT).show()
        if (ok) finish()
    }
}
