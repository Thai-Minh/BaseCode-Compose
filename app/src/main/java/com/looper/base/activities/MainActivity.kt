package com.looper.base.activities

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.looper.ads.AppConsentManager
import com.looper.base.R
import com.looper.base.base.navigation.SplashInput
import com.looper.base.base.navigation.WidgetCategoriesInput
import com.looper.base.base.navigation.child.isWidgetGalleryRoute
import com.looper.base.base.navigation.navigateSingle
import com.looper.base.base.ui.BaseActivity
import com.looper.base.iap.ui.MainIAPActivity
import com.looper.base.screen.MyApp
import com.looper.base.ui.theme.BaseCodeComposeTheme

class MainActivity : AppCompatActivity() {

    lateinit var navController: NavHostController

    private val iapLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val purchased = result.resultCode == RESULT_OK &&
            result.data?.getBooleanExtra(BaseActivity.IAP_SUCCESS, false) == true

        // Test feedback only. The SDK's entitlement flow remains the source of truth.
        Toast.makeText(
            this,
            if (purchased) "IAP test: purchase reported (not server-verified)." else "IAP test closed without a new purchase.",
            Toast.LENGTH_SHORT,
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT, // Màu nền
                Color.TRANSPARENT  // Màu biểu tượng
            )
        )

        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
        windowInsetsController.isAppearanceLightStatusBars = false

        AppConsentManager.gatherConsent(this)

        setContent {
            val controller = rememberNavController()
            this.navController = controller

            BaseCodeComposeTheme {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MyApp(navController = navController)

                    // Test entry points, hidden on the splash and inside the widget gallery so they don't cover it.
                    val currentEntry by controller.currentBackStackEntryAsState()
                    val destination = currentEntry?.destination
                    val showTestEntries = destination != null &&
                        !destination.hasRoute<SplashInput>() &&
                        !destination.isWidgetGalleryRoute()

                    if (showTestEntries) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Button(
                                onClick = {
                                    iapLauncher.launch(
                                        Intent(
                                            this@MainActivity,
                                            MainIAPActivity::class.java
                                        )
                                    )
                                },
                            ) {
                                Text("IAP test")
                            }

                            Button(
                                onClick = {
                                    controller.navigateSingle<WidgetCategoriesInput>(
                                        route = WidgetCategoriesInput
                                    )
                                },
                            ) {
                                Text(stringResource(R.string.widget_categories_title))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    BaseCodeComposeTheme {
        Greeting("Android")
    }
}