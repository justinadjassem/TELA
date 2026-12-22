import SwiftUI
import Shared

/// Nouvelle commande (écrans 07 à 14) : client, modèle, tissu, mesures, livraison, prix,
/// récapitulatif. Sans le droit « finances », pas d'étape Prix. « Commande de groupe » part d'ici.
struct NewOrderFlow: View {
    let finances: Bool
    let onOrderSaved: (String) -> Void
    let onGroupCreated: (String) -> Void
    @StateObject private var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    @State private var path: [Step] = []
    @Environment(\.dismiss) private var dismiss

    enum Step: Hashable { case newClient, model, fabric, measures, delivery, payment, summary, groupName, groupPayer }

    init(clientId: String?, finances: Bool, onOrderSaved: @escaping (String) -> Void, onGroupCreated: @escaping (String) -> Void) {
        self.finances = finances
        self.onOrderSaved = onOrderSaved
        self.onGroupCreated = onGroupCreated
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.doNewOrder(clientId: clientId)) { $0.state })
        // Commande lancée depuis une fiche client : on commence au modèle.
        _path = State(initialValue: clientId != nil ? [.model] : [])
    }

    var body: some View {
        NavigationStack(path: $path) {
            ClientStep(screen: screen, path: $path)
                .navigationDestination(for: Step.self) { step in
                    switch step {
                    case .newClient:
                        NewClientView { id in
                            screen.viewModel.selectClientById(id: id)
                            path = [.model]
                        }
                    case .model: ModelStep(screen: screen) { path.append(.fabric) }
                    case .fabric: FabricStep(screen: screen) { path.append(.measures) }
                    case .measures: MeasuresStep(screen: screen) { path.append(.delivery) }
                    case .delivery: DeliveryStep(screen: screen) { path.append(finances ? .payment : .summary) }
                    case .payment: PaymentStep(screen: screen) { path.append(.summary) }
                    case .summary: SummaryStep(screen: screen, finances: finances)
                    case .groupName, .groupPayer: GroupCreation(step: step, path: $path, onCreated: onGroupCreated)
                    }
                }
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { Button("Fermer") { dismiss() } }
                }
        }
        .onChange(of: screen.state.savedOrderId) { _, id in if let id { onOrderSaved(id) } }
    }
}

private struct StepHeader: ViewModifier {
    let number: Int
    let name: String
    func body(content: Content) -> some View {
        content.toolbar {
            ToolbarItem(placement: .principal) {
                VStack(spacing: 0) {
                    Text("Nouvelle commande").font(.headline)
                    Text("\(name) · \(String(format: "%02d", number))/07").font(.caption).foregroundStyle(.secondary)
                }
            }
        }
        .navigationBarTitleDisplayMode(.inline)
    }
}

extension View {
    func step(_ number: Int, _ name: String) -> some View { modifier(StepHeader(number: number, name: name)) }
}

/// 07 Pour qui est cette commande ?
private struct ClientStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    @Binding var path: [NewOrderFlow.Step]

    var body: some View {
        let s = screen.state
        List {
            Section(s.clientQuery.isEmpty ? "Clients récents" : "Clients") {
                ForEach(s.clientChoices, id: \.id) { client in
                    Button {
                        screen.viewModel.selectClient(client: client)
                        path.append(.model)
                    } label: {
                        HStack {
                            VStack(alignment: .leading) {
                                Text(client.name)
                                if !client.phoneNumber.isEmpty { Text(Fmt.phone(client.phoneNumber)).font(.caption).foregroundStyle(.secondary) }
                            }
                            Spacer()
                            Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary)
                        }
                        .contentShape(Rectangle())
                    }
                    .tint(.primary)
                }
            }
            Section("Ou bien") {
                Button { path.append(.newClient) } label: { Label("Nouveau client", systemImage: "plus") }
                Button { path.append(.groupName) } label: { Label("Commande de groupe", systemImage: "person.3") }
            }
        }
        .searchable(text: Binding(get: { s.clientQuery }, set: { screen.viewModel.onClientQuery(value: $0) }), prompt: "Rechercher un client")
        .step(1, "Client")
    }
}

/// 08 Que confectionne-t-on ?
private struct ModelStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    let onNext: () -> Void

    var body: some View {
        let s = screen.state
        List {
            Section {
                ForEach(s.templates, id: \.id) { template in
                    Button { screen.viewModel.selectTemplate(id: template.id) } label: {
                        HStack {
                            Text(template.name).foregroundStyle(.primary)
                            Spacer()
                            Text("\(template.measurementIds.count) mesures").font(.caption).foregroundStyle(.secondary)
                            if template.id == s.templateId { Image(systemName: "checkmark").foregroundStyle(Theme.accent) }
                        }
                    }
                }
            } header: {
                Text("Pour \(s.client?.name.split(separator: " ").first.map(String.init) ?? "")")
            }
            // Modèle absent de la liste : on crée le gabarit sans quitter la commande (patron).
            if Session.shared.isOwner {
                Section {
                    NavigationLink {
                        TemplateEditorView(templateId: nil) { id in screen.viewModel.selectTemplate(id: id) }
                    } label: { Label("Nouveau gabarit", systemImage: "plus") }
                }
            }
        }
        .step(2, "Modèle")
        .toolbar { Button("Suivant", action: onNext).disabled(s.templateId == nil) }
    }
}

