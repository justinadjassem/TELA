import SwiftUI
import Shared

/// Clients de l'atelier (écran 19), avec recherche native.
struct ClientsView: View {
    let finances: Bool
    @StateObject private var screen = KotlinScreen<ClientsViewModel, NSArray?>(IosApp.shared.clients()) { $0.rows }
    @State private var query = ""
    @StateObject private var navigator = Navigator()
    @State private var creating = false

    var body: some View {
        NavigationStack(path: $navigator.path) {
            Group {
                if let rows = screen.state as? [ClientRow] {
                    List(filtered(rows), id: \.client.id) { row in
                        NavigationLink(value: Route.client(row.client.id)) {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(row.client.name)
                                    if let order = row.currentOrder {
                                        Text([order.title, order.deliveryDate.map { Fmt.day($0) }].compactMap { $0 }.joined(separator: " · "))
                                            .font(.subheadline).foregroundStyle(.secondary)
                                    } else if !row.client.phoneNumber.isEmpty {
                                        Text(Fmt.phone(row.client.phoneNumber)).font(.subheadline).foregroundStyle(.secondary)
                                    }
                                }
                                Spacer()
                                if row.currentOrder != nil { Circle().fill(Theme.accent).frame(width: 7, height: 7) }
                            }
                        }
                    }
                    .overlay { if rows.isEmpty { ContentUnavailableView("Aucun client", systemImage: "person.2") } }
                    .searchable(text: $query, prompt: "Nom ou numéro")
                } else {
                    Loading()
                }
            }
            .navigationTitle("Clients")
            .toolbar {
                if Session.shared.permissions.orders {
                    Button { creating = true } label: { Image(systemName: "plus") }.accessibilityLabel("Nouveau client")
                }
            }
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
        .environmentObject(navigator)
        .sheet(isPresented: $creating) {
            NewClientFlow(finances: finances) { route in
                creating = false
                if let route { navigator.push(route) }
            }
        }
        .onChange(of: (screen.state as? [ClientRow])?.count ?? 0) { _, _ in
            guard DebugLaunch.openFirst, navigator.path.isEmpty, let first = (screen.state as? [ClientRow])?.first else { return }
            navigator.push(Route.client(first.client.id))
        }
    }

    private func filtered(_ rows: [ClientRow]) -> [ClientRow] {
        let q = SearchText.shared.query(raw: query)
        if q.isEmpty { return rows }
        let digits = SearchText.shared.phoneDigits(raw: query)
        return rows.filter {
            SearchText.shared.contains(text: $0.client.name, query: q) || SearchText.shared.phoneMatches(phoneNumber: $0.client.phoneNumber, digits: digits)
        }
    }
}

/// Fiche client (écran 22) : mesures par gabarit, commande en cours, note ; prendre les mesures,
/// nouvelle commande.
struct ClientDetailView: View {
    @StateObject private var screen: KotlinScreen<ClientDetailViewModel, ClientDetailState>
    @State private var ordering = false

