package com.tela.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tela.app.feature.home.OrdersPlaceholderScreen
import com.tela.app.feature.signin.CodeScreen
import com.tela.app.feature.signin.DetailsScreen
import com.tela.app.feature.signin.SignInViewModel
import com.tela.app.feature.signin.WelcomeScreen
import com.tela.app.theme.TelaTheme
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object WelcomeDestination

@Serializable
object DetailsDestination

@Serializable
object CodeDestination

@Serializable
object OrdersDestination

@Composable
fun App() {
    TelaTheme {
        val navController = rememberNavController()
        // Un seul ViewModel pour les trois écrans de connexion.
        val signIn: SignInViewModel = koinViewModel()
        val state by signIn.state.collectAsStateWithLifecycle()

        LaunchedEffect(state.codeSent) {
            if (state.codeSent) {
                if (navController.currentDestination?.route != CodeDestination::class.qualifiedName) {
                    navController.navigate(CodeDestination)
                }
                signIn.onCodeScreenShown()
            }
        }
        LaunchedEffect(state.signedIn) {
            if (state.signedIn) {
                navController.navigate(OrdersDestination) {
                    popUpTo(WelcomeDestination) { inclusive = true }
                }
            }
        }

        NavHost(navController = navController, startDestination = WelcomeDestination) {
            composable<WelcomeDestination> {
                WelcomeScreen(onContinueWithPhone = { navController.navigate(DetailsDestination) })
            }
            composable<DetailsDestination> {
                DetailsScreen(
                    state = state,
                    onNameChange = signIn::onNameChange,
                    onPhoneChange = signIn::onPhoneChange,
                    onSubmit = signIn::requestCode,
                    onBack = { navController.popBackStack() },
                )
            }
            composable<CodeDestination> {
                CodeScreen(
                    state = state,
                    onCodeChange = signIn::onCodeChange,
                    onResend = signIn::resendCode,
                    onBack = { navController.popBackStack() },
                )
            }
            composable<OrdersDestination> {
                OrdersPlaceholderScreen()
            }
        }
    }
}
