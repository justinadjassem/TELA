package com.tela.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.tela.app.contacts.PhoneContact
import com.tela.app.data.MeasureEntryMode
import com.tela.app.feature.clients.ClientDetailScreen
import com.tela.app.feature.clients.ClientsScreen
import com.tela.app.feature.clients.ContactPickerScreen
import com.tela.app.feature.clients.EditMeasurementsScreen
import com.tela.app.feature.clients.NewClientScreen
import com.tela.app.feature.clients.NewClientViewModel
import com.tela.app.feature.clients.MeasurementHistoryScreen
import com.tela.app.feature.clients.NextStepScreen
import com.tela.app.feature.group.GroupNameScreen
import com.tela.app.feature.group.GroupPayerScreen
import com.tela.app.feature.group.GroupPaymentScreen
import com.tela.app.feature.group.GroupScreen
import com.tela.app.feature.group.NewGroupViewModel
import com.tela.app.feature.order.NewOrderViewModel
import com.tela.app.feature.team.ContractScreen
import com.tela.app.feature.team.MemberScreen
import com.tela.app.feature.team.RolesScreen
import com.tela.app.feature.team.TeamScreen
import com.tela.app.feature.order.OrderClientScreen
import com.tela.app.feature.order.OrderDeliveryScreen
import com.tela.app.feature.order.OrderFabricScreen
import com.tela.app.feature.order.OrderMeasureScreen
import com.tela.app.feature.order.OrderModelScreen
import com.tela.app.feature.order.OrderPaymentScreen
import com.tela.app.feature.order.OrderSummaryScreen
import com.tela.app.feature.orders.EditOrderMeasurementsScreen
import com.tela.app.feature.orders.OrderDetailScreen
import com.tela.app.feature.orders.OrdersScreen
import com.tela.app.feature.home.HomeScreen
import com.tela.app.feature.home.AgendaScreen
import com.tela.app.feature.settings.ProfileScreen
import com.tela.app.feature.settings.SettingsScreen
import com.tela.app.feature.settings.RevokedScreen
import com.tela.app.feature.search.SearchScreen
import com.tela.app.feature.templates.TemplateEditorScreen
import com.tela.app.feature.templates.TemplatesScreen
import com.tela.app.feature.signin.CodeScreen
import com.tela.app.feature.signin.DetailsScreen
import com.tela.app.feature.signin.NameScreen
import com.tela.app.feature.signin.SignInViewModel
import com.tela.app.feature.signin.WelcomeScreen
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Tab
import com.tela.app.ui.LocalOpenSheets
import com.tela.app.ui.TabBar
import com.tela.app.resources.Res
import com.tela.app.resources.new_client_header
import com.tela.app.resources.new_client_header_order
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.koin.core.parameter.parametersOf
import org.koin.compose.viewmodel.koinViewModel
import org.koin.compose.koinInject
import com.tela.app.data.Format
import com.tela.app.data.MeasureUnit
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.data.Access
import com.tela.app.data.Session
import com.tela.app.data.repository.FinanceMigration
import com.tela.app.data.store.DocumentStore

@Serializable
object WelcomeDestination

@Serializable
object DetailsDestination

@Serializable
object CodeDestination

// Onglets de la navigation principale (étape 4, accueil ajouté à l'étape 4b).
@Serializable
object HomeDestination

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

@Serializable
object NameDestination

/** Agenda, ouvert sur un jour (« 2026-12-23 ») ou sur aujourd'hui. */
@Serializable
data class AgendaDestination(val date: String? = null)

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

@Serializable
data class MeasurementHistoryDestination(val clientId: String)

// Commandes (étape 8).
@Serializable
data class OrderDetailDestination(val orderId: String)

@Serializable
data class EditOrderMeasurementsDestination(val orderId: String)

// Commande de groupe (étape 9) : nom et responsable, puis la page du groupe (membres).
@Serializable
object NewGroupGraph

@Serializable
object GroupNameStep

@Serializable
object GroupPayerStep

@Serializable
data class GroupDestination(val groupId: String)

@Serializable
data class GroupPaymentDestination(val groupId: String)

// Équipe et tâches (étape 8b).
@Serializable
object ProfileDestination

@Serializable
object TeamDestination

@Serializable
data class TeamMemberDestination(val memberId: String)

@Serializable
object RolesDestination

// Apprentissage (étape 8c).
@Serializable
data class ContractDestination(val memberId: String, val memberName: String)

