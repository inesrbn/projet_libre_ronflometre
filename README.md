# Ronflomètre

Application Android qui **écoute la nuit avec le micro du téléphone**, repère les **ronflements** et affiche le matin **un bilan de la nuit** : qualité, temps de ronflement, courbe de la nuit et sons à réécouter.

> Projet libre — cours de programmation des plateformes mobiles  
> Équipe : **Inès** (interface et stockage), **Aliona** (audio et arrière-plan), **Kaouthar** (analyse et détection)

---

## Sommaire

1. [Le concept](#1-le-concept)
2. [Fonctionnalités](#2-fonctionnalités)
3. [Captures d'écran](#3-captures-décran)
4. [Installation et lancement](#4-installation-et-lancement)
5. [Utilisation](#5-utilisation)
6. [En quoi c'est une application mobile](#6-en-quoi-cest-une-application-mobile)
7. [Architecture](#7-architecture)
8. [Structure du projet](#8-structure-du-projet)
9. [Données (Room)](#9-données-room)
10. [Audio et arrière-plan](#10-audio-et-arrière-plan)
11. [Détection du ronflement](#11-détection-du-ronflement)
12. [Calculs : qualité, taux, moyennes](#12-calculs--qualité-taux-moyennes)
13. [Fonctionnalités non vues en cours](#13-fonctionnalités-non-vues-en-cours)
14. [Permissions et vie privée](#14-permissions-et-vie-privée)
15. [Tests](#15-tests)
16. [Technologies et versions](#16-technologies-et-versions)
17. [Organisation de l'équipe](#17-organisation-de-léquipe)
18. [Limites connues et améliorations possibles](#18-limites-connues-et-améliorations-possibles)
19. [Références](#19-références)

---

## 1. Le concept

Beaucoup de personnes ronflent sans le savoir, ou ne savent pas à quel point. Le Ronflomètre transforme le téléphone, déjà posé sur la table de nuit, en **instrument de mesure** :

- on appuie sur **Démarrer** en se couchant ;
- l'appli **écoute toute la nuit**, même écran éteint ;
- elle **ne garde que les sons forts**, les analyse et reconnaît les **ronflements** ;
- le matin, on appuie sur **Arrêter** et on découvre le **bilan de la nuit**.

L'appli n'enregistre **pas** toute la nuit : elle mesure le son en continu et ne conserve que de courts extraits des moments bruyants. Toutes les données restent **sur le téléphone**.

---

## 2. Fonctionnalités

| Écran | Ce qu'on y trouve |
| --- | --- |
| **Sommeil** | Le bouton **Démarrer** qui lance l'écoute de la nuit |
| **Nuit en cours** | Le **volume en direct** (décibels) et le bouton **Arrêter** ; la barre de navigation est masquée |
| **Journal** | Le bilan de la dernière nuit : **cercle de qualité**, cartes (coucher, réveil, durée, temps de ronflement, ronflements par heure), **courbe de la nuit**, liste des **sons détectés** avec leur type et un bouton ▶ pour les **réécouter** |
| **Statistiques** | Deux **graphiques en barres** de la semaine en cours, du lundi au dimanche (qualité et minutes de ronflement), le **jour actuel en couleur**, et les **moyennes** sur toutes les nuits |
| **Profil** | Nombre de nuits, qualité moyenne, durée moyenne, bouton **Effacer mes nuits** (avec confirmation) |
| **Widget** | Sur l'écran d'accueil du téléphone : la **qualité de la dernière nuit**, sa date et le temps de ronflement ; un appui ouvre l'appli |
| **Notification** | Pendant la nuit : « écoute en cours », avec un bouton **Arrêter** |

Un bouton **« Créer une nuit de démo »** (dans le Journal, quand aucune nuit n'existe) permet de tester l'affichage sans passer une vraie nuit.

---

## 3. Captures d'écran

| Sommeil | Nuit en cours | Journal | Statistiques | Profil | Widget |
| --- | --- | --- | --- | --- | --- |
| ![Sommeil](docs/sommeil.png) | ![Nuit](docs/nuit.png) | ![Journal](docs/journal.png) | ![Statistiques](docs/statistiques.png) | ![Profil](docs/profil.png) | ![Widget](docs/widget.png) |

---

## 4. Installation et lancement

### Prérequis

- **Android Studio** récent (compatible Android Gradle Plugin 9.4)
- **SDK Android 37** installé (compileSdk et targetSdk 37)
- Un appareil sous **Android 8.0 (API 26)** minimum
- De préférence un **vrai téléphone ou une vraie tablette** : l'émulateur n'a pas de vrai micro et gère mal l'écoute en arrière-plan

### Lancer l'appli

```bash
git clone https://github.com/inesrbn/projet_libre_ronflometre.git
```

1. Ouvrir le dossier dans Android Studio et attendre la **synchronisation Gradle**.
2. Brancher l'appareil (débogage USB activé) ou lancer un émulateur.
3. Cliquer sur **Run ▶** (configuration `app`).
4. Au premier **Démarrer**, accepter les autorisations **micro** et **notifications**.

### Lancer les tests

- **Tests unitaires** (sur l'ordinateur) : clic droit sur `app/src/test/java/com/example/ronflometre` → **Run Tests**, ou `./gradlew test`
- **Tests d'interface Compose** (sur l'appareil ou l'émulateur) : clic droit sur `app/src/androidTest/java/com/example/ronflometre` → **Run Tests**, ou `./gradlew connectedAndroidTest`

---

## 5. Utilisation

1. Le soir, ouvrir l'onglet **Sommeil** et appuyer sur **Démarrer**.
2. Poser le téléphone sur la table de nuit, micro vers le lit, **de préférence en charge**. L'écran peut s'éteindre : l'écoute continue et une notification reste affichée.
3. Le matin, appuyer sur **Arrêter** (dans l'appli ou dans la notification). Le **Journal** s'ouvre sur le bilan.
4. Dans le Journal, appuyer sur ▶ à côté d'un son pour le **réécouter**.
5. Consulter les **Statistiques** pour voir la semaine et les moyennes, et le **Profil** pour effacer ses nuits.
6. Optionnel : ajouter le **widget** (appui long sur l'écran d'accueil → Widgets → Ronflomètre).

---

## 6. En quoi c'est une application mobile

Le Ronflomètre n'aurait pas de sens sur un ordinateur : il repose sur ce que seul un téléphone offre, dans un contexte d'usage propre au mobile.

| Caractéristique du mobile | Utilisation dans le Ronflomètre |
| --- | --- |
| **Capteur intégré** | Le **micro**, lu en brut avec `AudioRecord` (16 000 échantillons par seconde) |
| **Toujours avec soi** | Le téléphone déjà posé sur la table de nuit devient l'instrument de mesure, sans matériel en plus |
| **Arrière-plan** | Un **service au premier plan** (`foregroundServiceType="microphone"`) continue d'écouter écran éteint |
| **Batterie et veille** | `WakeLock` partiel, analyse par petits morceaux au lieu d'un enregistrement continu |
| **Permissions** | Micro et notifications demandés **à l'exécution**, avec un message en cas de refus |
| **Données locales** | Base **Room** sur l'appareil : pas de compte, pas d'Internet |
| **Interface tactile** | Écrans **Jetpack Compose**, barre de navigation en bas, gros bouton facile à toucher le soir |
| **Intégration au système** | **Notification** pendant la nuit, **widget** d'écran d'accueil |
| **Cycle de vie** | Les ViewModels survivent à la rotation ; le service vit indépendamment de l'écran ; l'appli rouvre l'écran Nuit si une écoute tourne déjà |

---

## 7. Architecture

L'appli suit l'architecture **MVVM** recommandée par Android : chaque couche a un seul rôle, et les écrans ne touchent jamais directement la base de données.

```mermaid
flowchart TB
    E["Écrans Compose<br/>Sommeil · Nuit · Journal · Statistiques · Profil"]
    VM["ViewModels<br/>état en StateFlow"]
    REPO["NuitRepository<br/>seul accès aux données"]
    DB[("NuitDao + base Room<br/>tables nuits et evenements")]
    AUDIO["AudioRecorder + DetecteurRonflement<br/>micro, décibels, FFT"]
    SRV["EcouteService<br/>service au premier plan"]
    W["Widget Glance<br/>écran d'accueil"]

    E -- "UiState ↓ / actions ↑" --> VM
    VM -- "lit et écrit" --> REPO
    REPO -- "Flow / suspend" --> DB
    VM -- "démarre / arrête" --> SRV
    AUDIO -- "son, volume, type" --> SRV
    SRV -- "enregistre nuits et sons" --> REPO
    W -- "lit la dernière nuit" --> REPO
```

| Couche | Rôle | Exemples |
| --- | --- | --- |
| **Écran (View)** | Affiche l'état et remonte les actions de l'utilisateur | `JournalScreen`, `StatistiquesScreen` |
| **ViewModel** | Garde l'état de l'écran (`StateFlow`), survit à la rotation | `JournalViewModel`, `StatistiquesViewModel`, `NuitViewModel` |
| **Repository** | Point d'accès unique aux données, prévient le widget | `NuitRepository` |
| **DAO / Room** | Requêtes SQL sur la base locale | `NuitDao`, `RonflometreDatabase` |
| **Service** | Écoute du micro toute la nuit, en arrière-plan | `EcouteService` |

### Principes appliqués

- **State hoisting** : chaque écran est séparé en une partie *stateful* (`JournalScreen`, qui lit le ViewModel) et une partie *stateless* (`JournalContenu`, qui affiche seulement ce qu'on lui donne et remonte les actions par des lambdas). C'est ce qui permet les **Previews** et les **tests Compose**.
- **UiState** : une `data class` par écran regroupe tout ce qui est affiché (`JournalUiState`, `StatistiquesUiState`).
- **Flux réactifs** : Room renvoie des `Flow` ; le ViewModel les transforme en `StateFlow` (`stateIn`, `WhileSubscribed(5000)`) ; l'écran les lit avec `collectAsState()`. Quand le service ajoute un son, le Journal et les Statistiques se mettent à jour tout seuls.
- **Calculs centralisés** : la qualité et le taux sont calculés dans `data/Calculs.kt`, utilisé par le Journal, les Statistiques et le widget, qui affichent donc les mêmes chiffres.

### Navigation

Une seule Activity (`MainActivity`) et **Navigation Compose** : un `NavHost` avec une route par écran (`sommeil`, `nuit`, `journal`, `statistiques`, `profil`) et une `NavigationBar` en bas. Les options `popUpTo`, `launchSingleTop` et `restoreState` évitent d'empiler les onglets et conservent l'état de chacun.

---

## 8. Structure du projet

```
app/src/main/java/com/example/ronflometre/
├── MainActivity.kt              Activity unique, Scaffold, barre du bas
├── navigation/
│   ├── NavGraph.kt              Routes et NavHost
│   └── BarreDuBas.kt            NavigationBar à 4 onglets
├── ui/
│   ├── Format.kt                Affichage des heures, dates, durées
│   ├── components/              CarteBilan, CercleQualite, CourbeNuit, GraphiqueBarres
│   ├── screens/
│   │   ├── sommeil/             Écran Sommeil
│   │   ├── nuit/                Écran Nuit en cours + NuitViewModel
│   │   ├── journal/             Écran Journal + JournalViewModel
│   │   ├── statistiques/        Écran Statistiques + StatistiquesViewModel
│   │   └── profil/              Écran Profil
│   └── theme/                   Couleurs, typographie, thème clair/sombre
├── data/
│   ├── Nuit.kt, Evenement.kt    Entités Room
│   ├── NuitDao.kt               Requêtes SQL
│   ├── RonflometreDatabase.kt   Base Room (singleton)
│   ├── NuitRepository.kt        Accès aux données
│   └── Calculs.kt               Qualité et taux
├── audio/
│   ├── AudioRecorder.kt         Lecture du micro et calcul des décibels
│   ├── EcouteService.kt         Service au premier plan
│   └── AudioWavWriter.kt        Écriture des extraits WAV
├── analyse/
│   ├── DetecteurRonflement.kt   Détection par seuil et FFT
│   ├── ClassifieurYamnet.kt     Classification par IA (préparée)
│   └── TesteurAudioRaw.kt       Outil de test sur les enregistrements
└── widget/
    └── RonflometreWidget.kt     Widget Glance et son receiver

app/src/main/res/raw/            Enregistrements de test (ronflement, toux, voiture)
app/src/test/                    Tests unitaires locaux
app/src/androidTest/             Tests d'interface Compose
```

---

## 9. Données (Room)

Toutes les données sont stockées dans une base **SQLite** locale, via la bibliothèque **Room**.

### Entités

**`Nuit`** — une nuit d'écoute

| Champ | Type | Description |
| --- | --- | --- |
| `id` | `Long` | Clé primaire auto-générée |
| `debut` | `Long` | Heure de début (millisecondes) |
| `fin` | `Long?` | Heure de fin, `null` tant que la nuit est en cours |

**`Evenement`** — un son détecté pendant une nuit

| Champ | Type | Description |
| --- | --- | --- |
| `id` | `Long` | Clé primaire auto-générée |
| `nuitId` | `Long` | Nuit concernée (clé étrangère, **suppression en cascade**, index) |
| `heure` | `Long` | Moment du son |
| `dureeMs` | `Long` | Durée du son |
| `volumeDb` | `Float` | Volume maximal |
| `type` | `String` | `RONFLEMENT` ou `TOUX` (les constantes `VOITURE` et `BRUIT` existent aussi) |
| `fichierAudio` | `String?` | Chemin de l'extrait WAV, pour le réécouter |

### Accès aux données

- **`NuitDao`** : lectures en `Flow` (dernière nuit terminée, toutes les nuits, sons d'une nuit, tous les sons) et écritures en `suspend` (insérer, terminer, effacer).
- **`RonflometreDatabase`** : une seule instance pour toute l'appli (singleton avec `@Volatile` et `synchronized`).
- **`NuitRepository`** : intermédiaire utilisé par les ViewModels, le service et le widget ; il prévient le widget (`updateAll`) quand une nuit se termine, est effacée ou créée en démo.

### Versions de la base

La base est en **version 3** (v2 : retrait de l'alarme ; v3 : ajout du chemin du fichier audio). En cas de changement de structure, `fallbackToDestructiveMigration` recrée une base vide, ce qui convient à des données de test.

---

## 10. Audio et arrière-plan

### Lecture du micro

`AudioRecorder` lit le son **brut** avec `AudioRecord` : mono, **16 000 Hz**, PCM 16 bits, dans une coroutine sur `Dispatchers.IO`. Pour chaque morceau de son, il calcule :

- le **RMS** (racine de la moyenne des carrés), qui mesure l'énergie du son ;
- le **volume** : `20 × log10(RMS) − 10`, ramené entre 0 et 90. C'est une **échelle relative** propre à l'appli, pas un décibel calibré comme un sonomètre.

Le volume est exposé dans un `StateFlow` et affiché en direct sur l'écran Nuit.

### Service au premier plan

`EcouteService` est un *foreground service* de type `microphone`. Android arrête les tâches de fond pour économiser la batterie, sauf celles qui affichent une **notification permanente**.

- **Notification** « écoute en cours » avec un bouton **Arrêter**.
- **`WakeLock` partiel** : le processeur reste éveillé quand l'écran est éteint.
- **Découpage** : quand le volume dépasse le seuil (**20** sur notre échelle), le service met le son de côté. Le son se termine après **1,5 s** de silence ou au bout de **20 s** maximum, puis ses **3 dernières secondes** sont envoyées à la détection. Les sons de moins de **0,35 s** sont ignorés, et une pause de **1,5 s** après chaque son évite d'enregistrer deux fois le même.
- **Enregistrement** : chaque son retenu devient un `Evenement` dans Room et un petit fichier **WAV** dans le stockage privé de l'appli (`AudioWavWriter` écrit l'en-tête WAV de 44 octets puis les échantillons).
- **État partagé** : `estEnService` (`StateFlow`) indique si une écoute tourne ; `MainActivity` s'en sert pour rouvrir l'écran Nuit.

---

## 11. Détection du ronflement

`DetecteurRonflement` classe chaque son en ronflement, toux, voiture ou bruit.

1. **Seuil de volume** : un son trop faible n'est pas analysé.
2. **FFT** (transformée de Fourier rapide, bibliothèque **JTransforms**) : le son est décomposé en fréquences, et on mesure l'énergie dans trois bandes :

   | Bande | Fréquences | Sons typiques |
   | --- | --- | --- |
   | Basses profondes | 50 à 250 Hz | moteur, voiture |
   | Graves de la gorge | 250 à 750 Hz | **ronflement** |
   | Médiums | 750 à 3 500 Hz | toux, voix |

3. **Forme du son** : pic soudain (toux), son continu (voiture), modulation au rythme de la respiration (ronflement).
4. **Décision**, règles appliquées dans cet ordre :

   | Ordre | Type | Condition principale |
   | --- | --- | --- |
   | 1 | **Ronflement** | Graves ≥ 45 % de l'énergie, fréquence moyenne (centroïde) < 1 150 Hz, son modulé au rythme de la respiration |
   | 2 | **Toux** | Son bref (≤ 2,5 s) avec un pic marqué, spectre plutôt médium |
   | 3 | **Voiture** | Son grave, continu et régulier |
   | 4 | **Bruit** | Tout le reste |

5. **Enregistrement** : le service ne garde que les **ronflements** et les **toux** ; les voitures et les bruits sont ignorés.

**Pourquoi la FFT** : un ronflement est surtout grave (vibration du voile du palais), alors qu'une voix ou une toux contient plus d'aigus. Le volume seul ne distingue pas un ronflement d'une porte qui claque ; les fréquences, si.

**YAMNet** : `ClassifieurYamnet` prépare l'utilisation de **YAMNet**, un modèle d'IA de Google qui reconnaît 521 classes de sons, dont « Snoring », via TensorFlow Lite. Le modèle (`yamnet.tflite`) n'est pas inclus : l'appli utilise alors la détection par FFT.

---

## 12. Calculs : qualité, taux, moyennes

Tous les calculs partagés sont dans `data/Calculs.kt`.

### La qualité de la nuit

La qualité est **notre propre indicateur**, basé uniquement sur le ronflement : c'est le **pourcentage du temps de la nuit passé sans ronfler**.

```
qualité = 100 × (1 − temps de ronflement ÷ durée de la nuit)
```

| Nuit | Part du temps à ronfler | Qualité |
| --- | --- | --- |
| 7 h 30, sans ronflement | 0 % | **100 %** |
| 7 h 30, 30 min de ronflement | 7 % | **93 %** |
| 8 h, 1 h de ronflement | 12,5 % | **88 %** |
| Test de 20 s, 10 s de ronflement | 50 % | **50 %** |

Les **couleurs** (cercle du Journal et widget) sont volontairement sévères, car la qualité reste souvent haute : **vert à partir de 95 %**, **orange de 85 à 94 %**, **rouge en dessous**.

### Le taux de ronflement

**Nombre de ronflements par heure de nuit.** Une nuit compte au moins pour une heure dans ce calcul, pour qu'un test de quelques secondes ne donne pas un taux absurde.

### Les statistiques

- **La semaine** : les graphiques montrent toujours les **7 jours de la semaine en cours, du lundi au dimanche**, même vides. Une nuit compte pour le jour où elle **se termine**. La barre du **jour actuel** est d'une autre couleur.
- **Les moyennes** sont calculées sur toutes les nuits (qualité, durée, coucher, réveil, ronflement, taux). Deux cas sont gérés :
  - **aucune nuit** : les moyennes valent 0 au lieu de planter (`average()` d'une liste vide donne `NaN`) ;
  - **l'heure de coucher moyenne** : une heure avant midi compte +24 h, pour que la moyenne de 23:00 et 01:00 donne minuit et non midi.

---

## 13. Fonctionnalités non vues en cours

### Graphiques dessinés avec `Canvas`

Compose ne propose pas de graphique tout fait, et nous n'avons pas ajouté de bibliothèque : la **courbe de la nuit** (`CourbeNuit`) et les **graphiques en barres** (`GraphiqueBarres`) sont dessinés à la main avec `drawLine` et `drawRoundRect`.

- Le repère du Canvas a son origine **en haut à gauche** et l'axe **y vers le bas** : le haut d'une barre est à `bas − hauteur`.
- Les positions sont des **règles de trois** (moment dans la nuit → x, valeur → hauteur).
- Un seul composant, `GraphiqueBarres`, dessine les deux graphiques des Statistiques.

### Widget d'écran d'accueil avec **Jetpack Glance**

- Un widget est affiché par le **launcher**, pas par l'appli. Glance permet de l'écrire comme du Compose, puis le traduit en *RemoteViews*.
- `RonflometreWidgetReceiver` reçoit `APPWIDGET_UPDATE` ; `provideGlance()` lit la dernière nuit et calcule la qualité avec `calculerQualite`.
- Aucune mise à jour périodique (`updatePeriodMillis="0"`) : le Repository appelle `updateAll()` quand les données changent, ce qui économise la batterie.

### Traitement du son en temps réel

Lecture brute du micro avec **`AudioRecord`**, calcul des décibels et analyse de fréquences par **FFT** (voir sections 10 et 11).

---

## 14. Permissions et vie privée

| Permission | Pourquoi |
| --- | --- |
| `RECORD_AUDIO` | Écouter le micro (demandée à l'exécution) |
| `FOREGROUND_SERVICE` et `FOREGROUND_SERVICE_MICROPHONE` | Écouter en arrière-plan toute la nuit |
| `POST_NOTIFICATIONS` | Afficher la notification « écoute en cours » (Android 13+, demandée à l'exécution) |
| `WAKE_LOCK` | Garder le processeur éveillé écran éteint |

- Si le micro est refusé, l'écran Nuit l'explique et propose de l'autoriser ; la permission est revérifiée au retour dans l'appli.
- Android **interdit de démarrer le micro depuis l'arrière-plan** : c'est pour cela que le widget ouvre l'appli au lieu de lancer l'écoute.
- **Aucune donnée ne quitte le téléphone** : pas de compte, pas de serveur, et l'appli ne déclare même pas la permission `INTERNET`. Les extraits sont dans le stockage privé de l'appli, et l'utilisateur peut effacer ses nuits depuis le Profil.

---

## 15. Tests

Nous avons suivi la **pyramide des tests** : beaucoup de tests unitaires rapides, quelques tests d'interface, et des tests d'utilisabilité avec de vraies personnes. Chaque test suit le schéma **Arrange / Act / Assert** et se nomme `fonction_situation_resultat`.

### Tests unitaires locaux (`app/src/test`)

| Fichier | Ce qui est vérifié |
| --- | --- |
| `CalculsTests` | Qualité (93 % pour 30 min sur 7 h 30, 50 % pour un test à moitié ronflé, nuit de 0 ms, jamais en dessous de 0) et taux |
| `FormatTests` | Affichage des heures (`00:05`) et des durées (`7 h 30 min`, `45 s`) |
| `StatistiquesUiStateTests` | Moyennes, cas « aucune nuit », piège de minuit pour le coucher, semaine du lundi au dimanche |
| `AudioRecorderTests` | Calcul des décibels (silence = 0, valeur entre 0 et 90) |
| `AudioWavWriterTests` | En-tête WAV de 44 octets |
| `DetecteurRonflementTests` | Silence et son faible, son grave modulé (ronflement), son aigu, tableau vide |

### Tests d'interface Compose (`app/src/androidTest`)

| Fichier | Ce qui est vérifié |
| --- | --- |
| `ProfilTests` | Bouton Effacer désactivé sans nuit ; confirmation Annuler / Effacer |
| `StatistiquesTests` | Message sans nuit ; titre « Moyennes de la semaine », graphique de la semaine et qualité moyenne affichés |
| `JournalTests` | Bouton de démo ; qualité et cartes ; courbe trouvée grâce à un `testTag` |
| `NuitTests` | Carte de permission ; bouton Arrêter |

Les écrans *stateless* reçoivent un `UiState` fabriqué dans le test : on les teste sans base de données. Chaque test **trouve** un élément (`onNodeWithText`, `onNodeWithTag`), **agit** (`performClick`) puis **vérifie** (`assertIsDisplayed`, `assertIsNotEnabled`).

### Tests d'utilisabilité

Réalisés en classe avec **3 personnes**, sur un appareil Android tenu à une main pour imiter le coucher, avec un **enregistrement de ronflement** joué pendant la nuit simulée.

- **4 tâches** : lancer une nuit, comprendre le bilan, réécouter un ronflement, trouver la qualité moyenne ;
- **mesures** : réussite, temps, appuis, **SEQ** après chaque tâche (1 à 7), **SUS** à la fin (0 à 100, moyenne de référence 68).

| Tâche | Réussite | SEQ moyen (sur 7) |
| --- | --- | --- |
| T1 Lancer une nuit | 3 / 3 | 6,0 |
| T2 Comprendre le bilan | 3 / 3 | **5,0** |
| T3 Réécouter un ronflement | 3 / 3 | 6,7 |
| T4 Trouver la qualité moyenne | 3 / 3 | 7,0 |

**Résultats** : les 12 tâches ont été réussies sans aide et le **SUS moyen est de 83** (65, 87,5 et 97,5). La tâche la plus difficile était la compréhension du bilan : une note de 99 % après un test où l'on ronflait n'était pas cohérente (« beaucoup ronflé, bien dormi ? »), et la page des Statistiques ne montrait pas clairement quelle nuit était la sienne.

**Ce que nous avons changé** : la nouvelle formule de qualité (part de la nuit passée sans ronfler, voir la section 12) et l'affichage de la semaine complète, du lundi au dimanche, avec le jour actuel en couleur.

---

## 16. Technologies et versions

| Outil | Version | Utilisation |
| --- | --- | --- |
| Kotlin | 2.2.10 | Langage |
| Android Gradle Plugin | 9.4.1 | Compilation |
| compileSdk / targetSdk / minSdk | 37 / 37 / 26 | Versions d'Android |
| Jetpack Compose (BOM) | 2026.02.01 | Interface, Material 3 |
| Navigation Compose | 2.9.0 | Navigation entre écrans |
| Room + KSP | 2.7.2 + 2.3.6 | Base de données locale |
| Glance AppWidget | 1.2.0 | Widget d'écran d'accueil |
| JTransforms | 3.1 | FFT |
| TensorFlow Lite Task Audio | 0.4.4 | YAMNet (préparé) |
| JUnit 4 + Compose UI Test | 4.13.2 | Tests |

---

## 17. Organisation de l'équipe

### Répartition

| Membre | Volet | Réalisations principales |
| --- | --- | --- |
| **Inès** | Interface et stockage | Projet et navigation, écran Sommeil, base Room et Repository, Journal (cercle, cartes, courbe), Statistiques (graphiques de la semaine, moyennes), Profil, widget Glance, calculs partagés, tests unitaires et Compose, plan des tests d'utilisabilité |
| **Aliona** | Audio et arrière-plan | Lecture du micro et décibels, écran Nuit en cours, service au premier plan, permissions, extraits WAV, tests audio |
| **Kaouthar** | Analyse et détection | Détection par seuil et FFT, types de sons, lecture des sons dans le Journal, enregistrements de test, YAMNet (préparé), tests du détecteur, correction de la détection (seuils, ordre des règles, seuls les ronflements et les toux gardés) |

### Méthode de travail

- **Planning en trois semaines** : fondations (navigation, micro, recherche), bêta du 1er décembre (stockage, Journal, service, détection), finitions (Statistiques, Profil, widget, tests).
- **Git** : une branche par fonctionnalité ou par personne, puis une **Pull Request** vers `main`.
- **Choix de périmètre** : l'alarme prévue au départ a été retirée pour se concentrer sur le cœur du sujet, la détection du ronflement.

---

## 18. Limites connues et améliorations possibles

| Limite | Amélioration envisagée |
| --- | --- |
| Le seuil de volume est fixe (20 sur notre échelle), quelle que soit la chambre | Régler le seuil d'après le **bruit ambiant** mesuré en début de nuit |
| Les règles de détection ont été réglées sur peu d'enregistrements | Collecter plus d'enregistrements, **brancher YAMNet** et le comparer aux règles |
| La règle « ronflement » passe en premier : un bruit de moteur grave et un peu irrégulier peut être compté comme ronflement | Vérifier le **rythme respiratoire** (un ronflement revient toutes les 3 à 6 s) |
| La détection peut se tromper | Bouton **« Pas mon ronflement »** pour corriger un son |
| « Effacer mes nuits » vide la base, mais les fichiers WAV restent dans le stockage privé de l'appli | Supprimer aussi le dossier des sons |
| La base est recréée si sa structure change | Écrire de vraies **migrations Room** |
| Les ViewModels créent eux-mêmes leur Repository | **Injection de dépendances** (Hilt) pour tester les ViewModels avec une fausse base |
| Les Statistiques ne montrent que la semaine en cours | Flèches pour **parcourir les semaines précédentes** |
| Pas de réveil | Réveil intelligent dans une fenêtre de 30 minutes |

---

## 19. Références

- [AudioRecord](https://developer.android.com/reference/android/media/AudioRecord) — Android Developers
- [Foreground services](https://developer.android.com/develop/background-work/services/fgs) — Android Developers
- [Room](https://developer.android.com/training/data-storage/room) — Android Developers
- [Navigation Compose](https://developer.android.com/develop/ui/compose/navigation) — Android Developers
- [Graphics in Compose (Canvas)](https://developer.android.com/develop/ui/compose/graphics/draw/overview) — Android Developers
- [Create an app widget with Glance](https://developer.android.com/develop/ui/compose/glance/create-app-widget) — Android Developers
- [JTransforms](https://github.com/wendykierp/JTransforms) — bibliothèque FFT en Java
- [YAMNet](https://www.tensorflow.org/hub/tutorials/yamnet) — modèle de classification de sons
