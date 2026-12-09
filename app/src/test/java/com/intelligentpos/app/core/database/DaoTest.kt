package com.intelligentpos.app.core.database

import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.intelligentpos.app.core.model.StockUnit
import com.intelligentpos.app.feature.brand.data.BrandEntity
import com.intelligentpos.app.feature.menu.data.MenuItemEntity
import com.intelligentpos.app.feature.menu.data.MenuRecipeLineEntity
import com.intelligentpos.app.feature.stock.data.StockItemEntity
import com.intelligentpos.app.feature.stock.domain.StockType
import com.intelligentpos.app.testDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaoTest {
    private val db = testDatabase(ApplicationProvider.getApplicationContext())
    private val sugar = StockItemEntity("s1", "Gula", StockType.RAW, StockUnit.G, null)

    @After
    fun close() = db.close()

    @Test
    fun archivedBrandsAreHidden() = runTest {
        db.brandDao().insert(BrandEntity("b1", "Kopi"))
        db.brandDao().insert(BrandEntity("b2", "Ayam", archived = true))

        assertEquals(listOf("Kopi"), db.brandDao().observeActive().first().map { it.name })
    }

    @Test
    fun namesAreUniqueIgnoringCase() = runTest {
        db.stockDao().insert(sugar)

        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { db.stockDao().insert(sugar.copy(id = "s2", name = "GULA")) }
        }
        assertEquals("s1", db.stockDao().findByName("gula")?.id)
    }

    @Test
    fun recipeLineNeedsExistingStockItem() = runTest {
        db.brandDao().insert(BrandEntity("b1", "Kopi"))
        db.menuDao().insertItem(MenuItemEntity("m1", "b1", "Es Kopi"))

        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking {
                db.menuDao().insertRecipe(listOf(MenuRecipeLineEntity("m1", "missing", 1)))
            }
        }
    }

    @Test
    fun usagesIgnoresArchivedBrands() = runTest {
        db.stockDao().insert(sugar)
        db.brandDao().insert(BrandEntity("b1", "Kopi"))
        db.menuDao().insertItem(MenuItemEntity("m1", "b1", "Es Kopi"))
        db.menuDao().insertRecipe(listOf(MenuRecipeLineEntity("m1", "s1", 1)))

        assertEquals(listOf("Es Kopi"), db.stockDao().usages("s1"))

        db.brandDao().update(BrandEntity("b1", "Kopi", archived = true))
        assertEquals(emptyList<String>(), db.stockDao().usages("s1"))
    }
}
