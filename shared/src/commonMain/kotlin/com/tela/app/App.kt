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
import androidx.navigation.toRoute
import com.tela.app.contacts.PhoneContact
import com.tela.app.feature.clients.ClientDetailScreen
import com.tela.app.feature.clients.ClientsScreen
import com.tela.app.feature.clients.ContactPickerScreen
import com.tela.app.feature.clients.EditMeasurementsScreen
import com.tela.app.feature.clients.NewClientScreen
import com.tela.app.feature.clients.NewClientViewModel
import com.tela.app.feature.clients.NextStepScreen
import com.tela.app.feature.home.OrdersTabScreen
import com.tela.app.feature.home.SearchScreen
import com.tela.app.feature.home.SettingsTabScreen
import com.tela.app.feature.templates.TemplateEditorScreen
import com.tela.app.feature.templates.TemplatesScreen
import com.tela.app.feature.signin.CodeScreen
import com.tela.app.feature.signin.DetailsScreen
import com.tela.app.feature.signin.SignInViewModel
import com.tela.app.feature.signin.WelcomeScreen
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Tab
import com.tela.app.ui.TabBar
import com.tela.app.resources.Res
import com.tela.app.resources.new_client_header
import com.tela.app.resources.new_client_header_order
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.koin.core.parameter.parametersOf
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

// Clients (étape 5). [forOrder] : parcours lancé depuis une nouvelle commande (en-tête différent).
@Serializable
data class NewClientDestination(val forOrder: Boolean = false)

@Serializable
data class ContactPickerDestination(val forOrder: Boolean = false)

@Serializable
data class NextStepDestination(val clientId: String, val forOrder: Boolean = false)

@Serializable
data class ClientDetailDestination(val clientId: String)

@Serializable
data class EditMeasurementsDestination(val clientId: String, val templateId: String? = null)

// Gabarits (étape 6). templateId null : nouveau gabarit.
@Serializable
data class TemplateEditorDestination(val templateId: String? = null)

/** Clés de retour de l'écran 21 vers l'écran 20. */
private const val PICKED_NAME = "picked_name"
private const val PICKED_PHONE = "picked_phone"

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
                composable<ClientsDestination> {
                    ClientsScreen(
                        onAddClient = { navController.navigate(NewClientDestination()) },
                        onOpenClient = { navController.navigate(ClientDetailDestination(it)) },
                    )
                }
                composable<NewClientDestination> { entry ->
                    val args = entry.toRoute<NewClientDestination>()
                    val vm: NewClientViewModel = koinViewModel()
                    // Contact choisi à l'écran 21.
                    LaunchedEffect(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(PICKED_PHONE, null).collect { phone ->
                            if (phone != null) {
                                vm.applyContact(PhoneContact(entry.savedStateHandle[PICKED_NAME] ?: "", phone))
                                entry.savedStateHandle.remove<String>(PICKED_PHONE)
                            }
                        }
                    }
                    NewClientScreen(
                        viewModel = vm,
                        headerTitle = newClientHeader(args.forOrder),
                        onImportContacts = { navController.navigate(ContactPickerDestination(args.forOrder)) },
                        onSaved = { id ->
                            navController.navigate(NextStepDestination(id, args.forOrder)) {
                                popUpTo<NewClientDestination> { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<ContactPickerDestination> { entry ->
                    val args = entry.toRoute<ContactPickerDestination>()
                    ContactPickerScreen(
                        viewModel = koinViewModel(),
                        headerTitle = newClientHeader(args.forOrder),
                        onPicked = { contact ->
                            navController.previousBackStackEntry?.savedStateHandle?.apply {
                                set(PICKED_NAME, contact.name)
                                set(PICKED_PHONE, contact.phoneNumber)
                            }
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<NextStepDestination> { entry ->
                    val args = entry.toRoute<NextStepDestination>()
                    // Les commandes arrivent aux étapes 7 et 9 : en attendant, on ouvre la fiche.
                    val openClient = {
                        navController.navigate(ClientDetailDestination(args.clientId)) {
                            popUpTo<NextStepDestination> { inclusive = true }
                        }
                    }
                    NextStepScreen(
                        headerTitle = newClientHeader(args.forOrder),
                        onTakeMeasurements = {
                            openClient()
                            navController.navigate(EditMeasurementsDestination(args.clientId))
                        },
                        onNewOrder = openClient,
                        onGroupOrder = openClient,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<ClientDetailDestination> { entry ->
                    val args = entry.toRoute<ClientDetailDestination>()
                    ClientDetailScreen(
                        viewModel = koinViewModel { parametersOf(args.clientId) },
                        onEditMeasurements = { templateId ->
                            navController.navigate(EditMeasurementsDestination(args.clientId, templateId))
                        },
                        // Étape 7 : la nouvelle commande partira d'ici.
                        onNewOrder = {},
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<EditMeasurementsDestination> { entry ->
                    val args = entry.toRoute<EditMeasurementsDestination>()
                    EditMeasurementsScreen(
                        viewModel = koinViewModel { parametersOf(args.clientId, args.templateId) },
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<TemplatesDestination> {
                    TemplatesScreen(
                        onAdd = { navController.navigate(TemplateEditorDestination()) },
                        onOpen = { navController.navigate(TemplateEditorDestination(it)) },
                    )
                }
                composable<TemplateEditorDestination> { entry ->
                    val args = entry.toRoute<TemplateEditorDestination>()
                    TemplateEditorScreen(
                        viewModel = koinViewModel { parametersOf(args.templateId) },
                        onClose = { navController.popBackStack() },
                    )
                }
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

@Composable
private fun newClientHeader(forOrder: Boolean): String =
    stringResource(if (forOrder) Res.string.new_client_header_order else Res.string.new_client_header)
