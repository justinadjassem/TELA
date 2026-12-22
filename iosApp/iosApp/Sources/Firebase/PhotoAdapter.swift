import SwiftUI
import UIKit
import PhotosUI
import Shared

/// Photos de l'atelier (tissus, documents des apprentis) : prises à l'appareil photo, ou choisies
/// dans la photothèque quand il n'y en a pas (simulateur). Réduites (~300 Ko) et gardées sur
/// l'iPhone seulement, dans Documents/photos.
final class PhotoAdapter: NSObject, PhotoBackend, UIImagePickerControllerDelegate, UINavigationControllerDelegate, PHPickerViewControllerDelegate {
    private var completion: ((String?) -> Void)?

    static var folder: URL {
        let url = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0].appendingPathComponent("photos", isDirectory: true)
        try? FileManager.default.createDirectory(at: url, withIntermediateDirectories: true)
        return url
    }

    static func url(_ id: String) -> URL { folder.appendingPathComponent(id) }

    func takePhoto(onDone: @escaping (String?) -> Void) {
        completion = onDone
        guard let top = Self.topController() else { finish(nil); return }
        if UIImagePickerController.isSourceTypeAvailable(.camera) {
            let picker = UIImagePickerController()
            picker.sourceType = .camera
            picker.delegate = self
            top.present(picker, animated: true)
        } else {
            var config = PHPickerConfiguration()
            config.filter = .images
            config.selectionLimit = 1
            let picker = PHPickerViewController(configuration: config)
            picker.delegate = self
            top.present(picker, animated: true)
        }
    }

    func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
        picker.dismiss(animated: true)
        finish((info[.originalImage] as? UIImage).flatMap(Self.save))
    }

    func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
        picker.dismiss(animated: true)
        finish(nil)
    }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        picker.dismiss(animated: true)
        guard let provider = results.first?.itemProvider, provider.canLoadObject(ofClass: UIImage.self) else { finish(nil); return }
        provider.loadObject(ofClass: UIImage.self) { [weak self] object, _ in
            let id = (object as? UIImage).flatMap(Self.save)
            DispatchQueue.main.async { self?.finish(id) }
        }
    }

    private func finish(_ id: String?) {
        completion?(id)
        completion = nil
    }

    /// Réduit à 1600 px de côté et enregistre en JPEG ; renvoie le nom du fichier.
    private static func save(_ image: UIImage) -> String? {
        let maxSide: CGFloat = 1600
        let scale = min(1, maxSide / max(image.size.width, image.size.height))
        let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
        let resized = UIGraphicsImageRenderer(size: size).image { _ in image.draw(in: CGRect(origin: .zero, size: size)) }
        guard let data = resized.jpegData(compressionQuality: 0.6) else { return nil }
        let id = UUID().uuidString + ".jpg"
        do { try data.write(to: url(id)); return id } catch { return nil }
    }

    private static func topController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var top = scene?.keyWindow?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}

/// Photo gardée sur l'iPhone, ou un fond neutre si elle est absente (prise sur un autre téléphone).
struct PhotoImage: View {
    let id: String?
    var body: some View {
        if let id, let image = UIImage(contentsOfFile: PhotoAdapter.url(id).path) {
            Image(uiImage: image).resizable().scaledToFill()
        } else {
            Rectangle().fill(Color(.tertiarySystemFill)).overlay(Image(systemName: "photo").foregroundStyle(.secondary))
        }
    }
}
