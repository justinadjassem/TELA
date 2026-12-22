import SwiftUI
import Shared

/// Commandes en cours, par échéance (écran 04).
struct OrdersView: View {
    let finances: Bool
    @StateObject private var screen = KotlinScreen<OrdersViewModel, OrdersState>(IosApp.shared.orders()) { $0.state }
    @StateObject private var navigator = Navigator()
    @State private var creating = false

    var body: some View {
        NavigationStack(path: $navigator.path) {
            Group {
                if let groups = screen.state.groups {
                    if groups.isEmpty {
                        ContentUnavailableView("Aucune commande en cours", systemImage: "list.clipboard")
                    } else {
                        List {
                            ForEach(groups, id: \.self) { pair in
                                let bucket = pair.first as! OrderBucket
                                let items = pair.second as! [OrderItem]
                                Section(bucketTitle(bucket)) {
                                    ForEach(items, id: \.key) { item in OrderItemRow(item: item) }
                                }
                            }
                        }
                    }
                } else {
                    Loading()
                }
            }
            .navigationTitle("Commandes")
            .toolbar {
                if Session.shared.permissions.orders {
                    Button { creating = true } label: { Image(systemName: "plus") }.accessibilityLabel("Nouvelle commande")
                }
            }
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
        .environmentObject(navigator)
        .newOrderCover($creating, finances: finances)
        // Essai sur le simulateur (débogage) : TELA_NEW_ORDER=1 ouvre la nouvelle commande.
        .onAppear { if ProcessInfo.processInfo.environment["TELA_NEW_ORDER"] == "1" { creating = true } }
        .onChange(of: screen.state.groups?.count ?? 0) { _, _ in
            guard DebugLaunch.openFirst, navigator.path.isEmpty, let item = (screen.state.groups?.first?.second as? [OrderItem])?.first else { return }
            if let group = item as? OrderItemGroup {
                navigator.push(Route.group(group.group.id))
                if ProcessInfo.processInfo.environment["TELA_OPEN_DEPTH"] == "2", let member = group.members.first { navigator.push(Route.order(member.id)) }
            }
            if let single = item as? OrderItemSingle { navigator.push(Route.order(single.order.id)) }
        }
    }

    private func bucketTitle(_ bucket: OrderBucket) -> String {
        switch bucket {
        case .today: "Aujourd’hui"
        case .thisweek: "Cette semaine"
        case .later: "Plus tard"
        default: "Sans date"
        }
    }
}

/// Une commande, ou un groupe et ses membres.
struct OrderItemRow: View {
    let item: OrderItem
    var body: some View {
        if let single = item as? OrderItemSingle {
            NavigationLink(value: Route.order(single.order.id)) {
                HStack {
                    VStack(alignment: .leading) {
                        Text(single.order.clientName)
                        Text([single.order.title, single.order.deliveryDate.map { Fmt.day($0) }].compactMap { $0 }.joined(separator: " · "))
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                    Spacer()
                    StatusBadge(text: single.order.status.label)
                }
            }
        } else if let group = item as? OrderItemGroup {
            NavigationLink(value: Route.group(group.group.id)) {
                HStack {
                    VStack(alignment: .leading) {
                        Text(group.group.name)
                        Text(["Groupe de \(group.members.count)", group.group.deliveryDate.map { Fmt.day($0) }].compactMap { $0 }.joined(separator: " · "))
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                    Spacer()
                    StatusBadge(text: group.status.label)
                }
            }
        }
    }
}

/// Détail d'une commande (écran 05) : statut, rendez-vous, tissu, montants et encaissement,
/// mesures, tâches.
struct OrderDetailView: View {
    let finances: Bool
    @StateObject private var screen: KotlinScreen<OrderDetailViewModel, OrderDetailState>

    init(orderId: String, finances: Bool) {
        self.finances = finances
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.orderDetail(orderId: orderId)) { $0.state })
    }

    private var canOrders: Bool { Session.shared.permissions.orders }

