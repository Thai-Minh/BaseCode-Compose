package com.looper.base.base.navigation.child

import androidx.core.net.toUri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.looper.base.base.navigation.CropImageInput
import com.looper.base.base.navigation.isCurrentBackStack
import com.looper.base.base.navigation.popBackStackSingle
import com.looper.base.base.navigation.sendBackResult
import com.looper.base.screen.crop_image.CropImageScreen

fun NavGraphBuilder.cropImageNavGraph(navController: NavHostController) {
    composable<CropImageInput> { backStackEntry ->
        val input: CropImageInput = backStackEntry.toRoute()

        CropImageScreen(
            ratio = input.ratio,
            imageUri = input.imageUri.toUri(),
            onBack = {
                navController.popBackStackSingle<CropImageInput>(currentRoute = input)
            },
            onDone = { uri ->
                if (navController.isCurrentBackStack<CropImageInput>()) {
                    navController.sendBackResult(result = uri, resultKey = CropImageInput.RESULT_KEY)
                }
            }
        )
    }
}
