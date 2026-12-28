package com.andydyer.medisc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.andydyer.medisc.ui.MeDiscTheme
import com.andydyer.medisc.ui.Root

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val controller = (application as MeDiscApplication).controller
        setContent { MeDiscTheme { Root(controller) } }
    }
}
