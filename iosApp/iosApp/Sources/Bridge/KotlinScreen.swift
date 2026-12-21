import Foundation
import SwiftUI
import Shared

/// Un ViewModel Kotlin tenu par un écran SwiftUI : son état (StateFlow) est republié ici à chaque
/// changement, et le ViewModel s'arrête quand l'écran disparaît.
@MainActor
final class KotlinScreen<VM: AnyObject, State>: ObservableObject {
    @Published private(set) var state: State
    let viewModel: VM
    private let box: ViewModelBox<VM>
    private var subscription: Closeable?

    init(_ box: ViewModelBox<VM>, state flow: (VM) -> Kotlinx_coroutines_coreStateFlow) {
        self.box = box
        self.viewModel = box.viewModel
        let stateFlow = flow(box.viewModel)
        self.state = stateFlow.value as! State
        subscription = BridgeKt.watch(flow: stateFlow) { [weak self] value in
            guard let value = value as? State else { return }
            MainActor.assumeIsolated { self?.state = value }
        }
    }

    deinit {
        subscription?.close()
        box.clear()
    }
}

/// Suit un flux Kotlin quelconque (accès de la personne connectée, par exemple).
@MainActor
final class KotlinFlow<Value>: ObservableObject {
    @Published private(set) var value: Value?
    private var subscription: Closeable?

    init(_ flow: Kotlinx_coroutines_coreFlow) {
        subscription = BridgeKt.watch(flow: flow) { [weak self] value in
            MainActor.assumeIsolated { self?.value = value as? Value }
        }
    }

    deinit { subscription?.close() }
}
