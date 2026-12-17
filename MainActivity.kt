package com.roxedagen.optimizer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var log: TextView
    private val requestCode = 4101
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == requestCode) refreshStatus()
    }
    private var useRoot = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        buildUi()
        refreshStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20)
            setBackgroundColor(0xFF101827.toInt())
        }
        scroll.addView(root)
        setContentView(scroll)

        root.addView(TextView(this).apply {
            text = "ROXE DAGEN"
            textSize = 28f; setTextColor(0xFFFFFFFF.toInt()); gravity = Gravity.CENTER
            setPadding(8)
        })
        root.addView(TextView(this).apply {
            text = "NATIVE SYSTEM CONTROL • ANDROID 10+"
            textSize = 11f; setTextColor(0xFF60A5FA.toInt()); gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            textSize = 14f; setTextColor(0xFFE5E7EB.toInt()); setPadding(12)
        }
        root.addView(status)
        addButton(root, "Minta izin Shizuku") { requestShizuku() }
        addButton(root, "Buka pengaturan Shizuku") {
            openUrl("https://github.com/RikkaApps/Shizuku")
        }
        addButton(root, "Periksa akses Root") {
            val r = CommandRunner.runRoot("id")
            showResult("Root", r)
        }
        addButton(root, "Mode akses: Shizuku / Root") {
            AlertDialog.Builder(this).setTitle("Metode eksekusi")
                .setItems(arrayOf("Shizuku (disarankan)", "Root (butuh perangkat root)")) { _, which ->
                    useRoot = which == 1
                    refreshStatus()
                }.show()
        }
        section(root, "LAYAR & REFRESH RATE")
        addButton(root, "Baca refresh rate layar") { execute("dumpsys display | grep -i -E 'refreshRate|fps'") }
        addButton(root, "Pilih refresh rate 30 / 60 / 90 / 120 Hz") {
            chooseRate()
        }
        addButton(root, "Animasi lebih cepat (0.5x)") {
            applySetting("global", "window_animation_scale", "0.5")
            applySetting("global", "transition_animation_scale", "0.5")
            applySetting("global", "animator_duration_scale", "0.5")
        }
        addButton(root, "Pulihkan skala animasi (1x)") {
            applySetting("global", "window_animation_scale", "1")
            applySetting("global", "transition_animation_scale", "1")
            applySetting("global", "animator_duration_scale", "1")
        }
        addButton(root, "Buka pengaturan layar") { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }

        section(root, "PERFORMA")
        addButton(root, "Buka opsi pengembang") { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
        addButton(root, "Hentikan aplikasi (pilih paket)") { promptPackage("am force-stop") }
        addButton(root, "Lihat proses / memori") { execute("dumpsys meminfo") }
        addButton(root, "Freeze aplikasi (nonaktifkan paket)") {
            promptPackage("pm disable-user --user 0")
        }
        addButton(root, "Aktifkan kembali aplikasi") { promptPackage("pm enable") }

        section(root, "GRAFIS")
        addButton(root, "Periksa driver grafis") { execute("getprop ro.hardware.egl; getprop ro.opengles.version; dumpsys SurfaceFlinger") }
        addButton(root, "Paksa MSAA 4x (opsi pengembang)") {
            AlertDialog.Builder(this).setMessage("Fitur MSAA bergantung GPU, game, dan versi Android. Buka Developer Options untuk opsi yang tersedia.")
                .setPositiveButton("Buka") { _, _ -> startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                .setNegativeButton("Batal", null).show()
        }
        addButton(root, "Buka pengaturan grafis") { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }

        section(root, "SENTUHAN")
        addButton(root, "Touch Test") { touchTest() }
        addButton(root, "Atur kecepatan pointer") {
            AlertDialog.Builder(this).setMessage("Pengaturan kecepatan pointer tersedia melalui Settings perangkat.")
                .setPositiveButton("Buka") { _, _ -> startActivity(Intent(Settings.ACTION_SETTINGS)) }
                .setNegativeButton("Batal", null).show()
        }

        section(root, "SISTEM")
        addButton(root, "Jangan Ganggu") {
            try {
                val nm = getSystemService(android.app.NotificationManager::class.java)
                if (!nm.isNotificationPolicyAccessGranted) {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                } else {
                    nm.setInterruptionFilter(android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    toast("Mode Jangan Ganggu diaktifkan")
                }
            } catch (t: Throwable) { toast(t.message ?: "Tidak didukung") }
        }
        addButton(root, "Buka pengaturan aplikasi") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }

        section(root, "HASIL PERINTAH")
        log = TextView(this).apply {
            text = "Belum ada perintah."
            textSize = 12f; setTextColor(0xFFD1D5DB.toInt()); setPadding(12)
        }
        root.addView(log)
        root.addView(TextView(this).apply {
            text = "Catatan: beberapa kontrol tidak tersedia di semua perangkat. Perintah sistem hanya dijalankan setelah akses Shizuku/Root sah diberikan. Hindari menonaktifkan paket sistem."
            textSize = 11f; setTextColor(0xFF9CA3AF.toInt()); setPadding(12)
        })
    }

    private fun section(parent: LinearLayout, name: String) {
        parent.addView(TextView(this).apply {
            text = name; textSize = 15f; setTextColor(0xFF60A5FA.toInt())
            setPadding(8, 24, 8, 8)
        })
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        parent.addView(Button(this).apply {
            text = label; isAllCaps = false
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = 6
            }
        })
    }

    private fun requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                toast("Jalankan Shizuku terlebih dahulu")
                openUrl("https://github.com/RikkaApps/Shizuku")
                return
            }
            if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                toast("Izin Shizuku sudah diberikan")
            } else Shizuku.requestPermission(requestCode)
        } catch (t: Throwable) { toast(t.message ?: "Shizuku belum siap") }
    }

    private fun refreshStatus() {
        val connected = CommandRunner.shizukuAvailable()
        val granted = try { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }
        status.text = "Shizuku: ${if (connected) "TERHUBUNG" else "TIDAK TERHUBUNG"}\nIzin: ${if (granted) "DISETUJUI" else "BELUM DIBERIKAN"}\nMode eksekusi: ${if (useRoot) "ROOT" else "SHIZUKU"}"
    }

    private fun execute(command: String) {
        if (!useRoot && (!CommandRunner.shizukuAvailable() ||
            Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED)) {
            toast("Hubungkan Shizuku dan berikan izin terlebih dahulu"); return
        }
        val result = if (useRoot) CommandRunner.runRoot(command) else CommandRunner.runShizuku(command)
        showResult(command, result)
    }

    private fun showResult(title: String, result: CommandResult) {
        log.text = "$title\nExit: ${result.exitCode}\n${result.output}\n${result.error}"
    }

    private fun applySetting(namespace: String, key: String, value: String) {
        execute("settings put $namespace $key $value")
    }

    private fun chooseRate() {
        val rates = arrayOf("30 Hz", "60 Hz", "90 Hz", "120 Hz")
        AlertDialog.Builder(this).setTitle("Pilih refresh rate")
            .setItems(rates) { _, which ->
                val rate = arrayOf(30, 60, 90, 120)[which]
                execute("settings put system peak_refresh_rate $rate.0; settings put system min_refresh_rate $rate.0")
                toast("Perintah dikirim; panel/ROM mungkin mengabaikan nilai yang tidak didukung.")
            }.show()
    }

    private fun promptPackage(prefix: String) {
        val input = EditText(this).apply { hint = "contoh: com.example.game" }
        AlertDialog.Builder(this).setTitle("Nama paket aplikasi").setView(input)
            .setPositiveButton("Jalankan") { _, _ ->
                val pkg = input.text.toString().trim()
                if (!pkg.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))) {
                    toast("Nama paket tidak valid"); return@setPositiveButton
                }
                if (prefix.startsWith("pm disable")) {
                    AlertDialog.Builder(this).setMessage("Menonaktifkan paket dapat merusak fungsi aplikasi. Lanjutkan hanya untuk aplikasi yang kamu pahami.")
                        .setPositiveButton("Lanjut") { _, _ -> execute("$prefix $pkg") }
                        .setNegativeButton("Batal", null).show()
                } else execute("$prefix $pkg")
            }.setNegativeButton("Batal", null).show()
    }

    private fun touchTest() {
        val v = TextView(this).apply {
            text = "Sentuh dan geser area ini untuk menguji layar.\n\nKembali untuk keluar."
            textSize = 20f; gravity = Gravity.CENTER; setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF1D4ED8.toInt())
        }
        setContentView(v)
        v.setOnTouchListener { view, event ->
            v.text = "Touch Test\nX: ${event.x.toInt()}  Y: ${event.y.toInt()}\nAction: ${event.action}"
            true
        }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Throwable) {}
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
