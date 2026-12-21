import SwiftUI
import Shared

/// Accueil (maquette A1 à A3) : la journée à l'heure, ce qui est à traiter, l'argent ; « Bien
/// démarrer » pour un atelier neuf. Composants natifs d'iOS, couleurs TELA.
struct HomeView: View {
    let isOwner: Bool
    let finances: Bool
    @StateObject private var screen = KotlinScreen<HomeViewModel, HomeState>(IosApp.shared.home()) { $0.state }
    @StateObject private var navigator = Navigator()
    @State private var creatingClient = false
    @State private var creatingOrder = false

    var body: some View {
        NavigationStack(path: $navigator.path) {
            Group {
                if let s = screen.state.summary {
                    content(s)
                } else {
                    Loading()
                }
            }
            .navigationTitle(greeting)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { screen.viewModel.openNotifications() } label: {
                        Image(systemName: "bell")
                            .overlay(alignment: .topTrailing) {
                                if screen.state.unreadAlerts { Circle().fill(.red).frame(width: 8, height: 8).offset(x: 2, y: -2) }
                            }
                    }
                    .accessibilityLabel("Rappels")
                }
            }
            .navigationDestination(for: HomeRoute.self) { route in
                switch route {
                case .agenda(let date): AgendaView(date: date, finances: finances)
                case .templates: TemplatesList()
                case .route(let r): RouteDestination(route: r, finances: finances)
                }
            }
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
            .sheet(isPresented: Binding(
                get: { screen.state.sheet is HomeSheetNotifications },
                set: { if !$0 { screen.viewModel.closeSheet() } }
            )) {
                NotificationsSheet(alerts: screen.state.summary?.alerts ?? [], today: screen.state.summary?.today, workshop: screen.state.workshopName)
            }
            .sheet(isPresented: Binding(
                get: { screen.state.sheet is HomeSheetDebts },
                set: { if !$0 { screen.viewModel.closeSheet() } }
            )) {
                DebtsSheet(debts: screen.state.summary?.debts ?? [], finances: finances)
            }
        }
        .environmentObject(navigator)
        .newOrderCover($creatingOrder, finances: finances)
        .sheet(isPresented: $creatingClient) {
            NewClientFlow(finances: finances) { route in
                creatingClient = false
                if let route { navigator.push(route) }
            }
        }
    }

    private var greeting: String {
        let first = (Session.shared.access as? AccessStaff)?.name.split(separator: " ").first.map(String.init)
            ?? screen.state.summary?.firstName ?? ""
        return first.isEmpty ? "Bonjour" : "Bonjour \(first)"
    }

    private var newWorkshop: Bool { screen.state.onboarding != nil && screen.state.orders.isEmpty }

    @ViewBuilder
    private func content(_ s: HomeSummary) -> some View {
        List {
            Section {
                EmptyView()
            } header: {
                VStack(alignment: .leading, spacing: 2) {
                    Text(Fmt.longDay(s.today))
                    Text(subtitle(s)).font(.body).foregroundStyle(.secondary).textCase(nil)
                }
            }

            if let steps = screen.state.onboarding {
                Section("Bien démarrer") {
                    OnboardingRows(
                        steps: steps, templateCount: Int(screen.state.templateCount),
                        onClient: { creatingClient = true }, onOrder: { creatingOrder = true }, onTemplates: { navigator.push(HomeRoute.templates) }
                    )
                }
            }

            Section {
                WeekStrip(summary: s) { navigator.push(HomeRoute.agenda(Fmt.iso($0))) }
            } header: {
                HStack { Text("Cette semaine"); Spacer(); Text(Format.shared.weekRange(s)).textCase(nil) }
            }

            if newWorkshop {
                Section { Text("Vos essayages, livraisons et tâches apparaîtront ici dès votre première commande.").foregroundStyle(.secondary) }
            } else {
                Section {
                    if s.todayAppointments.isEmpty {
                        FreeDay(next: s.nextAppointment) { navigator.push(HomeRoute.agenda(Fmt.iso($0))) }
                    } else {
                        ForEach(Array(s.todayAppointments.enumerated()), id: \.offset) { _, a in
                            NavigationLink(value: Route.order(a.orderId)) { AppointmentRow(appointment: a, today: s.today, finances: finances) }
                        }
                    }
                } header: {
                    HStack {
                        Text("Aujourd’hui")
                        Spacer()
                        Button("Agenda") { navigator.push(HomeRoute.agenda(nil)) }.font(.subheadline).textCase(nil)
                    }
                }

                if !s.alerts.isEmpty {
                    Section {
                        ForEach(Array(s.alerts.enumerated()), id: \.offset) { _, alert in
                            ToDoRow(alert: alert, today: s.today, workshop: screen.state.workshopName)
                        }
                    } header: {
                        HStack { Text("À traiter"); Text("\(s.alerts.count)").foregroundStyle(Theme.accent) }
                    }
                }

                if finances {
                    Section("Argent") {
                        Button { screen.viewModel.openDebts() } label: { MoneyCard(summary: s) }
                            .buttonStyle(.plain)
                            .disabled(s.debts.isEmpty)
                    }
                }
            }
        }
    }

    private func subtitle(_ s: HomeSummary) -> String {
        if newWorkshop { return "Bienvenue dans TELA. Voici comment bien démarrer." }
        let meetings = s.meetingsToday
        if meetings.isEmpty { return "Rien de prévu aujourd’hui." }
        guard let first = meetings.first(where: { $0.time != nil })?.time else { return "\(meetings.count) rendez-vous aujourd’hui." }
        let time = Format.shared.time(time: first)
        return meetings.count == 1 ? "1 rendez-vous aujourd’hui, à \(time)." : "\(meetings.count) rendez-vous aujourd’hui, le premier à \(time)."
    }
}

