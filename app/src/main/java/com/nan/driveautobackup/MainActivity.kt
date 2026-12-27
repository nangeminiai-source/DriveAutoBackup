package com.nan.driveautobackup

import android.os.Bundle
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.nan.driveautobackup.data.repository.SettingsRepository
import com.nan.driveautobackup.ui.auth.LoginScreen
import com.nan.driveautobackup.ui.main.MainScreen
import com.nan.driveautobackup.ui.theme.AppStrings
import dagger.hilt.android.AndroidEntryPoint
import com.nan.driveautobackup.ui.theme.DriveAutoBackupTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var settingsRepository: SettingsRepository
    
    private var isLoggedIn = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33 && savedInstanceState == null &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            val prefs = getSharedPreferences("permission_prompt", MODE_PRIVATE)
            if (!prefs.getBoolean("notifications", false)) {
                prefs.edit { putBoolean("notifications", true) }
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        
        // Load language from SharedPreferences cache (synchronous, ~0ms, no disk I/O)
        // SharedPreferences is mirrored by SettingsRepository.setLanguage()
        AppStrings.language = settingsRepository.getLanguageFast()
        
        // Check login status BEFORE rendering anything
        // This happens while user still sees the window background (green splash)
        val account = GoogleSignIn.getLastSignedInAccount(this)
        isLoggedIn = account != null
        
        setContent {
            val themeMode by settingsRepository.themeFlow.collectAsState(initial = "system")
            DriveAutoBackupTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DriveBackupApp(startLoggedIn = isLoggedIn)
                }
            }
        }
    }
}

@Composable
fun DriveBackupApp(startLoggedIn: Boolean) {
    val navController = rememberNavController()
    
    // Start destination based on login status - NO FLICKER!
    val startDestination = if (startLoggedIn) "main" else "login"
    
    NavHost(navController = navController, startDestination = startDestination) {
        // Login Screen
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("main") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        
        // Main Screen (with bottom navbar)
        // Legal screens are now rendered as overlay INSIDE MainScreen for instant back
        composable("main") {
            MainScreen(
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }
    }
}
