import XCTest

/// Essais de l'interface iPhone sur le simulateur : un doigt qui touche l'écran. L'app doit être
/// connectée au compte de test du patron (TELA_TEST_PHONE et TELA_TEST_CODE se chargent de la
/// connexion si besoin).
final class HomeNavigationTests: XCTestCase {
    private func launch(tab: Int = 0) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchEnvironment = ["TELA_TEST_PHONE": "90000000", "TELA_TEST_CODE": "220022", "TELA_TAB": "\(tab)"]
        app.launch()
        return app
    }

    /// Toucher un rendez-vous de « Aujourd'hui » ouvre la commande.
    func testAppointmentOpensOrder() {
        let app = launch()
        let row = app.staticTexts["Ayélé Kodjo"].firstMatch
        XCTAssertTrue(row.waitForExistence(timeout: 30), "rendez-vous du jour affiché")
        row.tap()
        XCTAssertTrue(app.navigationBars["Veste"].waitForExistence(timeout: 10), "la commande Veste s'ouvre")
    }
}

/// Les autres chemins de navigation, touchés comme avec le doigt.
final class NavigationPathsTests: XCTestCase {
    private func launch(tab: Int) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchEnvironment = ["TELA_TEST_PHONE": "90000000", "TELA_TEST_CODE": "220022", "TELA_TAB": "\(tab)"]
        app.launch()
        return app
    }

    /// Accueil → Agenda → rendez-vous → commande.
    func testAgendaOpensOrder() {
        let app = launch(tab: 0)
        let agenda = app.buttons["Agenda"].firstMatch
        XCTAssertTrue(agenda.waitForExistence(timeout: 30))
        agenda.tap()
        XCTAssertTrue(app.navigationBars["Agenda"].waitForExistence(timeout: 10))
        app.staticTexts["Ayélé Kodjo"].firstMatch.tap()
        XCTAssertTrue(app.navigationBars["Veste"].waitForExistence(timeout: 10))
    }

    /// Clients → fiche d'Ayélé → sa commande en cours.
    func testClientOpensCardThenOrder() {
        let app = launch(tab: 2)
        let client = app.staticTexts["Ayélé Kodjo"].firstMatch
        XCTAssertTrue(client.waitForExistence(timeout: 30))
        client.tap()
        XCTAssertTrue(app.navigationBars["Ayélé Kodjo"].waitForExistence(timeout: 10))
        app.buttons["client.currentOrder"].firstMatch.tap()
        XCTAssertTrue(app.navigationBars["Veste"].waitForExistence(timeout: 10))
    }

    /// Commandes → groupe du mariage → un membre.
    func testGroupOpensMember() {
        let app = launch(tab: 1)
        let group = app.staticTexts["Mariage Valerie et Thomas"].firstMatch
        XCTAssertTrue(group.waitForExistence(timeout: 30))
        group.tap()
        XCTAssertTrue(app.navigationBars["Mariage Valerie et Thomas"].waitForExistence(timeout: 10))
        app.staticTexts["Koffi Lassey"].firstMatch.tap()
        XCTAssertTrue(app.navigationBars["Veste"].waitForExistence(timeout: 10))
    }
}
