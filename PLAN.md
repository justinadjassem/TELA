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
| Connexion | Numéro de téléphone + code SMS via Firebase Phone Auth (à réévaluer avant le lancement, voir étape 12) ; Google en complément ; Apple avec iOS |
| Écran 20 | Version avec import des contacts ; après import, version pré-remplie sans la carte ; après « Enregistrer », « Que voulez-vous faire ? » (sous-titre corrigé : « Modèle, tissu, livraison et prix ») |
| Tâches de l'atelier | Gérées d'abord par le tailleur seul ; accès des apprentis avec niveaux d'autorisation ensuite. Étape 8b (équipe et tâches), puis 8c (apprentissage) |
| Apprentissage | Frais en deux postes (inscription, frais d'apprentissage), acompte, reste dû, échéance avec rappel une semaine avant. Après l'apprentissage, une période de remerciement fixée dès le contrat ; si le formateur recrute l'apprenti, il devient collaborateur payé chaque fin de mois |
| Suppressions | Jamais d'effacement de l'historique : une personne est retirée (suppression douce), une tâche est annulée ou archivée |
| Codes de mesure | Proposés par défaut (TC, TP, LE…), modifiables par le tailleur, uniques dans le catalogue |
| Mesures | Versionnées, jamais écrasées : chaque mise à jour ajoute une version (copie complète) ; la fiche affiche la dernière. Une mesure nouvelle rejoint la fiche sans question ; une mesure qui change une valeur passe par l'écran 14 |
| Photos | Enregistrées sur le téléphone uniquement (compressées, ~300 Ko), pas de Firebase Storage pour l'instant |
| Pastilles de statut | Une seule couleur (fond/statut-neutre) pour tous les statuts, en attendant une codification |
| Commande de groupe | Une date de livraison et un prix global pour tout le groupe ; « Validé » = mesures vérifiées par le tailleur ; rôles saisis librement |
| Mesures | Une mesure est refusée au-delà de 250 cm, à la roue comme dans les formulaires |
| Région Firestore | `europe-west1` (Belgique), la plus proche en latence depuis Lomé |
| Pays | Togo (+228, 8 chiffres) pour commencer |
| Identifiant de l'app | `com.tela.app` |

## Questions ouvertes

- **Firebase sur iOS :** passer par la bibliothèque communautaire GitLive, ou appeler le SDK iOS depuis Swift ? À trancher à l'étape 11.
- **Mac pour iOS :** il faut un Mac ou une intégration continue macOS (GitHub Actions) pour compiler et publier l'app iOS.
- **Écran 01, nouvelle version :** des cadres 01 et 02 hors de la section « Mobile » montrent une autre piste (photo de couturière, « Créer un compte / Me connecter », accent violet). Décision du 2026-12-14 : on garde la version pagne + orange.
- **Figma, forfait Starter :** le quota de lectures du connecteur Figma est atteint ; en attendant, on travaille d'après des captures collées dans la conversation.
- **Icône définitive :** à dessiner dans Figma (page Assets) pour remplacer la version provisoire.
- **Codes SMS :** la maquette montre 4 cases, Firebase envoie 6 chiffres. L'app affiche 6 cases ; à reporter dans la maquette.

---

## 1. Fondations

- [x] Projet Kotlin Multiplatform (modules `shared`, `androidApp`, projet Xcode `iosApp`)
- [x] Thème : couleurs, typographie Instrument Sans, mode clair
- [x] Composants de base : boutons, en-tête retour, encart conseil
- [x] Couleurs clair et sombre reprises des variables Figma (collections « TELA V2 » et « TELA V2 · Sombre »), jetons complets pour les écrans suivants
- [~] Icône et écran de démarrage (Android et iOS) : version provisoire « T » noir sur orange, absente de la maquette ; régénérer les images avec `swift tools/AppIcon.swift`

## 2. Connexion — écrans 01 à 03

- [x] 01 Connexion, 02 Vos coordonnées, 03 Code SMS
- [x] Firebase Phone Auth branché sur Android, avec lecture automatique du SMS
- [x] Test de bout en bout avec le numéro de test +228 90 00 00 00 : connexion, session conservée au redémarrage, déconnexion
- [x] Empreintes SHA-1 / SHA-256 de debug déclarées (dont celle du Mac actuel, `FF:DE:87…`) et Togo autorisé dans les régions SMS
- [ ] Activer le forfait Blaze pour envoyer de vrais SMS (aujourd'hui : erreur BILLING_NOT_ENABLED)
- [x] Message d'erreur clair quand Firebase refuse l'envoi (facturation, région, quota) ou ne peut pas vérifier l'app
- [x] Photo de pagne (ciseaux et mètre) en fond de l'écran 01, exportée depuis Figma
- [x] Profil de l'atelier enregistré dans Firestore à la première connexion, vérifié sur le serveur
- [x] Connexion Google (Credential Manager) : testée de bout en bout sur l'émulateur, session conservée au redémarrage
- [ ] Connexion Apple (obligatoire sur l'App Store si Google est proposé) : reportée à l'étape 11, avec Firebase iOS

## 3. Données

- [x] Modèle : atelier, client, catalogue de 15 mesures, gabarit, commande, groupe et membres
- [x] Stockage abstrait (`DocumentStore`) : Firestore sur Android, version en mémoire pour iOS et les tests
- [x] Catalogue de 15 mesures et 5 gabarits (Kaftan, Robe, Veste, Pantalon, Jupe) créés à la première connexion
- [x] Règles de sécurité rédigées dans `firestore.rules` : chaque atelier ne voit que ses propres données
- [x] Tests unitaires du modèle et des dépôts (7 tests)
- [x] Base Firestore créée et `firestore.rules` publiées : un compte lit son atelier, l'atelier d'un autre compte et toute écriture hors `workshops` sont refusés
- [x] Essai réel sur l'émulateur : atelier, 15 mesures et 5 gabarits bien écrits dans Firestore
- [ ] Valider le catalogue par défaut avec un couturier (noms, mesures de chaque gabarit)

## 4. Navigation principale

- [x] Barre flottante à 4 onglets (Commandes, Clients, Gabarits, Réglages) et bouton Recherche, icônes reprises de Figma
- [x] Dégradé de bas d'écran sous la barre
- [x] « Retour » depuis un onglet ramène aux Commandes ; chaque onglet garde son état
- [x] Écrans provisoires pour chaque onglet et pour la recherche ; déconnexion déplacée dans Réglages

## 5. Clients — écrans 19 à 22

- [x] 19 Liste des clients, avec la commande en cours (modèle, date de livraison, point orange)
- [x] 20 Nouveau client : saisie manuelle ou import ; après import, écran pré-rempli sans la carte d'import
- [x] 21 Import depuis les contacts du téléphone (Android) : recherche, classement par lettre, « Déjà client », numéros togolais reconnus quel que soit leur format
- [x] 20 « Que voulez-vous faire ? » après l'enregistrement ; les choix « commande » ouvrent la fiche en attendant les étapes 7 et 9
- [x] 22 Fiche client : mesures par gabarit, date de mise à jour, commande en cours, note libre enregistrée au fil de la saisie, appel
- [x] Saisie simple des mesures depuis « Modifier » (version provisoire de l'écran 10, voir étape 7)
- [ ] Brancher « Nouvelle commande » de la fiche et les choix « commande » sur les étapes 7 et 9
- [ ] Import des contacts sur iOS (étape 11)
- [ ] Vérifier contre Figma les icônes redessinées d'après captures (carnet de contacts, téléphone, crayon, groupe, coche)

## 6. Gabarits et mesures — écrans 23 et 24

- [x] 23 Liste des gabarits : nombre de mesures, répartition haut / bas du corps
- [x] 24 Éditeur de gabarit : nom modifiable, mesures à cocher, création et suppression (avec confirmation)
- [x] Sections « Haut du corps » / « Bas du corps » repliables, avec compteur et chevron
- [x] Ajouter une mesure au catalogue (nom, code, partie du corps), cochée d'office dans le gabarit
- [x] Codes de mesure (TC, TP, LE…) proposés pour les 15 mesures, modifiables, uniques ; affichés dans l'éditeur, sur la fiche client et à la saisie

## 7. Nouvelle commande — écrans 07 à 14

- [x] 07 Pour qui : recherche, clients récents, nouveau client (retour direct dans la commande) ; sauté quand la commande part d'une fiche client
- [ ] 07 Commande de groupe (étape 9 ; carte affichée grisée)
- [x] 08 Modèle : grille des gabarits ; photos des modèles « à venir »
- [x] 09 Tissu : photo prise avec l'appareil, enregistrée sur le téléphone ; tissus déjà utilisés réaffichés ; saisie sans photo ; tissu du client ou de l'atelier
- [x] 10 Saisie des mesures une à une : pavé numérique, boutons ±0,5 et ±1, valeur de la fiche pré-remplie, mesures voisines en fantôme, « Passer »
- [x] 11 Date de livraison (roue) et d'essayage, livraisons déjà prévues ce jour
- [x] 12 Prix et avance (aucune, ~25 %, ~50 %, autre), reste à payer
- [x] 13 Récapitulatif
- [x] 14 Mesure ajustée : appliquer à la commande seulement, ou mettre à jour la fiche (nouvelle version)
- [x] Mesures versionnées : jamais écrasées ; chaque mise à jour crée une version, historique consultable depuis la fiche client
- [x] Enregistrement testé contre Firestore (règles publiées avec `measurementVersions`) : commande, nouvelle version des mesures et fiche mises à jour en une seule écriture
- [ ] Photos des modèles (gabarits) et réglage des incréments du pavé (écran 25)
- [ ] Sauvegarde en ligne optionnelle des photos (Firebase Storage, forfait Blaze)

## 8. Commandes — écrans 04 et 05

- [x] 04 Liste groupée Aujourd'hui (et retards) / Cette semaine / Plus tard / Sans date ; commandes livrées masquées
- [x] 05 Détail : statut en 5 étapes (toucher une étape corrige le statut), essayage, livraison, tissu, prix, avance, reste à payer
- [x] 05 Mesures de la commande repliables, pastille « N ajustée(s) », modification des mesures de la commande seule
- [x] Après « Confirmer la commande », ouverture du détail ; commande en cours cliquable depuis la fiche client
- [ ] Code couleur des pastilles de statut : une seule couleur pour l'instant, codification à proposer
- [ ] Commandes de groupe dans la liste (étape 9)
- [ ] Encaisser le reste à payer à la livraison

### Prise de mesures (demande du 2026-12-15)

- [x] Deux affichages au choix, retenus pour l'atelier : « Une par une » et « Toutes »
- [x] Une par une : roue qui défile par pas de 0,5 cm, saisie au pavé (la première touche remplace la valeur), « — » tant qu'aucune valeur n'est choisie
- [x] Toutes : sections repliables avec chevron, codes, valeur de la fiche rappelée quand la saisie en diffère
- [x] Même formulaire pour « Modifier » sur la fiche client et sur le détail de commande

## 8b. Équipe et tâches (demande du 2026-12-15, hors maquette)

Le tailleur découpe une commande en tâches et les confie à ses apprentis ou collaborateurs.

- [x] Équipe (Réglages → Équipe) : nom, téléphone, rôle ; nombre de tâches en cours par personne
- [x] Retirer une personne = suppression douce : « ancien membre », date et motif, historique gardé, réintégration possible
- [x] Tâches d'une commande (section repliable du détail) : quoi (types proposés ou texte libre), qui, échéance, note
- [x] Statuts À faire → En cours → Fait (toucher le statut le fait avancer), et Annulée avec motif
- [x] Archivage : manuel pour une tâche faite ou annulée, automatique quand la commande est livrée ; archives consultables ; suppression seulement d'une tâche jamais commencée
- [x] « Ses tâches » sur la fiche d'une personne, toutes commandes confondues, par échéance
- [x] Envoyer une tâche par WhatsApp, mesures jointes au choix
- [x] Essai sur l'émulateur : équipe, tâche créée et avancée, « ses tâches », retrait puis réintégration
- [ ] Essai sur téléphone réel : envoi WhatsApp, archivage automatique à la livraison

## 8c. Apprentissage (demande du 2026-12-16, précisée le 2026-12-20)

- [ ] Contrat : date de signature, date d'entrée, durée d'apprentissage convenue, date de fin, conditions ; tuteur pour un mineur
- [ ] Période de remerciement : durée fixée dès la signature du contrat, temps que l'apprenti doit au formateur après l'apprentissage
- [ ] Documents demandés : liste à cocher personnalisable, photo de chaque document (sur le téléphone)
- [ ] Examen national : date ou période, résultat, rappel
- [ ] Frais d'apprentissage, détaillés en frais d'inscription et frais d'apprentissage : montant de chaque poste, versements (acompte puis suivants), reste à payer, date d'échéance ; « tout payé » quand le reste est nul
- [ ] Rappel une semaine avant chaque échéance de paiement
- [ ] Frise et rappels (documents manquants, examen proche, fin d'apprentissage, fin de la période de remerciement)
- [ ] Passage de l'apprenti au statut de collaborateur s'il est recruté après la période de remerciement
- [ ] Collaborateur : salaire mensuel, versé à chaque fin de mois (montant, mois payés, rappel de fin de mois)
- [ ] Plus tard : accès des apprentis à l'app, avec niveaux d'autorisation donnés et retirés par le tailleur

## 9. Commande de groupe — écrans 15 à 18

- [x] 15 Nom du groupe, 16 Responsable qui paie (recherche, dernières mesures, nouveau client)
- [x] 17 Membres : progression des mesures, statut En attente / Mesuré / Validé, écarts avec la fiche (« cou +2 cm »)
- [x] 17 Date de livraison du groupe (roue), reportée sur chaque membre
- [x] 18 Ajouter un membre : client existant ou créé depuis la recherche, rôle libre (rôles du groupe proposés), gabarit
- [x] Mesures d'un membre : pré-remplies depuis la fiche, « Mesures vérifiées » pour le statut Validé ; une mesure nouvelle rejoint la fiche (nouvelle version)
- [x] « Valider le groupe » : prix global et avance du responsable (écran Paiement partagé)
- [x] Groupe dans la liste des commandes (« Groupe de 5 »), statut = celui du membre le moins avancé
- [ ] Retirer un membre, renommer le groupe, changer de responsable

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
| 2026-12-14 | Étape 3 : modèle de données, Firestore et catalogue par défaut ; en attente de la création de la base Firestore |
| 2026-12-14 | Étape 2 : messages d'erreur Firebase précis, connexion Google côté code ; connexion Apple reportée à l'étape 11 |
| 2026-12-14 | Étape 1 : couleurs Figma clair/sombre, icône et écran de démarrage provisoires ; photo de pagne sur l'écran 01 |
| 2026-12-14 | Étape 3 validée contre le vrai Firestore ; connexion Google activée côté console |
| 2026-12-14 | Connexion Google validée sur l'émulateur après ajout de l'empreinte SHA-1 de la clé de debug actuelle |
| 2026-12-15 | Étape 4 : navigation principale, testée sur l'émulateur en clair et en sombre |
| 2026-12-15 | Étape 5 : clients (écrans 19 à 22), import des contacts Android, saisie simple des mesures ; testée sur l'émulateur |
| 2026-12-15 | Étape 6 : gabarits (écrans 23 et 24), sections repliables, codes de mesure ; étape 8b (tâches) ajoutée au plan |
| 2026-12-15 | Étape 7 : parcours de nouvelle commande (écrans 07 à 14), photos locales, mesures versionnées et historique |
| 2026-12-15 | Étape 8 : liste et détail des commandes ; prise de mesures en deux affichages (roue ou formulaire complet) |
| 2026-12-16 | Étape 9 : commande de groupe (écrans 15 à 18), paiement global, groupe dans la liste des commandes |
| 2026-12-20 | Étape 8b : équipe (suppression douce), tâches des commandes (annulation, archivage, WhatsApp) ; étape 8c (apprentissage) ajoutée au plan |
