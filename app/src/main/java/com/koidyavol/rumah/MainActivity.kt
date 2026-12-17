package com.koidyavol.rumah

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import org.json.JSONArray
import org.json.JSONObject
import java.util.Random
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(35, 75, 54)
        window.navigationBarColor = Color.rgb(24, 48, 39)
        window.decorView.systemUiVisibility = 0
        setContentView(RumahGameView(this))
    }
}

private data class Tenant(
    val name: String,
    val job: String,
    val budget: Int
)

private data class HousePlot(
    val id: Int,
    val x: Int,
    val y: Int,
    var built: Boolean = false,
    var rent: Int = 450,
    var tenant: Tenant? = null
)

private data class Walker(
    val plotId: Int,
    var x: Float,
    var y: Float,
    var targetX: Float,
    var targetY: Float,
    var step: Float
)

private class RumahGameView(context: Context) : View(context) {
    companion object {
        private const val W = 240
        private const val H = 480
        private const val BUILD_COST = 3500
        private const val SAVE_KEY = "rumah_save_v1"
    }

    private val environmentBitmap: Bitmap? = try {
        context.assets.open("sprites/environment/Gemini_Generated_Image_2e88ab6ffcb0cd84.png").use { input ->
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeStream(input, null, options)
        }
    } catch (_: Exception) {
        null
    }

