package com.tela.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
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
                if (navController.currentDestination?.hasRoute<CodeDestination>() != true) {
                    navController.navigate(CodeDestination)
                }
                signIn.onCodeScreenShown()
            }
        }
        // Connexion et déconnexion remplacent toute la pile d'écrans.
        LaunchedEffect(state.signedIn) {
            val onOrders = navController.currentDestination?.hasRoute<OrdersDestination>() == true
            if (state.signedIn != onOrders) {
                val target: Any = if (state.signedIn) OrdersDestination else WelcomeDestination
                navController.navigate(target) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }

        val startDestination: Any = remember {
            if (state.signedIn) OrdersDestination else WelcomeDestination
        }
        NavHost(navController = navController, startDestination = startDestination) {
            composable<WelcomeDestination> {
                WelcomeScreen(
                    state = state,
                    onContinueWithPhone = {
                        signIn.clearError()
                        navController.navigate(DetailsDestination)
                    },
                    onContinueWithGoogle = signIn::signInWithGoogle,
                )
            }
            composable<DetailsDestination> {
                DetailsScreen(
                    state = state,
                    onNameChange = signIn::onNameChange,
                    onPhoneChange = signIn::onPhoneChange,
                    onSubmit = signIn::requestCode,
                    onBack = {
                        signIn.clearError()
                        navController.popBackStack()
                    },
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
                OrdersPlaceholderScreen(onSignOut = signIn::signOut)
            }
        }
    }
}
