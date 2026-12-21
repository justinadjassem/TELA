import SwiftUI
import Shared

/// Connexion, ou l'atelier avec ses onglets ; « Accès retiré » si le patron a coupé l'accès.
struct RootView: View {
    @StateObject private var signIn = KotlinScreen<SignInViewModel, SignInState>(IosApp.shared.signIn()) { $0.state }
    @StateObject private var access = KotlinFlow<Access>(IosApp.shared.accessFlow())

    var body: some View {
        Group {
            if !signIn.state.signedIn {
                SignInFlow(screen: signIn)
            } else if access.value is AccessRevoked {
                RevokedView { signIn.viewModel.signOut() }
            } else {
                MainTabs(permissions: access.value?.permissions, isOwner: access.value is AccessOwner) {
                    signIn.viewModel.signOut()
                }
            }
        }
        #if DEBUG
        .task { await DebugLaunch.signInIfAsked(signIn) }
        #endif
    }
}

/// Barre d'onglets native ; la recherche a son propre bouton (rôle « recherche » d'iOS). Quatre
/// onglets au plus avec la recherche, sinon iOS range le dernier dans « Autre » : les gabarits
/// sont dans les réglages.
struct MainTabs: View {
    let permissions: Permissions?
    let isOwner: Bool
    let onSignOut: () -> Void

    @State private var tab = DebugLaunch.initialTab

    var body: some View {
        TabView(selection: $tab) {
            Tab("Accueil", systemImage: "house", value: 0) { HomeView(isOwner: isOwner, finances: canSeeFinances) }
            Tab("Commandes", systemImage: "list.clipboard", value: 1) { OrdersView(finances: canSeeFinances) }
            if permissions?.seeClients ?? false {
                Tab("Clients", systemImage: "person.2", value: 2) { ClientsView(finances: canSeeFinances) }
            }
            Tab("Réglages", systemImage: "slider.horizontal.3", value: 4) { SettingsView(isOwner: isOwner, onSignOut: onSignOut) }
            Tab(value: 5, role: .search) { SearchView(finances: canSeeFinances) }
        }
    }

    private var canSeeFinances: Bool { isOwner || (permissions?.finances ?? false) }
}

struct RevokedView: View {
    let onSignOut: () -> Void
    var body: some View {
        ContentUnavailableView {
            Label("Accès retiré", systemImage: "lock")
        } description: {
            Text("Le patron de l’atelier a retiré votre accès à l’app. Demandez-lui de le rouvrir, puis reconnectez-vous.")
        } actions: {
            Button("Se déconnecter", action: onSignOut).buttonStyle(.borderedProminent)
        }
    }
}

/// Destinations communes aux onglets (commande, groupe, client).
struct RouteDestination: View {
    let route: Route
    let finances: Bool
    var body: some View {
        switch route {
        case .order(let id): OrderDetailView(orderId: id, finances: finances)
        case .group(let id): GroupDetailView(groupId: id, finances: finances)
        case .client(let id): ClientDetailView(clientId: id)
        }
    }
}

/// Aides d'essai sur le simulateur (version de débogage seulement) : connexion automatique avec un
/// numéro de test Firebase (TELA_TEST_PHONE, TELA_TEST_CODE, TELA_TEST_NAME) et onglet d'ouverture
/// (TELA_TAB).
enum DebugLaunch {
    /// TELA_OPEN_FIRST=1 : ouvre la première ligne de la liste affichée (fiches de détail).
    static var openFirst: Bool {
        #if DEBUG
        ProcessInfo.processInfo.environment["TELA_OPEN_FIRST"] == "1"
        #else
        false
        #endif
    }

    static var initialTab: Int {
        #if DEBUG
        Int(ProcessInfo.processInfo.environment["TELA_TAB"] ?? "") ?? 0
        #else
        0
        #endif
    }

    #if DEBUG
    @MainActor
    static func signInIfAsked(_ screen: KotlinScreen<SignInViewModel, SignInState>) async {
        let env = ProcessInfo.processInfo.environment
        guard !screen.state.signedIn, let phone = env["TELA_TEST_PHONE"], let code = env["TELA_TEST_CODE"] else { return }
        screen.viewModel.onPhoneChange(value: phone)
        screen.viewModel.requestCode()
        for _ in 0..<100 where !screen.state.codeSent && screen.state.error == nil {
            try? await _Concurrency.Task.sleep(for: .milliseconds(100))
        }
        screen.viewModel.onCodeChange(value: code)
        // Première connexion : le nom demandé après le code.
        for _ in 0..<100 where !screen.state.needsName && !screen.state.signedIn {
            try? await _Concurrency.Task.sleep(for: .milliseconds(100))
        }
        if screen.state.needsName {
            screen.viewModel.onNameChange(value: env["TELA_TEST_NAME"] ?? "Essai")
            screen.viewModel.submitName()
        }
    }
    #endif
}
