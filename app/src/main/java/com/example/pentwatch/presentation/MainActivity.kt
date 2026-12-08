/* While this template provides a good starting point for using Wear Compose, you can always
 * take a look at https://github.com/android/wear-os-samples/tree/main/ComposeStarter to find the
 * most up to date changes to the libraries and their usages.
 */

package com.example.pentwatch.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.example.pentwatch.R
import com.example.pentwatch.presentation.nmap.NmapScreen
import com.example.pentwatch.presentation.theme.PentWatchTheme
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WearApp()
        }
    }
}

// App routes
private object Routes {
    const val SPLASH = "splash"
    const val MENU = "menu"
    const val Nmap = "nmap_scan"
    const val SEARCHSPLOIT = "searchsploit"
    const val HID = "hid"
    const val NFC = "nfc"
}

// Simple model for each menu entry
private data class MenuItem(
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
)

private val menuItems = listOf(
    MenuItem(
        title = "Nmap Scan",
        subtitle = "Nmap network scan",
        route = Routes.Nmap,
        icon = Icons.Filled.Wifi,
    ),
    MenuItem(
        title = "Searchsploit",
        subtitle = "Local exploit search",
        route = Routes.SEARCHSPLOIT,
        icon = Icons.Filled.Search,
    ),
    MenuItem(
        title = "HID",
        subtitle = "Remote controller via web server",
        route = Routes.HID,
        icon = Icons.Filled.SettingsRemote,
    ),
    MenuItem(
        title = "NFC",
        subtitle = "Read/write NFC",
        route = Routes.NFC,
        icon = Icons.Filled.Nfc,
    ),
)

@Composable
fun WearApp() {
    PentWatchTheme {
        val navController = rememberSwipeDismissableNavController()

        AppScaffold {
            SwipeDismissableNavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Routes.MENU) {
                                // Remove splash from the back stack so swipe-back
                                // from the menu doesn't return to it.
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }
                composable(Routes.MENU) {
                    MainMenuScreen(
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
                composable(Routes.Nmap) {
                    NmapScreen()
                }
                composable(Routes.SEARCHSPLOIT) {
                    PlaceholderScreen(title = "Searchsploit", subtitle = "Exploit search · coming soon")
                }
                composable(Routes.HID) {
                    PlaceholderScreen(title = "HID", subtitle = "Remote web server · coming soon")
                }
                composable(Routes.NFC) {
                    PlaceholderScreen(title = "NFC", subtitle = "Read/write · coming soon")
                }
            }
        }
    }
}

@Composable
private fun SplashScreen(onFinished: () -> Unit) {
    // Entrance animation state
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }
    // Glitch effect state
    val glitchOffsetX = remember { Animatable(0f) }
    val glitchAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Fade + scale in
        launch { alpha.animateTo(1f, animationSpec = tween(durationMillis = 400)) }
        scale.animateTo(1f, animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing))

        // Hold the logo on screen
        delay(900)

        // Glitch: rapid random horizontal jitter
        repeat(8) {
            glitchOffsetX.animateTo(
                targetValue = Random.nextInt(-14, 14).toFloat(),
                animationSpec = tween(durationMillis = 35),
            )
        }
        glitchOffsetX.animateTo(0f, animationSpec = tween(durationMillis = 30))

        // Glitch: quick flicker
        repeat(3) {
            glitchAlpha.animateTo(0.15f, animationSpec = tween(durationMillis = 30))
            glitchAlpha.animateTo(1f, animationSpec = tween(durationMillis = 30))
        }

        // Fade out before handing off to the menu
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 250))

        onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_icon),
            contentDescription = "PentWatch logo",
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value * glitchAlpha.value
                    translationX = glitchOffsetX.value
                },
        )
    }
}

@Composable
private fun MainMenuScreen(
    onNavigate: (String) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "PentWatch")
                }
            }
            items(menuItems.size) { index ->
                val item = menuItems[index]
                MenuCircleButton(
                    item = item,
                    onClick = { onNavigate(item.route) },
                )
            }
        }
    }
}

@Composable
private fun MenuCircleButton(
    item: MenuItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilledIconButton(
            onClick = onClick,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = item.title)
    }
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String) {
    ScreenScaffold {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = title)
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun DefaultPreview() {
    WearApp()
}