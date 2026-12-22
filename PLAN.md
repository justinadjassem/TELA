# Plan de travail TELA

Carnet de mesures et de commandes pour les ateliers de couture (Togo, Afrique de l'Ouest).
Ce plan suit la maquette Figma (page « Design », écrans mobiles 01 à 25) et se met à jour à chaque étape.

**Légende :** `[x]` fait · `[~]` en cours ou partiel · `[ ]` à faire

## Reprise : où on en est (mis à jour le 2026-12-20)

**Dernière étape terminée :** corrections du 2026-12-21 (saisie des mesures au formulaire seulement, accents et chiffres dans les champs, code de mesure, nouveau gabarit depuis une commande), après l'étape 8d (accès de l'équipe, 2026-12-21), après l'ancienneté des apprentis et les mesures en pouces (2026-12-20) et l'étape 10. Avant : l'encaissement du reste à payer, 4b (écran d'accueil et détail du reste à encaisser) et 8c (apprentissage, frais, salaires, notifications, rôles). Tout est commité sur `main` ; les derniers commits ne sont **pas encore poussés** sur GitHub (le tailleur pousse lui-même).

**Fait le 2026-12-21 :** connexion avec le seul numéro (nom demandé une fois), heures de rendez-vous et essayages multiples, nouvel accueil (maquette A1 à A3), agenda et cloche des rappels, sur Android et iPhone.

**Prochaine étape :** essai complet de l'app iPhone par le tailleur (11b et 11c), puis les reliquats ci-dessous et le lancement (12) : vrai iPhone et compte Apple Developer. Fait le 2026-12-22 : **iOS 11c** (équipe, apprentissage, salaires, rôles, accès, tâches, gabarits, photos). Fait avant : **iOS 11b** (nouvelle commande, nouveau client, prise de mesures, groupes, encaissement), puis 11c (équipe, tâches, apprentissage, accès), les reliquats ci-dessous et le lancement (12). L'étape 11a est faite (2026-12-21) : connexion par SMS, accueil, commandes, groupe, fiche commande (statut, tâches), clients et fiche, recherche, réglages (profil, unité, gabarits, synchronisation, déconnexion), essayés sur le simulateur iPhone 17 Pro avec le compte de test du patron.

**Essayer l'app iPhone :** `GoogleService-Info.plist` (hors dépôt) dans `iosApp/iosApp/Sources/`, puis Xcode (`iosApp/iosApp.xcodeproj`) ou `xcodebuild -scheme iosApp`. Sur le simulateur, seuls les numéros de test Firebase marchent ; essais d'interface (un doigt simulé) : `xcodebuild test -project iosApp/iosApp.xcodeproj -scheme TELA -destination 'platform=iOS Simulator,name=iPhone 17 Pro Max'` (7 parcours au 2026-12-22 : navigation, équipe, gabarit, tâche) ; en débogage, connexion automatique avec `TELA_TEST_PHONE`, `TELA_TEST_CODE`, `TELA_TEST_NAME`, onglet `TELA_TAB`, ouverture d'une fiche `TELA_OPEN_FIRST=1` (`TELA_OPEN_DEPTH=2`).

