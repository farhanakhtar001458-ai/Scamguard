package com.kavachcall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.kavachcall.ui.navigation.AppNavHost
import com.kavachcall.ui.navigation.Routes
import com.kavachcall.ui.screens.RealityCheckDialog
import com.kavachcall.ui.theme.KavachCallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KavachCallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    KavachCallRoot()
                }
            }
        }
    }
}

@Composable
private fun KavachCallRoot() {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    val reality by app.detectionStore.realityCheck.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        AppNavHost()
        // Reality Check overlay is global: it can be triggered from any screen.
        reality?.let { result ->
            RealityCheckDialog(
                result = result,
                onDismiss = { app.detectionStore.dismissRealityCheck() },
            )
        }
    }
}
