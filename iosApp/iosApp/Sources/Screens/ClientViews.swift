import SwiftUI
import Shared

/// Clients de l'atelier (écran 19), avec recherche native.
struct ClientsView: View {
    let finances: Bool
    @StateObject private var screen = KotlinScreen<ClientsViewModel, NSArray?>(IosApp.shared.clients()) { $0.rows }
    @State private var query = ""
    @State private var path: [Route] = []

    var body: some View {
        NavigationStack(path: $path) {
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
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
        .onChange(of: (screen.state as? [ClientRow])?.count ?? 0) { _, _ in
            guard DebugLaunch.openFirst, path.isEmpty, let first = (screen.state as? [ClientRow])?.first else { return }
            path = [.client(first.client.id)]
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

/// Fiche client (écran 22) : mesures par gabarit, commande en cours, note.
struct ClientDetailView: View {
    @StateObject private var screen: KotlinScreen<ClientDetailViewModel, ClientDetailState>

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
                        }
                    }
                    if !client.note.isEmpty {
                        Section("Note") { Text(client.note) }
                    }
                }
                .navigationTitle(client.name)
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
                                HStack {
                                    VStack(alignment: .leading) {
                                        Text(row.template_.name)
                                        Text(zones(row)).font(.subheadline).foregroundStyle(.secondary)
                                    }
                                    Spacer()
                                    Text("\(row.total)").font(.title2)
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
    }

    private func zones(_ row: TemplateRow) -> String {
        [row.upper > 0 ? "\(row.upper) haut du corps" : nil, row.lower > 0 ? "\(row.lower) bas du corps" : nil].compactMap { $0 }.joined(separator: " · ")
    }
}