    var body: some View {
        let s = screen.state
        Group {
            if let order = s.order {
                List {
                    Section {
                        NavigationLink(value: Route.client(order.clientId)) { Text(order.clientName).foregroundStyle(.secondary) }
                        statusPicker(order)
                        // Étape suivante dans la page (la barre du bas est celle des onglets).
                        if canOrders, let next = order.status.next {
                            Button { screen.viewModel.advance() } label: {
                                Text("Passer à « \(next.label) »").frame(maxWidth: .infinity)
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(Theme.accent)
                            .foregroundStyle(.black)
                        }
                        ForEach(Array(order.fittings.enumerated()), id: \.offset) { index, fitting in
                            Button { screen.viewModel.editFitting(index: KotlinInt(int: Int32(index))) } label: {
                                LabeledContent(order.fittings.count > 1 ? "Essayage \(index + 1)" : "Essayage", value: Format.shared.dayDateTime(date: fitting.date, time: fitting.time))
                            }
                            .disabled(!canOrders)
                        }
                        if let delivery = order.deliveryDate {
                            Button { screen.viewModel.editDelivery() } label: {
                                LabeledContent("Livraison", value: Format.shared.dayDateTime(date: delivery, time: order.deliveryTime))
                            }
                            .disabled(!canOrders)
                        }
                        if canOrders && order.status != .delivered {
                            Button { screen.viewModel.editFitting(index: nil) } label: { Label("Ajouter un essayage", systemImage: "plus") }
                        }
                        if let fabric = order.fabric { LabeledContent("Tissu", value: fabric.name) }
                    }
                    .tint(.primary)
                    if finances && order.price > 0 {
                        Section("Paiement") {
                            LabeledContent("Prix", value: Fmt.amount(order.price))
                            LabeledContent("Avance", value: Fmt.amount(order.advance))
                            ForEach(order.payments, id: \.id) { payment in
                                LabeledContent("Versement du \(Fmt.day(payment.paidOn))", value: Fmt.amount(payment.amount))
                            }
                            LabeledContent("Reste à payer", value: order.remainingToPay > 0 ? Fmt.amount(order.remainingToPay) : "Tout est payé")
                                .fontWeight(.semibold)
                            if order.remainingToPay > 0 {
                                Button("Encaisser") { screen.viewModel.openCollect() }
                            }
                        }
                    }
                    Section {
                        MeasurementGridView(fields: s.measurementFields, values: order.measurements)
                        if Session.shared.permissions.measure {
                            NavigationLink("Modifier les mesures") { EditOrderMeasurementsView(orderId: order.id) }
                        }
                    } header: {
                        HStack {
                            Text("Mesures")
                            if !order.adjustedMeasurementIds.isEmpty {
                                Text(order.adjustedMeasurementIds.count == 1 ? "1 ajustée" : "\(order.adjustedMeasurementIds.count) ajustées").foregroundStyle(Theme.accent)
                            }
                        }
                    } footer: {
                        Text("En \(Format.shared.unit == .inch ? "pouces" : "centimètres")")
                    }
                    Section("Tâches") {
                        let tasks = s.visibleTasks
                        if tasks.isEmpty { Text("Aucune tâche.").foregroundStyle(.secondary) }
                        ForEach(tasks, id: \.id) { task in
                            HStack {
                                // Le patron ouvre la fiche de la tâche ; l'équipe la fait seulement avancer.
                                Button { if Session.shared.isOwner { screen.viewModel.openTask(task: task) } } label: {
                                    VStack(alignment: .leading) {
                                        Text(task.title).foregroundStyle(.primary)
                                        Text(assignee(task, s)).font(.caption).foregroundStyle(.secondary)
                                    }
                                }
                                .buttonStyle(.plain)
                                Spacer()
                                if task.status.next != nil && canAdvanceTasks {
                                    Button(task.status.label) { screen.viewModel.advanceTask(task: task) }
                                        .buttonStyle(.bordered)
                                } else {
                                    StatusBadge(text: task.status.label)
                                }
                            }
                        }
                        if Session.shared.isOwner {
                            Button { screen.viewModel.doNewTask() } label: { Label("Tâche", systemImage: "plus") }
                        }
                        if s.archivedCount > 0 {
                            Button(s.showArchived ? "Masquer les tâches archivées" : "Voir les tâches archivées (\(s.archivedCount))") { screen.viewModel.toggleArchived() }
                        }
                    }
                }
                .navigationTitle(order.title)
                .sheet(isPresented: Binding(get: { s.collect != nil }, set: { if !$0 { screen.viewModel.closeCollect() } })) {
                    if let draft = s.collect { CollectSheet(draft: draft, viewModel: screen.viewModel) }
                }
                .sheet(isPresented: Binding(get: { s.taskSheet != nil }, set: { if !$0 { screen.viewModel.closeTask() } })) {
                    if let draft = s.taskSheet { TaskSheet(draft: draft, state: s, viewModel: screen.viewModel) }
                }
                .sheet(isPresented: Binding(get: { s.schedule != nil }, set: { if !$0 { screen.viewModel.closeSchedule() } })) {
                    if let draft = s.schedule { ScheduleSheet(draft: draft, today: s.today, viewModel: screen.viewModel) }
                }
            } else {
                Loading()
            }
        }
        .navigationBarTitleDisplayMode(.large)
    }

    @ViewBuilder
    private func statusPicker(_ order: Order) -> some View {
        if canOrders {
            Picker("Statut", selection: Binding(get: { order.status }, set: { screen.viewModel.setStatus(status: $0) })) {
                ForEach(OrderStatus.entries, id: \.self) { Text($0.label).tag($0) }
            }
        } else {
            LabeledContent("Statut", value: order.status.label)
        }
    }

    private var canAdvanceTasks: Bool { Session.shared.isOwner || Session.shared.permissions.tasks }

    private func assignee(_ task: Shared.Task, _ s: OrderDetailState) -> String {
        let me = Session.shared.access as? AccessStaff
        let name = s.member(id: task.assigneeId)?.name ?? (task.assigneeId == me?.memberId ? me?.name : nil) ?? "Personne"
        let due = task.dueDate.map { "pour le \(Format.shared.dayDateTime(date: $0, time: task.dueTime))" }
        return [name, due].compactMap { $0 }.joined(separator: " · ")
    }
}

/// Encaisser le reste (tout ou une partie) ; en livrant, on peut aussi livrer sans encaisser.
private struct CollectSheet: View {
    let draft: CollectDraft
    let viewModel: OrderDetailViewModel

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    AmountField(label: "Montant", digits: draft.amountInput) { text in
                        viewModel.updateCollect(draft: draft.doCopy(remaining: draft.remaining, amountInput: String(text.filter(\.isNumber).prefix(9)), note: draft.note, deliverAfter: draft.deliverAfter))
                    }
                    TextField("Note (facultatif)", text: Binding(get: { draft.note }, set: {
                        viewModel.updateCollect(draft: draft.doCopy(remaining: draft.remaining, amountInput: draft.amountInput, note: $0, deliverAfter: draft.deliverAfter))
                    }))
                } footer: {
                    Text("Reste à payer : \(Fmt.amount(draft.remaining))")
                }
                if draft.deliverAfter {
                    Section { Button("Livrer sans encaisser") { viewModel.deliverWithoutCollecting() } }
                }
            }
            .navigationTitle(draft.deliverAfter ? "Encaisser et livrer" : "Encaisser")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Enregistrer") { viewModel.saveCollect() }.disabled(!draft.valid) }
        }
        .presentationDetents([.medium])
    }
}

