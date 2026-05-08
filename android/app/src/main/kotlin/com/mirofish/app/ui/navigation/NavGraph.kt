package com.mirofish.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.mirofish.app.ui.components.StepIndicator
import com.mirofish.app.ui.screens.*
import com.mirofish.app.viewmodel.MiroFishViewModel

object Routes {
    const val HOME     = "home"
    const val WORKFLOW = "workflow"
    const val SETTINGS = "settings"
}

private val STEP_LABELS = listOf("Graph", "Env", "Simulate", "Report", "Interview")

@Composable
fun AppNavGraph(navController: NavHostController, viewModel: MiroFishViewModel) {
    NavHost(navController = navController, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                viewModel          = viewModel,
                onNavigateToWorkflow = { navController.navigate(Routes.WORKFLOW) },
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.WORKFLOW) {
            val state by viewModel.state.collectAsState()
            Scaffold { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    StepIndicator(
                        steps       = STEP_LABELS,
                        currentStep = state.currentStep,
                        modifier    = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )

                    when (state.currentStep) {
                        0 -> Step1Screen(viewModel) { viewModel.goToStep(1) }
                        1 -> Step2Screen(viewModel) { viewModel.goToStep(2) }
                        2 -> Step3Screen(viewModel) { viewModel.goToStep(3) }
                        3 -> Step4Screen(viewModel) { viewModel.goToStep(4) }
                        4 -> Step5Screen(viewModel)
                    }
                }
            }
        }
    }
}
