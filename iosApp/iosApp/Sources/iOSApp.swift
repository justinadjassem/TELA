import SwiftUI
import FirebaseCore
import FirebaseAuth
import Shared

/// Délégué de l'app : Firebase Auth en a besoin pour la vérification du numéro (notification
/// silencieuse d'Apple, ou reCAPTCHA en repli, qui revient par une URL).
final class AppDelegate: NSObject, UIApplicationDelegate {
    private let photos = PhotoAdapter()

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        FirebaseApp.configure()
        IosApp.shared.start(firestore: FirestoreAdapter(), auth: PhoneAuthAdapter(), photos: photos)
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Auth.auth().setAPNSToken(deviceToken, type: .unknown)
    }

    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        completionHandler(Auth.auth().canHandleNotification(userInfo) ? .noData : .newData)
    }

    func application(_ app: UIApplication, open url: URL, options: [UIApplication.OpenURLOptionsKey: Any] = [:]) -> Bool {
        Auth.auth().canHandle(url)
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var delegate

    var body: some Scene {
        WindowGroup {
            RootView()
                .tint(Theme.accent)
                .onOpenURL { _ = Auth.auth().canHandle($0) }
        }
    }
}
