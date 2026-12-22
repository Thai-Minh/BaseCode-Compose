package com.looper.base.screen.dialog.child

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.ui.theme.Color0A0A0A
import com.looper.base.ui.theme.ColorF4F4F4
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickableWhiteColor

@Composable
fun ColorPickerDialog(
    initialColor: Color,
    onDismiss: (Color?) -> Unit
) {
    val controller = rememberColorPickerController()

    Dialog(onDismissRequest = { onDismiss(null) }) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(ColorF4F4F4)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResourceCustom(R.string.choose_background),
                style = Typography.titleMedium.copy(
                    color = Color0A0A0A,
                    fontSize = 16.sp,
                    fontWeight = W600
                ),
                textAlign = TextAlign.Center
            )

            HsvColorPicker(
                modifier = Modifier
                    .padding(top = 16.dp, bottom = 24.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f),
                controller = controller,
                initialColor = initialColor
            )

            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color0A0A0A)
                    .clickableWhiteColor(onClick = { onDismiss(controller.selectedColor.value) })
                    .padding(16.dp),
                text = stringResourceCustom(R.string.apply),
                style = Typography.titleMedium.copy(
                    color = ColorFFFFFF,
                    fontSize = 16.sp,
                    fontWeight = W500
                ),
                textAlign = TextAlign.Center
            )

            Text(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable(onClick = { onDismiss(null) })
                    .padding(16.dp),
                text = stringResourceCustom(R.string.cancel),
                style = Typography.titleMedium.copy(
                    color = Color0A0A0A,
                    fontSize = 16.sp,
                    fontWeight = W500
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
