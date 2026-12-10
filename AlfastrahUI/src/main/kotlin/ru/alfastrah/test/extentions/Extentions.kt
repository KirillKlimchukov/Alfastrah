@file:Suppress("unused")

package ru.alfastrah.test.extentions

import com.codeborne.selenide.Selenide
import com.codeborne.selenide.SelenideElement
import com.codeborne.selenide.ex.UIAssertionError
import org.openqa.selenium.Keys
import com.codeborne.selenide.WebDriverRunner
import io.qameta.allure.Allure
import io.qameta.allure.Attachment
import io.qameta.allure.AttachmentOptions
import org.apache.commons.io.FileUtils
import ru.alfastrah.test.logger.Logger
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ThreadLocalRandom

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
    // В Allure 3 у AllureLifecycle нет currentTestCaseOrStep (UUID шага): текущий исполняемый
    // элемент задаётся AllureExternalKey, а его toString() — не уникальный идентификатор.
    // Для уникальных имён скриншотов достаточно случайного UUID.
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
    // Allure.step(name, block) уже помечает шаг как FAILED и закрывает его (stopStep) сам,
    // если block бросает исключение — повторный stopStep() здесь пытался закрыть уже закрытый
    // шаг и падал с "Could not stop step: ... not found" на каждом вложенном allureStep.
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
    val ui = generateSequence(exception) { it.cause }.firstOrNull { it is UIAssertionError } ?: return null
    val text = ui.message ?: return null
    val timeout = Regex("""Timeout:\s*(\S+)""").find(text)?.groupValues?.get(1)
        ?.replace(Regex("""(\d)\s*s$"""), "$1 с") ?: return null
    val firstLine = text.lineSequence().first().trim()
    val reason = Regex("""\(because (.+)\)""").find(text)?.groupValues?.get(1)
        ?: Regex("""Expected:\s*(.+)""").find(text)?.groupValues?.get(1)?.trim()
        ?: firstLine
    return "Сайт не уложился в $timeout: $reason (технически: $firstLine)"
}

@Synchronized
fun fail(exception: Throwable, message: String): Nothing {
    attachScreenshot("failed_screenshot_${ThreadLocalRandom.current().nextInt()}")
    val waitMessage = describeWaitTimeout(exception)
    if (waitMessage != null) throw AssertionError(waitMessage, exception)
    throw AssertionError("$message. Exception: ${exception.message}", exception)
}

// Vue-поля в диалогах редактирования не очищаются штатным setValue (значение дописывается
// к существующему), поэтому выделяем всё содержимое и удаляем его перед вводом.
fun SelenideElement.replaceValue(text: String): SelenideElement {
    sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE)
    return setValue(text)
}
