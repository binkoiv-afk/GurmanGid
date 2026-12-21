package app.gurmangid

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Скриншоты основных экранов (Robolectric + Roborazzi), сохраняются в build/screens. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class ScreensTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** База рецептов грузится в фоне за заставкой — ждём её. */
    private fun waitReady() = rule.waitUntil(180_000) {
        rule.onAllNodesWithText("Открываю книгу", substring = true).fetchSemanticsNodes().isEmpty()
    }

    private fun shot(name: String) {
        waitReady()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    @Test
    fun mainFlow() {
        shot("01_welcome")
        if (rule.onAllNodesWithText("Позже").fetchSemanticsNodes().isNotEmpty())
            rule.onNodeWithText("Позже").performClick()
        shot("02_home")
        rule.onNode(hasSetTextAction()).performTextInput("бефстроганов")
        rule.onNode(hasSetTextAction()).performImeAction()
        shot("03_search")
        rule.onAllNodesWithText("Бефстроганов").onFirst().performClick()
        shot("04_recipe")
        rule.onNodeWithText("Ложки, стаканы, шт").performClick()
        shot("05_recipe_measures")
        rule.onNodeWithText("История").performClick()
        shot("06_history")
        rule.onAllNodesWithText("Вариации", substring = true).onFirst().performClick()
        shot("07_variations")
    }

    private fun skipWelcome() {
        waitReady()
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Позже").fetchSemanticsNodes().isNotEmpty()) rule.onNodeWithText("Позже").performClick()
    }

    @Test
    fun tabs() {
        shot("09_start")
        skipWelcome()
        rule.onNodeWithText("Каталог").performClick()
        shot("10_catalog")
        rule.onNodeWithText("Где готовить").performClick()
        shot("11_methods")
        rule.onNodeWithText("Холодильник").performClick()
        shot("12_fridge")
        rule.onNodeWithText("Моё").performClick()
        shot("13_my")
        rule.onNodeWithText("Здоровье").performClick()
        shot("14_health")
        rule.onNodeWithText("Меню на день", substring = true).performClick()
        shot("15_menu")
    }

    @Test
    fun knowledge() {
        skipWelcome()
        shot("20_home_tips")
        rule.onNodeWithText("Лайфхаки").performClick()
        shot("21_tips")
        rule.onNodeWithText("🐟 Рыба и морепродукты").performClick()
        shot("22_tips_fish")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("История кухонь").performClick()
        shot("23_history")
        rule.onNodeWithText("Колумбов обмен", substring = true).performScrollTo().performClick()
        shot("24_article")
    }

    @Test
    fun filters() {
        skipWelcome()
        rule.onNodeWithText("Каталог").performClick()
        rule.onNodeWithText("Все рецепты", substring = true).performClick()
        shot("30_all")
        rule.onNodeWithText("Фильтры", substring = true).performClick()
        shot("31_filters")
        rule.onNodeWithText("Больше белка").performClick()
        rule.onNodeWithText("до 30 мин").performClick()
        rule.onNodeWithText("Показать", substring = true).performClick()
        shot("32_filtered")
    }
}
