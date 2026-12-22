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

    /// « Aujourd'hui » : un rendez-vous ouvre sa commande ; une journée libre ouvre l'agenda sur le
    /// prochain rendez-vous (« Voir … »). L'essai ne dépend pas de la date du jour.
    func testAppointmentOpensOrder() {
        let app = launch()
        let free = app.staticTexts["Journée libre"].firstMatch
        let today = app.staticTexts["Aujourd’hui"].firstMatch
        XCTAssertTrue(today.waitForExistence(timeout: 30), "section Aujourd'hui affichée")
        if free.exists {
            let see = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Voir'")).firstMatch
            XCTAssertTrue(see.waitForExistence(timeout: 5))
            see.tap()
            XCTAssertTrue(app.navigationBars["Agenda"].waitForExistence(timeout: 10), "l'agenda s'ouvre sur le prochain rendez-vous")
        } else {
            let row = app.cells.containing(.staticText, identifier: "Essayage").firstMatch
            XCTAssertTrue(row.waitForExistence(timeout: 10), "rendez-vous du jour affiché")
            row.tap()
            XCTAssertFalse(app.navigationBars["Bonjour Atelier"].waitForExistence(timeout: 3), "une commande s'ouvre")
        }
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
