package com.mindsux.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mindsux.studio.ui.screens.AudioEditorScreen
import com.mindsux.studio.ui.screens.EffectsLibraryScreen
import com.mindsux.studio.ui.screens.ExportScreen
import com.mindsux.studio.ui.screens.HomeDashboardScreen
import com.mindsux.studio.ui.screens.MediaImportScreen
import com.mindsux.studio.ui.screens.NewProjectScreen
import com.mindsux.studio.ui.screens.SettingsScreen
import com.mindsux.studio.ui.screens.SplashScreen
import com.mindsux.studio.ui.screens.TextEditorScreen
import com.mindsux.studio.ui.screens.VideoEditorScreen
import com.mindsux.studio.ui.theme.MindSuXTheme
import com.mindsux.studio.ui.viewmodel.EditorViewModel

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val NEW_PROJECT = "new_project"
    const val MEDIA_IMPORT = "media_import"
    const val VIDEO_EDITOR = "video_editor"
    const val AUDIO_EDITOR = "audio_editor"
    const val TEXT_EDITOR = "text_editor"
    const val EFFECTS_LIBRARY = "effects_library"
    const val EXPORT = "export"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MindSuXTheme {
                val navController = rememberNavController()
                val viewModel: EditorViewModel = viewModel()

                NavHost(
                    navController = navController,
                    startDestination = Routes.SPLASH
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen(
                            onFinished = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.HOME) {
                        HomeDashboardScreen(
                            viewModel = viewModel,
                            onNewProjectClick = { navController.navigate(Routes.NEW_PROJECT) },
                            onOpenProject = { navController.navigate(Routes.VIDEO_EDITOR) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                        )
                    }

                    composable(Routes.NEW_PROJECT) {
                        NewProjectScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onProjectCreated = {
                                navController.navigate(Routes.VIDEO_EDITOR) {
                                    popUpTo(Routes.NEW_PROJECT) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.MEDIA_IMPORT) {
                        MediaImportScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.VIDEO_EDITOR) {
                        VideoEditorScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack(Routes.HOME, inclusive = false) },
                            onOpenMediaImport = { navController.navigate(Routes.MEDIA_IMPORT) },
                            onOpenAudioEditor = { navController.navigate(Routes.AUDIO_EDITOR) },
                            onOpenTextEditor = { navController.navigate(Routes.TEXT_EDITOR) },
                            onOpenEffectsLibrary = { navController.navigate(Routes.EFFECTS_LIBRARY) },
                            onOpenExport = { navController.navigate(Routes.EXPORT) }
                        )
                    }

                    composable(Routes.AUDIO_EDITOR) {
                        AudioEditorScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.TEXT_EDITOR) {
                        TextEditorScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.EFFECTS_LIBRARY) {
                        EffectsLibraryScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.EXPORT) {
                        ExportScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
