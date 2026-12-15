package com.tela.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tela.app.feature.home.ClientsTabScreen
import com.tela.app.feature.home.OrdersTabScreen
import com.tela.app.feature.home.SearchScreen
import com.tela.app.feature.home.SettingsTabScreen
import com.tela.app.feature.home.TemplatesTabScreen
import com.tela.app.feature.signin.CodeScreen
import com.tela.app.feature.signin.DetailsScreen
import com.tela.app.feature.signin.SignInViewModel
import com.tela.app.feature.signin.WelcomeScreen
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Tab
import com.tela.app.ui.TabBar
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object WelcomeDestination

@Serializable
object DetailsDestination

@Serializable
object CodeDestination

// Onglets de la navigation principale (étape 4).
@Serializable
object OrdersDestination

@Serializable
object ClientsDestination

@Serializable
object TemplatesDestination

@Serializable
object SettingsDestination

@Serializable
object SearchDestination

private fun Tab.destination(): Any = when (this) {
    Tab.Orders -> OrdersDestination
    Tab.Clients -> ClientsDestination
    Tab.Templates -> TemplatesDestination
    Tab.Settings -> SettingsDestination
}

/** L'onglet affiché par cet écran, ou null si l'écran n'a pas de barre de navigation. */
private fun NavDestination.tab(): Tab? = when {
    hasRoute<OrdersDestination>() -> Tab.Orders
    hasRoute<ClientsDestination>() -> Tab.Clients
    hasRoute<TemplatesDestination>() -> Tab.Templates
    hasRoute<SettingsDestination>() -> Tab.Settings
    else -> null
}

private fun NavDestination.isSignIn(): Boolean =
    hasRoute<WelcomeDestination>() || hasRoute<DetailsDestination>() || hasRoute<CodeDestination>()

/**
 * Change d'onglet sans empiler les écrans : « Retour » depuis un autre onglet ramène aux
 * Commandes, et chaque onglet retrouve son état quand on y revient.
 */
private fun NavHostController.selectTab(tab: Tab) {
    navigate(tab.destination()) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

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
            val inApp = navController.currentDestination?.isSignIn() == false
            if (state.signedIn != inApp) {
                val target: Any = if (state.signedIn) OrdersDestination else WelcomeDestination
                navController.navigate(target) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }

        val startDestination: Any = remember {
            if (state.signedIn) OrdersDestination else WelcomeDestination
        }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentTab = backStackEntry?.destination?.tab()

        Box(Modifier.fillMaxSize()) {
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
                composable<OrdersDestination> { OrdersTabScreen() }
                composable<ClientsDestination> { ClientsTabScreen() }
                composable<TemplatesDestination> { TemplatesTabScreen() }
                composable<SettingsDestination> { SettingsTabScreen(onSignOut = signIn::signOut) }
                composable<SearchDestination> { SearchScreen(onBack = { navController.popBackStack() }) }
            }
            // La barre flotte au-dessus des écrans d'onglet ; les autres écrans l'ont masquée.
            if (currentTab != null) {
                TabBar(
                    selected = currentTab,
                    onSelect = navController::selectTab,
                    onSearch = { navController.navigate(SearchDestination) { launchSingleTop = true } },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