    init(clientId: String) {
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.clientDetail(clientId: clientId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Group {
            if let client = s.client {
                List {
                    if !client.phoneNumber.isEmpty {
                        Section {
                            Link(destination: URL(string: "tel:\(client.phoneNumber)")!) {
                                Label(Fmt.phone(client.phoneNumber), systemImage: "phone")
                            }
                        }
                    }
                    Section {
                        Picker("Gabarit", selection: Binding(get: { s.selectedTemplateId ?? "" }, set: { screen.viewModel.selectTemplate(id: $0.isEmpty ? nil : $0) })) {
                            Text("Toutes").tag("")
                            ForEach(s.templates, id: \.id) { Text($0.name).tag($0.id) }
                        }
                        .pickerStyle(.menu)
                        MeasurementGridView(fields: s.shownMeasurements, values: client.measurements)
                        if Session.shared.permissions.measure {
                            NavigationLink("Modifier les mesures") { EditClientMeasurementsView(clientId: client.id, templateId: s.selectedTemplateId) }
                        }
                    } header: {
                        Text("Mesures")
                    } footer: {
                        Text([
                            "En \(Format.shared.unit == .inch ? "pouces" : "centimètres")",
                            client.measurementsUpdatedOn.map { "mises à jour le \(Format.shared.shortDate(date: $0))" },
                        ].compactMap { $0 }.joined(separator: " · "))
                    }
                    if let order = s.currentOrder {
                        Section("Commande en cours") {
                            NavigationLink(value: Route.order(order.id)) {
                                HStack {
                                    VStack(alignment: .leading) {
                                        Text(order.title)
                                        if let date = order.deliveryDate { Text("Livraison \(Fmt.day(date))").font(.subheadline).foregroundStyle(.secondary) }
                                    }
                                    Spacer()
                                    StatusBadge(text: order.status.label)
                                }
                            }
                            .accessibilityIdentifier("client.currentOrder")
                        }
                    }
                    if !client.note.isEmpty {
                        Section("Note") { Text(client.note) }
                    }
                }
                .navigationTitle(client.name)
                .toolbar {
                    if Session.shared.permissions.orders {
                        ToolbarItem(placement: .topBarTrailing) {
                            Button { ordering = true } label: { Label("Nouvelle commande", systemImage: "plus") }
                        }
                    }
                }
                .newOrderCover($ordering, clientId: client.id, finances: Session.shared.finances)
            } else {
                Loading()
            }
        }
    }
}

/// Gabarits de l'atelier (écran 23), en consultation, ouverts depuis les réglages.
struct TemplatesList: View {
    @StateObject private var screen = KotlinScreen<TemplatesViewModel, TemplatesState>(IosApp.shared.templates()) { $0.state }

    var body: some View {
        Group {
                if let rows = screen.state.rows {
                    List {
                        Section {
                            ForEach(rows, id: \.template_.id) { row in
                                let line = HStack {
                                    VStack(alignment: .leading) {
                                        Text(row.template_.name)
                                        Text(zones(row)).font(.subheadline).foregroundStyle(.secondary)
                                    }
                                    Spacer()
                                    Text("\(row.total)").font(.title2)
                                }
                                // Seul le patron modifie les gabarits.
                                if Session.shared.isOwner {
                                    NavigationLink { TemplateEditorView(templateId: row.template_.id) } label: { line }
                                } else {
                                    line
                                }
                            }
                        } footer: {
                            Text("Chaque gabarit pioche dans vos \(screen.state.catalogSize) mesures.")
                        }
                    }
                } else {
                    Loading()
                }
        }
        .navigationTitle("Gabarits")
        .toolbar {
            if Session.shared.isOwner {
                NavigationLink { TemplateEditorView(templateId: nil) } label: { Image(systemName: "plus") }
            }
        }
    }

    private func zones(_ row: TemplateRow) -> String {
        [row.upper > 0 ? "\(row.upper) haut du corps" : nil, row.lower > 0 ? "\(row.lower) bas du corps" : nil].compactMap { $0 }.joined(separator: " · ")
    }
}

/// Nouveau client, puis « Que voulez-vous faire ? » : ses mesures, une commande, ou plus tard.
struct NewClientFlow: View {
    let finances: Bool
    /// Fiche à ouvrir dans l'onglet en fermant (le client, ou la commande créée), ou rien.
    let onClose: (Route?) -> Void
    @State private var savedId: String?
    @State private var measuring = false
    @State private var ordering = false

    var body: some View {
        NavigationStack {
            Group {
                if let id = savedId {
                    ClientCreatedView(clientId: id, onMeasure: { measuring = true }, onOrder: { ordering = true }, onDone: { onClose(.client(id)) })
                        .navigationDestination(isPresented: $measuring) {
                            EditClientMeasurementsView(clientId: id, templateId: nil)
                                .onDisappear { if measuring == false { onClose(.client(id)) } }
                        }
                } else {
                    NewClientView { savedId = $0 }
                }
            }
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Fermer") { onClose(savedId.map { .client($0) }) } } }
        }
        .fullScreenCover(isPresented: $ordering) {
            NewOrderFlow(
                clientId: savedId, finances: finances,
                onOrderSaved: { id in ordering = false; onClose(.order(id)) },
                onGroupCreated: { id in ordering = false; onClose(.group(id)) }
            )
        }
    }
}