    private val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    private val scene = Canvas(bitmap)
    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        typeface = Typeface.create("monospace", Typeface.BOLD)
    }
    private val upscalePaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val random = Random()
    private val plots = mutableListOf<HousePlot>()
    private val walkers = mutableListOf<Walker>()

    private var day = 1
    private var money = 9500
    private var buildMode = false
    private var selectedPlotId: Int? = null
    private var message = "Ketuk lahan untuk melihat rumah."
    private var messageTimer = 0

    init {
        createPlots()
        loadGame()
        rebuildWalkers()
        isFocusable = true
    }

    private fun createPlots() {
        var id = 0
        val xs = listOf(16, 97, 178)
        val ys = listOf(112, 270)
        for (y in ys) {
            for (x in xs) {
                plots.add(HousePlot(id++, x, y))
            }
        }
        // Rumah pertama sudah tersedia agar permainan langsung berjalan.
        plots[0].built = true
        plots[0].rent = 450
        plots[0].tenant = Tenant("Naya", "Guru", 700)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        updateWalkers()
        drawWorld()
        drawHeader()
        drawFooter()
        selectedPlotId?.let { id -> plots.firstOrNull { it.id == id }?.let { drawHousePanel(it) } }

        val scale = min(width.toFloat() / W, height.toFloat() / H)
        val left = (width - W * scale) / 2f
        val top = (height - H * scale) / 2f
        canvas.drawColor(Color.rgb(18, 35, 29))
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + W * scale, top + H * scale), upscalePaint)
        postInvalidateDelayed(140)
    }

    private fun drawWorld() {
        scene.drawColor(Color.rgb(96, 157, 86))
        if (environmentBitmap != null) {
            // Gunakan ilustrasi lingkungan yang disediakan di assets sebagai dasar peta.
            scene.drawBitmap(
                environmentBitmap,
                null,
                RectF(8f, 88f, 232f, 369f),
                upscalePaint
            )
        } else {
            // Fallback jika file ilustrasi belum dapat dibaca.
            // Rumput bertekstur sederhana.
        for (y in 88 until 370 step 12) {
            for (x in 7 until 233 step 13) {
                color(if ((x + y) % 3 == 0) 0xFF68A65A.toInt() else 0xFF5F9C54.toInt())
                scene.drawRect(x.toFloat(), y.toFloat(), (x + 4).toFloat(), (y + 3).toFloat(), paint)
            }
        }

        // Batas lingkungan.
        color(0xFF315B3D.toInt())
        scene.drawRect(5f, 88f, 235f, 369f, paint)
        color(0xFF74B968.toInt())
        scene.drawRect(8f, 91f, 232f, 366f, paint)

        // Jalan utama dan jalur pejalan kaki.
        color(0xFF777D75.toInt())
        scene.drawRect(8f, 218f, 232f, 246f, paint)
        color(0xFF9A9E91.toInt())
        scene.drawRect(8f, 218f, 232f, 221f, paint)
        scene.drawRect(8f, 243f, 232f, 246f, paint)
        color(0xFFD6C99B.toInt())
        for (x in 18 until 230 step 30) scene.drawRect(x.toFloat(), 231f, (x + 12).toFloat(), 233f, paint)

        // Gang kecil menuju deretan rumah.
        color(0xFFB6A985.toInt())
        scene.drawRect(37f, 151f, 43f, 218f, paint)
        scene.drawRect(116f, 151f, 122f, 218f, paint)
        scene.drawRect(197f, 151f, 203f, 218f, paint)
        scene.drawRect(37f, 246f, 43f, 285f, paint)
        scene.drawRect(116f, 246f, 122f, 285f, paint)
        scene.drawRect(197f, 246f, 203f, 285f, paint)

        drawTree(65, 135)
        drawTree(146, 135)
        drawTree(224, 183)
        drawTree(66, 302)
        drawTree(147, 302)
        drawTree(224, 302)
        }

        plots.forEach { plot ->
            if (plot.built) drawHouse(plot) else drawEmptyLot(plot)
        }
        walkers.forEach { drawPerson(it.x.toInt(), it.y.toInt()) }

        color(0xFF315B3D.toInt())
        scene.drawRect(5f, 88f, 235f, 91f, paint)
        scene.drawRect(5f, 366f, 235f, 369f, paint)
    }

    private fun drawTree(x: Int, y: Int) {
        color(0xFF72513B.toInt())
        scene.drawRect((x + 6).toFloat(), (y + 9).toFloat(), (x + 10).toFloat(), (y + 22).toFloat(), paint)
        color(0xFF2F7041.toInt())
        scene.drawRect((x + 1).toFloat(), (y + 3).toFloat(), (x + 15).toFloat(), (y + 14).toFloat(), paint)
        color(0xFF438B4B.toInt())
        scene.drawRect(x.toFloat(), y.toFloat(), (x + 13).toFloat(), (y + 10).toFloat(), paint)
        color(0xFF72B85B.toInt())
        scene.drawRect((x + 3).toFloat(), (y + 1).toFloat(), (x + 7).toFloat(), (y + 5).toFloat(), paint)
    }

    private fun drawEmptyLot(plot: HousePlot) {
        color(0xFF4B874B.toInt())
        scene.drawRect(plot.x.toFloat(), plot.y.toFloat(), (plot.x + 44).toFloat(), (plot.y + 38).toFloat(), paint)
        color(0xFF8CBF68.toInt())
        scene.drawRect((plot.x + 2).toFloat(), (plot.y + 2).toFloat(), (plot.x + 42).toFloat(), (plot.y + 36).toFloat(), paint)
        color(0xFFB9D58A.toInt())
        scene.drawRect((plot.x + 8).toFloat(), (plot.y + 8).toFloat(), (plot.x + 36).toFloat(), (plot.y + 30).toFloat(), paint)
        color(0xFF537B45.toInt())
        scene.drawRect((plot.x + 12).toFloat(), (plot.y + 12).toFloat(), (plot.x + 32).toFloat(), (plot.y + 27).toFloat(), paint)
        text("+" , plot.x + 22f, plot.y + 27f, 12f, 0xFFFFFFFF.toInt(), true)
        if (buildMode) {
            color(0xFFFFE28A.toInt())
            scene.drawRect((plot.x - 2).toFloat(), (plot.y - 2).toFloat(), (plot.x + 46).toFloat(), (plot.y + 40).toFloat(), paint)
            color(0xFF8CBF68.toInt())
            scene.drawRect(plot.x.toFloat(), plot.y.toFloat(), (plot.x + 44).toFloat(), (plot.y + 38).toFloat(), paint)
            text("TAP", plot.x + 22f, plot.y + 23f, 7f, Color.WHITE, true)
        }
    }

    private fun drawHouse(plot: HousePlot) {
        val x = plot.x
        val y = plot.y
        // Bayangan dan fondasi.
        color(0xFF3F7544.toInt())
        scene.drawRect((x + 2).toFloat(), (y + 31).toFloat(), (x + 47).toFloat(), (y + 39).toFloat(), paint)
        color(0xFFD5C7A0.toInt())
        scene.drawRect((x + 3).toFloat(), (y + 21).toFloat(), (x + 43).toFloat(), (y + 35).toFloat(), paint)
        // Dinding.
        color(0xFFE9D9AC.toInt())
        scene.drawRect((x + 7).toFloat(), (y + 12).toFloat(), (x + 39).toFloat(), (y + 33).toFloat(), paint)
        color(0xFFB69A70.toInt())
        scene.drawRect((x + 7).toFloat(), (y + 29).toFloat(), (x + 39).toFloat(), (y + 33).toFloat(), paint)
        // Atap pixel bertingkat.
        color(0xFF713E39.toInt())
        scene.drawRect((x + 2).toFloat(), (y + 9).toFloat(), (x + 44).toFloat(), (y + 15).toFloat(), paint)
        scene.drawRect((x + 7).toFloat(), (y + 4).toFloat(), (x + 39).toFloat(), (y + 10).toFloat(), paint)
        scene.drawRect((x + 13).toFloat(), (y + 1).toFloat(), (x + 33).toFloat(), (y + 6).toFloat(), paint)
        color(0xFF99534A.toInt())
        scene.drawRect((x + 9).toFloat(), (y + 5).toFloat(), (x + 18).toFloat(), (y + 8).toFloat(), paint)
        // Jendela dan pintu.
        color(0xFF6DA6B2.toInt())
        scene.drawRect((x + 10).toFloat(), (y + 17).toFloat(), (x + 17).toFloat(), (y + 24).toFloat(), paint)
        scene.drawRect((x + 29).toFloat(), (y + 17).toFloat(), (x + 36).toFloat(), (y + 24).toFloat(), paint)
        color(0xFF4B342A.toInt())
        scene.drawRect((x + 21).toFloat(), (y + 22).toFloat(), (x + 27).toFloat(), (y + 33).toFloat(), paint)
        color(0xFFE7C66D.toInt())
        scene.drawRect((x + 25).toFloat(), (y + 27).toFloat(), (x + 26).toFloat(), (y + 28).toFloat(), paint)
        val label = if (plot.tenant == null) "KOSONG" else "ISI"
        val labelColor = if (plot.tenant == null) 0xFFFFE18A.toInt() else 0xFFDDF4C9.toInt()
        text(label, x + 23f, y + 47f, 6f, labelColor, true)
    }

    private fun drawPerson(px: Int, py: Int) {
        // Bayangan, kepala, rambut, badan, dan kaki dibuat sebagai blok pixel.
        color(0xFF3C6544.toInt())
        scene.drawRect((px - 4).toFloat(), (py + 9).toFloat(), (px + 5).toFloat(), (py + 12).toFloat(), paint)
        color(0xFF5B3529.toInt())
        scene.drawRect((px - 3).toFloat(), (py - 7).toFloat(), (px + 4).toFloat(), py.toFloat(), paint)
        color(0xFFFFD2A1.toInt())
        scene.drawRect((px - 2).toFloat(), (py - 6).toFloat(), (px + 3).toFloat(), (py - 1).toFloat(), paint)
        color(0xFF3D302B.toInt())
        scene.drawRect((px - 2).toFloat(), (py - 7).toFloat(), (px + 3).toFloat(), (py - 5).toFloat(), paint)
        color(0xFF4E83C2.toInt())
        scene.drawRect((px - 4).toFloat(), py.toFloat(), (px + 5).toFloat(), (py + 6).toFloat(), paint)
        color(0xFF273C5B.toInt())
        scene.drawRect((px - 3).toFloat(), (py + 6).toFloat(), (px - 1).toFloat(), (py + 10).toFloat(), paint)
        scene.drawRect((px + 2).toFloat(), (py + 6).toFloat(), (px + 4).toFloat(), (py + 10).toFloat(), paint)
    }

    private fun drawHeader() {
        color(0xFF234B36.toInt())
        scene.drawRect(0f, 0f, W.toFloat(), 84f, paint)
        color(0xFF326849.toInt())
        scene.drawRect(7f, 7f, 233f, 44f, paint)
        text("RUMAH KITA", 16f, 24f, 13f, 0xFFFFE8B1.toInt())
        text("DAY $day", 224f, 24f, 8f, Color.WHITE, true)
        color(0xFF183E2D.toInt())
        scene.drawRect(8f, 51f, 232f, 78f, paint)
        val occupied = plots.count { it.built && it.tenant != null }
        val total = plots.count { it.built }
        val income = plots.filter { it.built && it.tenant != null }.sumOf { it.rent }
        text("UANG", 17f, 62f, 6f, 0xFFB9D5B9.toInt())
        text("Rp $money", 17f, 73f, 9f, 0xFFFFE9A8.toInt())
        text("PENGHUNI", 116f, 62f, 6f, 0xFFB9D5B9.toInt(), true)
        text("$occupied/$total", 116f, 73f, 9f, Color.WHITE, true)
        text("SEWA/HARI", 220f, 62f, 6f, 0xFFB9D5B9.toInt(), true)
        text("Rp $income", 220f, 73f, 8f, 0xFFFFE9A8.toInt(), true)
    }

    private fun drawFooter() {
        color(0xFF234B36.toInt())
        scene.drawRect(0f, 370f, W.toFloat(), H.toFloat(), paint)
        text(message, 120f, 397f, 7f, 0xFFFFE8B1.toInt(), true)
        text("Bangun rumah • Cari penyewa • Terima sewa", 120f, 411f, 6f, 0xFFB9D5B9.toInt(), true)

        button(8, 426, 110, 468, if (buildMode) "BATAL" else "BANGUN", 0xFFB77A42.toInt())
        button(124, 426, 232, 468, "HARI BERIKUTNYA", 0xFF477F56.toInt())
        if (buildMode) text("BIAYA RUMAH: Rp $BUILD_COST", 120f, 389f, 7f, 0xFFFFD58A.toInt(), true)
    }

    private fun drawHousePanel(plot: HousePlot) {
        color(0xE91A3025.toInt())
        scene.drawRect(0f, 84f, W.toFloat(), H.toFloat(), paint)
        color(0xFF263F31.toInt())
        scene.drawRect(8f, 294f, 232f, 470f, paint)
        color(0xFFB5D18C.toInt())
        scene.drawRect(8f, 294f, 232f, 298f, paint)
        text("RUMAH #${plot.id + 1}", 18f, 317f, 11f, 0xFFFFE8B1.toInt())
        val tenant = plot.tenant
        text(if (tenant == null) "STATUS: KOSONG" else "PENYEWA: ${tenant.name}", 18f, 340f, 8f, Color.WHITE)
        if (tenant != null) text("PEKERJAAN: ${tenant.job}", 18f, 354f, 7f, 0xFFB9D5B9.toInt())
        text("SEWA: Rp ${plot.rent} / hari", 18f, 373f, 8f, 0xFFFFE9A8.toInt())
        text("BATAS CALON PENYEWA: Rp ${tenant?.budget ?: 0}", 18f, 384f, 6f, 0xFFB9D5B9.toInt())
        button(14, 393, 76, 420, "- 50", 0xFF87534B.toInt())
        button(84, 393, 146, 420, "+ 50", 0xFF477F56.toInt())
        if (tenant != null) {
            button(14, 427, 116, 458, "KELUARKAN", 0xFF87534B.toInt())
            button(124, 427, 226, 458, "TUTUP", 0xFF477F56.toInt())
        } else {
            button(124, 427, 226, 458, "TUTUP", 0xFF477F56.toInt())
        }
    }

    private fun button(left: Int, top: Int, right: Int, bottom: Int, label: String, fill: Int) {
        color(0xFF172C22.toInt())
        scene.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
        color(fill)
        scene.drawRect((left + 2).toFloat(), (top + 2).toFloat(), (right - 2).toFloat(), (bottom - 2).toFloat(), paint)
        text(label, (left + right) / 2f, (top + bottom) / 2f + 3f, 8f, Color.WHITE, true)
    }

    private fun text(value: String, x: Float, y: Float, size: Float, color: Int, centered: Boolean = false) {
        paint.color = color
        paint.textSize = size
        paint.textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        scene.drawText(value, x, y, paint)
    }

    private fun color(value: Int) {
        paint.color = value
    }

    private fun updateWalkers() {
        walkers.forEach { walker ->
            if (abs(walker.targetX - walker.x) < 1f && abs(walker.targetY - walker.y) < 1f) {
                val waypoints = arrayOf(
                    24f to 232f, 72f to 232f, 112f to 232f,
                    154f to 232f, 214f to 232f, 112f to 257f
                )
                val target = waypoints[random.nextInt(waypoints.size)]
                walker.targetX = target.first
                walker.targetY = target.second
            }
            walker.x += (walker.targetX - walker.x).sign * walker.step
            walker.y += (walker.targetY - walker.y).sign * walker.step
        }
    }

    private fun rebuildWalkers() {
        walkers.clear()
        plots.filter { it.built && it.tenant != null }.forEachIndexed { index, plot ->
            walkers.add(Walker(plot.id, 32f + index * 18f, 232f, 32f + index * 18f, 232f, 0.55f))
        }
    }

    private fun openHouse(plot: HousePlot) {
        selectedPlotId = plot.id
        buildMode = false
    }

    private fun buildHouse(plot: HousePlot) {
        if (plot.built) return
        if (money < BUILD_COST) {
            showMessage("Uang belum cukup untuk membangun.")
            return
        }
        money -= BUILD_COST
        plot.built = true
        plot.rent = 450
        plot.tenant = null
        buildMode = false
        showMessage("Rumah selesai dibangun! Cari penyewa besok.")
        saveGame()
    }

    private fun nextDay() {
        day++
        var income = 0
        plots.filter { it.built && it.tenant != null }.forEach { income += it.rent }
        money += income
        val vacancy = plots.firstOrNull { it.built && it.tenant == null }
        if (vacancy != null) {
            val applicants = listOf(
                Tenant("Dika", "Kurir", 650),
                Tenant("Sari", "Perawat", 800),
                Tenant("Bimo", "Koki", 600),
                Tenant("Rani", "Desainer", 900),
                Tenant("Fajar", "Montir", 700),
                Tenant("Lina", "Kasir", 550),
                Tenant("Arga", "Mahasiswa", 500)
            )
            val applicant = applicants[random.nextInt(applicants.size)]
            if (vacancy.rent <= applicant.budget && random.nextFloat() < 0.88f) {
                vacancy.tenant = applicant
                rebuildWalkers()
                showMessage("${applicant.name} menyewa rumah #${vacancy.id + 1}. +Rp $income")
            } else {
                showMessage("Penyewa belum cocok dengan harga sewa. +Rp $income")
            }
        } else {
            showMessage("Sewa diterima: Rp $income")
        }
        saveGame()
    }

    private fun showMessage(value: String) {
        message = value
        messageTimer = 28
    }

    private fun saveGame() {
        try {
            val root = JSONObject()
            root.put("day", day)
            root.put("money", money)
            val array = JSONArray()
            plots.forEach { plot ->
                val item = JSONObject()
                item.put("built", plot.built)
                item.put("rent", plot.rent)
                plot.tenant?.let { tenant ->
                    item.put("name", tenant.name)
                    item.put("job", tenant.job)
                    item.put("budget", tenant.budget)
                }
                array.put(item)
            }
            root.put("plots", array)
            context.getSharedPreferences("rumah_game", Context.MODE_PRIVATE)
                .edit().putString(SAVE_KEY, root.toString()).apply()
        } catch (_: Exception) {
            // Save berikutnya akan mencoba kembali.
        }
    }

    private fun loadGame() {
        try {
            val raw = context.getSharedPreferences("rumah_game", Context.MODE_PRIVATE).getString(SAVE_KEY, null)
                ?: return
            val root = JSONObject(raw)
            day = root.optInt("day", 1).coerceAtLeast(1)
            money = root.optInt("money", 9500).coerceAtLeast(0)
            val array = root.optJSONArray("plots") ?: return
            for (i in 0 until min(array.length(), plots.size)) {
                val item = array.optJSONObject(i) ?: continue
                val plot = plots[i]
                plot.built = item.optBoolean("built", plot.built)
                plot.rent = item.optInt("rent", 450).coerceIn(100, 2000)
                val name = item.optString("name", "")
                if (name.isNotBlank()) {
                    plot.tenant = Tenant(
                        name,
                        item.optString("job", "Pekerja"),
                        item.optInt("budget", 600)
                    )
                } else {
                    plot.tenant = null
                }
            }
        } catch (_: Exception) {
            showMessage("Data simpanan baru diatur ulang.")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val scale = min(width.toFloat() / W, height.toFloat() / H)
        if (scale <= 0f) return true
        val left = (width - W * scale) / 2f
        val top = (height - H * scale) / 2f
        val x = (event.x - left) / scale
        val y = (event.y - top) / scale

        if (selectedPlotId != null) {
            val plot = plots.firstOrNull { it.id == selectedPlotId } ?: return true
            when {
                y in 393f..420f && x in 14f..76f -> {
                    plot.rent = (plot.rent - 50).coerceAtLeast(100)
                    showMessage("Harga sewa diturunkan.")
                    saveGame()
                }
                y in 393f..420f && x in 84f..146f -> {
                    plot.rent = (plot.rent + 50).coerceAtMost(2000)
                    showMessage("Harga sewa dinaikkan.")
                    saveGame()
                }
                y in 427f..458f && x in 14f..116f && plot.tenant != null -> {
                    plot.tenant = null
                    rebuildWalkers()
                    selectedPlotId = null
                    showMessage("Penyewa telah keluar.")
                    saveGame()
                }
                y in 427f..458f && x in 124f..226f -> selectedPlotId = null
                y < 294f -> selectedPlotId = null
            }
            invalidate()
            return true
        }

        if (y in 426f..468f && x in 8f..118f) {
            buildMode = !buildMode
            showMessage(if (buildMode) "Pilih lahan kosong untuk dibangun." else "Mode bangun dibatalkan.")
            invalidate()
            return true
        }
        if (y in 426f..468f && x in 124f..232f) {
            nextDay()
            invalidate()
            return true
        }
        if (x in 8f..232f && y in 92f..365f) {
            val plot = plots.firstOrNull {
                x >= it.x - 5 && x <= it.x + 49 && y >= it.y - 5 && y <= it.y + 52
            }
            if (plot != null) {
                if (buildMode && !plot.built) buildHouse(plot)
                else if (plot.built) openHouse(plot)
                else showMessage("Aktifkan BANGUN untuk membangun di lahan ini.")
            }
            invalidate()
            return true
        }
        return true
    }

    override fun onDetachedFromWindow() {
        saveGame()
        super.onDetachedFromWindow()
    }
}
