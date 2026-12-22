import XCTest

/// Étape 11c : équipe, gabarits et tâches, touchés comme avec le doigt (compte du patron). Rien
/// n'est enregistré : les essais ouvrent les écrans et les referment.
final class TeamAndTemplatesTests: XCTestCase {
    private func launch(tab: Int) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchEnvironment = ["TELA_TEST_PHONE": "90000000", "TELA_TEST_CODE": "220022", "TELA_TAB": "\(tab)"]
        app.launch()
        return app
    }

    /// Réglages → Équipe → fiche d'Edem : contrat, frais, accès à l'app.
    func testTeamMemberCard() {
        let app = launch(tab: 4)
        let team = app.buttons["Équipe"].firstMatch
        XCTAssertTrue(team.waitForExistence(timeout: 30))
        team.tap()
        let edem = app.staticTexts["Edem Kpodar"].firstMatch
        XCTAssertTrue(edem.waitForExistence(timeout: 10))
        edem.tap()
        XCTAssertTrue(app.navigationBars["Edem Kpodar"].waitForExistence(timeout: 10))
        XCTAssertTrue(app.staticTexts["Modifier le contrat"].waitForExistence(timeout: 10))
        app.swipeUp()
        app.swipeUp()
        XCTAssertTrue(app.staticTexts["Voir les finances"].waitForExistence(timeout: 10), "section Accès à l'app")
    }

    /// Réglages → Gabarits → Kaftan : l'éditeur et ses mesures cochées.
    func testTemplateEditor() {
        let app = launch(tab: 4)
        let templates = app.buttons["Gabarits"].firstMatch
        XCTAssertTrue(templates.waitForExistence(timeout: 30))
        templates.tap()
        let kaftan = app.staticTexts["Kaftan"].firstMatch
        XCTAssertTrue(kaftan.waitForExistence(timeout: 10))
        kaftan.tap()
        XCTAssertTrue(app.textFields["Nom du gabarit"].waitForExistence(timeout: 10))
        XCTAssertTrue(app.staticTexts["Tour de cou"].exists)
    }

    /// Commandes → groupe → Veste de Koffi : « + Tâche » ouvre la fiche, Annuler sans enregistrer.
    func testNewTaskSheet() {
        let app = launch(tab: 1)
        let group = app.staticTexts["Mariage Valerie et Thomas"].firstMatch
        XCTAssertTrue(group.waitForExistence(timeout: 30))
        group.tap()
        app.staticTexts["Koffi Lassey"].firstMatch.tap()
        XCTAssertTrue(app.navigationBars["Veste"].waitForExistence(timeout: 10))
        app.swipeUp()
        app.swipeUp()
        let add = app.buttons["Tâche"].firstMatch
        XCTAssertTrue(add.waitForExistence(timeout: 10))
        add.tap()
        XCTAssertTrue(app.navigationBars["Nouvelle tâche"].waitForExistence(timeout: 10))
        XCTAssertTrue(app.buttons["Couture"].exists)
    }
}
