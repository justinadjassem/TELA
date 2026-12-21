import Foundation
import FirebaseAuth
import Shared

/// Connexion par SMS avec Firebase Auth (SDK iOS), pour le code partagé (`PhoneAuthBackend`).
final class PhoneAuthAdapter: PhoneAuthBackend {
    private var verificationID: String?

    init() {
        Auth.auth().languageCode = "fr"
        #if targetEnvironment(simulator)
        // Simulateur : pas de notification silencieuse ni de reCAPTCHA ; seuls les numéros de test
        // déclarés dans la console Firebase fonctionnent.
        Auth.auth().settings?.isAppVerificationDisabledForTesting = true
        #endif
    }

    func isSignedIn() -> Bool { Auth.auth().currentUser != nil }

    func listenSignedIn(onChange: @escaping (KotlinBoolean) -> Void) {
        _ = Auth.auth().addStateDidChangeListener { _, user in onChange(KotlinBoolean(bool: user != nil)) }
    }

    func currentPhoneNumber() -> String? { Auth.auth().currentUser?.phoneNumber }

    func currentDisplayName() -> String? { Auth.auth().currentUser?.displayName }

    func requestCode(phoneNumber: String, onResult: @escaping (Shared.AuthResult) -> Void) {
        PhoneAuthProvider.provider().verifyPhoneNumber(phoneNumber, uiDelegate: nil) { [weak self] id, error in
            if let error {
                onResult(Self.result(error, duringCodeEntry: false))
            } else {
                self?.verificationID = id
                onResult(.success)
            }
        }
    }

    func verifyCode(code: String, onResult: @escaping (Shared.AuthResult) -> Void) {
        guard let id = verificationID else { onResult(.unknownerror); return }
        let credential = PhoneAuthProvider.provider().credential(withVerificationID: id, verificationCode: code)
        Auth.auth().signIn(with: credential) { _, error in
            onResult(error.map { Self.result($0, duringCodeEntry: true) } ?? .success)
        }
    }

    func updateDisplayName(name: String, onDone: @escaping () -> Void) {
        guard let request = Auth.auth().currentUser?.createProfileChangeRequest() else { onDone(); return }
        request.displayName = name
        // Un échec (hors ligne, par exemple) ne bloque pas la connexion.
        request.commitChanges { _ in onDone() }
    }

    func signOut() {
        verificationID = nil
        try? Auth.auth().signOut()
    }

    /// Mêmes catégories d'erreur que sur Android, pour les mêmes messages à l'écran.
    private static func result(_ error: Error, duringCodeEntry: Bool) -> Shared.AuthResult {
        let code = AuthErrorCode(_bridgedNSError: error as NSError)?.code
        print("TelaAuth: \(error)")
        switch code {
        case .networkError: return .networkerror
        case .quotaExceeded, .operationNotAllowed: return .smsunavailable
        case .appNotVerified, .missingAppCredential, .invalidAppCredential, .appNotAuthorized, .captchaCheckFailed:
            return .appnotverified
        case .tooManyRequests: return .toomanyrequests
        case .invalidVerificationCode, .sessionExpired: return duringCodeEntry ? .invalidcode : .invalidphonenumber
        case .invalidPhoneNumber, .missingPhoneNumber: return .invalidphonenumber
        default: return .unknownerror
        }
    }
}