/// Livraison ou essayage : date et heure facultative ; un essayage existant peut être retiré.
private struct ScheduleSheet: View {
    let draft: ScheduleDraft
    let today: Kotlinx_datetimeLocalDate
    let viewModel: OrderDetailViewModel

    var body: some View {
        NavigationStack {
            Form {
                DateTimeRows(
                    label: "Date", date: draft.date, time: draft.time, from: today,
                    onDate: { viewModel.updateSchedule(draft: draft.doCopy(kind: draft.kind, date: $0, time: draft.time, index: draft.index)) },
                    onTime: { viewModel.updateSchedule(draft: draft.doCopy(kind: draft.kind, date: draft.date, time: $0, index: draft.index)) }
                )
                if draft.kind == .fitting && draft.index != nil {
                    Section { Button("Retirer l’essayage", role: .destructive) { viewModel.removeFitting() } }
                }
            }
            .navigationTitle(draft.kind == .delivery ? "Livraison" : (draft.index == nil ? "Ajouter un essayage" : "Essayage"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Enregistrer") { viewModel.saveSchedule() } }
        }
        .presentationDetents([.medium, .large])
    }
}

/// Commande de groupe (écran 17) : responsable, livraison, prix et encaissement, membres.
struct GroupDetailView: View {
    let finances: Bool
    @StateObject private var screen: KotlinScreen<GroupViewModel, GroupState>
    @State private var paying = false

    init(groupId: String, finances: Bool) {
        self.finances = finances
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.group(groupId: groupId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        let canOrders = Session.shared.permissions.orders
        Group {
            if let group = s.group {
                List {
                    Section {
                        if let payer = s.payer { LabeledContent("Responsable", value: payer.name) }
                        if canOrders {
                            DatePicker("Livraison", selection: Binding(
                                get: { Dates.swift(group.deliveryDate ?? screen.viewModel.defaultDelivery()) },
                                set: { screen.viewModel.setDelivery(date: Dates.local($0)) }
                            ), displayedComponents: .date)
                        } else {
                            LabeledContent("Livraison", value: group.deliveryDate.map { Fmt.day($0) } ?? "À fixer")
                        }
                    }
                    if finances {
                        Section("Paiement") {
                            if group.confirmed {
                                LabeledContent("Prix", value: Fmt.amount(group.price))
                                ForEach(group.payments, id: \.id) { payment in
                                    LabeledContent("Versement du \(Fmt.day(payment.paidOn))", value: Fmt.amount(payment.amount))
                                }
                                LabeledContent("Reste à payer", value: Fmt.amount(group.remainingToPay)).fontWeight(.semibold)
                                if group.remainingToPay > 0 { Button("Encaisser") { screen.viewModel.openCollect() } }
                            }
                            Button(group.confirmed ? "Modifier le paiement du groupe" : "Valider le groupe : prix et avance") { paying = true }
                        }
                    }
                    Section("\(s.measuredCount) membre\(s.measuredCount > 1 ? "s" : "") mesuré\(s.measuredCount > 1 ? "s" : "") sur \(s.members.count)") {
                        ForEach(s.members, id: \.order.id) { row in
                            NavigationLink(value: Route.order(row.order.id)) {
                                VStack(alignment: .leading) {
                                    Text(row.order.clientName)
                                    Text([row.order.groupRole, row.order.title].compactMap { $0 }.joined(separator: " · "))
                                        .font(.subheadline).foregroundStyle(.secondary)
                                }
                            }
                        }
                        if canOrders {
                            Button { screen.viewModel.openSheet() } label: { Label("Ajouter un membre", systemImage: "plus") }
                        }
                    }
                }
                .navigationTitle(group.name)
                .sheet(isPresented: Binding(get: { s.sheet != nil }, set: { if !$0 { screen.viewModel.closeSheet() } })) {
                    if let draft = s.sheet { AddMemberSheet(state: s, draft: draft, viewModel: screen.viewModel) }
                }
                .sheet(isPresented: $paying) { GroupPaymentView(groupId: group.id) }
                .sheet(isPresented: Binding(get: { s.collect != nil }, set: { if !$0 { screen.viewModel.closeCollect() } })) {
                    if let draft = s.collect { GroupCollectSheet(draft: draft, viewModel: screen.viewModel) }
                }
            } else {
                Loading()
            }
        }
    }
}

/// Ajouter un membre : un client (ou un nouveau, par son nom), son rôle, son modèle.
private struct AddMemberSheet: View {
    let state: GroupState
    let draft: MemberDraft
    let viewModel: GroupViewModel

    var body: some View {
        NavigationStack {
            Form {
                Section("Client") {
                    TextField("Rechercher ou saisir un nom", text: Binding(get: { draft.query }, set: { viewModel.onSheetQuery(value: $0) }))
                    let q = SearchText.shared.query(raw: draft.query)
                    ForEach(Array(state.clients.filter { q.isEmpty || SearchText.shared.contains(text: $0.name, query: q) }.prefix(5)), id: \.id) { client in
                        Button { viewModel.onSheetClient(client: client) } label: {
                            HStack {
                                Text(client.name).foregroundStyle(.primary)
                                Spacer()
                                if draft.clientId == client.id { Image(systemName: "checkmark").foregroundStyle(Theme.accent) }
                            }
                        }
                    }
                    if let newName = draft.newClientName { Text("Nouveau client : \(newName)").foregroundStyle(.secondary) }
                }
                Section("Rôle (facultatif)") {
                    TextField("Témoin, demoiselle d’honneur…", text: Binding(get: { draft.role }, set: { viewModel.onSheetRole(value: $0) }))
                }
                Section("Modèle") {
                    Picker("Modèle", selection: Binding(get: { draft.templateId ?? "" }, set: { viewModel.onSheetTemplate(id: $0) })) {
                        ForEach(state.templates, id: \.id) { Text($0.name).tag($0.id) }
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                }
            }
            .navigationTitle("Ajouter un membre")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Ajouter") { viewModel.addMember() }.disabled(!draft.canAdd) }
        }
    }
}

/// Prix global et avance du groupe (écran 18).
struct GroupPaymentView: View {
    @StateObject private var screen: KotlinScreen<GroupPaymentViewModel, GroupPaymentState>
    @Environment(\.dismiss) private var dismiss

    init(groupId: String) {
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.groupPayment(groupId: groupId)) { $0.state })
    }

    var body: some View {
        NavigationStack {
            Form {
                PaymentRows(
                    payment: screen.state.payment,
                    onPrice: { screen.viewModel.setPrice(text: $0) },
                    onChoice: { screen.viewModel.onAdvance(choice: $0) },
                    onCustom: { screen.viewModel.setCustomAdvance(text: $0) }
                )
            }
            .navigationTitle("Paiement du groupe")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Annuler") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) { Button("Enregistrer") { screen.viewModel.save() }.disabled(screen.state.payment.price <= 0) }
            }
            .onChange(of: screen.state.saved) { _, saved in if saved { dismiss() } }
        }
    }
}

private struct GroupCollectSheet: View {
    let draft: CollectDraft
    let viewModel: GroupViewModel

