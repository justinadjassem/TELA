# Plan de travail TELA

Carnet de mesures et de commandes pour les ateliers de couture (Togo, Afrique de l'Ouest).
Ce plan suit la maquette Figma (page « Design », écrans mobiles 01 à 25) et se met à jour à chaque étape.

**Légende :** `[x]` fait · `[~]` en cours ou partiel · `[ ]` à faire

## Décisions prises

| Sujet | Décision |
|---|---|
| Plateformes | Android et iOS, en Kotlin Multiplatform et Compose Multiplatform |
| Périmètre v1 | Téléphone seul ; tablette et stylet plus tard, bien qu'ils soient maquettés |
| Backend | Firebase (Authentication, Firestore, Storage) |
| Connexion | Numéro de téléphone + code SMS via Firebase Phone Auth (à réévaluer avant le lancement, voir étape 12) |
| Pays | Togo (+228, 8 chiffres) pour commencer |
| Identifiant de l'app | `com.tela.app` |

## Questions ouvertes

- **Firebase sur iOS :** passer par la bibliothèque communautaire GitLive, ou appeler le SDK iOS depuis Swift ? À trancher à l'étape 11.
- **Mac pour iOS :** il faut un Mac ou une intégration continue macOS (GitHub Actions) pour compiler et publier l'app iOS.
- **Écran 20 « Nouveau client » :** trois variantes dans la maquette, dont une à corriger (sous-titres copiés-collés). Laquelle est la bonne ?
- **Codes SMS :** la maquette montre 4 cases, Firebase envoie 6 chiffres. L'app affiche 6 cases ; à reporter dans la maquette.

---

## 1. Fondations

- [x] Projet Kotlin Multiplatform (modules `shared`, `androidApp`, projet Xcode `iosApp`)
- [x] Thème : couleurs, typographie Instrument Sans, mode clair
- [x] Composants de base : boutons, en-tête retour, encart conseil
- [ ] Couleurs du mode sombre reprises des variables Figma (actuellement estimées)
- [ ] Icône de l'application et écran de démarrage

## 2. Connexion — écrans 01 à 03

- [x] 01 Connexion, 02 Vos coordonnées, 03 Code SMS
- [x] Firebase Phone Auth branché sur Android, avec lecture automatique du SMS
- [x] Test de bout en bout avec le numéro de test +228 90 00 00 00 : connexion, session conservée au redémarrage, déconnexion
- [x] Empreintes SHA-1 / SHA-256 de debug déclarées et Togo autorisé dans les régions SMS
- [ ] Activer le forfait Blaze pour envoyer de vrais SMS (aujourd'hui : erreur BILLING_NOT_ENABLED)
- [ ] Message d'erreur clair quand Firebase refuse l'envoi (aujourd'hui : message générique)
- [ ] Photo de pagne en fond de l'écran 01 (à exporter depuis Figma)
- [ ] Profil de l'atelier enregistré dans Firestore à la première connexion
- [ ] Connexion Google
- [ ] Connexion Apple (obligatoire sur l'App Store si Google est proposé)

## 3. Données

- [x] Modèle : atelier, client, catalogue de 15 mesures, gabarit, commande, groupe et membres
- [x] Stockage abstrait (`DocumentStore`) : Firestore sur Android, version en mémoire pour iOS et les tests
- [x] Catalogue de 15 mesures et 5 gabarits (Kaftan, Robe, Veste, Pantalon, Jupe) créés à la première connexion
- [x] Règles de sécurité rédigées dans `firestore.rules` : chaque atelier ne voit que ses propres données
- [x] Tests unitaires du modèle et des dépôts (7 tests)
- [ ] Créer la base Firestore dans la console et y publier `firestore.rules`
- [ ] Essai réel sur l'émulateur : atelier et catalogue bien écrits dans Firestore
- [ ] Valider le catalogue par défaut avec un couturier (noms, mesures de chaque gabarit)

## 4. Navigation principale

- [ ] Barre flottante à 4 onglets (Commandes, Clients, Gabarits, Réglages) et bouton Recherche
- [ ] Dégradé de bas d'écran sous la barre

## 5. Clients — écrans 19 à 22

- [ ] 19 Liste des clients
- [ ] 20 Nouveau client (saisie manuelle)
- [ ] 21 Import depuis les contacts du téléphone
- [ ] 22 Fiche client : mesures par gabarit, commande en cours, note libre, appel

## 6. Gabarits et mesures — écrans 23 et 24

- [ ] 23 Liste des gabarits
- [ ] 24 Éditeur de gabarit : choisir les mesures, ajouter une mesure

## 7. Nouvelle commande — écrans 07 à 14

- [ ] 07 Pour qui (client récent, nouveau client, commande de groupe)
- [ ] 08 Modèle
- [ ] 09 Tissu, avec photo
- [ ] 10 Saisie des mesures une à une, pavé numérique et boutons +/−
- [ ] 11 Date de livraison et d'essayage, livraisons déjà prévues ce jour
- [ ] 12 Prix et avance, reste à payer
- [ ] 13 Récapitulatif
- [ ] 14 Mesure ajustée : appliquer à la commande ou mettre à jour la fiche client

## 8. Commandes — écrans 04 et 05

- [ ] 04 Liste groupée Aujourd'hui / Cette semaine / Plus tard
- [ ] 05 Détail : statut en 5 étapes (À faire → En cours → Essayage → Prêt → Livré), paiement, mesures

## 9. Commande de groupe — écrans 15 à 18

- [ ] 15 Nom du groupe
- [ ] 16 Responsable qui paie
- [ ] 17 Membres et progression des mesures
- [ ] 18 Ajouter un membre (rôle, gabarit)

## 10. Recherche et réglages — écrans 06 et 25

- [ ] 06 Recherche clients et commandes, par nom, numéro, modèle ou groupe
- [ ] 25 Réglages : profil, mesures, état de la synchronisation, déconnexion

## 11. iOS

- [ ] Firebase sur iOS (voir question ouverte)
- [ ] Compilation iOS dans une intégration continue macOS
- [ ] Test sur iPhone

## 12. Avant le lancement

- [ ] Comparer le coût des SMS Firebase (≈ 0,28 $ au Togo) avec un fournisseur SMS local
- [ ] Alerte de budget dans Google Cloud
- [ ] Firebase App Check
- [ ] Signature de la version Play Store et fiche Play Store
- [ ] Compte Apple Developer et fiche App Store
- [ ] Mentions légales : conditions d'utilisation et politique de confidentialité

---

## Journal

| Date | Avancement |
|---|---|
| 2026-11-16 | Projet initialisé ; thème et écrans de connexion 01 à 03 avec connexion simulée |
| 2026-11-21 | Firebase Phone Auth branché sur Android et testé de bout en bout avec un numéro de test ; plan de travail créé |
| 2026-11-23 | Étape 3 : modèle de données, Firestore et catalogue par défaut ; en attente de la création de la base Firestore |
