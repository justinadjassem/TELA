import Foundation
import FirebaseAuth
import FirebaseFirestore
import Shared

/// Adaptateur Firestore pour le code partagé (`FirestoreBackend`) : une simple traduction des
/// appels vers le SDK Firebase iOS. Toute la logique (atelier, droits, synchronisation) est en Kotlin.
final class FirestoreAdapter: FirestoreBackend {
    private let db = Firestore.firestore()

    func listenUser(onChange: @escaping (RemoteUser?) -> Void) -> RemoteListener {
        let handle = Auth.auth().addStateDidChangeListener { _, user in
            onChange(user.map { RemoteUser(uid: $0.uid, phoneNumber: ($0.phoneNumber?.isEmpty == false) ? $0.phoneNumber : nil) })
        }
        return Listener { Auth.auth().removeStateDidChangeListener(handle) }
    }

    func listenDocument(
        path: String,
        includeMetadata: Bool,
        onSnapshot: @escaping (RemoteSnapshot) -> Void,
        onError: @escaping (RemoteError) -> Void
    ) -> RemoteListener {
        let registration = db.document(path).addSnapshotListener(includeMetadataChanges: includeMetadata) { snapshot, error in
            if let error { onError(Self.remoteError(error)) } else if let snapshot { onSnapshot(Self.remote(snapshot)) }
        }
        return Listener { registration.remove() }
    }

    func listenQuery(
        collectionPath: String,
        field: String?,
        value: Any?,
        onSnapshot: @escaping ([RemoteSnapshot]) -> Void,
        onError: @escaping (RemoteError) -> Void
    ) -> RemoteListener {
        var query: Query = db.collection(collectionPath)
        if let field { query = query.whereField(field, isEqualTo: Self.toFirestore(value)) }
        let registration = query.addSnapshotListener { snapshot, error in
            if let error { onError(Self.remoteError(error)) } else if let snapshot { onSnapshot(snapshot.documents.map { Self.remote($0) }) }
        }
        return Listener { registration.remove() }
    }

    func getDocument(path: String, serverOnly: Bool, onSnapshot: @escaping (RemoteSnapshot) -> Void, onError: @escaping (RemoteError) -> Void) {
        db.document(path).getDocument(source: serverOnly ? .server : .default) { snapshot, error in
            if let snapshot, error == nil { onSnapshot(Self.remote(snapshot)) } else { onError(Self.remoteError(error)) }
        }
    }

    func commit(writes: [RemoteWrite], onComplete: @escaping (RemoteError?) -> Void) {
        let batch = db.batch()
        for write in writes {
            if let set = write as? RemoteWriteSet {
                batch.setData(Self.toFirestore(set.data) as? [String: Any] ?? [:], forDocument: db.document(set.path))
            } else if let delete = write as? RemoteWriteDelete {
                batch.deleteDocument(db.document(delete.path))
            }
        }
        batch.commit { error in onComplete(error.map { Self.remoteError($0) }) }
    }

    func waitForPendingWrites(onComplete: @escaping (KotlinBoolean) -> Void) {
        db.waitForPendingWrites { error in onComplete(KotlinBoolean(bool: error == nil)) }
    }

    func enableNetwork() {
        db.enableNetwork()
    }

    func log(message: String) {
        print("TelaData: \(message)")
    }

    // MARK: - Conversions

    private static func remote(_ snapshot: DocumentSnapshot) -> RemoteSnapshot {
        RemoteSnapshot(
            id: snapshot.documentID,
            exists: snapshot.exists,
            data: (snapshot.data().map { toKotlin($0) } as? [String: Any]) ?? [:],
            fromCache: snapshot.metadata.isFromCache,
            hasPendingWrites: snapshot.metadata.hasPendingWrites
        )
    }

    private static func remoteError(_ error: Error?) -> RemoteError {
        let nsError = error as NSError?
        let denied = nsError?.domain == FirestoreErrorDomain && nsError?.code == FirestoreErrorCode.permissionDenied.rawValue
        return RemoteError(permissionDenied: denied, message: nsError?.localizedDescription ?? "")
    }

    /// Firestore → Kotlin : les nombres deviennent Boolean, Long ou Double, comme sur Android.
    private static func toKotlin(_ value: Any) -> Any {
        switch value {
        case let number as NSNumber:
            if CFGetTypeID(number) == CFBooleanGetTypeID() { return KotlinBoolean(bool: number.boolValue) }
            if CFNumberIsFloatType(number) { return KotlinDouble(double: number.doubleValue) }
            return KotlinLong(longLong: number.int64Value)
        case let array as [Any]:
            return array.map { toKotlin($0) }
        case let map as [String: Any]:
            return map.mapValues { toKotlin($0) }
        default:
            return value
        }
    }

    /// Kotlin → Firestore : nombres et booléens Kotlin ramenés aux types Swift.
    private static func toFirestore(_ value: Any?) -> Any {
        switch value {
        case nil:
            return NSNull()
        case let boolean as KotlinBoolean:
            return boolean.boolValue
        case let long as KotlinLong:
            return long.int64Value
        case let int as KotlinInt:
            return int.intValue
        case let double as KotlinDouble:
            return double.doubleValue
        case let array as [Any?]:
            return array.map { toFirestore($0) }
        case let map as [String: Any?]:
            return map.mapValues { toFirestore($0) }
        default:
            return value!
        }
    }
}

/// `RemoteListener` Kotlin : arrête une écoute Firestore.
final class Listener: RemoteListener {
    private let onRemove: () -> Void
    init(_ onRemove: @escaping () -> Void) { self.onRemove = onRemove }
    func remove() { onRemove() }
}
