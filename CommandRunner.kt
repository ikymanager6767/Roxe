package com.roxedagen.optimizer

import android.os.IBinder
import android.os.ParcelFileDescriptor
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class CommandResult(val exitCode: Int, val output: String, val error: String = "")

object CommandRunner {
    fun shizukuAvailable(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) { false }

    fun runShizuku(command: String): CommandResult {
        return try {
            if (!Shizuku.pingBinder()) return CommandResult(-1, "", "Shizuku tidak terhubung")
            val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
            val out = process.inputStream.bufferedReader().use { it.readText() }
            val err = process.errorStream.bufferedReader().use { it.readText() }
            val code = process.waitFor()
            CommandResult(code, out.trim(), err.trim())
        } catch (t: Throwable) {
            CommandResult(-1, "", t.message ?: "Gagal menjalankan perintah")
        }
    }

    fun runRoot(command: String): CommandResult = runLocal("su", "-c", command)
    fun runLocal(vararg command: String): CommandResult = try {
        val p = ProcessBuilder(*command).start()
        val out = p.inputStream.bufferedReader().use { it.readText() }
        val err = p.errorStream.bufferedReader().use { it.readText() }
        val done = p.waitFor(8, TimeUnit.SECONDS)
        if (!done) { p.destroyForcibly(); CommandResult(124, out, "Timeout") }
        else CommandResult(p.exitValue(), out.trim(), err.trim())
    } catch (t: Throwable) { CommandResult(-1, "", t.message ?: "Error") }
}
