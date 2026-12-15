package com.tela.app.data

/**
 * Catalogue créé pour chaque nouvel atelier : 15 mesures et 5 gabarits.
 * Les identifiants sont stables, car les gabarits et les fiches clients y font référence.
 */
object DefaultCatalog {
    val measurements: List<MeasurementDefinition> = listOf(
        // Haut du corps
        m("stature", "Stature (hauteur totale)", "Stature", BodyZone.Upper, "ST"),
        m("tour_cou", "Tour de cou", "Cou", BodyZone.Upper, "TC"),
        m("largeur_epaules", "Largeur épaules", "Épaules", BodyZone.Upper, "LE"),
        m("tour_poitrine", "Tour de poitrine", "Poitrine", BodyZone.Upper, "TP"),
        m("tour_emmanchure", "Tour d’emmanchure", "Emmanchure", BodyZone.Upper, "EM"),
        m("longueur_bras", "Longueur bras", "Long. bras", BodyZone.Upper, "LB"),
        m("tour_bras", "Tour de bras", "Tour bras", BodyZone.Upper, "TB"),
        m("epaule_coude", "Épaule au coude", "Épaule-coude", BodyZone.Upper, "EC"),
        m("hauteur_taille", "Hauteur taille", "Haut. taille", BodyZone.Upper, "HT"),
        m("longueur_buste", "Longueur buste (cou aux hanches)", "Long. buste", BodyZone.Upper, "LBU"),
        // Bas du corps
        m("tour_taille", "Tour de taille", "Taille", BodyZone.Lower, "TT"),
        m("tour_hanches", "Tour de hanches", "Hanches", BodyZone.Lower, "TH"),
        m("longueur_sous_taille", "Longueur sous-taille", "Sous-taille", BodyZone.Lower, "LST"),
        m("tour_cuisse", "Tour de cuisse", "Cuisse", BodyZone.Lower, "TCU"),
        m("longueur_pantalon", "Longueur pantalon", "Long. pantalon", BodyZone.Lower, "LPA"),
    )

    val templates: List<Template> = listOf(
        Template(
            id = "kaftan",
            name = "Kaftan",
            measurementIds = listOf(
                "tour_cou", "largeur_epaules", "tour_poitrine", "tour_emmanchure",
                "longueur_bras", "longueur_buste", "tour_hanches",
            ),
            position = 0,
        ),
        Template(
            id = "robe",
            name = "Robe",
            measurementIds = listOf(
                "largeur_epaules", "tour_poitrine", "tour_emmanchure", "hauteur_taille", "longueur_buste",
                "tour_taille", "tour_hanches", "longueur_sous_taille", "stature",
            ),
            position = 1,
        ),
        Template(
            id = "veste",
            name = "Veste",
            measurementIds = listOf(
                "tour_cou", "largeur_epaules", "tour_poitrine", "tour_emmanchure",
                "longueur_bras", "tour_bras", "longueur_buste", "tour_taille",
            ),
            position = 2,
        ),
        Template(
            id = "pantalon",
            name = "Pantalon",
            measurementIds = listOf("tour_taille", "tour_hanches", "tour_cuisse", "longueur_pantalon"),
            position = 3,
        ),
        Template(
            id = "jupe",
            name = "Jupe",
            measurementIds = listOf("tour_taille", "tour_hanches", "longueur_sous_taille"),
            position = 4,
        ),
    )

    private var nextPosition = 0

    private fun m(id: String, name: String, shortName: String, zone: BodyZone, code: String) =
        MeasurementDefinition(id, name, shortName, zone, position = nextPosition++, code = code)

    /** Code proposé pour une mesure : celui du catalogue par défaut, sinon les initiales du nom. */
    fun suggestedCode(id: String, name: String): String =
        measurements.firstOrNull { it.id == id }?.code ?: initials(name)

    private val smallWords = setOf("de", "du", "des", "d", "la", "le", "les", "l", "au", "aux", "à", "a", "et")

    /** « Longueur de poitrine » → « LP » ; « Tour d’emmanchure » → « TE ». */
    fun initials(name: String): String =
        name.split(' ', '’', '\'', '-', '(', ')')
            .filter { it.isNotBlank() && it.lowercase() !in smallWords }
            .take(3)
            .joinToString("") { it.first().uppercase() }
}