// Nouvelle commande (étape 7) : un graphe de 7 écrans qui partagent un même ViewModel.
// clientId renseigné : commande lancée depuis la fiche d'un client, l'écran 01 est sauté.
@Serializable
data class NewOrderGraph(val clientId: String? = null)

@Serializable
object OrderClientStep

@Serializable
object OrderModelStep

@Serializable
object OrderFabricStep

@Serializable
object OrderMeasureStep

@Serializable
object OrderDeliveryStep

@Serializable
object OrderPaymentStep

@Serializable
object OrderSummaryStep

/** Client créé depuis l'écran 01 de la commande, renvoyé à cet écran. */
private const val NEW_CLIENT_ID = "new_client_id"

/** Clé de retour de l'éditeur de gabarit vers le choix du modèle d'une commande. */
private const val NEW_TEMPLATE_ID = "new_template_id"

/** Clés de retour de l'écran 21 vers l'écran 20. */
private const val PICKED_NAME = "picked_name"
private const val PICKED_PHONE = "picked_phone"

private fun Tab.destination(): Any = when (this) {
    Tab.Home -> HomeDestination
    Tab.Orders -> OrdersDestination
    Tab.Clients -> ClientsDestination
    Tab.Templates -> TemplatesDestination
    Tab.Settings -> SettingsDestination
}

/** L'onglet affiché par cet écran, ou null si l'écran n'a pas de barre de navigation. */
private fun NavDestination.tab(): Tab? = when {
    hasRoute<HomeDestination>() -> Tab.Home
    hasRoute<OrdersDestination>() -> Tab.Orders
    hasRoute<ClientsDestination>() -> Tab.Clients
    hasRoute<TemplatesDestination>() -> Tab.Templates
    hasRoute<SettingsDestination>() -> Tab.Settings
    else -> null
}

private fun NavDestination.isSignIn(): Boolean =
    hasRoute<WelcomeDestination>() || hasRoute<DetailsDestination>() || hasRoute<CodeDestination>() ||
        hasRoute<NameDestination>()

/**
 * Change d'onglet sans empiler les écrans : « Retour » depuis un autre onglet ramène aux
 * Commandes, et chaque onglet retrouve son état quand on y revient.
 */
