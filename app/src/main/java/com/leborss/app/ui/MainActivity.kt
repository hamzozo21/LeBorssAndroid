package com.leborss.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.leborss.app.PlayerApp
import com.leborss.app.data.AppContainer
import com.leborss.app.ui.nav.AppNav
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.theme.LeBorssTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LeBorssTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = LeBorss.colors.bg) {
                    AppNav()
                }
            }
        }
    }
}

@Composable
fun container(): AppContainer =
    (LocalContext.current.applicationContext as PlayerApp).container
