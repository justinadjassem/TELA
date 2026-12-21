import SwiftUI
import Shared

// Éléments de saisie communs (étape 11b) : dates et heures natives, formulaire de mesures, montants.

enum Dates {
    static let calendar = Calendar(identifier: .gregorian)

    static func swift(_ date: Kotlinx_datetimeLocalDate, _ time: Kotlinx_datetimeLocalTime? = nil) -> Date {
        var c = DateComponents()
        c.year = Int(date.year)
        c.month = Int(IosApp.shared.monthNumber(date: date))
        c.day = Int(date.day)
        c.hour = Int(time?.hour ?? 9)
        c.minute = Int(time?.minute ?? 0)
        return calendar.date(from: c) ?? Date()
    }

    static func local(_ date: Date) -> Kotlinx_datetimeLocalDate {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        return IosApp.shared.date(year: Int32(c.year!), month: Int32(c.month!), day: Int32(c.day!))
    }

    static func time(_ date: Date) -> Kotlinx_datetimeLocalTime {
        let c = calendar.dateComponents([.hour, .minute], from: date)
        return IosApp.shared.time(hour: Int32(c.hour!), minute: Int32(c.minute!))
    }
}

/// Date et heure facultative d'un rendez-vous : sans heure, « Dans la journée ».
struct DateTimeRows: View {
    let label: String
    let date: Kotlinx_datetimeLocalDate
    let time: Kotlinx_datetimeLocalTime?
    let from: Kotlinx_datetimeLocalDate?
    let onDate: (Kotlinx_datetimeLocalDate) -> Void
    let onTime: (Kotlinx_datetimeLocalTime?) -> Void

    var body: some View {
        let lower = from.map { Dates.swift($0) } ?? .distantPast
        DatePicker(label, selection: Binding(get: { Dates.swift(date) }, set: { onDate(Dates.local($0)) }), in: min(lower, Dates.swift(date))..., displayedComponents: .date)
        Toggle("Heure", isOn: Binding(get: { time != nil }, set: { onTime($0 ? IosApp.shared.time(hour: 10, minute: 0) : nil) }))
        if time != nil {
            DatePicker("À", selection: Binding(get: { Dates.swift(date, time) }, set: { onTime(Dates.time($0)) }), displayedComponents: .hourAndMinute)
        }
    }
}

extension BodyZone {
    var label: String { self == .upper ? "Haut du corps" : "Bas du corps" }
}

/// Formulaire de mesures : une ligne par mesure, par partie du corps ; « fiche : … » quand la
/// valeur diffère de la fiche du client.
struct MeasurementsFormView: View {
    let fields: [MeasurementDefinition]
    let drafts: [String: String]
    let invalid: Set<String>
    let reference: [String: KotlinDouble]
    let onChange: (String, String) -> Void

    var body: some View {
        zoneSection(fields.filter { $0.bodyZone == .upper }, label: BodyZone.upper.label)
        zoneSection(fields.filter { $0.bodyZone == .lower }, label: BodyZone.lower.label)
        if !invalid.isEmpty {
            Section {
                Text(Format.shared.unit == .inch
                     ? "Vérifiez les valeurs en rouge : un nombre en pouces, par exemple 16, 16 1/4 ou 16,25."
                     : "Vérifiez les valeurs en rouge : un nombre en centimètres, par exemple 41 ou 41,5.")
                    .foregroundStyle(.red)
            }
        }
    }

    @ViewBuilder
    private func zoneSection(_ section: [MeasurementDefinition], label: String) -> some View {
        if !section.isEmpty {
            let filled = section.filter { !(drafts[$0.id] ?? "").isEmpty }.count
            Section {
                ForEach(section, id: \.id) { def in row(def) }
            } header: {
                HStack {
                    Text(label)
                    Spacer()
                    Text("\(filled) sur \(section.count)").textCase(nil)
                }
            }
        }
    }

    @ViewBuilder
    private func row(_ def: MeasurementDefinition) -> some View {
        let draft = drafts[def.id] ?? ""
        let card = reference[def.id]
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    Text(def.name)
                    if !def.code.isEmpty { Text(def.code).font(.caption2.weight(.semibold)).foregroundStyle(.secondary) }
                }
                if let card, Format.shared.resolveMeasurement(text: draft, original: card, unit: Format.shared.unit)?.doubleValue != card.doubleValue {
                    Text("fiche : \(Format.shared.measurementWithUnit(cm: card.doubleValue, unit: Format.shared.unit))").font(.caption).foregroundStyle(Theme.accent)
                }
            }
            Spacer()
            TextField("—", text: Binding(get: { draft }, set: { onChange(def.id, $0) }))
                .keyboardType(.decimalPad)
                .multilineTextAlignment(.trailing)
                .frame(width: 90)
                .foregroundStyle(invalid.contains(def.id) ? .red : .primary)
            Text(Fmt.unit()).foregroundStyle(.secondary)
        }
    }
}

/// Montant en francs, au clavier numérique.
struct AmountField: View {
    let label: String
    let digits: String
    let onChange: (String) -> Void

    var body: some View {
        HStack {
            Text(label)
            Spacer()
            TextField("0", text: Binding(get: { digits }, set: { onChange($0) }))
                .keyboardType(.numberPad)
                .multilineTextAlignment(.trailing)
                .font(.title3)
            Text("F").foregroundStyle(.secondary)
        }
    }
}

/// Prix et avance (écran 12) : avances proposées (aucune, ~25 %, ~50 %) ou montant libre.
struct PaymentRows: View {
    let payment: PaymentDraft
    let onPrice: (String) -> Void
    let onChoice: (AdvanceChoice) -> Void
    let onCustom: (String) -> Void

    var body: some View {
        Section("Prix") {
            AmountField(label: "Prix", digits: payment.priceInput, onChange: onPrice)
        }
        if payment.price > 0 {
            let low = (payment.advanceSuggestions.first as? KotlinLong)?.int64Value ?? 0
            let high = (payment.advanceSuggestions.second as? KotlinLong)?.int64Value ?? 0
            Section {
                Picker("Avance", selection: Binding(get: { payment.advanceChoice }, set: { onChoice($0) })) {
                    Text("Aucune").tag(AdvanceChoice.none)
                    if low > 0 { Text(Format.shared.thousands(value: low)).tag(AdvanceChoice.low) }
                    if high > 0 && high != low { Text(Format.shared.thousands(value: high)).tag(AdvanceChoice.high) }
                    Text("Autre").tag(AdvanceChoice.other)
                }
                .pickerStyle(.segmented)
                if payment.advanceChoice == .other {
                    AmountField(label: "Avance", digits: payment.customAdvanceInput, onChange: onCustom)
                }
                LabeledContent("Reste à payer", value: Fmt.amount(payment.remaining)).fontWeight(.semibold)
            } header: {
                Text("Avance")
            }
        }
    }
}
