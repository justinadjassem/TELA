import SwiftUI
import Shared

// Équipe (étapes 8b, 8c et 8d sur iPhone) : personnes, rôles, apprentissage, salaires, accès.

extension MemberKind {
    var label: String {
        switch self {
        case .apprentice: "Apprentissage"
        case .collaborator: "Salarié"
        default: "Autre"
        }
    }

    var hint: String {
        switch self {
        case .apprentice: "Contrat, frais, documents et examen d’apprentissage."
        case .collaborator: "Salaire versé chaque fin de mois."
        default: "Sans contrat ni salaire suivis."
        }
    }
}

func seniorityLabel(_ s: Seniority) -> String {
    "\(s.isSenior ? "Senior" : "Junior") de la promotion \(s.year)"
}

/// Équipe : les personnes actives, les anciens membres repliés, les rôles.
struct TeamView: View {
    @StateObject private var screen = KotlinScreen<TeamViewModel, TeamState>(IosApp.shared.team()) { $0.state }
    @State private var showFormer = false

    var body: some View {
        let s = screen.state
        List {
            Section {
                NavigationLink { RolesView() } label: {
                    LabeledContent("Rôles de l’équipe", value: "\(s.roles.filter { $0.active }.count)")
                }
            } footer: {
                Text("Apprentis et collaborateurs à qui confier des tâches.")
            }
            Section {
                if s.members != nil && s.active.isEmpty { Text("Personne pour l’instant. Ajoutez vos apprentis et collaborateurs avec +.").foregroundStyle(.secondary) }
                ForEach(s.active, id: \.id) { member in memberRow(member, s) }
            }
            if !s.former.isEmpty {
                Section {
                    DisclosureGroup("Anciens membres (\(s.former.count))", isExpanded: $showFormer) {
                        ForEach(s.former, id: \.id) { member in memberRow(member, s).foregroundStyle(.secondary) }
                    }
                }
            }
        }
        .navigationTitle("Équipe")
        .toolbar { Button { screen.viewModel.doNewMember() } label: { Image(systemName: "plus") }.accessibilityLabel("Ajouter une personne") }
        .sheet(isPresented: Binding(get: { s.sheet != nil }, set: { if !$0 { screen.viewModel.closeSheet() } })) {
            if let draft = s.sheet {
                NavigationStack {
                    Form { MemberDraftFields(draft: draft, roles: s.roles.filter { $0.active || $0.id == draft.roleId }, update: { change in screen.viewModel.updateSheet(change: { change($0) }) }) }
                        .navigationTitle("Nouvelle personne")
                        .navigationBarTitleDisplayMode(.inline)
                        .toolbar { Button("Enregistrer") { screen.viewModel.save() }.disabled(!draft.canSave) }
                }
            }
        }
    }