private fun NavHostController.selectTab(tab: Tab) {
    navigate(tab.destination()) {
        // L'accueil est la base de la pile une fois connecté : « Retour » depuis un onglet y ramène.
        popUpTo<HomeDestination> { saveState = true }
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
        // Unité des mesures de l'atelier connecté (centimètres ou pouces), pour tous les écrans.
        val workshops: WorkshopRepository = koinInject()
        LaunchedEffect(workshops) {
            workshops.observeWorkshop().collect { Format.unit = it?.unit ?: MeasureUnit.Centimeter }
        }
        // Qui est connecté : le patron, ou une personne de l'équipe avec ses droits.
        val store: DocumentStore = koinInject()
        val migration: FinanceMigration = koinInject()
        LaunchedEffect(store) {
            store.access.collect { access ->
                Session.access = access
                // Montants des anciennes commandes rangés à part, une fois (patron seulement).
                if (access is Access.Owner) runCatching { migration.run() }
            }
        }
        // Connexion, première connexion (nom à saisir) et déconnexion remplacent toute la pile.
        LaunchedEffect(state.signedIn, state.needsName) {
            val current = navController.currentDestination
            val onName = current?.hasRoute<NameDestination>() == true
            val inApp = current?.isSignIn() == false
            val target: Any? = when {
                state.needsName -> NameDestination.takeIf { !onName }
                state.signedIn -> HomeDestination.takeIf { !inApp }
                else -> WelcomeDestination.takeIf { inApp || onName }
            }
            if (target != null) {
                navController.navigate(target) { popUpTo(navController.graph.id) { inclusive = true } }
            }
        }

        val startDestination: Any = remember {
            if (state.signedIn) HomeDestination else WelcomeDestination
        }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentTab = backStackEntry?.destination?.tab()

        val openSheets = remember { mutableIntStateOf(0) }
        CompositionLocalProvider(LocalOpenSheets provides openSheets) {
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
                        onPhoneChange = signIn::onPhoneChange,
                        onSubmit = signIn::requestCode,
                        onBack = {
                            signIn.clearError()
                            navController.popBackStack()
                        },
                    )
                }
                composable<NameDestination> {
                    NameScreen(
                        state = state,
                        onNameChange = signIn::onNameChange,
                        onSubmit = signIn::submitName,
                        // Sans nom, pas d'atelier : retour à l'accueil de connexion.
                        onBack = signIn::signOut,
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
                composable<HomeDestination> {
                    HomeScreen(
                        onNewOrder = { navController.navigate(NewOrderGraph()) },
                        onNewClient = { navController.navigate(NewClientDestination()) },
                        onOpenTemplates = { navController.selectTab(Tab.Templates) },
                        onOpenOrder = { navController.navigate(OrderDetailDestination(it)) },
                        onOpenMember = { navController.navigate(TeamMemberDestination(it)) },
                        onOpenGroup = { navController.navigate(GroupDestination(it)) },
                        onOpenAgenda = { navController.navigate(AgendaDestination(it?.toString())) },
                    )
                }
                composable<AgendaDestination> { entry ->
                    val args = entry.toRoute<AgendaDestination>()
                    AgendaScreen(
                        viewModel = koinViewModel { parametersOf(args.date?.let(kotlinx.datetime.LocalDate::parse)) },
                        onOpenOrder = { navController.navigate(OrderDetailDestination(it)) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<OrdersDestination> {
                    OrdersScreen(
                        onNewOrder = { navController.navigate(NewOrderGraph()) },
                        onOpen = { navController.navigate(OrderDetailDestination(it)) },
                        onOpenGroup = { navController.navigate(GroupDestination(it)) },
                    )
                }
                composable<OrderDetailDestination> { entry ->
                    val args = entry.toRoute<OrderDetailDestination>()
                    OrderDetailScreen(
                        viewModel = koinViewModel { parametersOf(args.orderId) },
                        onOpenClient = { navController.navigate(ClientDetailDestination(it)) },
                        onEditMeasurements = { navController.navigate(EditOrderMeasurementsDestination(args.orderId)) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<EditOrderMeasurementsDestination> { entry ->
                    val args = entry.toRoute<EditOrderMeasurementsDestination>()
                    EditOrderMeasurementsScreen(
                        viewModel = koinViewModel { parametersOf(args.orderId) },
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<MeasurementHistoryDestination> { entry ->
                    val args = entry.toRoute<MeasurementHistoryDestination>()
                    MeasurementHistoryScreen(
                        viewModel = koinViewModel { parametersOf(args.clientId) },
                        onBack = { navController.popBackStack() },
                    )
                }
                newOrderGraph(navController)
                newGroupGraph(navController)
                composable<GroupDestination> { entry ->
                    val args = entry.toRoute<GroupDestination>()
                    GroupScreen(
                        viewModel = koinViewModel { parametersOf(args.groupId) },
                        onOpenMember = { navController.navigate(EditOrderMeasurementsDestination(it)) },
                        onValidate = { navController.navigate(GroupPaymentDestination(args.groupId)) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<GroupPaymentDestination> { entry ->
                    val args = entry.toRoute<GroupPaymentDestination>()
                    GroupPaymentScreen(
                        viewModel = koinViewModel { parametersOf(args.groupId) },
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                    )
                }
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
                            if (args.forOrder) {
                                // Retour à la commande, avec ce client choisi.
                                navController.previousBackStackEntry?.savedStateHandle?.set(NEW_CLIENT_ID, id)
                                navController.popBackStack()
                            } else {
                                navController.navigate(NextStepDestination(id, args.forOrder)) {
                                    popUpTo<NewClientDestination> { inclusive = true }
                                }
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
                        onNewOrder = {
                            openClient()
                            navController.navigate(NewOrderGraph(args.clientId))
                        },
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
                        onHistory = { navController.navigate(MeasurementHistoryDestination(args.clientId)) },
                        onOpenOrder = { navController.navigate(OrderDetailDestination(it)) },
                        onNewOrder = { navController.navigate(NewOrderGraph(args.clientId)) },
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
                        // Créé depuis une nouvelle commande : le gabarit y est choisi au retour.
                        onSaved = { id -> navController.previousBackStackEntry?.savedStateHandle?.set(NEW_TEMPLATE_ID, id) },
                    )
                }
                composable<SettingsDestination> {
                    SettingsScreen(
                        onProfile = { navController.navigate(ProfileDestination) },
                        onTeam = { navController.navigate(TeamDestination) },
                        onSignOut = signIn::signOut,
                    )
                }
                composable<ProfileDestination> {
                    ProfileScreen(
                        viewModel = koinViewModel(),
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<TeamDestination> {
                    TeamScreen(
                        viewModel = koinViewModel(),
                        onOpen = { navController.navigate(TeamMemberDestination(it)) },
                        onRoles = { navController.navigate(RolesDestination) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<RolesDestination> {
                    RolesScreen(viewModel = koinViewModel(), onBack = { navController.popBackStack() })
                }
                composable<TeamMemberDestination> { entry ->
                    val args = entry.toRoute<TeamMemberDestination>()
                    MemberScreen(
                        viewModel = koinViewModel { parametersOf(args.memberId) },
                        onOpenOrder = { navController.navigate(OrderDetailDestination(it)) },
                        onEditContract = { name -> navController.navigate(ContractDestination(args.memberId, name)) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<ContractDestination> { entry ->
                    val args = entry.toRoute<ContractDestination>()
                    ContractScreen(
                        viewModel = koinViewModel { parametersOf(args.memberId) },
                        memberName = args.memberName,
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<SearchDestination> {
                    SearchScreen(
                        onCancel = { navController.popBackStack() },
                        onOpenClient = { navController.navigate(ClientDetailDestination(it)) },
                        onOpenOrder = { navController.navigate(OrderDetailDestination(it)) },
                        onOpenGroup = { navController.navigate(GroupDestination(it)) },
                    )
                }
            }
            // Accès retiré par le patron : plus rien n'est lisible, seule la déconnexion reste.
            if (state.signedIn && Session.access is Access.Revoked) {
                RevokedScreen(onSignOut = signIn::signOut)
            }
            // La barre flotte au-dessus des écrans d'onglet ; masquée ailleurs et quand une feuille est ouverte.
            val searching = backStackEntry?.destination?.hasRoute<SearchDestination>() == true
            if ((currentTab != null || searching) && openSheets.intValue == 0) {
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
}

@Composable
private fun newClientHeader(forOrder: Boolean): String =
    stringResource(if (forOrder) Res.string.new_client_header_order else Res.string.new_client_header)

/** ViewModel de la commande en cours, partagé par les 7 écrans du graphe. */
@Composable
private fun orderViewModel(navController: NavHostController, entry: NavBackStackEntry): NewOrderViewModel {
    // Pendant la fermeture du parcours, l'écran peut se redessiner alors que le graphe a déjà
    // quitté la pile : on garde alors l'entrée de l'écran, le temps de l'animation.
    val graphEntry = remember(entry) { runCatching { navController.getBackStackEntry<NewOrderGraph>() }.getOrNull() }
    val clientId = graphEntry?.toRoute<NewOrderGraph>()?.clientId
    return koinViewModel(viewModelStoreOwner = graphEntry ?: entry) { parametersOf(clientId) }
}

private fun androidx.navigation.NavGraphBuilder.newOrderGraph(navController: NavHostController) {
    navigation<NewOrderGraph>(startDestination = OrderClientStep) {
        composable<OrderClientStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            // Commande lancée depuis une fiche client : on passe directement au modèle.
            LaunchedEffect(state.clientPreset, state.client) {
                if (state.clientPreset && state.client != null) {
                    navController.navigate(OrderModelStep) { popUpTo<OrderClientStep> { inclusive = true } }
                }
            }
            // Client créé depuis cet écran.
            LaunchedEffect(entry) {
                entry.savedStateHandle.getStateFlow<String?>(NEW_CLIENT_ID, null).collect { id ->
                    if (id != null) {
                        vm.selectClientById(id)
                        entry.savedStateHandle.remove<String>(NEW_CLIENT_ID)
                        navController.navigate(OrderModelStep)
                    }
                }
            }
            if (!state.clientPreset) {
                OrderClientScreen(
                    state = state,
                    onQuery = vm::onClientQuery,
                    onSelect = vm::selectClient,
                    onNewClient = { navController.navigate(NewClientDestination(forOrder = true)) },
                    onGroupOrder = { navController.navigate(NewGroupGraph) },
                    onNext = { navController.navigate(OrderModelStep) },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable<OrderModelStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            LaunchedEffect(entry) {
                entry.savedStateHandle.getStateFlow<String?>(NEW_TEMPLATE_ID, null).collect { id ->
                    if (id != null) {
                        vm.selectTemplate(id)
                        entry.savedStateHandle.remove<String>(NEW_TEMPLATE_ID)
                    }
                }
            }
            OrderModelScreen(
                state = state,
                onSelect = vm::selectTemplate,
                onNewTemplate = { navController.navigate(TemplateEditorDestination()) },
                onNext = { navController.navigate(OrderFabricStep) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<OrderFabricStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            OrderFabricScreen(
                state = state,
                onTakePhoto = vm::takeFabricPhoto,
                onWithoutPhoto = vm::newFabricWithoutPhoto,
                onSelect = vm::selectFabric,
                onSheetName = vm::onFabricSheetName,
                onSheetProvided = vm::onFabricSheetProvided,
                onSheetSave = vm::saveFabricSheet,
                onSheetDismiss = vm::closeFabricSheet,
                onNext = { navController.navigate(OrderMeasureStep) },
                onSkip = { navController.navigate(OrderMeasureStep) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<OrderMeasureStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            OrderMeasureScreen(
                state = state,
                onStart = vm::startMeasures,
                onNext = { navController.navigate(OrderDeliveryStep) },
                onAllChange = vm::onAllChange,
                onToggleZone = vm::toggleZone,
                onFinishAll = { if (vm.finishAll()) navController.navigate(OrderDeliveryStep) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<OrderDeliveryStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            OrderDeliveryScreen(
                state = state,
                onStart = vm::ensureDeliveryDefault,
                onSelect = vm::selectDelivery,
                onFitting = vm::openFittingSheet,
                onFittingSelect = vm::selectFitting,
                onFittingClose = vm::closeFittingSheet,
                onFittingRemove = vm::removeFitting,
                onFittingTime = vm::selectFittingTime,
                onDeliveryTime = vm::openDeliveryTime,
                onDeliveryTimeSelect = vm::selectDeliveryTime,
                onDeliveryTimeClose = vm::closeDeliveryTime,
                // Sans le droit « finances », pas d'étape Prix : on passe au récapitulatif.
                onNext = { navController.navigate(if (Session.finances) OrderPaymentStep else OrderSummaryStep) },
                onSkip = {
                    vm.clearDelivery()
                    navController.navigate(if (Session.finances) OrderPaymentStep else OrderSummaryStep)
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable<OrderPaymentStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            OrderPaymentScreen(
                state = state,
                onKey = vm::onPriceKey,
                onAdvance = vm::selectAdvance,
                onNext = { navController.navigate(OrderSummaryStep) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<OrderSummaryStep> { entry ->
            val vm = orderViewModel(navController, entry)
            val state by vm.state.collectAsStateWithLifecycle()
            OrderSummaryScreen(
                state = state,
                onConfirm = vm::confirm,
                onChooseUpdateCard = vm::chooseUpdateCard,
                onCloseSheet = vm::closeAdjustmentSheet,
                onSaved = { orderId, _ ->
                    // Commande enregistrée : on ferme le parcours et on ouvre son détail.
                    navController.navigate(OrderDetailDestination(orderId)) {
                        popUpTo<NewOrderGraph> { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private fun androidx.navigation.NavGraphBuilder.newGroupGraph(navController: NavHostController) {
    @Composable
    fun groupViewModel(entry: NavBackStackEntry): NewGroupViewModel {
        val graphEntry = remember(entry) { runCatching { navController.getBackStackEntry<NewGroupGraph>() }.getOrNull() }
        return koinViewModel(viewModelStoreOwner = graphEntry ?: entry)
    }
    navigation<NewGroupGraph>(startDestination = GroupNameStep) {
        composable<GroupNameStep> { entry ->
            val vm = groupViewModel(entry)
            val state by vm.state.collectAsStateWithLifecycle()
            GroupNameScreen(
                state = state,
                onName = vm::onName,
                onNext = { navController.navigate(GroupPayerStep) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<GroupPayerStep> { entry ->
            val vm = groupViewModel(entry)
            val state by vm.state.collectAsStateWithLifecycle()
            // Responsable créé depuis cet écran.
            LaunchedEffect(entry) {
                entry.savedStateHandle.getStateFlow<String?>(NEW_CLIENT_ID, null).collect { id ->
                    if (id != null) {
                        vm.selectPayer(id)
                        entry.savedStateHandle.remove<String>(NEW_CLIENT_ID)
                    }
                }
            }
            // Groupe créé : on ferme la création (et la commande en cours) et on ouvre ses membres.
            LaunchedEffect(state.createdGroupId) {
                val id = state.createdGroupId ?: return@LaunchedEffect
                navController.popBackStack<NewGroupGraph>(inclusive = true)
                navController.popBackStack<NewOrderGraph>(inclusive = true)
                navController.navigate(GroupDestination(id))
            }
            GroupPayerScreen(
                state = state,
                onQuery = vm::onQuery,
                onSelect = vm::selectPayer,
                onNewClient = { navController.navigate(NewClientDestination(forOrder = true)) },
                onNext = vm::create,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