    var body: some View {
        NavigationStack {
            Form {
                AmountField(label: "Montant", digits: draft.amountInput) { text in
                    viewModel.updateCollect(draft: draft.doCopy(remaining: draft.remaining, amountInput: String(text.filter(\.isNumber).prefix(9)), note: draft.note, deliverAfter: draft.deliverAfter))
                }
            }
            .navigationTitle("Encaisser")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Enregistrer") { viewModel.saveCollect() }.disabled(!draft.valid) }
        }
        .presentationDetents([.medium])
    }
}

/// Fiche d'une tâche (patron) : quoi, qui, échéance et heure limite, note ; statut, envoi par
/// WhatsApp, archivage ou suppression pour une tâche existante.
private struct TaskSheet: View {
    let draft: TaskDraft
    let state: OrderDetailState
    let viewModel: OrderDetailViewModel
    @Environment(\.openURL) private var openURL

    var body: some View {
        let existing = draft.id != nil
        let team = state.team.filter { $0.active || $0.id == draft.assigneeId }
        NavigationStack {
            Form {
                Section("Quoi") {
                    TextField("Coupe, couture, broderie…", text: Binding(get: { draft.title }, set: { viewModel.setTaskTitle(text: $0) }))
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            ForEach(OrderViewModelsKt.TaskTypes, id: \.self) { type in
                                Button(type) { viewModel.setTaskTitle(text: type) }
                                    .buttonStyle(.bordered)
                                    .tint(draft.title == type ? Theme.accent : .secondary)
                            }
                        }
                    }
                }
                Section("Qui") {
                    Picker("Confiée à", selection: Binding(get: { draft.assigneeId ?? "" }, set: { viewModel.setTaskAssignee(memberId: $0.isEmpty ? nil : $0) })) {
                        Text("Personne").tag("")
                        ForEach(team, id: \.id) { Text($0.name).tag($0.id) }
                    }
                }
                Section("Échéance") {
                    Toggle("Échéance", isOn: Binding(get: { draft.dueDate != nil }, set: { viewModel.setTaskDue(date: $0 ? state.today : nil) })).tint(Theme.accent)
                    if let due = draft.dueDate {
                        DateTimeRows(label: "Pour le", date: due, time: draft.dueTime, from: state.today,
                                     onDate: { viewModel.setTaskDue(date: $0) }, onTime: { viewModel.setTaskDueTime(time: $0) })
                    }
                }
                Section("Note") {
                    TextField("Consignes, détails…", text: Binding(get: { draft.note }, set: { viewModel.setTaskNote(text: $0) }), axis: .vertical)
                }
                if existing {
                    Section("Statut") {
                        Picker("Statut", selection: Binding(get: { draft.status }, set: { viewModel.setTaskStatus(status: $0) })) {
                            ForEach(TaskStatus.entries, id: \.self) { Text($0.label).tag($0) }
                        }
                        .pickerStyle(.segmented)
                        if draft.status == .cancelled {
                            TextField("Motif de l’annulation", text: Binding(get: { draft.cancelReason }, set: { viewModel.setTaskCancelReason(text: $0) }))
                        }
                    }
                    Section {
                        if let member = state.member(id: draft.assigneeId), !member.phoneNumber.isEmpty {
                            Button { send(to: member.phoneNumber) } label: { Label("Envoyer par WhatsApp", systemImage: "paperplane") }
                        }
                        if draft.archived || draft.status == .done || draft.status == .cancelled {
                            Button(draft.archived ? "Désarchiver" : "Archiver") { viewModel.toggleArchiveTask() }
                        }
                        if draft.status == .todo {
                            Button("Supprimer (créée par erreur)", role: .destructive) { viewModel.deleteTask() }
                        }
                    }
                }
            }
            .navigationTitle(existing ? "Tâche" : "Nouvelle tâche")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Enregistrer") { viewModel.saveTask() }.disabled(!draft.canSave) }
        }
    }

    /// Message WhatsApp : la tâche, la commande, l'échéance, la note et les mesures.
    private func send(to phone: String) {
        guard let order = state.order else { return }
        var lines = ["\(draft.title) — \(order.title) de \(order.clientName)"]
        if let due = draft.dueDate { lines.append("Pour le \(Format.shared.dayDateTime(date: due, time: draft.dueTime))") }
        if !draft.note.isEmpty { lines.append(draft.note) }
        for def in state.measurementFields {
            if let v = order.measurements[def.id] {
                lines.append("• \(def.name)\(def.code.isEmpty ? "" : " (\(def.code))") : \(Format.shared.measurementWithUnit(cm: v.doubleValue, unit: Format.shared.unit))")
            }
        }
        if let url = URL(string: Messages.shared.whatsappUrl(phone: phone, text: lines.joined(separator: "\n"))) { openURL(url) }
    }
}