**Reste à essayer sur l'émulateur ou un vrai téléphone :**
- 8b : annulation d'une tâche, archivage manuel, envoi WhatsApp (pas de WhatsApp sur l'émulateur). L'archivage automatique à la livraison est vérifié.
- 8c : recrutement comme collaborateur et salaire du mois, photo d'un document, résultat d'examen, notification de salaire en fin de mois.
- Notification à 8 h le lendemain (vérifiée seulement à l'ouverture de l'app).
- Pouces : la prise de mesures d'une commande enregistrée en pouces jusqu'au bout, et la modification de la fiche d'un client en pouces (l'affichage et la saisie ont été vérifiés, sans enregistrer).
- 8d : retrait d'un droit ou de l'accès pendant que la personne est connectée (effet en direct, écran « Accès retiré ») : il faut deux téléphones ; un collaborateur avec « Créer des commandes » et « Voir les finances » (commande sans étape Prix, encaissement) ; un numéro déjà rattaché à un autre atelier.
- iOS 11c (écrans ouverts par les essais d'interface, sans enregistrer) : créer une personne, ouvrir son accès, contrat, versement, photo d'un document, recrutement, salaire, rôle, enregistrer un gabarit, tâche enregistrée et envoyée par WhatsApp, photo du tissu (appareil photo d'un vrai iPhone, photothèque sur le simulateur).
- iOS 11b (vérifié à la compilation et en captures, sans toucher l'écran) : enregistrer une nouvelle commande de bout en bout, créer un client (et l'import d'un contact), un groupe et ses membres, encaisser, modifier un rendez-vous et les mesures.
- Accueil : « Relancer » et « Prévenir » (WhatsApp absent de l'émulateur) ; « À traiter » et « Argent » sur iPhone (non visibles sans défilement sur le simulateur) ; l'étape « Vérifier vos gabarits » cochée.
- 10 : la déconnexion elle-même (seule la feuille de confirmation a été ouverte), la recherche en thème sombre, une écriture restée en attente d'une session précédente (app fermée hors connexion).

**Règles Firestore :** la version de `firestore.rules` est publiée dans la console (2026-12-21 : accès de l'équipe, `finances`, `staff`, `staffIndex`). Les montants des commandes et des groupes sont dans `finances` (déplacement fait à l'ouverture de l'app du patron). Toute nouvelle collection impose de republier les règles avant d'essayer.

**Données de test dans l'atelier (compte Google) :** clientes Ayélé Kodjo (commande « Kaftan en lainage vert » livrée et soldée : avance 40 000 F, versements 25 000 F et 20 000 F ; cou ajusté à 42), Kossi Agbeko, Esi Mensah, Koffi Lassey ; groupe « Mariage Valerie et Thomas » (2 membres, responsable Kossi Agbeko, 150 000 F, versement de 30 000 F, reste 50 000 F) ; équipe : Edem Kpodar (Apprenti, numéro passé à +228 90 00 00 01 pour l'essai de l'accès, accès retiré en fin d'essai, tâche « Coupe » en cours sur la Veste d'Ayélé, contrat 24 mois + 6 mois de remerciement, inscription 20 000 F dont 15 000 F versés, frais 100 000 F, tâche « Couture » archivée à la livraison de la commande d'Ayélé) ; rôles Apprenti et Brodeur. Quatre contacts de test dans le carnet local de l'émulateur (numéros +228 90 00 00 11 à 14). Comptes de test SMS : patron +228 90 00 00 00, code 220022 ; apprenti +228 90 00 00 01, code 220023.

**Façon de travailler :**
- Les maquettes arrivent en captures d'écran sur le Bureau (« Screenshot … .png ») : le quota du connecteur Figma (forfait Starter) est épuisé.
- Le tailleur valide le parcours avant l'implémentation quand un écran n'a pas de maquette.
- Commits en français, sur `main`, sans mention de Claude ni d'Anthropic ; le tailleur pousse lui-même.
- Tester sur l'émulateur Medium_Phone_API_37.0 ; le redémarrer s'il devient lent (lenteur du 2026-12-16 : mémoire saturée après 36 h).
- `./gradlew :androidApp:assembleDebug :shared:testAndroidHostTest` : compilation et tests (56 tests au 2026-12-21).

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
| Rôles | Liste gérée par le tailleur (pas de saisie libre), « Apprenti » par défaut ; le type du rôle remplace le statut. Les rôles des commandes de groupe restent libres |
| Recherche | Clients et commandes ; les groupes dans « Commandes », pas l'équipe. Nom, numéro (chiffres seulement), modèle ou groupe, en début de mot, sans tenir compte des accents ; commandes livrées incluses, après celles en cours ; champ vide : seulement le texte d'aide |
| Réglages | Profil : nom modifiable, numéro de connexion en lecture seule, pas de nom d'atelier pour l'instant (à ajouter quand l'app enverra des messages aux clients ou ouvrira l'accès aux apprentis). Unité : centimètres ou pouces (voir la ligne « Unités »). Incréments du pavé : 0,5 et 1 cm (par défaut), 1 et 2 cm, 0,1 et 0,5 cm. Déconnexion refusée tant que des modifications attendent l'envoi, confirmation sinon |
| Unités | Centimètres ou pouces, un réglage par atelier. Les mesures restent enregistrées en centimètres : seuls l'affichage et la saisie changent. Pouces en fractions au huitième près (16 ¼, 16 ⅛), symbole « po » ; saisie « 16 1/4 » ou « 16,25 ». Une valeur affichée et non retouchée garde sa valeur exacte (pas de fausse nouvelle version) |
| Accès de l'équipe | Le patron ouvre l'accès sur la fiche d'une personne (numéro obligatoire) et coche ses droits : voir les clients et mesures, prendre des mesures, créer des commandes (et leurs clients, avancer le statut), faire avancer ses tâches, voir les finances. Rien n'est coché au départ. La personne se connecte avec son numéro et arrive dans l'atelier du patron. Sans « finances » : aucun montant, pas d'étape Prix. L'équipe ne voit que ses tâches, consulte les gabarits sans les modifier, n'a pas accès à l'Équipe ni aux salaires et frais d'apprentissage. Un numéro n'appartient qu'à un atelier. Retirer quelqu'un de l'équipe coupe son accès. Montants rangés à part (`finances`) et protégés par les règles Firestore |
| Ancienneté | Promotion = année d'inscription (signature du contrat, sinon début, sinon ajout dans l'équipe) ; le premier inscrit encore présent est « Senior de la promotion », les autres « Junior de la promotion ». Simple titre, comme un major de classe : aucun droit. Quand le senior part, le titre passe au suivant |
| Prise de mesures | Un seul affichage : le formulaire de toutes les mesures du gabarit, saisies au clavier. La roue, le pavé et les incréments ont été retirés (2026-12-21) ; le réglage « Incréments du pavé » aussi |
| Champs de texte | Un champ commun (`TextInput`) garde la saisie en cours : les lettres accentuées et les chiffres tapés vite ne se perdent plus, un code tapé en minuscules passe en majuscules sans bloquer le clavier |
| iOS | iOS 18 au minimum (onglets natifs avec bouton Recherche séparé) ; quatre onglets (Accueil, Commandes, Clients, Réglages) plus la recherche, les gabarits passent dans les réglages pour éviter « Autre ». Interface en SwiftUI avec les composants natifs d'iOS (listes, formulaires, onglets, feuilles, sélecteurs de date) aux couleurs de TELA ; données, règles et calculs restent en Kotlin partagé. Firebase iOS en Swift (SDK officiel) derrière l'adaptateur `FirestoreBackend`. Par étapes : 11a connexion et consultation, 11b création de commande et groupes, 11c équipe et apprentissage. Compilation sur ce Mac (Xcode 26.6) |
| Connexion | Le numéro suffit ; le nom n'est demandé qu'à la première connexion d'un patron (« Comment vous appelez-vous ? »), après le code |
| Rendez-vous | Heure facultative pour la livraison et chaque essayage (plusieurs essayages par commande), heure limite facultative des tâches ; sans heure : « Dans la journée » |
| Accueil (maquette A1-A3) | En-tête avec la journée en une phrase et la cloche (rappels, point rouge tant que non vus, gardés sur le téléphone) ; « Bien démarrer » (patron, 4 étapes) ; frise avec « N rdv » ; Aujourd'hui à l'heure ou « Journée libre » ; À traiter avec « Prévenir » (client, commande en retard) et « Relancer » (apprenti ou tuteur, frais) par WhatsApp ; Argent (encaissé sur le total des commandes non soldées) ; agenda jour par jour. Les trois chiffres du jour sont retirés |
| Accueil | 5ᵉ onglet « Accueil » en premier, ouverture de l'app dessus (option A, 2026-12-20) ; frise des 7 prochains jours plutôt que la semaine calendaire |
| Encaissement | Versements enregistrés après l'avance, jamais à la place : historique par commande et par groupe ; montant proposé = tout le reste, versement partiel possible |
| Rappels | Vraies notifications du téléphone : vérification à l'ouverture de l'app et chaque jour vers 8 h, une seule notification par rappel ; dates lointaines affichées avec l'année |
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

## 4b. Accueil (validé le 2026-12-20, hors maquette)

- [x] Onglet « Accueil » en premier dans la barre (5 onglets, boutons réduits sous 380 dp de large), ouverture de l'app dessus ; « Retour » depuis un onglet y ramène
- [x] En-tête : date, « Bonjour » + prénom de l'atelier, bouton nouvelle commande ; date et bonjour affichés pendant le premier chargement
- [x] Trois chiffres du jour : livraisons, essayages (ouvrent les commandes), tâches dues (feuille)
- [x] « Les 7 prochains jours » à partir d'aujourd'hui (une semaine calendaire montrait surtout du passé le dimanche) : point plein par livraison, rond par essayage ; un jour ouvre ses commandes
- [x] « À surveiller » : commandes en retard, tâches en retard, rappels de l'équipe, commandes livrées avec un reste à payer ; chaque point ouvre la commande ou la fiche concernée
- [x] « Aujourd'hui » : livraisons et essayages du jour avec leur statut
- [x] « Reste à encaisser » : restes des commandes simples et des groupes (les membres d'un groupe ne comptent pas en double) ; un appui détaille qui doit quoi (client ou responsable du groupe, commande ou groupe, reste, « livrée » ou date de livraison), livrées d'abord, chaque ligne ouvre la commande ou le groupe
- [x] Feuilles du bas : la barre d'onglets se masque pendant qu'une feuille est ouverte
- [ ] Maquette Figma à mettre à jour (barre à 5 onglets, écran d'accueil)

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
- [x] Encaisser le reste à payer, en une ou plusieurs fois (historique des versements) ; en passant à « Livré » avec un reste, proposition d'encaisser (« Encaisser et livrer » ou « Livrer sans encaisser ») ; même encaissement pour un groupe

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
- [x] Code : contrat, période de remerciement, documents (photos sur le téléphone), examen, frais en deux postes avec versements, recrutement, salaire mensuel
- [x] Vraies notifications : vérification quotidienne vers 8 h, une seule fois par rappel ; règles couvertes par des tests
- [x] Rôles de l'équipe : liste gérée (Réglages → Équipe → Rôles), « Apprenti » créé d'office, doublons refusés (majuscules, accents, une lettre d'écart) ; chaque rôle a un type (apprentissage, salarié, autre) qui remplace l'ancien statut
- [x] Fiche d'une personne : modifier, retirer, réintégrer par des boutons à icône
- [x] Essai sur l'émulateur : rôles (doublon « aprenti » refusé), contrat, frais (acompte affecté à l'inscription), rappel « À surveiller » et vraie notification reçue
- [ ] Essai à faire : recrutement et salaire, photo de document, résultat d'examen, notification de fin de mois
- [ ] Plus tard : accès des apprentis à l'app, avec niveaux d'autorisation donnés et retirés par le tailleur

## 8d. Accès de l'équipe à l'app (demande du 2026-12-20)

- [x] Section « Accès à l'app » sur la fiche d'une personne : ouvrir, cocher les droits, retirer
- [x] Connexion d'une personne de l'équipe avec son numéro, dans l'atelier de son patron ; droits suivis en direct
- [x] Montants des commandes et des groupes rangés à part (`finances`), déplacement des données existantes
- [x] Règles Firestore par droit ; écrans filtrés (accueil, commandes, clients, groupes, gabarits, réglages)
- [x] Écran « Accès retiré »
- [x] Ancienneté : promotion par année, senior et juniors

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

- [x] 06 Recherche clients et commandes, par nom, numéro, modèle ou groupe ; filtres Tout, Clients, Commandes ; passages trouvés en gras ; barre flottante avec la loupe active
- [x] 25 Réglages : profil (fiche Profil), Équipe, unité, incréments du pavé, état de la synchronisation (à jour, en attente, hors connexion) et « Synchroniser maintenant », déconnexion

## 11. iOS (interface SwiftUI native, aux couleurs de TELA)

- [x] Stockage Firebase commun aux deux plateformes (`RemoteDocumentStore`, `FirestoreBackend`)
- [x] 11a : Firebase iOS en Swift (Firestore, connexion par SMS), pont ViewModels → SwiftUI, connexion, accueil, commandes, clients et mesures, recherche, réglages (iOS 18 minimum, onglets natifs avec bouton Recherche, gabarits dans les réglages)
- [x] 11b : nouveau client (contacts natifs), mesures d'un client et d'une commande, nouvelle commande (client, modèle, tissu sans photo, mesures, livraison et essayage avec heures, prix, récapitulatif et mise à jour de la fiche), commande de groupe (nom, responsable, membres, prix global), encaissement, rendez-vous modifiables, étape suivante ; « Bien démarrer » cliquable
- [x] 11c : équipe, tâches (fiche, WhatsApp, archivage), apprentissage (contrat, frais, versements, documents en photo, examen, recrutement), salaires, rôles, accès de l'équipe, éditeur de gabarit, photo du tissu
- [ ] Test sur un vrai iPhone (compte Apple Developer)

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
| 2026-12-20 | Étape 8c : apprentissage, frais, salaires, notifications quotidiennes ; liste des rôles et icônes sur la fiche d'une personne |
| 2026-12-20 | Essai de l'étape 8c sur l'émulateur (notification reçue) ; accueil validé (option A) ; section « Reprise » ajoutée en tête du plan |
| 2026-12-20 | Étape 4b : écran d'accueil (chiffres du jour, 7 prochains jours, À surveiller, Aujourd'hui, reste à encaisser) ; barre à 5 onglets |
| 2026-12-20 | Accueil : détail du reste à encaisser (qui doit quoi) |
| 2026-12-20 | Encaissement du reste à payer (commandes et groupes), proposé au passage à « Livré » |
| 2026-12-20 | Étape 10 : recherche (écran 06), testée sur l'émulateur ; parcours des réglages validé |
| 2026-12-20 | Étape 10 : réglages (écran 25) et profil ; synchronisation essayée en mode avion sur l'émulateur |
| 2026-12-20 | Mesures en centimètres ou en pouces (fractions), essayées sur l'émulateur ; accès de l'équipe (droits, finances, ancienneté) ajouté au plan |
| 2026-12-20 | Ancienneté des apprentis : promotion par année, senior et rang sur la liste de l'équipe et la fiche |
| 2026-12-21 | Étape 8d : accès de l'équipe (droits par personne, finances séparées et protégées, règles publiées) ; essayée sur l'émulateur en patron et en apprenti |
| 2026-12-21 | Corrections : formulaire seul pour les mesures (roue retirée), accents et chiffres dans les champs, code de mesure modifiable, « + Nouveau gabarit » depuis le choix du modèle ; essayé sur l'émulateur |
| 2026-12-21 | iOS : choix SwiftUI natif aux couleurs TELA ; stockage Firebase rendu commun (Android inchangé, vérifié sur l'émulateur) |
| 2026-12-21 | iOS 11a : app SwiftUI native (connexion SMS, accueil, commandes, groupe, clients, recherche, réglages) sur le code partagé ; essayée sur le simulateur |
| 2026-12-21 | Connexion par numéro seul ; heures et essayages multiples ; nouvel accueil (maquette A1-A3), agenda et rappels, sur Android et iPhone |
| 2026-12-21 | Zone sûre du bas dans l'agenda ; iOS 11b : création de client, de commande et de groupe, mesures, encaissement, rendez-vous |
| 2026-12-21 | iOS : un rendez-vous de l'accueil ne s'ouvrait pas (pile de l'accueil limitée à ses propres pages, corrigé par le navigateur d'onglet) ; essais d'interface XCUITest ajoutés |
| 2026-12-22 | iOS 11c : équipe, apprentissage, salaires, rôles, accès, tâches, éditeur de gabarit, photos ; 7 essais d'interface |
