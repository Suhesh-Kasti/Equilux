package com.equilux.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

internal const val APP_PACKAGE = "com.equilux.app"

internal fun MacrobenchmarkScope.waitForText(
    text: String,
    timeoutMs: Long = 5_000,
) {
    val found = device.wait(Until.hasObject(By.text(text)), timeoutMs)
    check(found) { "Timed out waiting for text: $text" }
}

internal fun MacrobenchmarkScope.waitForDesc(
    desc: String,
    timeoutMs: Long = 5_000,
) {
    val found = device.wait(Until.hasObject(By.desc(desc)), timeoutMs)
    check(found) { "Timed out waiting for description: $desc" }
}

internal fun MacrobenchmarkScope.clickText(
    text: String,
    timeoutMs: Long = 5_000,
) {
    val node = device.wait(Until.findObject(By.text(text)), timeoutMs)
    checkNotNull(node) { "Missing text node: $text" }.click()
}

internal fun MacrobenchmarkScope.clickDesc(
    desc: String,
    timeoutMs: Long = 5_000,
) {
    val node = device.wait(Until.findObject(By.desc(desc)), timeoutMs)
    checkNotNull(node) { "Missing description node: $desc" }.click()
}

internal fun MacrobenchmarkScope.launchToToday(timeoutMs: Long = 8_000) {
    repeat(2) {
        pressHome()
        startActivityAndWait()
        if (device.wait(Until.hasObject(By.text("Train")), timeoutMs)) return
    }
    error("App did not reach the main shell")
}

internal fun MacrobenchmarkScope.openQuickLog() {
    clickDesc("Quick log")
    waitForText("Manual")
}

internal fun MacrobenchmarkScope.closeQuickLog() {
    pressBack()
    val closed = device.wait(Until.gone(By.text("Manual")), 3_000)
    check(closed) { "Quick log sheet did not close" }
}

internal fun MacrobenchmarkScope.openSettings() {
    repeat(4) {
        if (device.hasObject(By.text("Appearance"))) return
        val node = device.wait(Until.findObject(By.desc("Settings")), 2_000)
        if (node != null) {
            node.click()
            if (device.wait(Until.hasObject(By.text("Appearance")), 1_500)) return
        }
    }
    error("Settings screen did not open")
}

internal fun MacrobenchmarkScope.backFromSettings() {
    clickDesc("Back")
    waitForText("Today")
}

internal fun MacrobenchmarkScope.scrollUntilText(
    text: String,
    maxSwipes: Int = 5,
) {
    val selector = By.text(text)
    repeat(maxSwipes) {
        if (device.hasObject(selector)) return
        val width = device.displayWidth
        val height = device.displayHeight
        device.swipe(width / 2, height * 3 / 4, width / 2, height / 4, 20)
    }
    waitForText(text)
}

internal fun MacrobenchmarkScope.swipeUpDown() {
    val width = device.displayWidth
    val height = device.displayHeight
    val x = width / 2
    val top = height * 42 / 100
    val bottom = height * 62 / 100
    device.swipe(x, bottom, x, top, 20)
    device.swipe(x, top, x, bottom, 20)
}

internal fun MacrobenchmarkScope.scrollTodayToTop() {
    val selector = By.desc("Settings")
    val width = device.displayWidth
    val height = device.displayHeight
    repeat(3) {
        val node = device.findObject(selector)
        if (node != null && node.visibleBounds.top >= 120) return
        device.swipe(width / 2, height / 4, width / 2, height * 3 / 4, 20)
        device.waitForIdle(250)
    }
    waitForDesc("Settings")
}

internal fun MacrobenchmarkScope.enableLiquidStyle() {
    launchToToday()
    scrollTodayToTop()
    openSettings()
    scrollUntilText("Liquid")
    clickText("Liquid")
    device.waitForIdle(300)
    pressBack()
    waitForText("Today")
}

internal fun MacrobenchmarkScope.launchToTodayAndSettle() {
    launchToToday()
    Thread.sleep(1_000)
}
