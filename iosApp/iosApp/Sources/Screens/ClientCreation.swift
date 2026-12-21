import SwiftUI
import ContactsUI
import Shared

/// Nouveau client (écran 20) : nom et numéro, ou import depuis les contacts de l'iPhone (sélecteur
/// natif, sans demander l'accès à tout le carnet).
struct NewClientView: View {
    let onSaved: (String) -> Void
    @StateObject private var screen = KotlinScreen<NewClientViewModel, NewClientState>(IosApp.shared.doNewClient()) { $0.state }
    @State private var picking = false

    var body: some View {
        let s = screen.state
        Form {
            if !s.fromContact {
                Section {
                    Button { picking = true } label: { Label("Importer depuis les contacts", systemImage: "person.crop.circle.badge.plus") }
                }
            }
            Section {
                TextField("Prénom et nom", text: Binding(get: { s.name }, set: { screen.viewModel.onNameChange(value: $0) }))
                    .textInputAutocapitalization(.words)
                HStack {
                    Text("+228").foregroundStyle(.secondary)
                    TextField("90 00 00 00", text: Binding(
                        get: { PhoneRules.shared.formatNational(digits: s.phoneDigits) },
                        set: { screen.viewModel.onPhoneChange(digits: String($0.filter(\.isNumber).prefix(8))) }
                    ))
                    .keyboardType(.phonePad)
                }
            } footer: {
                Text("Le numéro est facultatif.")
            }
        }
        .navigationTitle("Nouveau client")
        .toolbar {
            Button("Enregistrer") { screen.viewModel.save() }.disabled(!s.canSave)
        }
        .sheet(isPresented: $picking) {
            ContactPicker { name, phone in
                screen.viewModel.applyContact(contact: PhoneContact(name: name, phoneNumber: PhoneRules.shared.normalize(raw: phone) ?? ""))
            }
            .ignoresSafeArea()
        }
        .onChange(of: s.savedClientId) { _, id in
            if let id { onSaved(id) }
        }
    }
}

/// Sélecteur de contact natif (ContactsUI).
struct ContactPicker: UIViewControllerRepresentable {
    let onPick: (String, String) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(onPick: onPick) }

    func makeUIViewController(context: Context) -> CNContactPickerViewController {
        let picker = CNContactPickerViewController()
        picker.delegate = context.coordinator
        picker.displayedPropertyKeys = [CNContactPhoneNumbersKey]
        return picker
    }

    func updateUIViewController(_ uiViewController: CNContactPickerViewController, context: Context) {}

    final class Coordinator: NSObject, CNContactPickerDelegate {
        let onPick: (String, String) -> Void
        init(onPick: @escaping (String, String) -> Void) { self.onPick = onPick }

        func contactPicker(_ picker: CNContactPickerViewController, didSelect contact: CNContact) {
            let name = CNContactFormatter.string(from: contact, style: .fullName) ?? ""
            onPick(name, contact.phoneNumbers.first?.value.stringValue ?? "")
        }
    }
}

/// Après l'enregistrement d'un client : « Que voulez-vous faire ? ».
struct ClientCreatedView: View {
    let clientId: String
    let onMeasure: () -> Void
    let onOrder: () -> Void
    let onDone: () -> Void

    var body: some View {
        List {
            Section {
                Button(action: onMeasure) { Label("Prendre ses mesures", systemImage: "ruler") }
                if Session.shared.permissions.orders {
                    Button(action: onOrder) { Label("Nouvelle commande", systemImage: "list.clipboard") }
                }
                Button(action: onDone) { Label("Plus tard", systemImage: "clock") }
            } footer: {
                Text("Modèle, tissu, livraison et prix")
            }
        }
        .navigationTitle("Que voulez-vous faire ?")
        .navigationBarBackButtonHidden()
    }
}

/// Mesures d'un client (écran 22 · Modifier) : une nouvelle version, l'ancienne reste dans l'historique.
struct EditClientMeasurementsView: View {
    @StateObject private var screen: KotlinScreen<EditMeasurementsViewModel, EditMeasurementsState>
    @Environment(\.dismiss) private var dismiss

    init(clientId: String, templateId: String?) {
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.editMeasurements(clientId: clientId, templateId: templateId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Form {
            MeasurementsFormView(
                fields: s.fields, drafts: s.drafts, invalid: s.invalidIds,
                reference: [:], onChange: { screen.viewModel.onChange(id: $0, value: $1) }
            )
        }
        .navigationTitle(s.client?.name ?? "Mesures")
        .toolbar {
            Button("Enregistrer") { screen.viewModel.save() }.disabled(!s.invalidIds.isEmpty || s.client == nil)
        }
        .onChange(of: s.saved) { _, saved in if saved { dismiss() } }
    }
}

/// Mesures d'une commande : une valeur différente de la fiche est « ajustée » pour cette commande.
struct EditOrderMeasurementsView: View {
    @StateObject private var screen: KotlinScreen<EditOrderMeasurementsViewModel, EditOrderMeasurementsState>
    @Environment(\.dismiss) private var dismiss

    init(orderId: String) {
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.editOrderMeasurements(orderId: orderId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Form {
            MeasurementsFormView(
                fields: s.fields, drafts: s.drafts, invalid: s.invalidIds,
                reference: s.client?.measurements ?? [:], onChange: { screen.viewModel.onChange(id: $0, value: $1) }
            )
            if s.order?.groupId != nil {
                Section {
                    Toggle("Mesures vérifiées", isOn: Binding(get: { s.validated }, set: { _ in screen.viewModel.toggleValidated() }))
                }
            }
        }
        .navigationTitle("Mesures")
        .toolbar {
            Button("Enregistrer") { screen.viewModel.save() }.disabled(!s.invalidIds.isEmpty || s.order == nil)
        }
        .onChange(of: s.saved) { _, saved in if saved { dismiss() } }
    }
}
