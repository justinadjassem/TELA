import SwiftUI
import Shared

/// Éditeur de gabarit (écran 24) : nom, mesures cochées par partie du corps ; toucher le code d'une
/// mesure la modifie, « Ajouter une mesure » en crée une.
struct TemplateEditorView: View {
    @StateObject private var screen: KotlinScreen<TemplateEditorViewModel, TemplateEditorState>
    @Environment(\.dismiss) private var dismiss
    let onSaved: (String) -> Void

    init(templateId: String?, onSaved: @escaping (String) -> Void = { _ in }) {
        self.onSaved = onSaved
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.templateEditor(templateId: templateId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Form {
            Section {
                TextField("Nom du gabarit", text: Binding(get: { s.name }, set: { screen.viewModel.onNameChange(value: $0) }))
                    .font(.title3)
                if s.nameMissing { Text("Donnez un nom au gabarit.").foregroundStyle(.red) }
            } footer: {
                Text("\(s.selected.count) mesures sur \(s.catalog.count)")
            }
            zone(.upper, s)
            zone(.lower, s)
            Section {
                Button { screen.viewModel.openNewMeasurement(zone: .upper) } label: { Label("Ajouter une mesure", systemImage: "plus") }
            }
            if !s.isNew {
                Section { Button("Supprimer ce gabarit", role: .destructive) { screen.viewModel.askDelete() } }
            }
        }
        .navigationTitle(s.isNew ? "Nouveau gabarit" : s.name)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { Button("Enregistrer") { screen.viewModel.save() } }
        .onChange(of: s.done) { _, done in
            if done {
                if let id = s.savedId { onSaved(id) }
                dismiss()
            }
        }
        .confirmationDialog("Supprimer « \(s.name) » ?", isPresented: Binding(get: { s.confirmDelete }, set: { if !$0 { screen.viewModel.cancelDelete() } }), titleVisibility: .visible) {
            Button("Supprimer", role: .destructive) { screen.viewModel.delete() }
        } message: {
            Text("Les fiches clients gardent toutes leurs mesures.")
        }
        .sheet(isPresented: Binding(get: { s.sheet != nil }, set: { if !$0 { screen.viewModel.closeSheet() } })) {
            if let draft = s.sheet { MeasurementSheet(draft: draft, viewModel: screen.viewModel) }
        }
    }

    @ViewBuilder
    private func zone(_ zone: BodyZone, _ s: TemplateEditorState) -> some View {
        let defs = s.section(zone: zone)
        if !defs.isEmpty {
            Section("\(zone.label) · \(defs.filter { s.selected.contains($0.id) }.count) sur \(defs.count)") {
                ForEach(defs, id: \.id) { def in
                    HStack {
                        Button { screen.viewModel.toggle(id: def.id) } label: {
                            HStack {
                                Image(systemName: s.selected.contains(def.id) ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(s.selected.contains(def.id) ? Theme.accent : .secondary)
                                Text(def.name).foregroundStyle(s.selected.contains(def.id) ? .primary : .secondary)
                            }
                        }
                        .buttonStyle(.plain)
                        Spacer()
                        // Le code est aussi le bouton de modification de la mesure.
                        Button(def.code.isEmpty ? "Code" : def.code) { screen.viewModel.openMeasurement(def: def) }
                            .buttonStyle(.bordered)
                            .controlSize(.small)
                            .accessibilityLabel("Modifier \(def.name)")
                    }
                }
            }
        }
    }
}

/// Ajouter ou modifier une mesure du catalogue : nom, code (en majuscules, unique), partie du corps.
private struct MeasurementSheet: View {
    let draft: MeasurementDraft
    let viewModel: TemplateEditorViewModel

    var body: some View {
        NavigationStack {
            Form {
                TextField("Nom de la mesure", text: Binding(get: { draft.name }, set: { viewModel.onDraftName(value: $0) }))
                TextField("Code", text: Binding(get: { draft.code }, set: { viewModel.onDraftCode(value: $0) }))
                    .textInputAutocapitalization(.characters)
                Picker("Partie du corps", selection: Binding(get: { draft.bodyZone }, set: { viewModel.onDraftZone(zone: $0) })) {
                    Text("Haut du corps").tag(BodyZone.upper)
                    Text("Bas du corps").tag(BodyZone.lower)
                }
                .pickerStyle(.segmented)
                if let error = draft.error {
                    Text(error == .namemissing ? "Donnez un nom à la mesure." : error == .codemissing ? "Donnez un code à la mesure." : "Ce code est déjà pris par une autre mesure.")
                        .foregroundStyle(.red)
                }
            }
            .navigationTitle(draft.id == nil ? "Nouvelle mesure" : "Modifier la mesure")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Enregistrer") { viewModel.saveDraft() } }
        }
        .presentationDetents([.medium])
    }
}
