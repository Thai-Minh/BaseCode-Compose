package com.looper.base.base.navigation.child

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.looper.base.base.navigation.CropImageInput
import com.looper.base.base.navigation.EditWidgetInput
import com.looper.base.base.navigation.WidgetCategoriesInput
import com.looper.base.base.navigation.WidgetCategoryDetailInput
import com.looper.base.base.navigation.WeatherLocationInput
import com.looper.base.base.navigation.WorldClockCitiesInput
import com.looper.base.base.navigation.navigateSingle
import com.looper.base.base.navigation.popBackStackSingle
import com.looper.base.screen.widget.categories.WidgetCategoriesScreen
import com.looper.base.screen.widget.detail.WidgetCategoryDetailScreen
import com.looper.base.screen.widget.weather.WeatherLocationScreen
import com.looper.base.screen.widget.worldclock.WorldClockCitiesScreen
import com.looper.base.widget.core.WidgetCategory

fun NavGraphBuilder.widgetNavGraph(navController: NavHostController) {
    composable<WidgetCategoriesInput> {
        WidgetCategoriesScreen(
            onBack = {
                navController.popBackStackSingle<WidgetCategoriesInput>(currentRoute = WidgetCategoriesInput)
            },
            onCategoryClick = { category ->
                if (category == WidgetCategory.Image) {
                    // Image widgets are configured (photos, size, background) in their own editor.
                    navController.navigateSingle<EditWidgetInput>(route = EditWidgetInput)
                } else {
                    navController.navigateSingle<WidgetCategoryDetailInput>(
                        route = WidgetCategoryDetailInput(categoryKey = category.name),
                    )
                }
            },
        )
    }

    composable<WidgetCategoryDetailInput> { backStackEntry ->
        WidgetCategoryDetailScreen(
            onBack = {
                navController.popBackStackSingle<WidgetCategoryDetailInput>(
                    currentRoute = backStackEntry.toRoute<WidgetCategoryDetailInput>(),
                )
            },
            onEditWorldClockCities = {
                navController.navigateSingle<WorldClockCitiesInput>(route = WorldClockCitiesInput)
            },
            onSearchWeatherLocation = {
                navController.navigateSingle<WeatherLocationInput>(route = WeatherLocationInput)
            },
        )
    }

    composable<WeatherLocationInput> {
        WeatherLocationScreen(
            onBack = {
                navController.popBackStackSingle<WeatherLocationInput>(currentRoute = WeatherLocationInput)
            },
        )
    }

    composable<WorldClockCitiesInput> {
        WorldClockCitiesScreen(
            onBack = {
                navController.popBackStackSingle<WorldClockCitiesInput>(currentRoute = WorldClockCitiesInput)
            },
        )
    }
}

/** True for the screens of the widget gallery flow. */
fun NavDestination.isWidgetGalleryRoute(): Boolean =
    hasRoute<WidgetCategoriesInput>() ||
        hasRoute<WidgetCategoryDetailInput>() ||
        hasRoute<WorldClockCitiesInput>() ||
        hasRoute<WeatherLocationInput>() ||
        hasRoute<EditWidgetInput>() ||
        hasRoute<CropImageInput>()
