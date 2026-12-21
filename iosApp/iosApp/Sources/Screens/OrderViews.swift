import SwiftUI
import Shared

/// Commandes en cours, par échéance (écran 04).
struct OrdersView: View {
    let finances: Bool
    @StateObject private var screen = KotlinScreen<OrdersViewModel, OrdersState>(IosApp.shared.orders()) { $0.state }
    @State private var path: [Route] = []

    var body: some View {
        NavigationStack(path: $path) {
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
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
        .onChange(of: screen.state.groups?.count ?? 0) { _, _ in
            guard DebugLaunch.openFirst, path.isEmpty, let item = (screen.state.groups?.first?.second as? [OrderItem])?.first else { return }
            if let group = item as? OrderItemGroup {
                path = [.group(group.group.id)]
                // TELA_OPEN_DEPTH=2 : jusqu'à la commande du premier membre.
                if ProcessInfo.processInfo.environment["TELA_OPEN_DEPTH"] == "2", let member = group.members.first { path.append(.order(member.id)) }
            }
            if let single = item as? OrderItemSingle { path = [.order(single.order.id)] }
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

/// Détail d'une commande (écran 05) : statut, dates, tissu, montants, mesures, tâches.
struct OrderDetailView: View {
    let finances: Bool
    @StateObject private var screen: KotlinScreen<OrderDetailViewModel, OrderDetailState>

    init(orderId: String, finances: Bool) {
        self.finances = finances
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.orderDetail(orderId: orderId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Group {
            if let order = s.order {
                List {
                    Section {
                        NavigationLink(value: Route.client(order.clientId)) { Text(order.clientName).foregroundStyle(.secondary) }
                        statusPicker(order)
                        if let fitting = order.fittingDate { LabeledContent("Essayage", value: Fmt.day(fitting)) }
                        if let delivery = order.deliveryDate { LabeledContent("Livraison", value: Fmt.day(delivery)) }
                        if let fabric = order.fabric { LabeledContent("Tissu", value: fabric.name) }
                    }
                    if finances && order.price > 0 {
                        Section("Paiement") {
                            LabeledContent("Prix", value: Fmt.amount(order.price))
                            LabeledContent("Avance", value: Fmt.amount(order.advance))
                            ForEach(order.payments, id: \.id) { payment in
                                LabeledContent("Versement du \(Fmt.day(payment.paidOn))", value: Fmt.amount(payment.amount))
                            }
                            LabeledContent("Reste à payer", value: order.remainingToPay > 0 ? Fmt.amount(order.remainingToPay) : "Tout est payé")
                                .fontWeight(.semibold)
                        }
                    }
                    Section {
                        MeasurementGridView(fields: s.measurementFields, values: order.measurements)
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
                                VStack(alignment: .leading) {
                                    Text(task.title)
                                    Text(assignee(task, s)).font(.caption).foregroundStyle(.secondary)
                                }
                                Spacer()
                                if task.status.next != nil && canAdvanceTasks {
                                    Button(task.status.label) { screen.viewModel.advanceTask(task: task) }
                                        .buttonStyle(.bordered)
                                } else {
                                    StatusBadge(text: task.status.label)
                                }
                            }
                        }
                    }
                }
                .navigationTitle(order.title)
            } else {
                Loading()
            }
        }
        .navigationBarTitleDisplayMode(.large)
    }

    @ViewBuilder
    private func statusPicker(_ order: Order) -> some View {
        if Session.shared.permissions.orders {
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
        return [name, task.dueDate.map { "pour le \(Fmt.day($0))" }].compactMap { $0 }.joined(separator: " · ")
    }
}

/// Commande de groupe : responsable, livraison, montants, membres (écran 17, consultation).
struct GroupDetailView: View {
    let finances: Bool
    @StateObject private var screen: KotlinScreen<GroupViewModel, GroupState>

    init(groupId: String, finances: Bool) {
        self.finances = finances
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.group(groupId: groupId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Group {
            if let group = s.group {
                List {
                    Section {
                        if let payer = s.payer { LabeledContent("Responsable", value: payer.name) }
                        LabeledContent("Livraison", value: group.deliveryDate.map { Fmt.day($0) } ?? "À fixer")
                        if finances && group.confirmed {
                            LabeledContent("Prix", value: Fmt.amount(group.price))
                            ForEach(group.payments, id: \.id) { payment in
                                LabeledContent("Versement du \(Fmt.day(payment.paidOn))", value: Fmt.amount(payment.amount))
                            }
                            LabeledContent("Reste à payer", value: Fmt.amount(group.remainingToPay)).fontWeight(.semibold)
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
                    }
                }
                .navigationTitle(group.name)
            } else {
                Loading()
            }
        }
    }
}