enum HomeRoute: Hashable {
    case agenda(String?)
    case templates
    case route(Route)
}

extension Fmt {
    static func iso(_ date: Kotlinx_datetimeLocalDate) -> String { date.description() }
}

extension Format {
    /// « 21 – 27 déc. »
    func weekRange(_ s: HomeSummary) -> String {
        guard let from = s.week.first?.date, let to = s.week.last?.date else { return "" }
        return from.month == to.month ? "\(from.day) – \(shortDate(date: to))" : "\(shortDate(date: from)) – \(shortDate(date: to))"
    }
}

private struct OnboardingRows: View {
    let steps: Onboarding
    let templateCount: Int
    let onClient: () -> Void
    let onOrder: () -> Void
    let onTemplates: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack { Text("\(steps.doneCount) étape sur 4"); Spacer(); Text("Environ 5 min") }.font(.caption).foregroundStyle(.secondary)
            ProgressView(value: Double(steps.doneCount), total: 4).tint(.green)
        }
        Step(n: 1, title: "Créer votre atelier", hint: "Fait", done: true)
        Button(action: onClient) {
            Step(n: 2, title: "Ajouter votre premier client", hint: "Depuis vos contacts ou à la main", done: steps.hasClient)
        }
        .buttonStyle(.plain)
        .disabled(steps.hasClient)
        Button(action: onOrder) {
            Step(n: 3, title: "Créer votre première commande", hint: "Modèle, tissu, mesures et prix", done: steps.hasOrder)
        }
        .buttonStyle(.plain)
        .disabled(steps.hasOrder)
        Button(action: onTemplates) {
            Step(n: 4, title: "Vérifier vos gabarits", hint: "\(templateCount) gabarits prêts, à adapter à votre façon", done: steps.templatesChecked)
        }
        .buttonStyle(.plain)
        .disabled(steps.templatesChecked)
    }

    private struct Step: View {
        let n: Int
        let title: String
        let hint: String
        let done: Bool
        var body: some View {
            HStack(spacing: 12) {
                Image(systemName: done ? "checkmark.circle.fill" : "\(n).circle")
                    .font(.title3)
                    .foregroundStyle(done ? .green : .secondary)
                VStack(alignment: .leading) {
                    Text(title).foregroundStyle(done ? .green : .primary)
                    Text(hint).font(.caption).foregroundStyle(.secondary)
                }
            }
        }
    }
}