/// 09 Quel tissu ?
private struct FabricStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    let onNext: () -> Void

    var body: some View {
        let s = screen.state
        List {
            if !s.fabricLibrary.isEmpty {
                Section("Tissus déjà utilisés") {
                    ForEach(Array(s.fabricLibrary.enumerated()), id: \.offset) { _, fabric in
                        Button { screen.viewModel.selectFabric(fabric: fabric) } label: {
                            HStack {
                                if fabric.photo != nil { PhotoImage(id: fabric.photo).frame(width: 36, height: 36).clipShape(RoundedRectangle(cornerRadius: 8)) }
                                Text(fabric.name).foregroundStyle(.primary)
                                Spacer()
                                if s.fabric == fabric { Image(systemName: "checkmark").foregroundStyle(Theme.accent) }
                            }
                        }
                    }
                }
            }
            Section {
                if s.photosAvailable {
                    Button { screen.viewModel.takeFabricPhoto() } label: { Label("Photographier le tissu", systemImage: "camera") }
                }
                Button { screen.viewModel.doNewFabricWithoutPhoto() } label: { Label("Saisir le nom du tissu", systemImage: "character.cursor.ibeam") }
                if let fabric = s.fabric { LabeledContent("Choisi", value: fabric.name) }
            }
        }
        .step(3, "Tissu")
        .toolbar {
            Button(s.fabric == nil ? "Passer" : "Suivant", action: onNext)
        }
        .sheet(isPresented: Binding(get: { s.fabricSheet != nil }, set: { if !$0 { screen.viewModel.closeFabricSheet() } })) {
            NavigationStack {
                Form {
                    if let photo = s.fabricSheet?.photo {
                        PhotoImage(id: photo).frame(height: 160).clipShape(RoundedRectangle(cornerRadius: 14)).listRowInsets(EdgeInsets())
                    }
                    TextField("Nom du tissu", text: Binding(get: { s.fabricSheet?.name ?? "" }, set: { screen.viewModel.onFabricSheetName(value: $0) }))
                    Picker("Tissu", selection: Binding(get: { s.fabricSheet?.providedByClient ?? true }, set: { screen.viewModel.onFabricSheetProvided(value: $0) })) {
                        Text("Apporté par le client").tag(true)
                        Text("De l’atelier").tag(false)
                    }
                    .pickerStyle(.inline)
                }
                .navigationTitle("Tissu")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { Button("Enregistrer") { screen.viewModel.saveFabricSheet() }.disabled((s.fabricSheet?.name ?? "").trimmingCharacters(in: .whitespaces).isEmpty) }
            }
            .presentationDetents([.medium])
        }
    }
}

/// 10 Les mesures du modèle, toutes sur un écran.
private struct MeasuresStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    let onNext: () -> Void

    var body: some View {
        let s = screen.state
        Form {
            if s.fields.isEmpty { Text("Ce gabarit n’a pas de mesure.").foregroundStyle(.secondary) }
            MeasurementsFormView(
                fields: s.fields, drafts: s.allDrafts, invalid: s.invalidDrafts,
                reference: s.client?.measurements ?? [:], onChange: { screen.viewModel.onAllChange(id: $0, value: $1) }
            )
        }
        .step(4, "Mesures")
        .onAppear { screen.viewModel.startMeasures() }
        .toolbar { Button("Suivant") { if screen.viewModel.finishAll() { onNext() } }.disabled(!s.invalidDrafts.isEmpty) }
    }
}

/// 11 Livraison, et essayage facultatif, avec leurs heures.
private struct DeliveryStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    let onNext: () -> Void

    var body: some View {
        let s = screen.state
        Form {
            if let delivery = s.deliveryDate {
                Section("Livraison") {
                    DateTimeRows(label: "Date", date: delivery, time: s.deliveryTime, from: s.today,
                                 onDate: { screen.viewModel.selectDelivery(date: $0) }, onTime: { screen.viewModel.selectDeliveryTime(time: $0) })
                }
                Section("Essayage") {
                    Toggle("Prévoir un essayage", isOn: Binding(
                        get: { s.fittingDate != nil },
                        set: { on in
                            if on { screen.viewModel.openFittingSheet(); screen.viewModel.closeFittingSheet() } else { screen.viewModel.removeFitting() }
                        }
                    ))
                    if let fitting = s.fittingDate {
                        DateTimeRows(label: "Date", date: fitting, time: s.fittingTime, from: s.today,
                                     onDate: { screen.viewModel.selectFitting(date: $0) }, onTime: { screen.viewModel.selectFittingTime(time: $0) })
                    }
                }
            }
        }
        .step(5, "Livraison")
        .onAppear { screen.viewModel.ensureDeliveryDefault() }
        .toolbar {
            ToolbarItemGroup {
                Button("Sans date") { screen.viewModel.clearDelivery(); onNext() }
                Button("Suivant", action: onNext)
            }
        }
    }
}

