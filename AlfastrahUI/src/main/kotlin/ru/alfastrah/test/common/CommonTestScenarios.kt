package ru.alfastrah.test.common

import ru.alfastrah.test.TestContext
import ru.alfastrah.test.enums.ProductLanding
import ru.alfastrah.test.extentions.allureStep

// Общие шаги, переиспользуемые клиентскими путями (закрытие баннера cookies, выбор региона и т.п.)
// добавлять сюда как top-level функции — по образцу openMainPage.

fun openMainPage(testContext: TestContext) =
    allureStep("Открываем главную страницу сайта") {
        testContext.mainPage
            .openPage()
            .closeCookieBannerIfShown()
            .checkThePageIsLoaded()
    }

fun openOsagoLanding(testContext: TestContext) =
    allureStep("Открываем лендинг «ОСАГО»") {
        testContext.osagoLandingPage
            .openPage()
            .closeCookieBannerIfShown()
            .checkThePageIsLoaded()
    }

fun openProductLanding(testContext: TestContext, landing: ProductLanding) =
    allureStep("Открываем лендинг «${landing.title}»") {
        testContext.productLandingPage(landing)
            .openPage()
            .closeCookieBannerIfShown()
            .checkThePageIsLoaded()
    }

fun openEosagoLanding(testContext: TestContext) =
    allureStep("Открываем лендинг «Е-ОСАГО»") {
        testContext.eosagoLandingPage
            .openPage()
            .closeCookieBannerIfShown()
            .checkThePageIsLoaded()
    }
