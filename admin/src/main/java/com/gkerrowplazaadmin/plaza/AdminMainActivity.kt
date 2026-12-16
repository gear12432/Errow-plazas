package com.gkerrowplazaadmin.plaza

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gkerrowplazaadmin.plaza.data.AdminRepository
import com.gkerrowplazaadmin.plaza.data.authStateFlow
import com.gkerrowplazaadmin.plaza.data.signOutAdmin
import com.gkerrowplazaadmin.plaza.ui.AdminAppShell
import com.gkerrowplazaadmin.plaza.ui.AdminAuthScreen
import com.gkerrowplazaadmin.plaza.ui.AdminViewModel
import com.gkerrowplazaadmin.plaza.ui.UnauthorizedAdminScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class AdminMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = androidx.compose.ui.graphics.Color(0xFF0E74E7),
                    secondary = androidx.compose.ui.graphics.Color(0xFF0B1F3A)
                )
            ) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }
                val currentUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                if (currentUser == null) {
                    AdminAuthScreen(onAuthSuccess = {})
                } else {
                    val signedIn = currentUser!!
                    key(signedIn.uid) {
                        val appContext = context.applicationContext
                        val adminViewModel: AdminViewModel = viewModel(
                            key = signedIn.uid,
                            factory = viewModelFactory {
                                initializer {
                                    AdminViewModel(
                                        repository = AdminRepository(appContext),
                                        currentUser = signedIn
                                    )
                                }
                            }
                        )
                        val uiState by adminViewModel.uiState.collectAsStateWithLifecycle()
                        val doSignOut: () -> Unit = {
                            signOutAdmin(credentialManager, scope)
                        }

                        when {
                            uiState.isVerifyingAccess -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }

                            !uiState.isAuthorizedAdmin -> {
                                UnauthorizedAdminScreen(
                                    email = uiState.adminEmail,
                                    onSignOut = doSignOut
                                )
                            }

                            else -> {
                                AdminAppShell(
                                    uiState = uiState,
                                    viewModel = adminViewModel,
                                    onSignOut = doSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
