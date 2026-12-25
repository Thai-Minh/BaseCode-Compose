package com.looper.base.activities

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.looper.base.base.navigation.SplashInput
import com.looper.base.iap.ui.rememberIapLauncher
import com.looper.base.screen.MyApp
import com.looper.base.ui.theme.BaseCodeComposeTheme
import com.looper.base.utils.tracking_event.data.EntryPoint
import com.looper.wrapper.LooperAds
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    lateinit var navController: NavHostController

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

        LooperAds.gatherConsent(this)

        setContent {
            val controller = rememberNavController()
            this.navController = controller

            BaseCodeComposeTheme {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MyApp(navController = navController)

                    val currentBackStackEntry by controller.currentBackStackEntryAsState()
                    val isSplash = currentBackStackEntry?.destination?.hasRoute<SplashInput>() ?: true

                    val iapLauncher = rememberIapLauncher()
                    val coroutineScope = rememberCoroutineScope()

                    // Test entry only: keep it off the splash so it never covers SplashNoInternet.
                    if (!isSplash) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val result = iapLauncher.launch(
                                        entryPoint = EntryPoint.HomeNavigation,
                                        offerRewardedAdOnClose = true,
                                    )

                                    // Test feedback only. The SDK's entitlement flow remains the source of truth.
                                    Toast.makeText(
                                        this@MainActivity,
                                        "IAP test result: $result",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                        ) {
                            Text("IAP test")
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