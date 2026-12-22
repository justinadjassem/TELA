import SwiftUI
import Shared

/// Recherche (écran 06) : clients et commandes, par nom, numéro, modèle ou groupe.
struct SearchView: View {
    let finances: Bool
    @StateObject private var screen = KotlinScreen<SearchViewModel, SearchState>(IosApp.shared.search()) { $0.state }
    @StateObject private var navigator = Navigator()

    var body: some View {
        let s = screen.state
        NavigationStack(path: $navigator.path) {
            List {
                if s.showClients {
                    Section("Clients · \(s.results.clients.count)") {
                        ForEach(s.results.clients, id: \.id) { client in
                            NavigationLink(value: Route.client(client.id)) {
                                VStack(alignment: .leading) {
                                    Text(client.name)
                                    if !client.phoneNumber.isEmpty { Text(Fmt.phone(client.phoneNumber)).font(.subheadline).foregroundStyle(.secondary) }
                                }
                            }
                        }
                    }
                }
                if s.showOrders {
                    Section("Commandes · \(s.results.orders.count)") {
                        ForEach(s.results.orders, id: \.key) { OrderItemRow(item: $0) }
                    }
                }
                Section {
                    if s.nothingFound { Text("Aucun résultat pour « \(s.query.trimmingCharacters(in: .whitespaces)) ».") }
                    Text("Cherchez aussi par numéro de téléphone, par modèle ou par nom de groupe.").foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Recherche")
            .searchable(text: Binding(get: { s.query }, set: { screen.viewModel.onQuery(query: $0) }), prompt: "Client, numéro, modèle ou groupe")
            .searchScopes(Binding(get: { s.filter }, set: { screen.viewModel.onFilter(filter: $0) })) {
                Text("Tout").tag(SearchFilter.all)
                Text("Clients").tag(SearchFilter.clients)
                Text("Commandes").tag(SearchFilter.orders)
            }
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
        .environmentObject(navigator)
    }
}

/// Réglages (écran 25) : profil, unité, synchronisation, déconnexion.
struct SettingsView: View {
    let isOwner: Bool
    let onSignOut: () -> Void
    @StateObject private var screen = KotlinScreen<SettingsViewModel, SettingsState>(IosApp.shared.settings()) { $0.state }

    var body: some View {
        let s = screen.state
        NavigationStack {
            Form {
                Section {
                    if let staff = Session.shared.access as? AccessStaff {
                        VStack(alignment: .leading) {
                            Text(staff.name).font(.title3)
                            Text("Équipe de l’atelier de \(s.workshop?.ownerName ?? "")").foregroundStyle(.secondary)
                        }
                    } else {
                        NavigationLink { ProfileView() } label: {
                            VStack(alignment: .leading) {
                                Text(s.workshop?.ownerName.isEmpty == false ? s.workshop!.ownerName : "Votre nom").font(.title3)
                                if let phone = s.workshop?.phoneNumber, !phone.isEmpty { Text(Fmt.phone(phone)).foregroundStyle(.secondary) }
                            }
                        }
                    }
                }
                if isOwner {
                    Section { NavigationLink("Équipe") { TeamView() } }
                }
                Section("Mesures") {
                    NavigationLink("Gabarits") { TemplatesList() }
                    if isOwner {
                        Picker("Unité", selection: Binding(get: { s.workshop?.unit ?? .centimeter }, set: { screen.viewModel.selectUnit(unit: $0) })) {
                            Text("Centimètres").tag(MeasureUnit.centimeter)
                            Text("Pouces").tag(MeasureUnit.inch)
                        }
                    } else {
                        LabeledContent("Unité", value: s.workshop?.unit == .inch ? "Pouces" : "Centimètres")
                    }
                }
                Section {
                    SyncRow(sync: s.sync)
                    Button(s.outcome == .running ? "Synchronisation…" : "Synchroniser maintenant") { screen.viewModel.syncNow() }
                        .disabled(s.outcome == .running)
                } header: {
                    Text("Synchronisation")
                } footer: {
                    VStack(alignment: .leading, spacing: 6) {
                        if s.outcome == .done { Text("Tout est envoyé.") }
                        if s.outcome == .failed { Text("Serveur injoignable. Vos données partiront dès que le réseau reviendra.").foregroundStyle(.primary) }
                        Text("TELA fonctionne sans connexion. Vos données partent dès que le réseau revient.")
                    }
                }
                Section {
                    Button("Se déconnecter", role: .destructive) { screen.viewModel.requestSignOut() }
                }
            }
            .navigationTitle("Réglages")
            .confirmationDialog(
                "Se déconnecter ?",
                isPresented: Binding(get: { s.sheet == .confirmsignout }, set: { if !$0 { screen.viewModel.closeSheet() } }),
                titleVisibility: .visible
            ) {
                Button("Se déconnecter", role: .destructive) {
                    screen.viewModel.closeSheet()
                    onSignOut()
                }
            } message: {
                Text("Vous retrouverez vos données en vous reconnectant avec le même compte.")
            }
            .alert(
                "Des modifications attendent l’envoi",
                isPresented: Binding(get: { s.sheet == .signoutblocked }, set: { if !$0 { screen.viewModel.closeSheet() } })
            ) {
                Button("Synchroniser maintenant") { screen.viewModel.syncNow() }
                Button("Annuler", role: .cancel) {}
            } message: {
                Text("Connectez-vous à Internet, puis synchronisez avant de vous déconnecter : sinon ces modifications seraient perdues.")
            }
        }
    }
}

private struct SyncRow: View {
    let sync: SyncStatus
    var body: some View {
        let upToDate = sync.pendingWrites == 0 && sync.online?.boolValue == true
        Label {
            VStack(alignment: .leading) {
                Text(title)
                Text(detail).font(.subheadline).foregroundStyle(.secondary)
            }
        } icon: {
            Image(systemName: upToDate ? "checkmark.circle.fill" : (sync.online?.boolValue == false ? "wifi.slash" : "arrow.triangle.2.circlepath"))
                .foregroundStyle(upToDate ? Theme.accent : .secondary)
        }
    }

    private var title: String {
        if sync.pendingWrites > 0 { return sync.pendingWrites == 1 ? "1 modification en attente" : "\(sync.pendingWrites) modifications en attente" }
        if sync.online == nil { return "Vérification de la connexion…" }
        if sync.online?.boolValue == false { return "Hors connexion" }
        return "Tout est à jour"
    }

    private var detail: String {
        guard let millis = sync.lastSyncedAt?.int64Value else { return "Pas encore synchronisé depuis l’ouverture de l’app" }
        let date = Date(timeIntervalSince1970: Double(millis) / 1000)
        return "Dernière synchronisation à \(date.formatted(date: .omitted, time: .shortened))"
    }
}

/// Profil : nom modifiable, numéro de connexion en lecture seule.
struct ProfileView: View {
    @StateObject private var screen = KotlinScreen<ProfileViewModel, ProfileState>(IosApp.shared.profile()) { $0.state }
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let s = screen.state
        Form {
            Section("Votre nom") {
                TextField("Votre nom", text: Binding(get: { s.name }, set: { screen.viewModel.onName(name: $0) }))
                    .textInputAutocapitalization(.words)
            }
            if !s.phoneNumber.isEmpty {
                Section {
                    Text(Fmt.phone(s.phoneNumber)).foregroundStyle(.secondary)
                } header: {
                    Text("Numéro de connexion")
                } footer: {
                    Text("Ce numéro sert à vous connecter : il ne se modifie pas.")
                }
            }
        }
        .navigationTitle("Profil")
        .toolbar {
            Button("Enregistrer") { if screen.viewModel.save() { dismiss() } }.disabled(!s.canSave)
        }
    }
}
