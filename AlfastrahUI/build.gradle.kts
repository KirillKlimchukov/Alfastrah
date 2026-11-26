
plugins {
    kotlin("jvm") version "2.4.21"
    id("io.qameta.allure") version "4.3.0"
    id("org.gradle.test-retry") version "1.6.6"
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(25)
}

// Конфигурация плагина Allure
allure {
    version.set("2.46.1")
    adapter {
        autoconfigure.set(false)
    }
}

dependencies {
    // JUnit 5
    implementation("org.junit.jupiter:junit-jupiter:6.1.3")
    implementation("org.junit.jupiter:junit-jupiter-api:6.1.3")

    // Selenide
    implementation("com.codeborne:selenide:7.19.1")
    implementation("com.codeborne:selenide-proxy:7.19.1")

    // Allure
    testImplementation("io.qameta.allure:allure-junit-platform:3.1.1")
    implementation("io.qameta.allure:allure-selenide:3.1.1")
    implementation("io.qameta.allure:allure-commandline:2.46.1")

    // AspectJ (обязателен для @Step, @Attachment).
    testRuntimeOnly("org.aspectj:aspectjweaver:1.9.27")

    // WebDriverManager
    implementation("io.github.bonigarcia:webdrivermanager:6.4.0")

    implementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
    // AspectJ агент для @Step/@Attachment
    jvmArgs(
        "-javaagent:${
            configurations.testRuntimeClasspath.get().find {
                it.name.contains("aspectjweaver")
            }
        }"
    )
    retry {
        failOnPassedAfterRetry.set(false)
        maxRetries.set(project.findProperty("maxRetries")?.toString()?.toInt() ?: 0)
        maxFailures.set(5)
    }

    systemProperty("test.isRemote", System.getProperty("test.isRemote") ?: "")
    systemProperty("test.env", System.getProperty("test.env") ?: "")
    systemProperty("test.device", System.getProperty("test.device") ?: "")
    systemProperty("test.blockHosts", System.getProperty("test.blockHosts") ?: "")
    systemProperty("test.selenoidHost", System.getProperty("test.selenoidHost") ?: "")
}