package com.fichacosto.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val dark = when (vm.themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            FichaTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Root(vm, dark) }
            }
        }
    }
}

@Composable
fun Root(vm: MainViewModel, dark: Boolean) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val activity = LocalContext.current as? ComponentActivity

    // Barras del sistema claras u oscuras según la pantalla visible
    LaunchedEffect(showSplash, dark) {
        if (showSplash) {
            activity?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
        } else {
            activity?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark },
                navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark }
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        TechBackdrop(dark)
        App(vm)
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(tween(700)) + scaleOut(animationSpec = tween(700), targetScale = 1.08f)
        ) {
            WelcomeScreen(onFinished = { showSplash = false })
        }
    }
}

@Composable
fun App(vm: MainViewModel) {
    BackHandler(enabled = vm.currentId != null) { vm.closeCurrent() }
    AnimatedContent(
        targetState = vm.currentId,
        transitionSpec = {
            if (targetState != null && initialState == null) {
                (slideInHorizontally(tween(380), initialOffsetX = { it / 5 }) + fadeIn(tween(380))) togetherWith
                    (slideOutHorizontally(tween(380), targetOffsetX = { -it / 8 }) + fadeOut(tween(250)))
            } else {
                (slideInHorizontally(tween(380), initialOffsetX = { -it / 8 }) + fadeIn(tween(380))) togetherWith
                    (slideOutHorizontally(tween(380), targetOffsetX = { it / 5 }) + fadeOut(tween(250)))
            }
        },
        label = "nav"
    ) { id ->
        val f = vm.fichas.firstOrNull { it.id == id }
        if (f == null) ListScreen(vm)
        else EditorScreen(f, onChange = { vm.update(it) }, onBack = { vm.closeCurrent() })
    }
}