/// Les 7 prochains jours : aujourd'hui en orange, « N rdv » sous les jours chargés.
private struct WeekStrip: View {
    let summary: HomeSummary
    let onDay: (Kotlinx_datetimeLocalDate) -> Void
    private let letters = ["L", "M", "M", "J", "V", "S", "D"]

    var body: some View {
        HStack(spacing: 2) {
            ForEach(summary.week, id: \.date) { day in
                let isToday = day.date == summary.today
                let busy = day.appointments > 0
                Button { onDay(day.date) } label: {
                    VStack(spacing: 4) {
                        Text(letters[Int(day.date.dayOfWeek.ordinal)]).font(.caption).foregroundStyle(.secondary)
                        Text("\(day.date.day)")
                            .font(.headline)
                            .frame(width: 36, height: 36)
                            .background(Circle().fill(isToday ? Theme.accent : (busy ? Color(.tertiarySystemFill) : .clear)))
                            .foregroundStyle(isToday ? .black : .primary)
                        Text(busy ? "\(day.appointments) rdv" : " ").font(.caption2).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.plain)
            }
        }
    }
}

private struct FreeDay: View {
    let next: Appointment?
    let onSee: (Kotlinx_datetimeLocalDate) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Label("Journée libre", systemImage: "sun.max").font(.headline)
            if let next {
                let weekday = Format.shared.longDate(date: next.date).components(separatedBy: ",").first ?? ""
                let when = "\(weekday) \(next.date.day)" + (next.time.map { " à \(Format.shared.time(time: $0))" } ?? "")
                Text("Prochain rendez-vous \(when) : \(next.kind.label.lowercased()) de \(next.clientName).").foregroundStyle(.secondary)
                Button("Voir \(weekday)") { onSee(next.date) }.buttonStyle(.bordered)
            } else {
                Text("Aucun rendez-vous prévu pour le moment.").foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 4)
    }
}

extension AppointmentKind {
    var label: String {
        switch self {
        case .fitting: "Essayage"
        case .delivery: "Livraison"
        default: "Tâche"
        }
    }

    var icon: String {
        switch self {
        case .fitting: "scissors"
        case .delivery: "bag"
        default: "checkmark.square"
        }
    }

    var tint: Color {
        switch self {
        case .fitting: Theme.accent
        case .delivery: .blue
        default: .secondary
        }
    }
}

/// Ligne d'agenda : heure, type, client, et ce qu'il y a à faire.
struct AppointmentRow: View {
    let appointment: Appointment
    let today: Kotlinx_datetimeLocalDate
    let finances: Bool

    var body: some View {
        let a = appointment
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading) {
                if let time = a.time {
                    if a.isTask { Text("Avant").font(.caption2).foregroundStyle(.secondary) }
                    Text(Format.shared.time(time: time)).font(.subheadline.weight(.semibold))
                } else {
                    Text("Journée").font(.caption).foregroundStyle(.secondary)
                }
            }
            .frame(width: 56, alignment: .leading)
            VStack(alignment: .leading, spacing: 3) {
                Label(a.kind.label, systemImage: a.kind.icon)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(a.kind.tint)
                    .padding(.horizontal, 7).padding(.vertical, 3)
                    .background(RoundedRectangle(cornerRadius: 7).fill(a.kind.tint.opacity(0.15)))
                Text(a.clientName).font(.headline)
                Text(detail).font(.caption).foregroundStyle(.secondary)
            }
        }
    }

    private var detail: String {
        let a = appointment
        var parts = [a.title]
        switch a.kind {
        case .fitting: if let n = a.fittingNumber { parts.append("\(n)ᵉ essayage") }
        case .delivery: if finances && a.toCollect > 0 { parts.append("\(Fmt.amount(a.toCollect)) à encaisser") }
        default:
            if let title = a.orderTitle { parts.append(title) }
            if let d = a.orderDelivery { parts.append("livrée le \(Format.shared.shortDate(date: d))") }
        }
        return parts.joined(separator: " · ")
    }
}

