package com.echo.accessibility

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.echo.accessibility.ui.EchoApp
import com.echo.accessibility.ui.EchoTheme
import com.echo.accessibility.ui.EchoViewModel

class MainActivity : ComponentActivity() {
    private val model: EchoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            EchoTheme {
                EchoApp(model)
            }
        }
    }
}
