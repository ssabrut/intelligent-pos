package com.intelligentpos.app.core.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.intelligentpos.app.feature.brand.ui.BrandScreen
import com.intelligentpos.app.feature.menu.ui.BrandDetailScreen
import com.intelligentpos.app.feature.stock.ui.StockScreen
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object StockRoute

@Serializable
object BrandsRoute

/** The menu ViewModels read [brandId] from their saved state, so keep the property name. */
@Serializable
data class BrandDetailRoute(val brandId: String, val brandName: String)

@Composable
fun PosNavHost() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = HomeRoute) {
        composable<HomeRoute> {
            ManagerHomeScreen(
                onStock = dropUnlessResumed { nav.navigate(StockRoute) },
                onBrands = dropUnlessResumed { nav.navigate(BrandsRoute) },
            )
        }
        composable<StockRoute> {
            StockScreen(onBack = dropUnlessResumed { nav.popBackStack() })
        }
        composable<BrandsRoute> {
            BrandScreen(
                onBack = dropUnlessResumed { nav.popBackStack() },
                onOpen = { brand -> nav.navigate(BrandDetailRoute(brand.id, brand.name)) { launchSingleTop = true } },
            )
        }
        composable<BrandDetailRoute> { entry ->
            BrandDetailScreen(
                brandName = entry.toRoute<BrandDetailRoute>().brandName,
                onBack = dropUnlessResumed { nav.popBackStack() },
            )
        }
    }
}