/// Point « À traiter » avec son action (Prévenir, Relancer par WhatsApp) ou l'ouverture.
struct ToDoRow: View {
    let alert: HomeAlert
    let today: Kotlinx_datetimeLocalDate
    let workshop: String
    @Environment(\.openURL) private var openURL

    var body: some View {
        switch alert {
        case let late as HomeAlertLateOrder:
            row(icon: "clock", danger: true, title: "Commande en retard",
                detail: "\(late.order.clientName) · \(late.order.title.lowercased()), prévue le \(late.order.deliveryDate.map { Format.shared.shortDate(date: $0) } ?? "")",
                action: late.clientPhone.isEmpty ? nil : ("Prévenir", {
                    open(phone: late.clientPhone, text: Messages.shared.lateOrder(clientName: late.order.clientName, orderTitle: late.order.title, workshop: workshop))
                }),
                route: .order(late.order.id))
        case let unpaid as HomeAlertUnpaidDelivered:
            row(icon: "banknote", danger: false, title: "Livrée, pas soldée",
                detail: "\(unpaid.order.clientName) · \(unpaid.order.title) · reste \(Fmt.amount(unpaid.order.remainingToPay))", action: nil, route: .order(unpaid.order.id))
        case let task as HomeAlertLateTask:
            row(icon: "clock", danger: true, title: "Tâche en retard",
                detail: [task.task.title, task.task.orderTitle, task.assignee].compactMap { $0 }.joined(separator: " · "), action: nil, route: .order(task.task.orderId))
        case let team as HomeAlertTeam:
            let r = team.reminder
            row(icon: "creditcard", danger: false, title: r.title, detail: r.text,
                action: (r.feeLabel != nil && r.dueDate != nil && !team.phone.isEmpty) ? ("Relancer", {
                    let name = r.title.components(separatedBy: " de ").dropFirst().joined(separator: " de ").replacingOccurrences(of: " en retard", with: "")
                    open(phone: team.phone, text: Messages.shared.feeReminder(name: name, feeLabel: r.feeLabel!, amount: r.amount, due: r.dueDate!, today: today, workshop: workshop))
                }) : nil,
                route: nil)
        default:
            EmptyView()
        }
    }

    private func open(phone: String, text: String) {
        if let url = URL(string: Messages.shared.whatsappUrl(phone: phone, text: text)) { openURL(url) }
    }

    @ViewBuilder
    private func row(icon: String, danger: Bool, title: String, detail: String, action: (String, () -> Void)?, route: Route?) -> some View {
        let content = HStack(spacing: 12) {
            Image(systemName: icon)
                .foregroundStyle(danger ? .red : Theme.accent)
                .frame(width: 34, height: 34)
                .background(RoundedRectangle(cornerRadius: 9).fill((danger ? Color.red : Theme.accent).opacity(0.15)))
            VStack(alignment: .leading) {
                Text(title).font(.subheadline.weight(.semibold))
                Text(detail).font(.caption).foregroundStyle(.secondary)
            }
            Spacer(minLength: 8)
            if let action { Button(action.0, action: action.1).buttonStyle(.bordered).controlSize(.small) }
        }
        if let route, action == nil {
            NavigationLink(value: route) { content }
        } else {
            content
        }
    }
}

