import SwiftUI
import Shared

/// Connexion : accueil, nom et numéro, code reçu par SMS (écrans 01 à 03).
struct SignInFlow: View {
    @ObservedObject var screen: KotlinScreen<SignInViewModel, SignInState>
    @State private var path: [String] = []

    var body: some View {
        NavigationStack(path: $path) {
            WelcomeView { path.append("details") }
                .navigationDestination(for: String.self) { step in
                    switch step {
                    case "details": DetailsView(screen: screen)
                    case "name": NameView(screen: screen)
                    default: CodeView(screen: screen)
                    }
                }
        }
        // Première connexion : le nom, une seule fois, après le code.
        .onChange(of: screen.state.needsName) { _, needs in
            if needs { path = ["name"] } else if path.last == "name" { path = [] }
        }
        .onChange(of: screen.state.codeSent) { _, sent in
            if sent {
                if path.last != "code" { path.append("code") }
                screen.viewModel.onCodeScreenShown()
            }
        }
    }
}

private struct WelcomeView: View {
    let onPhone: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Image("Pagne")
                .resizable()
                .scaledToFill()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .clipped()
                .ignoresSafeArea(edges: .top)
            VStack(alignment: .leading, spacing: 16) {
                Text("TELA").font(.footnote.weight(.semibold)).kerning(2).foregroundStyle(.secondary)
                Text("Le carnet de mesures de votre atelier.").font(.largeTitle)
                Button(action: onPhone) {
                    Text("Continuer avec un numéro").frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .padding(.top, 8)
                Text("En continuant, vous acceptez les conditions d’utilisation et la politique de confidentialité de cette application.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding(24)
        }
    }
}

private struct DetailsView: View {
    @ObservedObject var screen: KotlinScreen<SignInViewModel, SignInState>

    var body: some View {
        let state = screen.state
        Form {
            Section {
                HStack {
                    Text("+228").foregroundStyle(.secondary)
                    TextField("90 00 00 00", text: Binding(
                        get: { PhoneRules.shared.formatNational(digits: state.phoneDigits) },
                        set: { screen.viewModel.onPhoneChange(value: $0.filter(\.isNumber)) }
                    ))
                    .keyboardType(.phonePad)
                    .textContentType(.telephoneNumber)
                }
            } footer: {
                Text("Vous recevrez un code par SMS pour confirmer ce numéro.")
            }
            if let error = state.error { Section { ErrorText(error: error) } }
            Section {
                Button {
                    screen.viewModel.requestCode()
                } label: {
                    HStack {
                        Text("Recevoir le code")
                        if state.busy { Spacer(); ProgressView() }
                    }
                }
                .disabled(!state.canRequestCode)
            }
        }
        .navigationTitle("Votre numéro")
    }
}

/// Première connexion : « Comment vous appelez-vous ? », une seule fois, avant l'accueil.
private struct NameView: View {
    @ObservedObject var screen: KotlinScreen<SignInViewModel, SignInState>
    @FocusState private var focused: Bool

    var body: some View {
        let state = screen.state
        Form {
            Section {
                TextField("Prénom et nom", text: Binding(get: { state.name }, set: { screen.viewModel.onNameChange(value: $0) }))
                    .textContentType(.name)
                    .textInputAutocapitalization(.words)
                    .focused($focused)
                    .onSubmit { screen.viewModel.submitName() }
            } footer: {
                Text("Votre nom s’affiche sur l’accueil et dans l’atelier. Vous pourrez le changer dans les réglages.")
            }
            Section {
                Button {
                    screen.viewModel.submitName()
                } label: {
                    HStack {
                        Text("Continuer")
                        if state.busy { Spacer(); ProgressView() }
                    }
                }
                .disabled(!state.canSubmitName)
            }
        }
        .navigationTitle("Comment vous appelez-vous ?")
        .navigationBarBackButtonHidden()
        .toolbar {
            // Sans nom, pas d'atelier : retour à l'accueil de connexion.
            Button("Annuler") { screen.viewModel.signOut() }
        }
        .onAppear { focused = true }
    }
}

private struct CodeView: View {
    @ObservedObject var screen: KotlinScreen<SignInViewModel, SignInState>
    @FocusState private var focused: Bool

    var body: some View {
        let state = screen.state
        Form {
            Section {
                TextField("Code à 6 chiffres", text: Binding(get: { state.code }, set: { screen.viewModel.onCodeChange(value: $0.filter(\.isNumber)) }))
                    .keyboardType(.numberPad)
                    .textContentType(.oneTimeCode)
                    .font(.title2.monospacedDigit())
                    .focused($focused)
            } footer: {
                Text("Envoyé au \(PhoneRules.shared.formatInternational(digits: state.phoneDigits)). Le code se valide tout seul.")
            }
            if let error = state.error { Section { ErrorText(error: error) } }
            Section {
                if state.resendInSeconds > 0 {
                    Text("Renvoyer dans 0:\(String(format: "%02d", state.resendInSeconds))").foregroundStyle(.secondary)
                } else {
                    Button("Renvoyer le code") { screen.viewModel.resendCode() }
                }
            }
        }
        .navigationTitle("Code reçu par SMS")
        .onAppear { focused = true }
    }
}

private struct ErrorText: View {
    let error: Shared.AuthResult
    var body: some View {
        Text(message).foregroundStyle(.red)
    }

    private var message: String {
        switch error {
        case .invalidcode: "Ce code n’est pas le bon. Vérifiez le SMS et réessayez."
        case .invalidphonenumber: "Ce numéro n’est pas valide. Vérifiez-le et réessayez."
        case .toomanyrequests: "Trop d’essais. Patientez quelques minutes avant de réessayer."
        case .networkerror: "Pas de connexion. Vérifiez le réseau et réessayez."
        case .smsunavailable: "L’envoi de SMS n’est pas disponible pour le moment."
        case .appnotverified: "L’app n’a pas pu être vérifiée. Réessayez dans un instant."
        default: "Une erreur est survenue. Réessayez."
        }
    }
}
