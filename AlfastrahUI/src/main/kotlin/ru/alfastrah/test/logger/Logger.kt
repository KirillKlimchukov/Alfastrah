package ru.alfastrah.test.logger

import java.io.BufferedWriter
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

enum class LogLevel {
    DEBUG, INFO, WARN, ERROR
}

@Suppress("unused")
object Logger {
    private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
    private val logEventFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")

    private const val LOG_DIR = "target/log"

    private val lock = ReentrantLock()

    private val currentTestWriter = ThreadLocal<BufferedWriter?>()
    private val currentTestName = ThreadLocal<String?>()
    private val currentTestLogFile = ThreadLocal<File?>()

    init {
        try {
            Files.createDirectories(Paths.get(LOG_DIR))
        } catch (e: Exception) {
            System.err.println("Failed to create logger directory: ${e.message}")
        }

        Runtime.getRuntime().addShutdownHook(Thread {
            finishTestLog()
        })
    }

    private fun createWriter(file: File): BufferedWriter {
        return file.bufferedWriter(Charsets.UTF_8)
    }

    /**
     * Starts a dedicated log file for [testName]. The file is named after the test and the
     * moment it started, e.g. `MyTest_should_login_2026-07-31_10-15-30.log`, and lives directly
     * under `target/log`.
     */
    fun startTestLog(testName: String) {
        lock.withLock {
            closeCurrentWriter()

            val safeTestName = sanitizeFileName(testName)
            val timestamp = LocalDateTime.now().format(fileDateFormatter)
            val file = File("$LOG_DIR/${safeTestName}_$timestamp.log")
            val writer = createWriter(file)

            currentTestName.set(testName)
            currentTestWriter.set(writer)
            currentTestLogFile.set(file)

            val logEntry = formatEntry(LogLevel.INFO, "===== START TEST: $testName =====")
            println(logEntry)
            writeTo(writer, logEntry)
        }
    }

    /**
     * Closes the current test's log file and returns it so the caller can attach it to the
     * test report. Returns `null` if no test log was active on this thread.
     */
    fun finishTestLog(): File? {
        lock.withLock {
            val file = currentTestLogFile.get()
            closeCurrentWriter()
            return file
        }
    }

    private fun closeCurrentWriter() {
        val testName = currentTestName.get()
        val writer = currentTestWriter.get()

        if (writer != null) {
            val logEntry = formatEntry(LogLevel.INFO, "===== END TEST: ${testName ?: "unknown"} =====")
            println(logEntry)
            writeTo(writer, logEntry)

            try {
                writer.close()
            } catch (e: Exception) {
                System.err.println("Failed to close test logger file: ${e.message}")
            }
        }

        currentTestWriter.remove()
        currentTestName.remove()
        currentTestLogFile.remove()
    }

    fun info(message: String) = log(LogLevel.INFO, message)

    fun error(message: String, throwable: Throwable? = null) {
        val fullMessage =
            if (throwable != null) "$message | Exception: ${throwable.stackTraceToString()}" else message

        log(LogLevel.ERROR, fullMessage)
    }

    fun warn(message: String) = log(LogLevel.WARN, message)

    fun debug(message: String) = log(LogLevel.DEBUG, message)

    private fun log(level: LogLevel, message: String) {
        val logEntry = formatEntry(level, message)

        lock.withLock {
            println(logEntry)

            val testWriter = currentTestWriter.get()
            if (testWriter != null) {
                writeTo(testWriter, logEntry)
            }
        }
    }

    private fun formatEntry(level: LogLevel, message: String): String {
        val timestamp = LocalDateTime.now().format(logEventFormatter)
        return "$timestamp ${level.name.padEnd(5)}: $message"
    }

    private fun sanitizeFileName(value: String): String {
        val sanitized = value
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace(Regex("""\s+"""), "_")
        // Limit by bytes, not characters: "_yyyy-MM-dd_HH-mm-ss.log" = 24 bytes, filesystem max = 255 bytes
        val maxBytes = 231
        val bytes = sanitized.toByteArray(Charsets.UTF_8)
        if (bytes.size <= maxBytes) return sanitized
        // Truncate to maxBytes without splitting a multibyte character
        var end = maxBytes
        while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) end--
        return String(bytes, 0, end, Charsets.UTF_8)
    }

    private fun writeTo(writer: BufferedWriter, entry: String) {
        try {
            writer.write(entry)
            writer.newLine()
            writer.flush()
        } catch (e: Exception) {
            System.err.println("Error writing to logger file: ${e.message}")
        }
    }
}
