package com.mirofish.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.mirofish.app.ui.navigation.AppNavGraph
import com.mirofish.app.ui.theme.MiroFishTheme
import com.mirofish.app.viewmodel.MiroFishViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MiroFishTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color    = MaterialTheme.colorScheme.background,
                ) {
                    val navController = rememberNavController()
                    val viewModel: MiroFishViewModel = viewModel()

                    // Start the embedded Flask server the first time this
                    // composable runs; PythonServerManager is idempotent.
                    viewModel.startServer(this@MainActivity)

                    AppNavGraph(navController = navController, viewModel = viewModel)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // PythonServerManager's daemon thread dies with the process,
        // but explicitly signal clean-up when the app is truly closing.
        if (!isChangingConfigurations) {
            com.mirofish.app.python.PythonServerManager.stop()
        }
    }
}
