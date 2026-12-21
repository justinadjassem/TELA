import SwiftUI
import Shared

// Éléments communs des écrans SwiftUI : libellés français, mise en forme, petites vues.

enum Route: Hashable {
    case order(String)
    case group(String)
    case client(String)
}

extension OrderStatus {
    var label: String {
        switch self {
        case .todo: "À faire"
        case .inprogress: "En cours"
        case .fitting: "Essayage"
        case .ready: "Prêt"
        default: "Livré"
        }
    }
}

extension TaskStatus {
    var label: String {
        switch self {
        case .todo: "À faire"
        case .inprogress: "En cours"
        case .done: "Fait"
        default: "Annulée"
        }
    }
}

enum Fmt {
    static func amount(_ francs: Int64) -> String { Format.shared.amount(francs: francs) }
    static func day(_ date: Kotlinx_datetimeLocalDate) -> String { Format.shared.shortDayDate(date: date) }
    static func longDay(_ date: Kotlinx_datetimeLocalDate) -> String {
        let text = Format.shared.longDate(date: date).replacingOccurrences(of: ",", with: "")
        return text.prefix(1).uppercased() + text.dropFirst()
    }
    static func measure(_ cm: Double) -> String { Format.shared.measurement(cm: cm, unit: Format.shared.unit) }
    static func unit() -> String { Format.shared.unitSymbol(unit: Format.shared.unit) }
    static func phone(_ number: String) -> String { PhoneRules.shared.display(international: number) }
}

/// Pastille de statut (une seule couleur, comme sur Android).
struct StatusBadge: View {
    let text: String
    var body: some View {
        HStack(spacing: 6) {
            Circle().fill(Color.secondary.opacity(0.6)).frame(width: 7, height: 7)
            Text(text).font(.subheadline)
        }
        .foregroundStyle(.primary)
    }
}

/// Grille des mesures : valeur en grand, nom court et code dessous.
struct MeasurementGridView: View {
    let fields: [MeasurementDefinition]
    let values: [String: KotlinDouble]

    var body: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), alignment: .topLeading), count: 3), spacing: 16) {
            ForEach(fields, id: \.id) { def in
                VStack(alignment: .leading, spacing: 2) {
                    Text(values[def.id].map { Fmt.measure($0.doubleValue) } ?? "—")
                        .font(.title2.weight(.regular))
                        .foregroundStyle(values[def.id] == nil ? .tertiary : .primary)
                    HStack(spacing: 4) {
                        Text(def.shortName)
                        if !def.code.isEmpty { Text(def.code).fontWeight(.semibold).foregroundStyle(.tertiary) }
                    }
                    .font(.caption)
                    .foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .padding(.vertical, 4)
    }
}

/// Écran vide le temps du chargement.
struct Loading: View {
    var body: some View { ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity) }
}

/// Pile de navigation d'un onglet : les écrans y poussent une fiche (commande créée, client…).
@MainActor
final class Navigator: ObservableObject {
    @Published var path = NavigationPath()
    func push<T: Hashable>(_ value: T) { path.append(value) }
}

/// Ouvre la nouvelle commande en plein écran ; la commande enregistrée (ou le groupe créé)
/// s'ouvre ensuite dans l'onglet.
struct NewOrderButton: ViewModifier {
    @Binding var isPresented: Bool
    let clientId: String?
    let finances: Bool
    @EnvironmentObject private var navigator: Navigator

    func body(content: Content) -> some View {
        content.fullScreenCover(isPresented: $isPresented) {
            NewOrderFlow(
                clientId: clientId, finances: finances,
                onOrderSaved: { id in isPresented = false; navigator.push(Route.order(id)) },
                onGroupCreated: { id in isPresented = false; navigator.push(Route.group(id)) }
            )
        }
    }
}

extension View {
    func newOrderCover(_ isPresented: Binding<Bool>, clientId: String? = nil, finances: Bool) -> some View {
        modifier(NewOrderButton(isPresented: isPresented, clientId: clientId, finances: finances))
    }
}