    private func memberRow(_ m: TeamMember, _ s: TeamState) -> some View {
        NavigationLink { MemberView(memberId: m.id) } label: {
            VStack(alignment: .leading) {
                Text(m.name)
                let open = (s.openTasks[m.id] as? KotlinInt)?.intValue ?? 0
                Text([
                    m.role.isEmpty ? nil : m.role,
                    (s.seniority[m.id] as? Seniority).map(seniorityLabel),
                    open > 0 ? (open == 1 ? "1 tâche en cours" : "\(open) tâches en cours") : nil,
                    m.leftOn.map { "Partie le \(Format.shared.shortDate(date: $0))" },
                ].compactMap { $0 }.joined(separator: " · "))
                .font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}

/// Nom, numéro et rôle d'une personne ; « + Nouveau rôle » dans la même feuille.
struct MemberDraftFields: View {
    let draft: MemberDraft_
    let roles: [Role]
    let update: (@escaping (MemberDraft_) -> MemberDraft_) -> Void

    var body: some View {
        Section {
            TextField("Prénom et nom", text: Binding(get: { draft.name }, set: { v in update { $0.doCopy(id: $0.id, name: String(v.prefix(60)), phoneDigits: $0.phoneDigits, roleId: $0.roleId, newRole: $0.newRole) } }))
                .textInputAutocapitalization(.words)
            HStack {
                Text("+228").foregroundStyle(.secondary)
                TextField("90 00 00 00", text: Binding(
                    get: { PhoneRules.shared.formatNational(digits: draft.phoneDigits) },
                    set: { v in update { $0.doCopy(id: $0.id, name: $0.name, phoneDigits: String(v.filter(\.isNumber).prefix(8)), roleId: $0.roleId, newRole: $0.newRole) } }
                ))
                .keyboardType(.phonePad)
            }
        }
        Section("Rôle") {
            Picker("Rôle", selection: Binding(
                get: { draft.newRole != nil ? "__new" : (draft.roleId ?? "") },
                set: { id in
                    update {
                        id == "__new"
                            ? $0.doCopy(id: $0.id, name: $0.name, phoneDigits: $0.phoneDigits, roleId: $0.roleId, newRole: $0.newRole ?? NewRoleDraft(name: "", kind: .collaborator, similar: nil))
                            : $0.doCopy(id: $0.id, name: $0.name, phoneDigits: $0.phoneDigits, roleId: id, newRole: nil)
                    }
                }
            )) {
                ForEach(roles, id: \.id) { Text($0.name).tag($0.id) }
                Text("Nouveau rôle…").tag("__new")
            }
            .pickerStyle(.inline)
            .labelsHidden()
            if let newRole = draft.newRole {
                TextField("Nom du rôle", text: Binding(get: { newRole.name }, set: { v in
                    update { $0.doCopy(id: $0.id, name: $0.name, phoneDigits: $0.phoneDigits, roleId: $0.roleId, newRole: NewRoleDraft(name: String(v.prefix(40)), kind: newRole.kind, similar: nil)) }
                }))
                Picker("Type", selection: Binding(get: { newRole.kind }, set: { k in
                    update { $0.doCopy(id: $0.id, name: $0.name, phoneDigits: $0.phoneDigits, roleId: $0.roleId, newRole: NewRoleDraft(name: newRole.name, kind: k, similar: nil)) }
                })) {
                    ForEach(MemberKind.entries, id: \.self) { Text($0.label).tag($0) }
                }
                Text(newRole.kind.hint).font(.caption).foregroundStyle(.secondary)
                if let similar = newRole.similar {
                    Text("Ce rôle ressemble à « \(similar.name) ».").foregroundStyle(Theme.accent)
                    Button("Utiliser « \(similar.name) »") {
                        update { $0.doCopy(id: $0.id, name: $0.name, phoneDigits: $0.phoneDigits, roleId: similar.id, newRole: nil) }
                    }
                }
            }
        }
    }
}

/// Fiche d'une personne : contrat d'apprentissage, frais, documents, examen, salaire, accès à
/// l'app, tâches.
struct MemberView: View {
    @StateObject private var screen: KotlinScreen<MemberViewModel, MemberState>
    @StateObject private var access: KotlinFlow<Permissions>
    @StateObject private var phoneTaken: KotlinFlow<KotlinBoolean>
    @Environment(\.openURL) private var openURL

    init(memberId: String) {
        let box = IosApp.shared.member(memberId: memberId)
        _screen = StateObject(wrappedValue: KotlinScreen(box) { $0.state })
        _access = StateObject(wrappedValue: KotlinFlow(box.viewModel.appAccess))
        _phoneTaken = StateObject(wrappedValue: KotlinFlow(box.viewModel.phoneTaken))
    }

    var body: some View {
        let s = screen.state
        Group {
            if let m = s.member {
                List {
                    Section {
                        if !m.role.isEmpty { LabeledContent("Rôle", value: m.role) }
                        if let sen = s.seniority { Text(seniorityLabel(sen)).foregroundStyle(.secondary) }
                        if !m.phoneNumber.isEmpty {
                            Link(destination: URL(string: "tel:\(m.phoneNumber)")!) { Label(Fmt.phone(m.phoneNumber), systemImage: "phone") }
                        }
                        if !m.active {
                            Text("Ancien membre · depuis le \(m.leftOn.map { Format.shared.shortDate(date: $0) } ?? "")\(m.leftReason.isEmpty ? "" : " · \(m.leftReason)")")
                                .foregroundStyle(Theme.accent)
                        }
                    }
                    if !s.reminders.isEmpty {
                        Section("À surveiller") { ForEach(s.reminders, id: \.key) { Text("\($0.title) — \($0.text)") } }
                    }
                    if m.kind == .apprentice { apprenticeSections(m, s) }
                    if m.kind == .collaborator { salarySection(m, s) }
                    if m.active { accessSection(m) }
                    Section("Tâches en cours") {
                        if s.openTasks.isEmpty { Text("Aucune tâche en cours.").foregroundStyle(.secondary) }
                        ForEach(s.openTasks, id: \.id) { taskRow($0) }
                    }
                    if !s.doneTasks.isEmpty {
                        Section("Tâches terminées ou annulées") { ForEach(s.doneTasks, id: \.id) { taskRow($0) } }
                    }
                }
                .navigationTitle(m.name)
                .toolbar {
                    Menu {
                        Button { screen.viewModel.edit() } label: { Label("Modifier", systemImage: "pencil") }
                        if m.active {
                            Button(role: .destructive) { screen.viewModel.askRetire() } label: { Label("Retirer de l’équipe", systemImage: "person.badge.minus") }
                        } else {
                            Button { screen.viewModel.reinstate() } label: { Label("Réintégrer", systemImage: "person.badge.plus") }
                        }
                    } label: { Image(systemName: "ellipsis.circle") }
                }
                .sheet(isPresented: Binding(get: { s.sheet != nil }, set: { if !$0 { screen.viewModel.closeSheet() } })) {
                    if let sheet = s.sheet { MemberSheetView(sheet: sheet, member: m, roles: s.roles, viewModel: screen.viewModel) }
                }
            } else {
                Loading()
            }
        }
    }

    private func taskRow(_ t: Shared.Task) -> some View {
        NavigationLink(value: Route.order(t.orderId)) {
            HStack {
                VStack(alignment: .leading) {
                    Text(t.title)
                    Text([t.orderTitle, t.clientName, t.dueDate.map { "pour le \(Format.shared.dayDateTime(date: $0, time: t.dueTime))" }].compactMap { $0 }.joined(separator: " · "))
                        .font(.caption).foregroundStyle(.secondary)
                }
                Spacer()
                StatusBadge(text: t.status.label)
            }
        }
    }

    @ViewBuilder
    private func apprenticeSections(_ m: TeamMember, _ s: MemberState) -> some View {
        if let a = s.apprenticeship {
            Section {
                if let d = a.signedOn { LabeledContent("Signé le", value: Format.shared.dateWithYear(date: d, today: s.today)) }
                if let d = a.startDate { LabeledContent("Entrée à l’atelier", value: Format.shared.dateWithYear(date: d, today: s.today)) }
                if a.durationMonths > 0 { LabeledContent("Durée", value: "\(a.durationMonths) mois") }
                if let end = a.endDate { LabeledContent("Fin d’apprentissage", value: Format.shared.dateWithYear(date: end, today: s.today)) }
                if a.thanksMonths > 0 { LabeledContent("Remerciement", value: "\(a.thanksMonths) mois\(a.thanksEndDate.map { ", jusqu’au \(Format.shared.dateWithYear(date: $0, today: s.today))" } ?? "")") }
                NavigationLink("Modifier le contrat") { ContractView(memberId: m.id, memberName: m.name) }
            } header: { Text("Contrat d’apprentissage") }

            Section {
                ForEach(a.feeStatuses, id: \.item) { fee in
                    VStack(alignment: .leading) {
                        Text(fee.item == .registration ? "Inscription" : "Frais d’apprentissage")
                        Text("\(Fmt.amount(fee.paid)) payés sur \(Fmt.amount(fee.amount)) · reste \(Fmt.amount(fee.remaining))\(fee.dueDate.map { " · échéance \(Format.shared.shortDate(date: $0))" } ?? "")")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }
                ForEach(a.payments, id: \.id) { p in
                    LabeledContent("Versement du \(Fmt.day(p.paidOn))\(p.note.isEmpty ? "" : " · \(p.note)")", value: Fmt.amount(p.amount))
                }
                Button { screen.viewModel.doNewPayment() } label: { Label("Versement", systemImage: "plus") }
            } header: {
                HStack { Text("Frais"); Spacer(); Text(Fmt.amount(a.totalFees)).textCase(nil) }
            }

            Section("Documents") {
                ForEach(a.documents, id: \.id) { doc in
                    HStack {
                        Button { screen.viewModel.toggleDocument(id: doc.id) } label: {
                            Image(systemName: doc.received ? "checkmark.circle.fill" : "circle").foregroundStyle(doc.received ? Theme.accent : .secondary)
                        }
                        .buttonStyle(.plain)
                        Text(doc.name)
                        Spacer()
                        if doc.photo != nil {
                            PhotoImage(id: doc.photo).frame(width: 32, height: 32).clipShape(RoundedRectangle(cornerRadius: 6))
                        }
                        Button("Photo") { screen.viewModel.photographDocument(id: doc.id) }.buttonStyle(.borderless)
                    }
                    .swipeActions { Button("Retirer", role: .destructive) { screen.viewModel.removeDocument(id: doc.id) } }
                }
                Button { screen.viewModel.doNewDocument() } label: { Label("Document", systemImage: "plus") }
            }

            Section("Examen national") {
                LabeledContent("Date", value: a.examDate.map { Format.shared.dateWithYear(date: $0, today: s.today) } ?? "À fixer")
                Picker("Résultat", selection: Binding(get: { a.examResult }, set: { screen.viewModel.setExamResult(result: $0) })) {
                    Text("En attente").tag(ExamResult.pending)
                    Text("Admis").tag(ExamResult.passed)
                    Text("Ajourné").tag(ExamResult.failed)
                }
                .pickerStyle(.segmented)
            }
            if m.active {
                Section { Button("Recruter comme collaborateur") { screen.viewModel.askRecruit() } }
            }
        } else if m.active {
            Section { Button("Créer le contrat d’apprentissage") { screen.viewModel.createApprenticeship() } }
        }
    }

    @ViewBuilder
    private func salarySection(_ m: TeamMember, _ s: MemberState) -> some View {
        Section("Salaire") {
            Button { screen.viewModel.editSalary() } label: {
                LabeledContent("Salaire mensuel", value: m.monthlySalary > 0 ? Fmt.amount(m.monthlySalary) : "À fixer")
            }
            .tint(.primary)
            if m.monthlySalary > 0 {
                if s.currentMonthPaid {
                    Label("Salaire du mois versé", systemImage: "checkmark.circle.fill").foregroundStyle(Theme.accent)
                } else if m.active {
                    Button("Verser le salaire du mois (\(Fmt.amount(m.monthlySalary)))") { screen.viewModel.paySalary() }
                }
            }
            ForEach(s.salaries, id: \.id) { p in LabeledContent(p.month, value: Fmt.amount(p.amount)) }
        }
    }

    /// Accès à l'app : ouvert par le patron, droit par droit.
    @ViewBuilder
    private func accessSection(_ m: TeamMember) -> some View {
        Section {
            if m.phoneNumber.isEmpty {
                Text("Ajoutez son numéro pour lui ouvrir l’app.").foregroundStyle(.secondary)
            } else if let rights = access.value {
                Text("Se connecte avec \(Fmt.phone(m.phoneNumber)). Cochez ce qu’il peut faire :").font(.subheadline).foregroundStyle(.secondary)
                right("Voir les clients et leurs mesures", rights.clients) { $0.doCopy(clients: !$0.clients, measure: $0.measure, orders: $0.orders, tasks: $0.tasks, finances: $0.finances) }
                right("Prendre des mesures", rights.measure) { $0.doCopy(clients: $0.clients, measure: !$0.measure, orders: $0.orders, tasks: $0.tasks, finances: $0.finances) }
                right("Créer des commandes", rights.orders) { $0.doCopy(clients: $0.clients, measure: $0.measure, orders: !$0.orders, tasks: $0.tasks, finances: $0.finances) }
                right("Faire avancer ses tâches", rights.tasks) { $0.doCopy(clients: $0.clients, measure: $0.measure, orders: $0.orders, tasks: !$0.tasks, finances: $0.finances) }
                right("Voir les finances", rights.finances, hint: "Prix, avances, versements et reste à encaisser. Les salaires et les frais d’apprentissage restent réservés au patron.") {
                    $0.doCopy(clients: $0.clients, measure: $0.measure, orders: $0.orders, tasks: $0.tasks, finances: !$0.finances)
                }
                Button("Retirer l’accès", role: .destructive) { screen.viewModel.closeAccess() }
            } else {
                Text("Il se connecte avec son numéro (\(Fmt.phone(m.phoneNumber))) et ne voit que ce que vous cochez.").foregroundStyle(.secondary)
                if phoneTaken.value?.boolValue == true { Text("Ce numéro a déjà accès à un autre atelier.").foregroundStyle(Theme.accent) }
                Button("Ouvrir l’accès") { screen.viewModel.openAccess() }
            }
        } header: {
            Text("Accès à l’app")
        }
    }

    private func right(_ label: String, _ on: Bool, hint: String? = nil, change: @escaping (Permissions) -> Permissions) -> some View {
        Toggle(isOn: Binding(get: { on }, set: { _ in screen.viewModel.toggleRight(change: change) })) {
            VStack(alignment: .leading) {
                Text(label)
                if let hint { Text(hint).font(.caption).foregroundStyle(.secondary) }
            }
        }
        .tint(Theme.accent)
    }
}

/// Feuilles de la fiche d'une personne : modifier, retirer, versement, document, recrutement, salaire.
private struct MemberSheetView: View {
    let sheet: MemberSheet
    let member: TeamMember
    let roles: [Role]
    let viewModel: MemberViewModel

    var body: some View {
        NavigationStack {
            Form { content }
                .navigationBarTitleDisplayMode(.inline)
        }
        .presentationDetents(sheet is MemberSheetEdit || sheet is MemberSheetRecruit ? [.large] : [.medium])
    }

    @ViewBuilder
    private var content: some View {
        switch sheet {
        case let edit as MemberSheetEdit:
            MemberDraftFields(draft: edit.draft, roles: roles.filter { $0.active || $0.id == edit.draft.roleId }, update: { change in
                viewModel.updateSheet { s in MemberSheetEdit(draft: change((s as! MemberSheetEdit).draft)) }
            })
            .navigationTitle("Modifier la personne")
            .toolbar { Button("Enregistrer") { viewModel.saveEdit() }.disabled(!edit.draft.canSave) }
        case let retire as MemberSheetRetire:
            Section {
                TextField("Fin de contrat, départ…", text: Binding(get: { retire.reason }, set: { v in viewModel.updateSheet { _ in MemberSheetRetire(reason: v) } }))
            } header: { Text("Motif (facultatif)") } footer: {
                Text("La personne garde sa fiche et son historique de tâches. Vous pourrez la réintégrer.")
            }
            .navigationTitle("Retirer \(member.name) ?")
            .toolbar { Button("Retirer", role: .destructive) { viewModel.retire() } }
        case let payment as MemberSheetPayment:
            Section {
                AmountField(label: "Montant", digits: payment.amountInput) { v in
                    viewModel.updateSheet { _ in MemberSheetPayment(amountInput: String(v.filter(\.isNumber).prefix(9)), note: payment.note) }
                }
                TextField("Note (facultatif)", text: Binding(get: { payment.note }, set: { v in viewModel.updateSheet { _ in MemberSheetPayment(amountInput: payment.amountInput, note: v) } }))
            }
            .navigationTitle("Versement")
            .toolbar { Button("Enregistrer") { viewModel.savePayment() }.disabled((Int64(payment.amountInput) ?? 0) <= 0) }
        case let doc as MemberSheetNewDocument:
            TextField("Nom du document", text: Binding(get: { doc.name }, set: { v in viewModel.updateSheet { _ in MemberSheetNewDocument(name: v) } }))
                .navigationTitle("Nouveau document")
                .toolbar { Button("Ajouter") { viewModel.saveDocument() }.disabled(doc.name.trimmingCharacters(in: .whitespaces).isEmpty) }
        case let recruit as MemberSheetRecruit:
            Section {
                AmountField(label: "Salaire mensuel", digits: recruit.salaryInput) { v in
                    viewModel.updateSheet { _ in MemberSheetRecruit(salaryInput: String(v.filter(\.isNumber).prefix(9)), draft: recruit.draft) }
                }
            } footer: { Text("\(member.name) devient collaborateur, payé chaque fin de mois.") }
            MemberDraftFields(draft: recruit.draft, roles: roles.filter { $0.active && $0.kind == .collaborator }, update: { change in
                viewModel.updateSheet { s in
                    let r = s as! MemberSheetRecruit
                    return MemberSheetRecruit(salaryInput: r.salaryInput, draft: change(r.draft))
                }
            })
            .navigationTitle("Recruter \(member.name)")
            .toolbar { Button("Recruter") { viewModel.recruit() }.disabled((Int64(recruit.salaryInput) ?? 0) <= 0) }
        case let salary as MemberSheetSalary:
            AmountField(label: "Salaire mensuel", digits: salary.salaryInput) { v in
                viewModel.updateSheet { _ in MemberSheetSalary(salaryInput: String(v.filter(\.isNumber).prefix(9))) }
            }
            .navigationTitle("Salaire")
            .toolbar { Button("Enregistrer") { viewModel.saveSalary() }.disabled((Int64(salary.salaryInput) ?? 0) <= 0) }
        default:
            EmptyView()
        }
    }
}

/// Contrat d'apprentissage : dates, durées, frais et échéances, conditions, tuteur.
struct ContractView: View {
    let memberName: String
    @StateObject private var screen: KotlinScreen<ContractViewModel, ContractState>
    @Environment(\.dismiss) private var dismiss

    init(memberId: String, memberName: String) {
        self.memberName = memberName
        _screen = StateObject(wrappedValue: KotlinScreen(IosApp.shared.contract(memberId: memberId)) { $0.state })
    }

    var body: some View {
        let s = screen.state
        Form {
            if let a = s.contract {
                Section("Dates") {
                    dateRow("Signé le", a.signedOn, .signed_)
                    dateRow("Entrée à l’atelier", a.startDate, .start)
                    numberRow("Durée d’apprentissage (mois)", s.durationInput) { screen.viewModel.setDuration(text: $0) }
                    dateRow("Fin repoussée au", a.extendedEndDate, .extended)
                    numberRow("Période de remerciement (mois)", s.thanksInput) { screen.viewModel.setThanks(text: $0) }
                    dateRow("Examen national", a.examDate, .exam)
                }
                Section("Frais") {
                    numberRow("Frais d’inscription (F CFA)", s.registrationInput) { screen.viewModel.setRegistration(text: $0) }
                    dateRow("Échéance de l’inscription", a.registrationDue, .registrationdue)
                    numberRow("Frais d’apprentissage (F CFA)", s.trainingInput) { screen.viewModel.setTraining(text: $0) }
                    dateRow("Échéance des frais", a.trainingDue, .trainingdue)
                }
                Section("Conditions") {
                    TextField("Horaires, jours de repos, accord des parties…", text: Binding(get: { a.conditions }, set: { screen.viewModel.setConditions(text: $0) }), axis: .vertical)
                }
                Section("Tuteur (apprenti mineur)") {
                    TextField("Nom du tuteur", text: Binding(get: { a.guardianName }, set: { screen.viewModel.setGuardianName(text: $0) }))
                    HStack {
                        Text("+228").foregroundStyle(.secondary)
                        TextField("90 00 00 00", text: Binding(get: { PhoneRules.shared.formatNational(digits: s.guardianPhoneDigits) }, set: { screen.viewModel.setGuardianPhone(text: $0) }))
                            .keyboardType(.phonePad)
                    }
                    TextField("Lien : père, mère, oncle…", text: Binding(get: { a.guardianRelation }, set: { screen.viewModel.setGuardianRelation(text: $0) }))
                }
            }
        }
        .navigationTitle("Contrat de \(memberName.split(separator: " ").first.map(String.init) ?? memberName)")
        .toolbar { Button("Enregistrer") { screen.viewModel.save() }.disabled(s.contract == nil) }
        .onChange(of: s.saved) { _, saved in if saved { dismiss() } }
    }

    @ViewBuilder
    private func dateRow(_ label: String, _ date: Kotlinx_datetimeLocalDate?, _ field: ContractDate) -> some View {
        Toggle(label, isOn: Binding(get: { date != nil }, set: { on in
            screen.viewModel.setDate(field: field, date: on ? Dates.local(Date()) : nil)
        }))
        .tint(Theme.accent)
        if let date {
            DatePicker(label, selection: Binding(get: { Dates.swift(date) }, set: { screen.viewModel.setDate(field: field, date: Dates.local($0)) }), displayedComponents: .date)
                .labelsHidden()
        }
    }

    private func numberRow(_ label: String, _ value: String, set: @escaping (String) -> Void) -> some View {
        HStack {
            Text(label)
            Spacer()
            TextField("0", text: Binding(get: { value }, set: set)).keyboardType(.numberPad).multilineTextAlignment(.trailing).frame(width: 110)
        }
    }
}

/// Rôles de l'équipe : une liste gérée par le patron, sans doublon.
struct RolesView: View {
    @StateObject private var screen = KotlinScreen<RolesViewModel, RolesState>(IosApp.shared.roles()) { $0.state }

    var body: some View {
        let s = screen.state
        List {
            Section {
                ForEach(s.active, id: \.id) { role in
                    Button { screen.viewModel.editRole(role: role) } label: {
                        LabeledContent(role.name, value: "\(s.count(role: role)) · \(role.kind.label)")
                    }
                    .tint(.primary)
                    .swipeActions { Button("Retirer", role: .destructive) { screen.viewModel.retire(role: role) } }
                }
            }
            if !s.retired.isEmpty {
                Section("Rôles retirés") {
                    ForEach(s.retired, id: \.id) { role in
                        HStack {
                            Text(role.name).foregroundStyle(.secondary)
                            Spacer()
                            Button("Réintégrer") { screen.viewModel.reinstate(role: role) }.buttonStyle(.borderless)
                        }
                    }
                }
            }
        }
        .navigationTitle("Rôles de l’équipe")
        .toolbar { Button { screen.viewModel.doNewRole() } label: { Image(systemName: "plus") } }
        .sheet(isPresented: Binding(get: { s.sheet != nil }, set: { if !$0 { screen.viewModel.closeSheet() } })) {
            if let draft = s.sheet {
                NavigationStack {
                    Form {
                        TextField("Nom du rôle", text: Binding(get: { draft.name }, set: { v in screen.viewModel.updateSheet { $0.doCopy(id: $0.id, name: String(v.prefix(40)), kind: $0.kind, similar: nil) } }))
                        Picker("Type", selection: Binding(get: { draft.kind }, set: { k in screen.viewModel.updateSheet { $0.doCopy(id: $0.id, name: $0.name, kind: k, similar: nil) } })) {
                            ForEach(MemberKind.entries, id: \.self) { Text($0.label).tag($0) }
                        }
                        Text(draft.kind.hint).font(.caption).foregroundStyle(.secondary)
                        if let similar = draft.similar { Text("Ce rôle ressemble à « \(similar.name) ».").foregroundStyle(Theme.accent) }
                    }
                    .navigationTitle(draft.id == nil ? "Nouveau rôle" : "Modifier le rôle")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar { Button("Enregistrer") { screen.viewModel.save() }.disabled(draft.name.trimmingCharacters(in: .whitespaces).isEmpty) }
                }
                .presentationDetents([.medium])
            }
        }
    }
}
