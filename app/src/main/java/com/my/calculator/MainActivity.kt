package com.my.calculator

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.my.calculator.data.SharedPreferencesCalculatorRepository
import com.my.calculator.ui.CalculatorScreen
import com.my.calculator.ui.CalculatorViewModel
import com.my.calculator.ui.theme.MYCalculatorTheme
import com.my.calculator.ui.theme.resolveIsDark

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val repository = SharedPreferencesCalculatorRepository(applicationContext)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
    )

    setContent {
      val viewModel: CalculatorViewModel = viewModel(
        factory = CalculatorViewModel.factory(repository),
      )
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val isDark = resolveIsDark(uiState.preferences.appearanceMode)

      LaunchedEffect(isDark) {
        val barStyle = if (isDark) {
          SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
          statusBarStyle = barStyle,
          navigationBarStyle = barStyle,
        )
      }

      MYCalculatorTheme(
        themeId = uiState.preferences.themeId,
        appearanceMode = uiState.preferences.appearanceMode,
        dynamicColor = uiState.preferences.dynamicColorEnabled,
      ) {
        CalculatorScreen(
          uiState = uiState,
          viewModel = viewModel,
        )
      }
    }
  }
}
