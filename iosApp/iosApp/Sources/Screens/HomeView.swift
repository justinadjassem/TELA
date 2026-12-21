import SwiftUI
import Shared

/// Accueil : chiffres du jour, 7 prochains jours, À surveiller, Aujourd'hui, reste à encaisser.
struct HomeView: View {
    let isOwner: Bool
    let finances: Bool
    @StateObject private var screen = KotlinScreen<HomeViewModel, HomeState>(IosApp.shared.home()) { $0.state }
    @State private var showDebts = false

    var body: some View {
        NavigationStack {
            Group {
                if let s = screen.state.summary {
                    content(s)
                } else {
                    Loading()
                }
            }
            .navigationTitle(greeting)
            .navigationDestination(for: Route.self) { RouteDestination(route: $0, finances: finances) }
        }
    }

    private var greeting: String {
        let first = (Session.shared.access as? AccessStaff)?.name.split(separator: " ").first.map(String.init)
            ?? screen.state.summary?.firstName ?? ""
        return first.isEmpty ? "Bonjour" : "Bonjour \(first)"
    }

    @ViewBuilder
    private func content(_ s: HomeSummary) -> some View {
        List {
            Section {
                HStack(spacing: 10) {
                    Stat(value: Int(s.deliveriesToday), label: s.deliveriesToday == 1 ? "livraison" : "livraisons")
                    Stat(value: Int(s.fittingsToday), label: s.fittingsToday == 1 ? "essayage" : "essayages")
                    Stat(value: s.tasksDueToday.count, label: s.tasksDueToday.count == 1 ? "tâche due" : "tâches dues")
                }
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
            } header: {
                Text(Fmt.longDay(s.today))
            }

            Section("Les 7 prochains jours") {
                HStack {
                    ForEach(s.week, id: \.date) { day in
                        VStack(spacing: 6) {
                            Text(Format.shared.shortDay(date: day.date).prefix(1).uppercased()).font(.caption).foregroundStyle(.secondary)
                            Text("\(day.date.day)")
                                .font(.headline)
                                .frame(width: 34, height: 34)
                                .background(day.date == s.today ? Circle().fill(Color.primary) : Circle().fill(Color.clear))
                                .foregroundStyle(day.date == s.today ? Color(.systemBackground) : .primary)
                            Circle().fill(Theme.accent).frame(width: 5, height: 5).opacity(day.deliveries + day.fittings > 0 ? 1 : 0)
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
            }

            Section {
                if s.alerts.isEmpty {
                    Text("Rien d’urgent. Tout est à jour.").foregroundStyle(.secondary)
                }
                ForEach(Array(s.alerts.enumerated()), id: \.offset) { _, alert in
                    AlertRow(alert: alert)
                }
            } header: {
                HStack {
                    Text("À surveiller")
                    if !s.alerts.isEmpty { Text("\(s.alerts.count)").foregroundStyle(Theme.accent) }
                }
            }

            Section("Aujourd’hui") {
                if s.todayItems.isEmpty {
                    Text("Rien de prévu aujourd’hui.").foregroundStyle(.secondary)
                }
                ForEach(s.todayItems, id: \.order.id) { item in
                    NavigationLink(value: Route.order(item.order.id)) {
                        VStack(alignment: .leading) {
                            Text(item.order.clientName)
                            Text("\(item.isDelivery ? "Livraison" : "Essayage") · \(item.order.title)").font(.subheadline).foregroundStyle(.secondary)
                        }
                    }
                }
            }

            if finances {
                Section {
                    Button { showDebts = true } label: {
                        HStack {
                            VStack(alignment: .leading) {
                                Text("Reste à encaisser").foregroundStyle(.primary)
                                if !s.debts.isEmpty {
                                    Text(s.debts.count == 1 ? "1 commande" : "\(s.debts.count) commandes").font(.caption).foregroundStyle(.secondary)
                                }
                            }
                            Spacer()
                            Text(Fmt.amount(s.toCollect)).font(.title3).foregroundStyle(.primary)
                            if !s.debts.isEmpty { Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary) }
                        }
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .disabled(s.debts.isEmpty)
                }
            }
        }
        .sheet(isPresented: $showDebts) { DebtsSheet(debts: s.debts, finances: finances) }
    }
}

private struct Stat: View {
    let value: Int
    let label: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text("\(value)").font(.largeTitle)
            Text(label).font(.subheadline).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 16).fill(Color(.secondarySystemGroupedBackground)))
    }
}

private struct AlertRow: View {
    let alert: HomeAlert
    var body: some View {
        switch alert {
        case let late as HomeAlertLateOrder:
            NavigationLink(value: Route.order(late.order.id)) {
                Label("\(late.order.title) de \(late.order.clientName) : en retard de \(late.daysLate) j", systemImage: "clock.badge.exclamationmark")
            }
        case let unpaid as HomeAlertUnpaidDelivered:
            NavigationLink(value: Route.order(unpaid.order.id)) {
                Label("\(unpaid.order.title) livrée, reste \(Fmt.amount(unpaid.order.remainingToPay))", systemImage: "banknote")
            }
        case let task as HomeAlertLateTask:
            NavigationLink(value: Route.order(task.task.orderId)) {
                Label("\(task.task.title) (\(task.task.orderTitle)) en retard", systemImage: "scissors")
            }
        case let team as HomeAlertTeam:
            Label("\(team.reminder.title) — \(team.reminder.text)", systemImage: "person.badge.clock")
        default:
            EmptyView()
        }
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
        .presentationDetents([.medium, .large])
    }
}