/// 12 Prix et avance.
private struct PaymentStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    let onNext: () -> Void

    var body: some View {
        Form {
            PaymentRows(
                payment: screen.state.payment,
                onPrice: { screen.viewModel.setPrice(text: $0) },
                onChoice: { screen.viewModel.selectAdvance(choice: $0) },
                onCustom: { screen.viewModel.setCustomAdvance(text: $0) }
            )
        }
        .step(6, "Prix")
        .toolbar { Button("Suivant", action: onNext) }
    }
}

/// 13 Récapitulatif, et 14 : mesures qui changent la fiche du client.
private struct SummaryStep: View {
    @ObservedObject var screen: KotlinScreen<NewOrderViewModel, NewOrderState>
    let finances: Bool

    var body: some View {
        let s = screen.state
        Form {
            Section {
                LabeledContent("Client", value: s.client?.name ?? "")
                LabeledContent("Modèle", value: s.title)
                if let fabric = s.fabric { LabeledContent("Tissu", value: fabric.name) }
                LabeledContent("Livraison", value: s.deliveryDate.map { Format.shared.dayDateTime(date: $0, time: s.deliveryTime) } ?? "Sans date")
                if let fitting = s.fittingDate { LabeledContent("Essayage", value: Format.shared.dayDateTime(date: fitting, time: s.fittingTime)) }
            }
            if finances && s.price > 0 {
                Section("Paiement") {
                    LabeledContent("Prix", value: Fmt.amount(s.price))
                    LabeledContent("Avance", value: s.advance > 0 ? Fmt.amount(s.advance) : "Aucune")
                    LabeledContent("Reste à payer", value: Fmt.amount(s.remaining)).fontWeight(.semibold)
                }
            }
            if !s.adjustments.isEmpty {
                Section("Mesures qui changent la fiche") {
                    ForEach(s.adjustments, id: \.definition.id) { a in
                        LabeledContent(a.definition.name, value: "\(Fmt.measure(a.before))  →  \(Format.shared.measurementWithUnit(cm: a.after, unit: Format.shared.unit))")
                    }
                }
            }
        }
        .step(7, "Récapitulatif")
        .toolbar { Button("Enregistrer") { screen.viewModel.confirm() }.fontWeight(.semibold) }
        .confirmationDialog(
            "Ces mesures diffèrent de la fiche du client",
            isPresented: Binding(get: { s.adjustmentSheet }, set: { if !$0 { screen.viewModel.closeAdjustmentSheet() } }),
            titleVisibility: .visible
        ) {
            Button("Mettre à jour la fiche du client") { screen.viewModel.chooseUpdateCard(update: true); screen.viewModel.confirm() }
            Button("Pour cette commande seulement") { screen.viewModel.chooseUpdateCard(update: false); screen.viewModel.confirm() }
        }
    }
}

/// 15 et 16 : nom du groupe, puis son responsable ; le groupe créé s'ouvre ensuite.
private struct GroupCreation: View {
    let step: NewOrderFlow.Step
    @Binding var path: [NewOrderFlow.Step]
    let onCreated: (String) -> Void
    @ObservedObject private var screen = GroupCreationModel.shared.screen

    var body: some View {
        let s = screen.state
        Group {
            if step == .groupName {
                Form {
                    Section {
                        TextField("Mariage de Valérie et Thomas", text: Binding(get: { s.name }, set: { screen.viewModel.onName(value: $0) }))
                    } footer: {
                        Text("Une date de livraison et un prix pour tout le groupe.")
                    }
                }
                .navigationTitle("Nom du groupe")
                .toolbar { Button("Suivant") { path.append(.groupPayer) }.disabled(s.name.trimmingCharacters(in: .whitespaces).isEmpty) }
            } else {
                List {
                    ForEach(s.payerChoices, id: \.id) { client in
                        Button { screen.viewModel.selectPayer(id: client.id) } label: {
                            HStack {
                                Text(client.name).foregroundStyle(.primary)
                                Spacer()
                                if client.id == s.payerId { Image(systemName: "checkmark").foregroundStyle(Theme.accent) }
                            }
                        }
                    }
                }
                .searchable(text: Binding(get: { s.query }, set: { screen.viewModel.onQuery(value: $0) }), prompt: "Rechercher un client")
                .navigationTitle("Qui paie ?")
                .toolbar { Button("Créer le groupe") { screen.viewModel.create() }.disabled(s.payerId == nil) }
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .onChange(of: s.createdGroupId) { _, id in
            if let id {
                GroupCreationModel.shared.reset()
                onCreated(id)
            }
        }
    }
}

/// Le même brouillon de groupe pour les deux écrans de création.
@MainActor
final class GroupCreationModel {
    static let shared = GroupCreationModel()
    private(set) var screen = KotlinScreen<NewGroupViewModel, NewGroupState>(IosApp.shared.doNewGroup()) { $0.state }
    func reset() { screen = KotlinScreen(IosApp.shared.doNewGroup()) { $0.state } }
}