private struct MoneyCard: View {
    let summary: HomeSummary
    var body: some View {
        let s = summary
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Label("Reste à encaisser", systemImage: "wallet.bifold").font(.subheadline).foregroundStyle(.secondary)
                Spacer()
                if !s.debts.isEmpty { Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary) }
            }
            HStack(alignment: .firstTextBaseline) {
                Text(Fmt.amount(s.toCollect)).font(.largeTitle.weight(.regular))
                if !s.debts.isEmpty { Text(s.debts.count == 1 ? "sur 1 commande" : "sur \(s.debts.count) commandes").font(.subheadline).foregroundStyle(.secondary) }
            }
            if s.totalDue > 0 {
                ProgressView(value: Double(s.collected), total: Double(s.totalDue)).tint(.primary)
                HStack {
                    Text("\(Fmt.amount(s.collected)) encaissés").font(.caption.weight(.semibold))
                    Spacer()
                    Text("sur \(Fmt.amount(s.totalDue))").font(.caption).foregroundStyle(.secondary)
                }
            }
        }
        .contentShape(Rectangle())
        .padding(.vertical, 4)
    }
}

private struct NotificationsSheet: View {
    let alerts: [HomeAlert]
    let today: Kotlinx_datetimeLocalDate?
    let workshop: String

    var body: some View {
        NavigationStack {
            List {
                if alerts.isEmpty { Text("Aucun rappel pour le moment.").foregroundStyle(.secondary) }
                if let today {
                    ForEach(Array(alerts.enumerated()), id: \.offset) { _, alert in ToDoRow(alert: alert, today: today, workshop: workshop) }
                }
            }
            .navigationTitle("Rappels")
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: Session.shared.finances) }
        }
        .environmentObject(Navigator())
        .presentationDetents([.medium, .large])
    }
}

private struct DebtsSheet: View {
    let debts: [Debt]
    let finances: Bool
    var body: some View {
        NavigationStack {
            List(debts, id: \.self) { debt in
                NavigationLink(value: debt.orderId.map { Route.order($0) } ?? Route.group(debt.groupId ?? "")) {
                    HStack {
                        VStack(alignment: .leading) {
                            Text(debt.debtor)
                            Text(debt.delivered ? "\(debt.subject) · livrée" : [debt.subject, debt.deliveryDate.map { Fmt.day($0) }].compactMap { $0 }.joined(separator: " · "))
                                .font(.subheadline).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text(Fmt.amount(debt.remaining))
                    }
                }
            }
            .navigationTitle("Reste à encaisser")
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
        .environmentObject(Navigator())
        .presentationDetents([.medium, .large])
    }
}

/// Agenda jour par jour, ouvert sur un jour ou sur aujourd'hui.
struct AgendaView: View {
    let finances: Bool
    @StateObject private var screen: KotlinScreen<AgendaViewModel, AgendaState>

    init(date: String?, finances: Bool) {
        self.finances = finances
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.agenda(date: date)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        ScrollViewReader { proxy in
            List {
                if let days = s.days {
                    if days.isEmpty { Text("Aucun rendez-vous ni tâche à venir.").foregroundStyle(.secondary) }
                    ForEach(days, id: \.date) { day in
                        Section {
                            if day.appointments.isEmpty { Text("Rien de prévu ce jour-là.").foregroundStyle(.secondary) }
                            ForEach(Array(day.appointments.enumerated()), id: \.offset) { _, a in
                                NavigationLink(value: Route.order(a.orderId)) { AppointmentRow(appointment: a, today: s.today, finances: finances) }
                            }
                        } header: {
                            Text(Fmt.longDay(day.date)).foregroundStyle(day.date == s.today ? Theme.accent : .secondary)
                        }
                        .id(Fmt.iso(day.date))
                    }
                }
            }
            .onChange(of: s.days?.count ?? 0) { _, _ in proxy.scrollTo(Fmt.iso(s.focus), anchor: .top) }
        }
        .navigationTitle("Agenda")
        .navigationBarTitleDisplayMode(.inline)
    }
}
