@file:Suppress("unused")

package ru.alfastrah.test.extentions

import com.codeborne.selenide.Selenide
import com.codeborne.selenide.SelenideElement
import com.codeborne.selenide.WebDriverRunner
import com.codeborne.selenide.ex.ElementNotFound
import com.codeborne.selenide.ex.UIAssertionError
import io.qameta.allure.Allure
import io.qameta.allure.Attachment
import io.qameta.allure.AttachmentOptions
import org.apache.commons.io.FileUtils
import org.openqa.selenium.*
import ru.alfastrah.test.logger.Logger
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ThreadLocalRandom
import kotlin.AssertionError
import kotlin.ByteArray
import kotlin.IndexOutOfBoundsException
import kotlin.NoSuchElementException
import kotlin.Nothing
import kotlin.String
import kotlin.Suppress
import kotlin.Throwable
import kotlin.let

@Synchronized
fun attachScreenshot(name: String = "screenshot") {
    if (WebDriverRunner.hasWebDriverStarted()) {
        try {
            val sanitizedName = name.replace(Regex("[:\\\\/<>|?*\"]"), "_")
            val fileName = Selenide.screenshot(generateUniqueScreenshotName(sanitizedName))
            if (fileName != null) {
                val rawPath = fileName.substringAfterLast("file:")
                val decodedPath = URLDecoder.decode(rawPath, StandardCharsets.UTF_8)
                val file = File(decodedPath)
                Allure.attachment(
                    sanitizedName,
                    "image/png",
                    file.inputStream(),
                    AttachmentOptions.withFileExtension("png")
                )
            } else {
                Logger.info("Screenshot returned null for: $name")
            }
        } catch (e: Throwable) {
            Logger.info("Failed to take screenshot '$name': ${e.message}")
        }
    }
}

@Synchronized
fun getCurrentAllureStep(): String {
    return java.util.UUID.randomUUID().toString()
}

@Synchronized
fun generateUniqueScreenshotName(screenshotName: String): String {
    val stepId = getCurrentAllureStep().substring(0, 8)
        .replace(Regex("[:\\\\/<>|?*\"]"), "_")
    return screenshotName + "_" + stepId
}

@Synchronized
fun getSelenoidVideoLink(remote: String): String {
    return remote.substringBeforeLast('4') + "4/video/${Selenide.sessionId()}.mp4"
}

@Suppress("unused")
fun downloadVideoAndAttachToAllure(url: String) {
    val videoUrl = URI.create(url).toURL()
    val videoFile =
        File(
            System.getProperty("user.dir") +
                    "/target/allure-results/videos/${
                        url.substringAfterLast(
                            '/'
                        ).substringBeforeLast('.')
                    }.mp4"
        )

    try {
        FileUtils.copyURLToFile(videoUrl, videoFile, 5, 5)
        attachVideoToAllure(videoFile)
    } catch (e: Throwable) {
        println("Failed to download and attach the video to Allure: ${e.message}")
    }
}

@Attachment(value = "Video Attachment", type = "video/mp4")
fun attachVideoToAllure(videoFile: File): ByteArray {
    return FileUtils.readFileToByteArray(videoFile)
}

fun <T> allureStep(stepName: String, block: () -> T): T {
    Logger.info("==== ALLURE_STEP: $stepName")
    return Allure.step(stepName, block) as T
}

/**
 * Если причина падения — Selenide не дождался условия за `Configuration.timeout`, превращает
 * техническое «Element not found {By.xpath: ...}» в понятное бизнесу сообщение: что именно сайт
 * не показал и за какое время. Причина берётся из `.because("...")` в проверке; без неё — из текста Selenide.
 * Возвращает `null`, если исключение не про таймаут ожидания.
 */
