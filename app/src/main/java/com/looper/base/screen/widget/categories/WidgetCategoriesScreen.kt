package com.looper.base.screen.widget.categories

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.looper.base.R
import com.looper.base.screen.widget.WidgetTopBar
import com.looper.base.ui.theme.BaseCodeComposeTheme
import com.looper.base.widget.core.WidgetCategory
import com.looper.base.widget.core.WidgetRegistry

@Composable
fun WidgetCategoriesScreen(
    onBack: () -> Unit,
    onCategoryClick: (WidgetCategory) -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            WidgetTopBar(title = stringResource(R.string.widget_categories_title), onBack = onBack)
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
        ) {
            items(items = WidgetCategory.entries, key = { it.name }) { category ->
                val isAvailable = WidgetRegistry.isAvailable(category)
                CategoryRow(
                    title = stringResource(category.titleRes),
                    isAvailable = isAvailable,
                    onClick = {
                        if (isAvailable) {
                            onCategoryClick(category)
                        } else {
                            Toast.makeText(context, R.string.widget_coming_soon, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun CategoryRow(
    title: String,
    isAvailable: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(
                text = title,
                color = if (isAvailable) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        trailingContent = {
            if (isAvailable) {
                Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null)
            } else {
                Text(
                    text = stringResource(R.string.widget_coming_soon),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Preview(showBackground = true)
@Composable
private fun WidgetCategoriesScreenPreview() {
    BaseCodeComposeTheme {
        WidgetCategoriesScreen(onBack = {}, onCategoryClick = {})
    }
}
