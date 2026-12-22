package com.looper.base.base.navigation

import kotlinx.serialization.Serializable


@Serializable
object SplashInput

@Serializable
data class LanguageInput(
    val openFrom: String
)

@Serializable
object OnBoardingInput

@Serializable
object MainInput

@Serializable
object WidgetCategoriesInput

@Serializable
data class WidgetCategoryDetailInput(
    val categoryKey: String
)

@Serializable
object WorldClockCitiesInput

@Serializable
object WeatherLocationInput

/** Image widget editor. */
@Serializable
object EditWidgetInput

/** Crops [imageUri] to [ratio] (width / height); the cropped file Uri comes back under [RESULT_KEY]. */
@Serializable
data class CropImageInput(
    val ratio: Float,
    val imageUri: String
) {
    companion object {
        const val RESULT_KEY = "crop_image_result"
    }
}