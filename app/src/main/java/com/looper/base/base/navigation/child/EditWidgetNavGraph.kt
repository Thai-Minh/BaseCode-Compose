package com.looper.base.base.navigation.child

import android.net.Uri
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.looper.base.R
import com.looper.base.base.navigation.CropImageInput
import com.looper.base.base.navigation.EditWidgetInput
import com.looper.base.base.navigation.ObserveResult
import com.looper.base.base.navigation.navigateSingle
import com.looper.base.base.navigation.popBackStackSingle
import com.looper.base.screen.edit_widget.EditWidgetScreen
import com.looper.base.screen.edit_widget.EditWidgetViewModel
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.editWidgetNavGraph(navController: NavHostController) {
    composable<EditWidgetInput> {
        val editWidgetViewModel: EditWidgetViewModel = koinViewModel()

        navController.ObserveResult<Uri>(resultKey = CropImageInput.RESULT_KEY) { uri ->
            editWidgetViewModel.addPhoto(uri)
        }

        EditWidgetScreen(
            title = stringResource(R.string.widget_category_image),
            viewModel = editWidgetViewModel,
            onBack = {
                navController.popBackStackSingle<EditWidgetInput>(currentRoute = EditWidgetInput)
            },
            onCropPhoto = { imageUri, ratio ->
                navController.navigateSingle<CropImageInput>(
                    route = CropImageInput(ratio = ratio, imageUri = imageUri.toString())
                )
            }
        )
    }
}
