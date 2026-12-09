package com.intelligentpos.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.intelligentpos.app.core.database.PosDatabase
import com.intelligentpos.app.core.model.Platform
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource

@HiltAndroidTest
class SetupFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule(order = 0)
    val cleanDatabase = object : ExternalResource() {
        override fun before() {
            context.deleteDatabase(TEST_DATABASE)
        }
    }

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createEmptyComposeRule()

    private fun waitFor(matcher: SemanticsMatcher) =
        compose.waitUntil(10_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(text: String) {
        val matcher = hasText(text) and hasClickAction()
        waitFor(matcher)
        compose.onNode(matcher).performClick()
    }

    /** Buttons inside the scrolling form. */
    private fun tapInForm(text: String) {
        val matcher = hasText(text) and hasClickAction()
        waitFor(matcher)
        compose.onNode(matcher).performScrollTo().performClick()
    }

    private fun type(label: String, value: String) {
        val matcher = hasText(label) and hasSetTextAction()
        waitFor(matcher)
        compose.onNode(matcher).performScrollTo().performTextClearance()
        compose.onNode(matcher).performTextInput(value)
    }

    private fun pickIngredient(name: String, qty: String) {
        tapInForm("+ Tambah bahan")
        val inDialog = hasText(name) and hasClickAction() and hasAnyAncestor(isDialog())
        waitFor(inDialog)
        compose.onNode(inDialog).performClick()
        type("Jumlah", qty)
    }

    private fun saveAndExpect(text: String) {
        tap("Simpan")
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Simpan")).fetchSemanticsNodes().isEmpty()
        }
        waitFor(hasText(text))
    }

    @Test
    fun managerSetsUpAMenuAndItSurvivesRelaunch() {
        val first = ActivityScenario.launch(MainActivity::class.java)

        tap("Bahan & Prep")
        tap("+ Bahan baku")
        type("Nama", "Gula")
        saveAndExpect("Gula")

        tap("Prep")
        tap("+ Prep")
        type("Nama", "Sirup")
        tapInForm("ml")
        type("Hasil satu kali buat", "1000")
        pickIngredient("Gula", "500")
        saveAndExpect("Sirup")
        tap("‹ Kembali")

        tap("Merek & Menu")
        tap("+ Merek")
        type("Nama", "Kopi")
        saveAndExpect("Kopi")
        tap("Kopi")

        tap("Opsi")
        tap("+ Grup opsi")
        type("Nama", "Level gula")
        tapInForm("+ Pilihan")
        type("Nama pilihan", "Kurang manis")
        pickIngredient("Sirup", "5")
        tapInForm("Tambah")
        saveAndExpect("Level gula")

        tap("Menu")
        tap("+ Menu")
        type("Nama", "Es Kopi")
        type("GoFood", "18000")
        pickIngredient("Sirup", "20")
        tapInForm("Level gula (Kurang manis)")
        saveAndExpect("GoFood Rp18.000")

        first.close()
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Merek & Menu")
            tap("Kopi")
            waitFor(hasText("Es Kopi"))
        }
        assertStoredOnDisk()
    }

    /** Reads through a second connection, so this is what is really in the file. */
    private fun assertStoredOnDisk() = runBlocking {
        val db = Room.databaseBuilder(context, PosDatabase::class.java, TEST_DATABASE).build()
        try {
            val brand = db.brandDao().observeActive().first().single()
            val item = db.menuDao().observeItems(brand.id).first().single()
            val group = db.menuDao().observeGroups(brand.id).first().single()
            assertEquals(listOf(Platform.GOFOOD to 18_000L), item.prices.map { it.platform to it.price })
            assertEquals(listOf(20_000L), item.recipe.map { it.qtyMilli })
            assertEquals(listOf(group.group.id), item.groups.map { it.id })
            assertEquals(listOf(-5_000L), group.options.single().recipe.map { it.qtyDeltaMilli })
            assertEquals(2, db.stockDao().observeActive().first().size)
        } finally {
            db.close()
        }
    }
}
