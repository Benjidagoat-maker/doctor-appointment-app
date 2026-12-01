package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.AuthRepository
import com.example.data.authStateFlow
import com.example.model.UiState
import com.example.model.UserModel
import com.example.ui.components.DoctorCareBackdrop
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PatientApp
import com.example.ui.theme.DoctorCareTheme
import com.example.util.describeError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DoctorCareTheme {
                DoctorCareRoot()
            }
        }
    }
}

@Composable
private fun DoctorCareRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = DoctorCareTheme.palette

    var authRepository by remember { mutableStateOf<AuthRepository?>(null) }
    var credentialManager by remember { mutableStateOf<CredentialManager?>(null) }
    var authUser by remember { mutableStateOf<FirebaseUser?>(null) }

    var autoSignInChecked by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val (repo, creds, firebaseAuth) = withContext(Dispatchers.IO) {
            Triple(
                AuthRepository(context.applicationContext),
                CredentialManager.create(context),
                Firebase.auth
            )
        }
        authRepository = repo
        credentialManager = creds
        authUser = firebaseAuth.currentUser

        if (firebaseAuth.currentUser == null) {
            repo.attemptAutoSignIn(
                context = context,
                credentialManager = creds,
                onAuthSuccess = {
                    authError = null
                    autoSignInChecked = true
                },
                onUnauthenticated = {
                    autoSignInChecked = true
                },
                scope = scope
            )
        } else {
            autoSignInChecked = true
        }

        firebaseAuth.authStateFlow().collect { user ->
            authUser = user
        }
    }

    val repo = authRepository
    val creds = credentialManager
    val currentUser = authUser
    if (repo == null || creds == null || (!autoSignInChecked && currentUser == null)) {
        DoctorCareBackdrop {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = palette.primary)
            }
        }
        return
    }

    if (currentUser == null) {
        AuthScreen(
            isSigningIn = isSigningIn,
            errorMessage = authError,
            onGoogleSignInClick = {
                isSigningIn = true
                authError = null
                repo.onGoogleSignInClicked(
                    context = context,
                    credentialManager = creds,
                    onAuthSuccess = {
                        isSigningIn = false
                        authError = null
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        authError = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isSigningIn = false
                    }
                )
            }
        )
    } else {
        key(currentUser.uid) {
            var profileState by remember(currentUser.uid) {
                mutableStateOf<UiState<UserModel>>(UiState.Loading)
            }
            var retryTrigger by remember { mutableIntStateOf(0) }

            LaunchedEffect(currentUser.uid, retryTrigger) {
                profileState = UiState.Loading
                val result = repo.loadOrCreateProfile(currentUser)
                profileState = result.fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(describeError(it)) }
                )
            }

            val performSignOut: () -> Unit = {
                repo.signOut(
                    credentialManager = creds,
                    scope = scope,
                    onSignOutComplete = {
                        authError = null
                    }
                )
            }

            when (val state = profileState) {
                is UiState.Loading -> {
                    DoctorCareBackdrop {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    DoctorCareBackdrop {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            Text(
                                text = state.message,
                                color = palette.danger,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { retryTrigger++ },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("retry_profile_button")
                            ) {
                                Text("Retry")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = performSignOut,
                                modifier = Modifier.testTag("error_sign_out_button")
                            ) {
                                Text("Sign out")
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    if (state.data.isAdmin) {
                        AdminDashboardScreen(
                            currentUser = state.data,
                            onSignOutClick = performSignOut
                        )
                    } else {
                        PatientApp(
                            user = state.data,
                            onSignOutClick = performSignOut
                        )
                    }
                }
            }
        }
    }
}