fun describeWaitTimeout(exception: Throwable): String? {
    val chain = generateSequence(exception) { it.cause }

    chain.firstOrNull { it is UIAssertionError }?.let { ui ->
        val text = ui.message ?: return@let
        val timeout = Regex("""Timeout:\s*(\S+)""").find(text)?.groupValues?.get(1)
            ?.let(::russianDuration) ?: return@let
        val firstLine = text.lineSequence().first().trim()
        val reason = Regex("""\(because (.+?)\)\s*$""", RegexOption.MULTILINE).find(text)?.groupValues?.get(1)
            ?: Regex("""[Bb]ecause:?\s*(.+)""").find(text)?.groupValues?.get(1)?.trim()
            ?: Regex("""Expected:\s*(.+)""").find(text)?.groupValues?.get(1)?.trim()?.let(::russianCondition)
            ?: firstLine
        return "Сайт не уложился в $timeout: $reason (технически: $firstLine)"
    }

    // Явное ожидание Selenium (`Selenide.Wait().until { ... }`): «Expected condition failed: waiting for ...
    // (tried for 15 second(s) with 500 milliseconds interval)».
    chain.firstOrNull { it is TimeoutException }?.let { timeout ->
        val text = timeout.message.orEmpty()
        val seconds = Regex("""tried for (\d+) second""").find(text)?.groupValues?.get(1)
        val limit = seconds?.let { "$it с" } ?: "отведённое время"
        val firstLine = text.lineSequence().first().trim()
        val reason = if (firstLine.any { it in 'А'..'я' }) firstLine else "ожидаемое событие не наступило"
        return "Сайт не уложился в $limit: $reason " +
                "(технически: ${firstLine.take(TECH_LIMIT)})"
    }
    return null
}

private const val TECH_LIMIT = 200

private fun russianDuration(raw: String): String = raw.replace(Regex("""(\d)\s*s$"""), "$1 с")

/** Имена условий Selenide, которые попали в текст без `.because(...)`, — по-русски. */
private fun russianCondition(condition: String): String = when (condition.trim()) {
    "visible" -> "нужный элемент не появился на странице"
    "enabled" -> "нужный элемент остался недоступным"
    "exist" -> "нужный элемент не найден на странице"
    else -> "не выполнено условие «${condition.trim()}»"
}

/**
 * Коротко и по-русски объясняет техническое исключение: в текст ошибки для бизнеса не должны попадать
 * английские сообщения Selenium/JDK вроде «Index: 0».
 */
fun describeCause(exception: Throwable): String {
    val chain = generateSequence(exception) { it.cause }.toList()
    chain.firstOrNull { it is IndexOutOfBoundsException }
        ?.let { return "на странице не нашлось нужного элемента или списка (он пуст)" }
    chain.firstOrNull { it is ElementNotFound }
        ?.let { return "нужный элемент не найден на странице" }
    chain.firstOrNull { it is ElementClickInterceptedException }
        ?.let { return "элемент перекрыт другим (баннер, чат или всплывающее окно)" }
    chain.firstOrNull { it is StaleElementReferenceException }
        ?.let { return "страница перерисовалась во время действия" }
    chain.firstOrNull { it is NoSuchElementException || it is org.openqa.selenium.NoSuchElementException }
        ?.let { return "нужный элемент не найден на странице" }
    chain.firstOrNull { it is WebDriverException && it.message?.contains("net::ERR", ignoreCase = true) == true }
        ?.let { return "страница не открылась из-за сетевой ошибки" }

    // Наши собственные проверки (`check`/`require`/AssertionError) уже пишутся по-русски — оставляем как есть.
    val message = exception.message?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    return when {
        message.isEmpty() -> "техническая ошибка ${exception.javaClass.simpleName}"
        message.any { it in 'А'..'я' || it == 'ё' || it == 'Ё' } -> message.take(TECH_LIMIT)
        else -> "техническая ошибка (${message.take(TECH_LIMIT)})"
    }
}

@Synchronized
fun fail(exception: Throwable, message: String): Nothing {
    attachScreenshot("failed_screenshot_${ThreadLocalRandom.current().nextInt()}")
    val waitMessage = describeWaitTimeout(exception)
    if (waitMessage != null) throw AssertionError(waitMessage, exception)
    throw AssertionError("$message. Причина: ${describeCause(exception)}", exception)
}

// Vue-поля в диалогах редактирования не очищаются штатным setValue (значение дописывается
// к существующему), поэтому выделяем всё содержимое и удаляем его перед вводом.
fun SelenideElement.replaceValue(text: String): SelenideElement {
    sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE)
    return setValue(text)
}
