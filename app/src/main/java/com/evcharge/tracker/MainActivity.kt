package com.evcharge.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evcharge.tracker.ui.navigation.EvChargeNavHost
import com.evcharge.tracker.ui.splash.SplashScreen
import com.evcharge.tracker.ui.theme.EvChargeTrackerTheme
import com.evcharge.tracker.viewmodel.ChargingViewModel
import com.evcharge.tracker.viewmodel.ChargingViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as EvChargeApplication
        val factory = ChargingViewModelFactory(app.repository, app.vehicleRepository)

        setContent {
            EvChargeTrackerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // rememberSaveable: ekran dondurulunca (configuration change) acilis animasyonu tekrar oynamasin.
                    var showIntro by rememberSaveable { mutableStateOf(true) }
                    if (showIntro) {
                        SplashScreen(onFinished = { showIntro = false })
                    } else {
                        val viewModel: ChargingViewModel = viewModel(factory = factory)
                        EvChargeNavHost(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
