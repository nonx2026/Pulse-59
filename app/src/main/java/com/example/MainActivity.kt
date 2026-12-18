package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PulsoScreen
import com.example.ui.PulsoViewModel
import com.example.ui.theme.PulsoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PulsoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PulsoTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                PulsoScreen(
                    uiState = uiState,
                    onToggleEnabled = viewModel::setEnabled,
                    onToggleHourStart = viewModel::setVibrateOnHourStart,
                    onSelectPreset = viewModel::selectPreset,
                    onUpdateCustomStep = viewModel::updateCustomStep,
                    onAddCustomStep = viewModel::addCustomStep,
                    onRemoveCustomStep = viewModel::removeCustomStep,
                    onTestVibration = viewModel::testVibration,
                    onOpenExactAlarmSettings = ::openExactAlarmSettings,
                    onRefreshPermissions = viewModel::refreshPermissionsAndSchedule,
                    onTickClock = viewModel::tickClock
                )
            }
        }
    }

    private fun openExactAlarmSettings() {
        val packageUri = Uri.parse("package:$packageName")
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        }

        runCatching {
            startActivity(intent)
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
            }
        }
    }
}
