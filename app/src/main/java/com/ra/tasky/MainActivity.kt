package com.ra.tasky

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ra.tasky.core.di.graph
import com.ra.tasky.features.onboarding.presentation.OnboardingScreen
import com.ra.tasky.features.tasks.presentation.TasksViewModel
import com.ra.tasky.ui.theme.TaskyTheme
import kotlinx.coroutines.launch

open class MainActivity : AppCompatActivity() {
    private val model by viewModels<TasksViewModel> {
        viewModelFactory { initializer { TasksViewModel(application.graph) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            LifecycleResumeEffect(model) {
                model.resume()
                val clock = lifecycleScope.launch { model.tick() }
                onPauseOrDispose { clock.cancel() }
            }
            val data = state ?: return@setContent
            LaunchedEffect(data.settings.language) {
                val locales = LocaleListCompat.forLanguageTags(data.settings.language)
                if (AppCompatDelegate.getApplicationLocales() != locales) {
                    AppCompatDelegate.setApplicationLocales(locales)
                }
            }
            TaskyTheme(data.settings) {
                if (!data.settings.onboarded) {
                    OnboardingScreen(data.settings, model::settings)
                } else {
                    TaskyNavigation(model, data, if (this is ActionActivity) intent else null)
                }
            }
        }
    }
}

// Only explicit app-owned PendingIntents can enter with mutation or widget parameters.
class ActionActivity : MainActivity()
