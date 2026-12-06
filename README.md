<div align="center">

<img src="assets/images/img_brand_logo.png" alt="Logo Doctor Care" width="96" height="96">

# Doctor Care

**Votre rendez-vous médical, en quelques secondes.**

Application multiplateforme (Android & Web) de recherche de médecins et de prise de rendez-vous en ligne.

![Flutter](https://img.shields.io/badge/Flutter-Dart-02569B?logo=flutter&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Plateformes](https://img.shields.io/badge/Plateformes-Android%20%7C%20Web-059669)
![CI](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)
![Licence](https://img.shields.io/badge/Licence-%C3%A0%20d%C3%A9finir-lightgrey)

</div>

> **Légende utilisée dans ce document**
> ✅ Implémenté (constaté dans le code) · 🟡 Partiel ou à confirmer · 🗓️ Planifié · 💡 Idée future
> `[À vérifier]` = information non démontrée par le dépôt, à confirmer par l’équipe avant publication.

---

## Sommaire

1. [Présentation du projet](#1-présentation-du-projet)
2. [Captures d’écran](#2-captures-découran)
3. [Installation et configuration](#3-installation-et-configuration)
4. [Utilisation](#4-utilisation)
5. [Architecture du projet](#5-architecture-du-projet)
6. [Exigences fonctionnelles](#6-exigences-fonctionnelles)
7. [Exigences non fonctionnelles](#7-exigences-non-fonctionnelles)
8. [Cahier des charges final](#8-cahier-des-charges-final)
9. [Présentation du projet (pitch et slides)](#9-présentation-du-projet-pitch-et-slides)
10. [Contribution et licence](#10-contribution-et-licence)
11. [Éléments à fournir avant livraison](#11-éléments-à-fournir-avant-livraison)

---

## 1. Présentation du projet

### 1.1 Description

**Doctor Care** est une application **Flutter (Dart)** destinée à **Android** et au **Web**. Elle permet à un patient de :

- parcourir un annuaire de médecins mis à jour en temps réel ;
- rechercher par nom, spécialité ou téléphone, et filtrer par spécialité ;
- consulter la disponibilité d’un médecin (planning hebdomadaire, jours de congé) ;
- réserver un créneau, qui est **confirmé automatiquement** si le créneau est libre ;
- consulter et annuler ses rendez-vous.

Un **tableau de bord administrateur / superviseur** permet de gérer les médecins, les utilisateurs et l’ensemble du cycle de vie des rendez-vous.

L’authentification repose sur **Firebase Authentication (Google Sign-In)** et les données sont stockées dans **Cloud Firestore** (base nommée, protégée par des règles de sécurité versionnées dans `firestore.rules`).

### 1.2 Objectif

Réduire la friction entre patients et cabinets : trouver le bon praticien, voir ses créneaux réels et réserver sans appel téléphonique, tout en évitant les doubles réservations grâce à un verrou de créneau transactionnel.

### 1.3 Utilisateurs cibles

| Profil | Besoin principal | Statut dans le code |
|---|---|---|
| **Patient** | Trouver un médecin, réserver, annuler | ✅ Rôle `user` |
| **Administrateur** | Gérer médecins et rendez-vous | ✅ Rôle `admin` (document `/admins/{uid}`) |
| **Superviseur** | Administrateur + délégation des droits admin | ✅ Défini par une adresse e-mail vérifiée codée en dur (`firestore.rules`, `lib/models/models.dart`) |
| **Médecin (compte dédié)** | Agenda personnel, gestion de ses rendez-vous | 🗓️ Non implémenté : les médecins sont des fiches d’annuaire, pas des comptes |

Marché visé : les valeurs par défaut du code (fuseau `Africa/Tunis`, devise `TND`) suggèrent un usage en Tunisie `[À vérifier]`.

### 1.4 Fonctionnalités principales (constatées dans le code)

| Fonctionnalité | Détail | État |
|---|---|---|
| Connexion Google | Popup sur le Web, `google_sign_in` sur Android | ✅ |
| Routage par rôle | Patient → `PatientApp`, admin/superviseur → `AdminDashboardScreen` | ✅ |
| Annuaire en temps réel | Flux Firestore des médecins | ✅ |
| Recherche + filtres | Nom, spécialité, téléphone ; puces de spécialité | ✅ |
| Écran de réservation | Médecin, pastilles de dates, grille de créneaux, bandeau de politique d’annulation | ✅ |
| Génération de créneaux | `SlotGenerator` : planning par jour, jours off, durée, délai minimum d’1 h | ✅ |
| Réservation atomique | Transaction : rendez-vous + verrou `bookedSlots` créés ensemble | ✅ |
| Mes rendez-vous | Onglets **Upcoming / Past / Cancelled** | ✅ |
| Annulation patient | Autorisée jusqu’à **48 h** avant (client **et** règles Firestore) | ✅ |
| Tableau de bord admin | Statistiques, onglets **Users / Doctors / Appointments** | ✅ |
| Gestion des médecins | Ajout, activation/désactivation, suppression | ✅ |
| Gestion des rendez-vous (admin) | Création, changement de statut, reprogrammation, suppression | ✅ |
| Présence en ligne | Champ `online` mis à jour à la connexion/déconnexion | ✅ |
| Thème clair / sombre | Suit le thème système (`ThemeMode.system`) | ✅ |
| CI/CD | Build APK + Web, tag sémantique et release GitHub automatiques | ✅ |

### 1.5 Technologies utilisées

| Domaine | Technologie | Source |
|---|---|---|
| Langage / framework | Dart, Flutter (SDK Dart `^3.13.7`) | `pubspec.yaml` |
| Authentification | `firebase_auth` ^7.1.0, `google_sign_in` ^7.2.0 | `pubspec.yaml` |
| Base de données | `cloud_firestore` ^7.2.0 (base nommée) | `lib/config/firebase_constants.dart` |
| Internationalisation / dates | `intl` ^0.20.3 | `pubspec.yaml` |
| Sécurité des données | Règles Firestore + tests (`firestore.test.js`, JavaScript) | `firestore.rules` |
| Polices | Inter, Plus Jakarta Sans | `assets/fonts/` |
| Android | `minSdk 24`, `targetSdk 36`, Kotlin/Gradle KTS | `android/app/build.gradle.kts` |
| CI/CD | GitHub Actions (Java 21, Flutter stable) | `.github/workflows/release.yml` |
| Maquette | Export HTML autonome « Doctor Care — App Design » | `public/assets/aistudio/` |

#### À propos de la répartition des langages GitHub

| Langage | Part | Origine réelle |
|---|---|---|
| HTML | 80,1 % | Quasi exclusivement la **maquette de design exportée** (`public/assets/aistudio/Doctor_Care___App_Design_*.html`, qui embarque polices et pages) et le gabarit `web/index.html` de Flutter Web. **Ce n’est pas un front-end HTML écrit à la main.** |
| Dart | 18,8 % | L’application Flutter (`lib/`, `test/`) |
| JavaScript | 1,1 % | Tests des règles Firestore (`firestore.test.js`) |

> 💡 Recommandation : ajouter un fichier `.gitattributes` avec `public/assets/aistudio/*.html linguist-generated` pour que GitHub n’affiche plus « HTML 80 % ». `[À vérifier]` avant application.

---

## 2. Captures d’écran

> Captures réalisées sur un téléphone Android, thème sombre. Les adresses e-mail, noms d’utilisateurs réels et numéros de téléphone ont été **floutés** et la barre d’état rognée avant publication. Les images sont à placer dans le dossier `screenshots/` du dépôt.

### 2.1 Identité visuelle

<table>
  <tr>
    <td align="center"><b>Logo dans l’application</b><br><img src="assets/images/img_brand_logo.png" alt="Logo Doctor Care" width="120"></td>
    <td align="center"><b>Icône de lancement Android</b><br><img src="screenshots/00-icone-application.png" alt="Icône de l’application sur l’écran d’accueil Android" width="200"></td>
  </tr>
</table>

- Thème sombre vert émeraude, cartes en « verre dépoli » (`liquid_glass.dart`), polices **Plus Jakarta Sans** et **Inter**.
- Deux logos coexistent : une croix blanche sur fond turquoise (écran de connexion, `assets/images/img_brand_logo.png`) et une icône cœur + rythme cardiaque + stéthoscope (lanceur Android). À harmoniser `[À confirmer]`.

### 2.2 Parcours patient

<table>
  <tr>
    <td align="center" width="25%"><b>Connexion</b><br><img src="screenshots/01-connexion.png" alt="Écran de bienvenue avec bouton Sign in with Google" width="100%"></td>
    <td align="center" width="25%"><b>Choix du compte Google</b><br><img src="screenshots/02-choix-compte-google.png" alt="Sélecteur de compte Google" width="100%"></td>
    <td align="center" width="25%"><b>Accueil / annuaire</b><br><img src="screenshots/03-accueil-annuaire.png" alt="Find your doctor : recherche, filtres et liste de médecins" width="100%"></td>
    <td align="center" width="25%"><b>Date et créneau</b><br><img src="screenshots/04-reservation-creneaux.png" alt="Book appointment : choix du jour et du créneau" width="100%"></td>
  </tr>
  <tr>
    <td align="center" width="25%"><b>Confirmation</b><br><img src="screenshots/05-confirmation-rdv.png" alt="Boîte Confirm appointment avec motif optionnel" width="100%"></td>
    <td align="center" width="25%"><b>Mes rendez-vous <i>(à fournir)</i></b><br><img src="screenshots/13-mes-rdv.png" alt="Onglets Upcoming, Past, Cancelled" width="100%"></td>
    <td align="center" width="25%"><b>Annulation <i>(à fournir)</i></b><br><img src="screenshots/14-annulation-rdv.png" alt="Annulation d’un rendez-vous" width="100%"></td>
    <td align="center" width="25%"><b>Profil <i>(à fournir)</i></b><br><img src="screenshots/15-profil.png" alt="Profil patient" width="100%"></td>
  </tr>
</table>

### 2.3 Parcours administrateur / superviseur

<table>
  <tr>
    <td align="center" width="25%"><b>Tableau de bord · Users</b><br><img src="screenshots/06-admin-utilisateurs.png" alt="Statistiques et liste des utilisateurs avec rôles" width="100%"></td>
    <td align="center" width="25%"><b>Retrait des droits admin</b><br><img src="screenshots/07-admin-retrait-droits.png" alt="Boîte Remove Admin Access" width="100%"></td>
    <td align="center" width="25%"><b>Ajout d’un admin</b><br><img src="screenshots/08-admin-ajout-admin.png" alt="Boîte Add Admin avec liste des utilisateurs" width="100%"></td>
    <td align="center" width="25%"><b>Onglet Doctors</b><br><img src="screenshots/09-admin-medecins.png" alt="Liste des médecins avec activation et suppression" width="100%"></td>
  </tr>
  <tr>
    <td align="center" width="25%"><b>Ajout d’un médecin</b><br><img src="screenshots/10-admin-ajout-medecin.png" alt="Formulaire Add New Doctor" width="100%"></td>
    <td align="center" width="25%"><b>Onglet Appointments</b><br><img src="screenshots/11-admin-rendez-vous.png" alt="Rendez-vous avec filtres de statut et actions" width="100%"></td>
    <td align="center" width="25%"><b>Création d’un rendez-vous</b><br><img src="screenshots/12-admin-creation-rdv.png" alt="Boîte Schedule Appointment" width="100%"></td>
    <td align="center" width="25%"><b>Changement de statut <i>(à fournir)</i></b><br><img src="screenshots/20-admin-statut.png" alt="Menu de statut" width="100%"></td>
  </tr>
</table>

### 2.4 Grille Markdown (alternative sans HTML)

| Écran | Aperçu |
|---|---|
| Connexion | ![Connexion](screenshots/01-connexion.png) |
| Accueil / annuaire | ![Accueil / annuaire](screenshots/03-accueil-annuaire.png) |
| Date et créneau | ![Date et créneau](screenshots/04-reservation-creneaux.png) |
| Tableau de bord admin | ![Tableau de bord admin](screenshots/06-admin-utilisateurs.png) |

> Sur mobile, GitHub réduit les images d’un tableau à 4 colonnes : utiliser 2 colonnes si la lisibilité est insuffisante.

### 2.5 Captures encore manquantes

| Fichier prévu | Écran | Pourquoi |
|---|---|---|
| `13-mes-rdv.png` | Mes rendez-vous (**Upcoming**, avec ≥ 1 rendez-vous) | Cœur du parcours patient |
| `14-annulation-rdv.png` | Boîte **Cancel appointment** | Règle des 48 h |
| `19-erreur-annulation-48h.png` | Message de refus < 48 h | Preuve de la règle serveur |
| `15-profil.png` | Onglet **Profile** | Écran non vu |
| `16-recherche-filtres.png` | Recherche saisie + puce active | Montre le filtrage |
| `17-mode-clair.png` | Thème clair | Seul le thème sombre est documenté |
| `18-web-desktop.png` | Version Web 1440 × 900 | Cible Web |
| `20-admin-statut.png` | Menu Confirm / Mark Completed / Cancel / Mark No-show | Cycle de vie admin |
| `21-admin-reprogrammation.png` | Reprogrammation d’un rendez-vous | Fonction admin |

### 2.6 Guide rapide de capture

1. **Données de démonstration** : créer 4 à 6 médecins **fictifs** (prénoms et noms inventés, numéros fictifs) et 2 comptes Google de test. Ne jamais publier d’e-mails ou de noms de vraies personnes.
2. **Android** : `flutter run`, puis `adb exec-out screencap -p > screenshots/xx.png` (ou captures natives du téléphone).
3. **Web** : `flutter run -d chrome`, DevTools → mode appareil (390 × 844 mobile, 1440 × 900 desktop).
4. **Thèmes** : refaire les écrans clés en mode clair et en mode sombre.
5. **Format** : PNG, largeur 640 à 1080 px, < 400 Ko (`pngquant` ou Squoosh).
6. **Nommage** : `NN-nom-ecran.png`, minuscules, sans accent ni espace.
7. **Anonymisation** : rogner la barre d’état (heure, notifications), flouter e-mails, noms réels et téléphones, et ne pas montrer l’écran d’accueil du téléphone ni le sélecteur de comptes Google sans floutage.

La liste cochable figure en [section 9.4](#94-checklist-des-captures-décran).

---

## 3. Installation et configuration

### 3.1 Prérequis

| Outil | Version / remarque |
|---|---|
| Git | récent |
| Flutter (canal `stable`) | compatible avec le SDK Dart `^3.13.7` du `pubspec.yaml` `[À vérifier : version Flutter exacte]` |
| Java (JDK) | 21 (version utilisée par la CI) |
| Android Studio + SDK Android | pour l’APK ; appareil/émulateur Android 7.0 (API 24) ou plus |
| Google Chrome | pour `flutter run -d chrome` |
| Firebase CLI | pour déployer les règles et lancer l’émulateur Firestore |
| Node.js | uniquement pour les tests de règles `firestore.test.js` `[À vérifier : aucun `package.json` à la racine]` |

### 3.2 Cloner et lancer (configuration Firebase existante)

```bash
git clone https://github.com/Benjidagoat-maker/doctor-appointment-app.git
cd doctor-appointment-app

flutter pub get
flutter doctor            # vérifier la chaîne d’outils

# Web
flutter run -d chrome

# Android (appareil ou émulateur connecté)
flutter run -d android
```

> Le dépôt contient déjà `lib/firebase_options.dart`, `android/app/google-services.json` et `.firebaserc` : l’application se connecte donc au projet Firebase de l’auteur. Pour un **fork ou un nouveau déploiement**, suivre la section 3.4.

### 3.3 Qualité et tests

```bash
flutter analyze --no-fatal-infos
flutter test               # modèles, SlotGenerator, thème, widgets
```

Les tests Dart couvrent : constantes Firebase, normalisation des rôles et statuts, format de clé de créneau (`yyyyMMddHHmm` en UTC), génération de créneaux (créneaux réservés, jours off, délai minimum), thème sombre et widgets de base.

**Règles Firestore** (558 lignes de tests dans `firestore.test.js`) :

```bash
firebase emulators:start --only firestore    # émulateur configuré sur 127.0.0.1:8085
# puis exécuter firestore.test.js avec votre runner  [À vérifier : dépendances et commande]
```

### 3.4 Utiliser votre propre projet Firebase

1. Créer un projet Firebase, activer **Authentication → Google** et créer une base **Cloud Firestore**.
2. Générer la configuration : `dart pub global activate flutterfire_cli && flutterfire configure` (remplace `lib/firebase_options.dart`).
3. Android : enregistrer l’application (`com.aistudio.doctorcare.kxmpzq` ou votre `applicationId`), ajouter les empreintes **SHA-1 / SHA-256** de votre keystore, puis remplacer `android/app/google-services.json`.
4. Web : ajouter votre domaine dans **Authentication → Paramètres → Domaines autorisés**.
5. Mettre à jour dans `lib/config/firebase_constants.dart` :
   - `kFirestoreDatabaseId` (nom de votre base, ou `(default)`) ;
   - `kWebOAuthClientId` (ID client OAuth Web de votre projet).
6. Mettre à jour `.firebaserc` et `firebase.json` (champ `database`).
7. Remplacer l’adresse du **superviseur** à deux endroits cohérents : `firestore.rules` (fonction `isSupervisor()`) et `lib/models/models.dart` (`UserModel.supervisorEmail`).
8. Déployer les règles : `firebase deploy --only firestore`.

### 3.5 Partie HTML / JavaScript

Il n’y a **pas de front-end HTML/JS à installer** :

- `web/index.html` est le gabarit de **Flutter Web** (chargement de `flutter_bootstrap.js`) ; il est compilé avec `flutter build web`.
- `public/assets/aistudio/*.html` est une **maquette de design** autonome : ouvrir le fichier dans un navigateur suffit (aucune dépendance à installer).
- `firestore.test.js` est le seul JavaScript du dépôt (tests de règles).

Pour servir le build Web en local :

```bash
flutter build web --release
cd build/web && python -m http.server 8080
```

Ne pas ouvrir `index.html` via `file://` : Firebase Auth et les service workers exigent `http(s)://`.

### 3.6 Variables d’environnement

| Élément | Situation actuelle |
|---|---|
| `.env.example` | Ne contient **aucune variable** (« Firebase-only backend… No third-party API secrets are required. ») |
| Configuration Firebase | **Codée en dur** : `lib/firebase_options.dart`, `lib/config/firebase_constants.dart`, `android/app/google-services.json`, `web/index.html` |
| Secrets CI (GitHub Actions) | `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, `DEBUG_KEYSTORE_BASE64` (optionnel), `GOOGLE_SERVICES_JSON` (si le fichier est absent) |

**Recommandation** (non implémentée) : externaliser avec `--dart-define`, par exemple :

```bash
flutter run -d chrome \
  --dart-define=FIRESTORE_DATABASE_ID=ma-base \
  --dart-define=WEB_OAUTH_CLIENT_ID=xxxx.apps.googleusercontent.com
```

puis lire les valeurs avec `String.fromEnvironment(...)` dans `firebase_constants.dart`.

### 3.7 Build de production

```bash
flutter build apk --release       # build/app/outputs/flutter-apk/app-release.apk
flutter build web --release       # build/web
```

Sans keystore de release configuré, l’APK est signé avec la clé de debug : à ne pas distribuer publiquement.

### 3.8 Hébergement Web sur Firebase (recommandation)

`firebase.json` ne contient **que la section Firestore** : l’hébergement Firebase n’est pas encore configuré. Ajout suggéré :

```json
"hosting": {
  "public": "build/web",
  "ignore": ["firebase.json", "**/.*", "**/node_modules/**"],
  "rewrites": [{ "source": "**", "destination": "/index.html" }]
}
```

puis `flutter build web --release && firebase deploy --only hosting`.

### 3.9 Installation depuis les releases

Le workflow publie, à chaque push sur `master`, `DoctorCare-Android.apk` et `DoctorCare-Web.zip` dans la page **Releases** `[À vérifier : présence d’une release publiée]`.

- **Android** : télécharger l’APK, l’ouvrir, autoriser les sources inconnues si nécessaire.
- **Web** : extraire `DoctorCare-Web.zip` et le servir depuis un hébergeur statique.

---

## 4. Utilisation

### 4.1 Comptes de démonstration

**Aucun compte de démonstration n’est présent dans le dépôt.** La connexion se fait uniquement par **Google Sign-In** : il n’existe ni identifiant ni mot de passe applicatif.

À configurer avant livraison :

- **Patient de démo** : un compte Google de test (`[À fournir]`). Sur la capture de connexion, l’application a déjà été testée avec plusieurs comptes réels : utiliser des comptes dédiés à la démonstration. Le profil `role: user` est créé automatiquement à la première connexion.
- **Administrateur de démo** : un second compte Google de test dont l’UID est ajouté dans la collection `/admins/{uid}` (via le superviseur ou la console Firebase).
- Les identifiants de démonstration ne doivent **pas** figurer dans le dépôt public : les transmettre dans le document de livraison ou via un gestionnaire de secrets.
- **Données initiales** : aucun script de seed n’a été trouvé `[À vérifier]` ; ajouter les médecins via l’onglet **Doctors** du tableau de bord.

### 4.2 Parcours patient

**Réserver un rendez-vous**

1. Ouvrir l’application et utiliser le bouton de connexion Google.
2. Sur **Home** (« Find your doctor », avec le nombre de médecins disponibles), rechercher un médecin (nom, spécialité ou téléphone) ou utiliser les puces de spécialité.
3. Appuyer sur **Book** : l’écran **Book appointment** s’ouvre.
4. Choisir un jour parmi les pastilles de date (les jours de congé et jours sans horaires sont exclus).
5. Choisir un créneau libre dans la grille de 3 colonnes (créneaux passés, à moins d’1 h, ou déjà réservés non proposés). Un bandeau rappelle : « Instantly confirmed. Free cancellation up to 48 hours before. »
6. Appuyer sur **Confirm appointment**, vérifier le récapitulatif (médecin, spécialité, date et heure), ajouter si besoin un motif de visite optionnel, puis **Confirm**.
7. Le rendez-vous est **confirmé immédiatement** : aucune validation manuelle du médecin.

**Consulter ses rendez-vous**

- Onglet **Appointments** → sous-onglets **Upcoming**, **Past**, **Cancelled**.

**Annuler un rendez-vous**

1. **Appointments → Upcoming** → sélectionner le rendez-vous → **Cancel appointment**.
2. L’annulation n’est possible que si le rendez-vous est à **48 h ou plus** ; sinon un message d’erreur s’affiche.
3. Le créneau est libéré automatiquement et redevient réservable.

**Profil**

- Onglet **Profile** : informations du compte et déconnexion `[À vérifier : contenu exact de la fiche profil]`.

### 4.3 Parcours administrateur / superviseur

1. Se connecter avec un compte admin (ou le compte superviseur) : l’application ouvre directement le tableau de bord.
2. Consulter les compteurs : **Total Users, Online Live, Doctors, Appts**.
3. Onglet **Users** : liste des utilisateurs, présence en ligne, rôle. La délégation admin est réservée au superviseur : bouton **Make Admin** / **Revoke** sur chaque ligne, ou bouton flottant **Add Admin** (saisie de l’e-mail ou choix dans la liste *Registered Users*), avec confirmation **Remove Admin Access** pour le retrait. Un message de l’application évoque aussi la gestion des admins dans la console Firebase (collection `/admins`) : les deux voies coexistent `[À vérifier]`.
4. Onglet **Doctors** : ajouter un médecin avec **Add Doctor** (nom, spécialité, téléphone, années d’expérience, biographie, URL d’avatar ; le formulaire ne propose ni horaires ni tarif, donc le planning par défaut s’applique `[À vérifier]`), activer/désactiver sa disponibilité avec l’interrupteur, le supprimer ; filtrer par spécialité.
5. Onglet **Appointments** : filtrer par statut (**All, Confirmed, Completed, Cancelled, No_show**), créer un rendez-vous via le bouton **New Appt** (nom et e-mail du patient saisis librement, médecin, date, créneau, motif optionnel), changer le statut (**Confirm, Mark Completed, Cancel Appointment, Mark No-show**), reprogrammer ou supprimer.

### 4.4 Langue de l’interface

L’interface actuelle est **entièrement en anglais** (textes codés en dur). Le français, l’anglais et l’arabe sont planifiés (voir exigence `FR-71`).

---

## 5. Architecture du projet

### 5.1 Arborescence

```text
doctor-appointment-app/
├── .github/workflows/release.yml     # CI/CD : analyse, tests, build APK + Web, tag, release
├── android/                          # Projet Android (Gradle KTS, google-services.json)
├── assets/
│   ├── fonts/                        # Inter, Plus Jakarta Sans
│   └── images/img_brand_logo.png     # Logo
├── functions/                        # Ne contient que package-lock.json (pas de code) [À vérifier]
├── lib/
│   ├── main.dart                     # Point d’entrée, routage auth → patient / admin
│   ├── firebase_options.dart         # Configuration Firebase générée
│   ├── config/firebase_constants.dart# ID de base Firestore nommée, ID client OAuth Web
│   ├── models/models.dart            # UserModel, DoctorModel, AppointmentModel, TimeRange, UiState
│   ├── data/
│   │   ├── auth_repository.dart      # Google Sign-In, profil, présence en ligne
│   │   └── doctor_care_repository.dart # Accès Firestore : médecins, créneaux, rendez-vous, admins
│   ├── controllers/
│   │   ├── patient_controller.dart   # État patient : annuaire, recherche, réservation, annulation
│   │   └── admin_controller.dart     # État admin : utilisateurs, médecins, rendez-vous
│   ├── ui/
│   │   ├── screens/                  # auth, home, doctor_details, appointments, profile, admin
│   │   ├── components/               # doctor_avatar, liquid_glass (barre de navigation)
│   │   └── theme/doctor_care_theme.dart # Thèmes clair et sombre
│   └── utils/
│       ├── slot_generator.dart       # Calcul des créneaux disponibles
│       └── firestore_error_handler.dart # Traduction des erreurs Firestore en messages
├── public/assets/aistudio/           # Maquette HTML de design + capture d’émulateur
├── test/doctor_care_test.dart        # Tests unitaires et widgets Dart
├── web/                              # Gabarit Flutter Web (index.html, manifest, icônes)
├── firestore.rules                   # Règles de sécurité Firestore (230 lignes)
├── firestore.test.js                 # Tests des règles (JavaScript)
├── firebase.json / .firebaserc       # Configuration Firebase (Firestore + émulateur)
├── firebase-blueprint.json           # Schéma des entités et chemins Firestore
├── metadata.json                     # Métadonnées du projet généré
├── pubspec.yaml                      # Dépendances Flutter
└── README.md
```

### 5.2 Fichiers importants

| Fichier | Rôle |
|---|---|
| `lib/main.dart` | Initialise Firebase, écoute l’état d’authentification, charge/crée le profil, route vers l’interface patient ou admin, gère les états chargement/erreur/réessai |
| `lib/data/doctor_care_repository.dart` | Toute la logique de données : réservation transactionnelle, annulation avec libération du verrou, changement de statut, reprogrammation, délégation admin |
| `lib/utils/slot_generator.dart` | Génère les créneaux à partir du planning, des jours off, de la durée de créneau, des créneaux déjà réservés et d’un délai minimum |
| `lib/models/models.dart` | Modèles, normalisation des rôles et statuts, clé de verrou `yyyyMMddHHmm` (UTC) |
| `firestore.rules` | Deny-all par défaut, validation de schéma, contrôle des rôles, règle d’annulation à 48 h, cohérence rendez-vous ↔ verrou |
| `firebase-blueprint.json` | Documentation du modèle de données |
| `.github/workflows/release.yml` | Pipeline de build et de publication |

### 5.3 Modèle de données Firestore

| Chemin | Contenu | Accès (résumé des règles) |
|---|---|---|
| `/users/{uid}` | Profil, rôle (`user`/`admin`), présence `online`, dates | Lecture : soi-même ou admin ; création : soi-même avec rôle `user` |
| `/admins/{uid}` | Marqueur d’administrateur, `grantedBy` | Création/suppression : superviseur uniquement |
| `/doctors/{doctorId}` | Fiche, spécialité, planning hebdomadaire, `daysOff`, durée de créneau, tarif (unités mineures), devise, fuseau | Lecture : utilisateur connecté ; écriture : admin |
| `/doctors/{doctorId}/bookedSlots/{yyyyMMddHHmm}` | Verrou de créneau (`userId`, `appointmentId`, `startAt`) | Création liée au rendez-vous créé dans la même transaction |
| `/appointments/{id}` | Patient, médecin (copie dénormalisée), `date`, `endAt`, `status`, `lockId`, montant | Lecture : propriétaire ou admin |

### 5.4 Diagramme d’architecture

```mermaid
flowchart LR
  subgraph Client["Application Flutter (Android / Web)"]
    UI["UI : screens + components + thème"]
    CTRL["Controllers : PatientController / AdminController"]
    REPO["Repositories : AuthRepository / DoctorCareRepository"]
    UTIL["Utils : SlotGenerator, gestion d’erreurs"]
    UI --> CTRL --> REPO
    CTRL --> UTIL
  end

  subgraph Firebase["Firebase"]
    AUTH["Authentication (Google)"]
    FS[("Cloud Firestore<br/>base nommée")]
    RULES{{"firestore.rules"}}
    RULES --- FS
  end

  REPO -->|"connexion"| AUTH
  REPO -->|"lecture temps réel / transactions"| RULES

  subgraph CI["GitHub Actions"]
    BUILD["analyze + test + build APK/Web"]
    REL["Tag sémantique + Release"]
    BUILD --> REL
  end
```

### 5.5 Séquence de réservation

```mermaid
sequenceDiagram
  actor P as Patient
  participant UI as Fiche médecin
  participant C as PatientController
  participant R as DoctorCareRepository
  participant F as Firestore + règles

  P->>UI: Choisit un jour et un créneau
  UI->>C: bookAppointment(doctor, slot, motif)
  C->>R: bookAppointment(...)
  R->>F: Transaction : créer appointment + bookedSlots/{clé UTC}
  F-->>F: Règles : médecin actif, créneau futur, verrou ↔ rendez-vous cohérents
  alt Créneau libre
    F-->>R: Succès
    R-->>C: id du rendez-vous
    C-->>UI: « Appointment confirmed » (statut confirmed)
  else Créneau déjà pris / règle refusée
    F-->>R: Erreur
    C-->>UI: Message d’erreur lisible
  end
```

### 5.6 Cycle de vie d’un rendez-vous

```mermaid
stateDiagram-v2
  [*] --> confirmed: Réservation (confirmation automatique)
  confirmed --> cancelled: Annulation patient (≥ 48 h) ou admin
  confirmed --> completed: Admin : Mark Completed
  confirmed --> no_show: Admin : Mark No-show
  confirmed --> confirmed: Reprogrammation (admin)
  completed --> [*]
  no_show --> [*]
  cancelled --> [*]
```

> Les anciens statuts `booked` et `pending` sont normalisés en `confirmed` par `AppointmentModel.normalizeStatus`. L’interface admin propose les actions Confirm, Mark Completed, Cancel Appointment et Mark No-show ; les transitions autorisées depuis chaque statut (par exemple rouvrir un rendez-vous annulé) sont à confirmer dans `updateAppointmentStatus` `[À vérifier]`.

---

## 6. Exigences fonctionnelles

> Identifiants `FR-xx`. Priorités et état détaillés dans le [cahier des charges](#8-cahier-des-charges-final).

### 6.1 Fonctionnalités par profil

**Patient**

- Connexion Google, profil créé automatiquement ✅
- Annuaire des médecins en temps réel, recherche et filtres ✅
- Fiche médecin, calendrier, créneaux disponibles ✅
- Réservation avec confirmation automatique ✅
- Liste des rendez-vous (à venir, passés, annulés) et annulation ≥ 48 h ✅
- Reprogrammation par le patient 🗓️ · Rappels 🗓️ · Ajout au calendrier personnel 💡

**Médecin** (🗓️ non implémenté : pas de compte médecin)

- Consulter son agenda et la liste de ses rendez-vous
- Modifier ses horaires et ses jours de congé
- Marquer un rendez-vous comme terminé ou absence du patient

**Administrateur**

- Statistiques, liste des utilisateurs et présence en ligne ✅
- Ajout, activation/désactivation, suppression de médecins ✅
- Création, changement de statut, reprogrammation, suppression de rendez-vous ✅
- Filtres par spécialité et par statut ✅
- Modification d’un médecin existant (planning, jours off) 🗓️ : les règles l’autorisent mais aucune méthode de mise à jour n’existe dans le repository

**Superviseur**

- Toutes les fonctions administrateur ✅
- Délégation et révocation des droits admin ✅ (**Make Admin**, **Revoke**, **Add Admin** par e-mail ou liste d’utilisateurs enregistrés)

### 6.2 Cycle de vie des rendez-vous

| Statut | Signification | Qui peut y passer |
|---|---|---|
| `confirmed` | Réservé, créneau verrouillé | Création par le patient (statut imposé par les règles) ou par un admin |
| `completed` | Consultation effectuée | Admin |
| `cancelled` | Annulé, verrou libéré | Patient (≥ 48 h avant, via les règles) ou admin ; champ `cancelledBy` renseigné |
| `no_show` | Patient absent | Admin |

### 6.3 Recherche et filtrage

- **Patient** : champ « Search doctor or specialty » (nom, spécialité, téléphone, insensible à la casse) + puces `All, Cardiology, Dermatology, Neurology, Pediatrics, Orthopedics, General Medicine` ✅
- **Admin** : filtre médecins par spécialité, filtre rendez-vous par statut (`All, Confirmed, Completed, Cancelled, No_show`) ✅
- Non implémenté : filtre par disponibilité, tarif, ville ou langue 💡

### 6.4 Notifications

| Type | État |
|---|---|
| Messages dans l’application (confirmation, erreur, annulation) | ✅ |
| Notifications push (rappel 24 h avant, annulation par l’admin) | 🗓️ aucune dépendance de messagerie dans `pubspec.yaml` |
| E-mail / SMS de confirmation | 💡 |

### 6.5 Validation et gestion des erreurs

- **Côté serveur (règles Firestore)** : validation de types et de longueurs (nom ≤ 100, motif ≤ 500, durée de créneau 5–240 min, etc.), rôles contrôlés, rendez-vous futur uniquement, médecin actif, cohérence `date + durée = endAt`, schéma de champs strict (`hasAll` / `hasOnly`).
- **Côté client** : états `UiLoading / UiSuccess / UiError`, bouton **Retry** et **Sign out** si le profil ne peut pas être chargé, annulation de la connexion Google gérée sans erreur, messages traduits par `describeError` / `firestore_error_handler.dart`.
- **Concurrence** : transactions Firestore pour éviter les doubles réservations.

### 6.6 Accessibilité et responsive

- Thème clair/sombre selon le système ✅
- Application Flutter unique pour Web et Android ✅ ; mise en page adaptative réelle (tablette, desktop) `[À vérifier]`
- Manifest PWA (`display: standalone`, orientation portrait) ✅
- Libellés d’accessibilité (`Semantics`), contrastes, taille de texte, navigation clavier 🗓️ `[À vérifier]`

---

## 7. Exigences non fonctionnelles

| Catégorie | Exigence | Situation actuelle |
|---|---|---|
| **Sécurité** | Accès refusé par défaut ; validation stricte des données ; contrôle des rôles côté serveur ; aucun secret applicatif requis | ✅ Règles *deny-all* + schéma strict. 🟡 Adresse du superviseur codée en dur à deux endroits. 🟡 APK signé avec la clé de debug si les secrets de release sont absents |
| **Confidentialité / données de santé** | Minimiser les données ; limiter l’accès aux seuls ayants droit ; conformité à la loi applicable `[À vérifier : loi tunisienne n° 2004-63 sur les données personnelles, RGPD si utilisateurs UE]` | ✅ Données stockées : nom, e-mail, présence (`online`, `lastLogin`), rendez-vous et motif de visite ; aucun dossier médical. 🟡 Les documents `bookedSlots` sont lisibles par tout utilisateur connecté et contiennent `userId` et `appointmentId` : à restreindre. 🟡 Le **motif de visite** peut contenir une donnée de santé |
| **Performance** | Chargement fluide, flux temps réel limités | 🟡 Flux Firestore sans pagination ; `observeAllAppointments` (admin) ne semble pas paginé `[À vérifier]`. Objectif : < 2 s pour l’affichage de l’annuaire sur 4G `[À vérifier]` |
| **Disponibilité** | Dépend de Firebase (SLA Google) ; fonctionnement dégradé clair en cas de perte réseau | 🟡 Pas de stratégie hors-ligne documentée |
| **Accessibilité** | WCAG 2.1 AA, tailles dynamiques, lecteurs d’écran | 🗓️ Non audité |
| **Scalabilité** | Support de plusieurs centaines de médecins et milliers de patients | 🟡 Verrou par créneau scalable ; index et pagination à prévoir |
| **Sauvegarde et maintenance** | Export Firestore planifié, environnements dev/prod, mises à jour des dépendances | 🗓️ Aucune sauvegarde documentée ; CI avec analyse et tests ✅ ; `pubspec.lock` ignoré par Git |
| **Qualité** | Tests automatisés, lint | ✅ `flutter_lints`, tests Dart, tests de règles JS (exécution `[À vérifier]`) |
| **Portabilité** | Android 7.0+ (API 24), navigateurs modernes | ✅ `minSdk 24` ; iOS non généré |
| **Internationalisation** | FR / EN / AR, dates localisées, RTL | 🗓️ UI en anglais seulement |

### Points de vigilance identifiés dans le code

1. **Fuseau horaire** : le champ `timezone` du médecin (`Africa/Tunis` par défaut) est stocké mais `SlotGenerator` calcule les créneaux avec le fuseau de l’appareil. Un patient situé dans un autre fuseau verrait des horaires décalés `[À vérifier]`.
2. **Adresse du superviseur** publique dans le dépôt : préférer un identifiant de rôle (custom claim) ou une configuration non versionnée.
3. **Données de présence** (`online`, `lastLogin`) : à justifier au regard de la minimisation des données.
4. **Verrous de créneaux lisibles** par tous les utilisateurs connectés : exposer uniquement la clé du créneau, sans `userId`.

---

## 8. Cahier des charges final

### 8.1 Contexte et objectifs

**Contexte.** La prise de rendez-vous médicaux reste souvent téléphonique, sans visibilité sur les créneaux réels et avec un risque de doubles réservations.

**Objectif général.** Fournir une application Android et Web permettant de trouver un médecin, de réserver un créneau réel et de gérer les rendez-vous, avec un back-office d’administration.

**Objectifs mesurables** `[À valider avec l’équipe]`

| Objectif | Indicateur cible |
|---|---|
| Réserver en peu d’étapes | ≤ 5 actions entre l’ouverture de la fiche médecin et la confirmation |
| Zéro double réservation | 0 conflit constaté sur un même créneau |
| Respect de la politique d’annulation | 100 % des annulations < 48 h refusées côté serveur |
| Qualité | `flutter analyze` sans erreur, tests Dart et tests de règles au vert |

### 8.2 Périmètre

| Dans le périmètre (version actuelle) | Hors périmètre (version actuelle) |
|---|---|
| Connexion Google, rôles patient / admin / superviseur | Paiement en ligne (le tarif est stocké mais informatif) |
| Annuaire, recherche, filtres, fiche médecin | Téléconsultation vidéo |
| Réservation atomique, annulation ≥ 48 h | Dossier médical, ordonnances, résultats d’examens |
| Back-office : médecins, utilisateurs, rendez-vous | Application iOS (aucun projet `ios/` dans le dépôt) |
| Build Android + Web, CI/CD | Messagerie patient ↔ médecin |

### 8.3 Utilisateurs et rôles

| Rôle | Description | Mécanisme |
|---|---|---|
| Patient | Utilisateur connecté standard | Profil `/users/{uid}` avec `role: user` |
| Administrateur | Gère médecins et rendez-vous | Document `/admins/{uid}` |
| Superviseur | Admin + délégation | E-mail vérifié codé en dur (règles + modèle) |
| Médecin | Praticien avec compte | 🗓️ À créer (rôle non géré par les règles) |

### 8.4 Décisions de conception

| Décision | Valeur | État |
|---|---|---|
| Délai d’annulation patient | **48 h** minimum avant le rendez-vous | ✅ Implémenté (client + règles) |
| Confirmation | **Automatique** si le créneau est libre ; pas de validation manuelle du médecin | ✅ Implémenté |
| Cibles | Android + Web | ✅ |
| Calendrier de réservation | Le patient choisit un jour puis un créneau parmi plusieurs médecins | ✅ |
| Langues | Français, anglais, arabe (avec RTL) | 🗓️ Décidé, non implémenté |
| Thème | Clair et sombre | ✅ (suivi du thème système) |
| Devise / fuseau par défaut | `TND` / `Africa/Tunis` | ✅ (valeurs par défaut du modèle) |

### 8.5 Exigences fonctionnelles

Priorités : `Must` (indispensable) · `Should` (important) · `Could` (souhaitable) · `Won’t` (exclu de cette version).

#### Authentification et comptes

| ID | Exigence | Priorité | État |
|---|---|---|---|
| FR-01 | Se connecter avec Google (Web : popup, Android : natif) | `Must` | ✅ |
| FR-02 | Créer automatiquement le profil `role: user` à la première connexion | `Must` | ✅ |
| FR-03 | Router vers l’interface patient ou admin selon le rôle | `Must` | ✅ |
| FR-04 | Se déconnecter et mettre à jour la présence `online` | `Should` | ✅ |
| FR-05 | Gérer les erreurs de profil avec Retry / Sign out | `Should` | ✅ |
| FR-06 | Supprimer son compte et exporter ses données | `Should` | 🗓️ |
| FR-07 | Connexion par e-mail / mot de passe | `Could` | 💡 |

#### Patient

| ID | Exigence | Priorité | État |
|---|---|---|---|
| FR-10 | Afficher l’annuaire des médecins en temps réel | `Must` | ✅ |
| FR-11 | Rechercher par nom, spécialité, téléphone | `Must` | ✅ |
| FR-12 | Filtrer par spécialité | `Must` | ✅ |
| FR-13 | Consulter la fiche d’un médecin | `Must` | ✅ |
| FR-14 | Voir les jours et créneaux disponibles (planning, jours off, délai minimum 1 h) | `Must` | ✅ |
| FR-15 | Réserver un créneau sans double réservation possible | `Must` | ✅ |
| FR-16 | Confirmer automatiquement le rendez-vous | `Must` | ✅ |
| FR-17 | Saisir un motif de visite optionnel (≤ 500 caractères) | `Should` | ✅ champ « Reason for visit (optional) » |
| FR-18 | Lister mes rendez-vous : à venir, passés, annulés | `Must` | ✅ |
| FR-19 | Annuler un rendez-vous au moins 48 h à l’avance | `Must` | ✅ |
| FR-20 | Reprogrammer mon rendez-vous | `Could` | 🗓️ |
| FR-21 | Ajouter le rendez-vous à mon calendrier (.ics) | `Could` | 💡 |
| FR-22 | Consulter mon profil | `Should` | ✅ |
| FR-23 | Noter / commenter un médecin | `Could` | 💡 |

#### Médecin

| ID | Exigence | Priorité | État |
|---|---|---|---|
| FR-30 | Compte médecin lié à sa fiche | `Should` | 🗓️ |
| FR-31 | Agenda et liste de ses rendez-vous | `Should` | 🗓️ |
| FR-32 | Gérer ses horaires et jours de congé | `Should` | 🗓️ |
| FR-33 | Marquer un rendez-vous terminé ou absence | `Should` | 🗓️ |

#### Administration

| ID | Exigence | Priorité | État |
|---|---|---|---|
| FR-40 | Statistiques : utilisateurs, en ligne, médecins, rendez-vous | `Should` | ✅ |
| FR-41 | Lister les utilisateurs et leur présence | `Should` | ✅ |
| FR-42 | Ajouter un médecin | `Must` | ✅ |
| FR-43 | Activer / désactiver la disponibilité d’un médecin | `Must` | ✅ |
| FR-44 | Supprimer un médecin | `Should` | ✅ |
| FR-45 | Modifier planning, tarif et jours off d’un médecin existant | `Should` | 🗓️ |
| FR-46 | Créer un rendez-vous pour un patient | `Should` | ✅ |
| FR-47 | Changer le statut (`confirmed`, `completed`, `cancelled`, `no_show`) | `Must` | ✅ |
| FR-48 | Reprogrammer un rendez-vous | `Should` | ✅ |
| FR-49 | Supprimer un rendez-vous | `Should` | ✅ |
| FR-50 | Filtrer médecins (spécialité) et rendez-vous (statut) | `Should` | ✅ |
| FR-51 | Déléguer / révoquer les droits admin (superviseur) | `Must` | ✅ boutons Make Admin / Revoke, **Add Admin**, **Remove Admin Access** |
| FR-52 | Journal d’audit des actions admin | `Could` | 💡 |
| FR-53 | Export CSV des rendez-vous | `Could` | 💡 |

#### Notifications, langues, accessibilité

| ID | Exigence | Priorité | État |
|---|---|---|---|
| FR-60 | Messages de retour dans l’application | `Must` | ✅ |
| FR-61 | Rappel push avant le rendez-vous | `Should` | 🗓️ |
| FR-62 | Notifier le patient en cas d’annulation par l’admin | `Should` | 🗓️ |
| FR-63 | E-mail / SMS de confirmation | `Could` | 💡 |
| FR-70 | Thème clair / sombre | `Should` | ✅ |
| FR-71 | Interface en FR / EN / AR (RTL) | `Should` | 🗓️ |
| FR-72 | Interface adaptée mobile, tablette et desktop | `Must` | 🟡 `[À vérifier]` |
| FR-73 | Accessibilité WCAG 2.1 AA | `Should` | 🗓️ |

#### Exclusions de la version actuelle

| ID | Exigence | Priorité |
|---|---|---|
| FR-90 | Paiement en ligne | `Won’t` |
| FR-91 | Téléconsultation vidéo | `Won’t` |
| FR-92 | Dossier médical / ordonnances | `Won’t` |
| FR-93 | Application iOS | `Won’t` |
| FR-94 | Chat patient ↔ médecin | `Won’t` |

### 8.6 Exigences non fonctionnelles

| ID | Exigence | Priorité | État |
|---|---|---|---|
| NFR-01 | Règles Firestore *deny-all* par défaut + validation de schéma | `Must` | ✅ |
| NFR-02 | Aucun secret applicatif dans le dépôt ; secrets de signature dans GitHub Actions | `Must` | 🟡 `[À vérifier]` |
| NFR-03 | Restreindre la lecture des `bookedSlots` (ne pas exposer `userId`) | `Should` | 🗓️ |
| NFR-04 | Remplacer l’e-mail superviseur codé en dur par une configuration / un claim | `Should` | 🗓️ |
| NFR-05 | Minimisation des données de santé ; politique de confidentialité publiée | `Must` | 🗓️ |
| NFR-06 | Affichage de l’annuaire < 2 s sur connexion 4G | `Should` | `[À vérifier]` |
| NFR-07 | Pagination des listes admin | `Should` | 🗓️ |
| NFR-08 | Disponibilité alignée sur Firebase ; message clair hors connexion | `Should` | 🟡 |
| NFR-09 | Accessibilité WCAG 2.1 AA | `Should` | 🗓️ |
| NFR-10 | Sauvegarde Firestore planifiée + procédure de restauration | `Should` | 🗓️ |
| NFR-11 | Environnements séparés développement / production | `Should` | 🗓️ |
| NFR-12 | Analyse statique et tests exécutés à chaque build | `Must` | ✅ |
| NFR-13 | Prise en charge Android 7.0+ et navigateurs récents | `Must` | ✅ |
| NFR-14 | Signature de release Android obligatoire pour la distribution | `Must` | 🟡 |
| NFR-15 | Journalisation et supervision des erreurs (ex. Crashlytics) | `Could` | 💡 |

### 8.7 Contraintes

- **Techniques** : Flutter/Dart, Firebase Auth + Cloud Firestore (base nommée), Android 7.0+, Web moderne.
- **Réglementaires** : protection des données personnelles et de santé selon la législation applicable `[À vérifier]`.
- **Organisationnelles** : cadre du projet (cours, démonstration ou produit réel) et ressources disponibles `[À vérifier]`.
- **Dépendance fournisseur** : verrouillage sur les services Google Firebase.
- **Sécurité** : la configuration Firebase publique n’est pas un secret, mais les règles Firestore doivent rester strictes.

### 8.8 Livrables

| Livrable | État |
|---|---|
| Code source Flutter (Android + Web) | ✅ |
| Règles Firestore + tests de règles | ✅ |
| Pipeline CI/CD + releases | ✅ |
| APK signé de release | 🟡 `[À vérifier]` |
| Déploiement Web hébergé | 🗓️ (hébergement Firebase non configuré) |
| README et cahier des charges | ✅ (ce document) |
| Captures d’écran | 🗓️ |
| Support de présentation (10–12 slides) | 🗓️ (plan en section 9.3) |
| Politique de confidentialité / conditions d’utilisation | 🗓️ |
| Licence | 🗓️ à décider |

### 8.9 Critères d’acceptation et tests

| ID | Parcours | Scénario (Étant donné / Quand / Alors) | Exigences |
|---|---|---|---|
| AT-01 | Connexion | **Étant donné** un compte Google valide, **quand** je me connecte, **alors** mon profil `role: user` est créé et l’écran d’accueil s’affiche | FR-01, 02, 03 |
| AT-02 | Recherche | **Étant donné** des médecins de spécialités différentes, **quand** je tape un nom partiel ou je choisis « Cardiology », **alors** seuls les médecins correspondants sont listés | FR-11, 12 |
| AT-03 | Disponibilités | **Étant donné** un médecin avec jour off et créneau déjà pris, **quand** j’ouvre son calendrier, **alors** le jour off n’est pas sélectionnable et le créneau pris n’est pas proposé ; aucun créneau à moins d’1 h | FR-14 |
| AT-04 | Réservation | **Étant donné** un créneau libre, **quand** je confirme, **alors** un rendez-vous `confirmed` apparaît dans **Upcoming** et un verrou `bookedSlots` existe | FR-15, 16, 18 |
| AT-05 | Double réservation | **Étant donné** deux patients sur le même créneau, **quand** les deux confirment, **alors** un seul rendez-vous est créé et l’autre reçoit un message d’erreur | FR-15 |
| AT-06 | Annulation ≥ 48 h | **Étant donné** un rendez-vous dans 3 jours, **quand** je l’annule, **alors** il passe dans **Cancelled** et le créneau redevient disponible | FR-19 |
| AT-07 | Annulation < 48 h | **Étant donné** un rendez-vous dans 24 h, **quand** j’essaie de l’annuler, **alors** l’action est refusée avec un message, y compris si j’appelle directement Firestore | FR-19, NFR-01 |
| AT-08 | Admin médecin | **Étant donné** un admin, **quand** j’ajoute puis désactive un médecin, **alors** il n’est plus réservable par les patients | FR-42, 43 |
| AT-09 | Admin statuts | **Étant donné** un rendez-vous `confirmed`, **quand** l’admin choisit **Mark Completed** puis filtre sur **Completed**, **alors** le rendez-vous apparaît dans le filtre | FR-47, 50 |
| AT-10 | Contrôle d’accès | **Étant donné** un patient, **quand** il tente de lire les rendez-vous d’un autre ou d’écrire dans `/doctors`, **alors** Firestore refuse | NFR-01 |
| AT-11 | Rôles | **Étant donné** un utilisateur non admin, **quand** il se connecte, **alors** il n’accède jamais au tableau de bord admin | FR-03 |
| AT-12 | Thème | **Étant donné** un système en mode sombre, **quand** j’ouvre l’application, **alors** les surfaces sont sombres et le texte lisible | FR-70 |
| AT-13 | Langues (planifié) | **Quand** je choisis l’arabe, **alors** l’interface passe en RTL et tous les textes sont traduits | FR-71 |
| AT-14 | Rappel (planifié) | **Étant donné** un rendez-vous demain, **alors** une notification de rappel est reçue | FR-61 |

### 8.10 Synthèse de l’avancement

| ✅ Implémenté (constaté) | 🗓️ Planifié | 💡 Idées futures |
|---|---|---|
| Connexion Google, rôles, routage | Comptes et espace médecin | Connexion e-mail / mot de passe |
| Annuaire temps réel, recherche, filtres | Modification d’un médecin existant | Ajout au calendrier (.ics) |
| Créneaux, réservation atomique, confirmation auto | Reprogrammation par le patient | Notes et avis |
| Mes rendez-vous, annulation 48 h | Notifications push / rappels | E-mail / SMS |
| Back-office médecins, utilisateurs, rendez-vous | FR / EN / AR + RTL | Journal d’audit, export CSV |
| Thème clair/sombre, CI/CD, règles et tests | Accessibilité, sauvegardes, hébergement Firebase, durcissement des règles | Crashlytics, analytique |

---

## 9. Présentation du projet (pitch et slides)

### 9.1 Pitch

> **Doctor Care** simplifie la prise de rendez-vous médicaux. Le patient trouve un médecin par nom ou spécialité, voit ses créneaux réellement disponibles et réserve en quelques touches, sur Android comme sur le Web. Le rendez-vous est confirmé instantanément et le créneau est verrouillé pour éviter toute double réservation. Côté cabinet, un tableau de bord permet de gérer les médecins, les utilisateurs et tout le cycle de vie des rendez-vous. Le tout repose sur Flutter et Firebase, avec des règles de sécurité testées.

### 9.2 Points différenciants

- **Aucune double réservation** : verrou de créneau créé dans la même transaction que le rendez-vous, vérifié par les règles Firestore.
- **Règle d’annulation appliquée côté serveur** (48 h), pas seulement dans l’interface.
- **Disponibilités réelles** : planning hebdomadaire, jours de congé, durée de créneau par médecin, délai minimum de réservation.
- **Confirmation immédiate** : pas d’attente de validation manuelle.
- **Une seule base de code** pour Android et Web.
- **Temps réel** : annuaire et rendez-vous mis à jour sans rafraîchir.
- **Back-office complet** : statuts, reprogrammation, création pour un patient, délégation des droits.
- **Sécurité testée** : règles Firestore *deny-all* et suite de tests dédiée.
- **Livraison automatisée** : release APK + Web à chaque push sur `master`.

### 9.3 Plan de présentation (12 slides)

| # | Titre | Contenu clé | Visuel suggéré |
|---|---|---|---|
| 1 | Doctor Care | Nom, slogan, auteur, contexte du projet | Logo + capture d’accueil |
| 2 | Le problème | Prise de rendez-vous lente, créneaux invisibles, doubles réservations | Schéma avant / après |
| 3 | La solution | Pitch en 3 phrases, Android + Web | Mockup téléphone + navigateur |
| 4 | Utilisateurs | Patient, admin, superviseur, médecin (à venir) | Pictogrammes par rôle |
| 5 | Parcours patient | Rechercher → choisir → réserver → gérer | 4 captures enchaînées |
| 6 | Back-office | Dashboard, médecins, rendez-vous | Captures admin |
| 7 | Fonctionnalités clés | Créneaux, confirmation auto, annulation 48 h | Icônes + courte légende |
| 8 | Architecture | Flutter → Firebase Auth / Firestore + règles | Diagramme de la section 5.4 |
| 9 | Anti double réservation | Transaction rendez-vous + verrou | Diagramme de séquence 5.5 |
| 10 | Sécurité et confidentialité | Règles, rôles, données minimales, points à renforcer | Liste courte |
| 11 | Qualité et déploiement | Tests, CI/CD, releases | Capture du workflow |
| 12 | Feuille de route et démo | Médecins, notifications, FR/EN/AR, accessibilité ; démo live ; questions | Timeline + QR code vers le dépôt |

### 9.4 Checklist des captures d’écran

Fichiers dans `screenshots/`. ✅ = fournie (floutée) · ☐ = à fournir.

**Parcours patient**

- [x] `00-icone-application.png` — icône sur l’écran d’accueil Android
- [x] `01-connexion.png` — écran « Welcome Back »
- [x] `02-choix-compte-google.png` — sélecteur de compte Google (floutée)
- [x] `03-accueil-annuaire.png` — « Find your doctor » : recherche, filtres, liste
- [x] `04-reservation-creneaux.png` — date et créneau sélectionnés
- [x] `05-confirmation-rdv.png` — boîte « Confirm appointment »
- [ ] `13-mes-rdv.png` — onglet **Upcoming** avec au moins 1 rendez-vous
- [ ] `14-annulation-rdv.png` — boîte « Cancel appointment »
- [ ] `19-erreur-annulation-48h.png` — refus d’annulation < 48 h
- [ ] `15-profil.png` — onglet **Profile**
- [ ] `16-recherche-filtres.png` — recherche saisie + puce de spécialité active
- [ ] `17-mode-clair.png` — accueil en thème clair
- [ ] `22-rdv-passes-annules.png` — onglets **Past** et **Cancelled**

**Parcours administrateur**

- [x] `06-admin-utilisateurs.png` — compteurs + onglet **Users** (floutée)
- [x] `07-admin-retrait-droits.png` — « Remove Admin Access » (floutée)
- [x] `08-admin-ajout-admin.png` — « Add Admin » (floutée)
- [x] `09-admin-medecins.png` — onglet **Doctors**
- [x] `10-admin-ajout-medecin.png` — « Add New Doctor »
- [x] `11-admin-rendez-vous.png` — onglet **Appointments** + filtres
- [x] `12-admin-creation-rdv.png` — « Schedule Appointment »
- [ ] `20-admin-statut.png` — menu Confirm / Mark Completed / Cancel / Mark No-show
- [ ] `21-admin-reprogrammation.png` — reprogrammation

**Web et divers**

- [ ] `18-web-desktop.png` — version Web 1440 × 900
- [ ] `23-web-mobile.png` — version Web 390 × 844
- [ ] `24-architecture.png` — export du diagramme Mermaid (slides)
- [ ] `25-ci-release.png` — exécution du workflow GitHub Actions
- [ ] `26-regles-tests.png` — tests de règles Firestore au vert

**Contrôle qualité avant publication** : aucune donnée réelle · e-mails, noms et téléphones masqués · barre d’état rognée · même appareil et même thème par série · PNG < 400 Ko · texte alternatif renseigné.

### 9.5 Slogans

- **Principal : « Votre rendez-vous médical, en quelques secondes. »**
- Alternatives : « Le bon médecin, au bon créneau. » · « Réservez. Confirmez. Consultez. »

---

## 10. Contribution et licence

### 10.1 Contribuer

1. **Forker** le dépôt, puis créer une branche : `feat/nom-court`, `fix/nom-court`, `docs/nom-court`.
2. Installer et vérifier : `flutter pub get && flutter analyze && flutter test`.
3. Si vous modifiez `firestore.rules`, mettre à jour `firestore.test.js` et `firebase-blueprint.json`.
4. Ne jamais committer de secret : keystores (`*.jks`), `android/key.properties`, identifiants de test.
5. Utiliser des messages de commit explicites. **Attention** : la CI calcule la version de la release à partir du dernier message de commit ou de la PR : `feat…` / `minor` → version mineure, `BREAKING CHANGE` / `!:` / `major` → version majeure, sinon correctif. Chaque push sur `master` publie une release : passer par des *pull requests*.
6. Ouvrir une *pull request* décrivant le changement, les tests effectués et, pour l’interface, des captures avant/après.
7. Respecter le style Dart (`flutter_lints`, voir `analysis_options.yaml`) et garder la séparation UI → controllers → repositories.

**Signaler un bug** : ouvrir une *issue* avec étapes de reproduction, plateforme (Android/Web), version et capture d’écran sans donnée personnelle.

**Sécurité** : ne pas divulguer publiquement une faille touchant les règles Firestore ; contacter le mainteneur en privé `[À définir : adresse de contact]`.

### 10.2 Licence

**Aucun fichier `LICENSE` n’est présent dans le dépôt.** Aucune licence n’est donc déclarée dans ce README : le choix revient au titulaire des droits `[À décider]`. En l’absence de licence, le code n’est pas librement réutilisable (à confirmer juridiquement).

Éléments tiers à mentionner : polices **Inter** (SIL Open Font License 1.1, texte reproduit dans la maquette HTML) et **Plus Jakarta Sans** `[À vérifier : licence]`, ainsi que les dépendances Flutter/Firebase sous leurs licences respectives (`flutter pub deps`).

### 10.3 Avertissement

Doctor Care est un outil de prise de rendez-vous. Il ne fournit aucun avis médical, ne remplace pas une consultation et ne doit pas être utilisé pour les urgences (appeler les services d’urgence locaux).

---

## 11. Éléments à fournir avant livraison

### 11.1 Captures d’écran manquantes

13 captures Android ont été fournies (dont l’icône) et sont intégrées après floutage. Il manque encore **13 captures** (voir [section 9.4](#94-checklist-des-captures-décran)) : en priorité `13` (Mes rendez-vous), `14` (annulation), `19` (refus < 48 h), `15` (profil), `17` (thème clair) et `18` (Web). Les originaux fournis contiennent des e-mails et noms de tiers : ne pas les publier tels quels.

### 11.2 Identifiants et comptes

| Élément | État |
|---|---|
| Compte Google **patient** de démonstration | `[À fournir]` (les comptes vus sur les captures sont des comptes réels) |
| Compte Google **administrateur** de démonstration (UID à ajouter dans `/admins`) | `[À fournir]` |
| Compte **superviseur** (e-mail actuellement codé en dur) | `[À confirmer]` |
| Compte médecin de démonstration | Sans objet tant que le rôle n’existe pas |
| Mode de transmission des identifiants (hors dépôt public) | `[À décider]` |

### 11.3 APIs et services

| Service | À confirmer |
|---|---|
| Projet Firebase (propriétaire, facturation, quotas) | Projet de production vs démonstration |
| Firebase Authentication → fournisseur Google | Activé ; domaines autorisés du site Web |
| Cloud Firestore (base nommée) | Région, règles déployées, index |
| Firebase Hosting | Non configuré dans `firebase.json` : à créer ou choisir un autre hébergeur |
| Cloud Messaging (notifications) | Non utilisé ; requis pour `FR-61` |
| Google Cloud Console (OAuth) | ID client Web et Android, empreintes SHA-1 / SHA-256 |
| API Gemini | `metadata.json` déclare `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` mais aucun code ne l’utilise : à retirer ou à documenter |
| `functions/` (Cloud Functions) | Ne contient que `package-lock.json` : à supprimer ou à implémenter |

### 11.4 Variables d’environnement et secrets

| Nom | Où | État |
|---|---|---|
| `FIRESTORE_DATABASE_ID`, `WEB_OAUTH_CLIENT_ID` | `--dart-define` (recommandé) | Actuellement en dur dans `firebase_constants.dart` |
| `SUPERVISOR_EMAIL` | Configuration (recommandé) | Actuellement en dur dans `firestore.rules` et `models.dart` |
| `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | Secrets GitHub Actions | `[À vérifier : définis ?]` |
| `GOOGLE_SERVICES_JSON`, `DEBUG_KEYSTORE_BASE64` | Secrets GitHub Actions | `[À vérifier]` |
| `.env.example` | Racine | Vide de variables : à mettre à jour si l’externalisation est adoptée |

### 11.5 Décisions de dépôt à confirmer

- [ ] **Licence** à choisir et fichier `LICENSE` à ajouter.
- [ ] **Backend** : rester sur Firebase, ou migrer vers un autre backend (aucun code Supabase / SQL dans le dépôt).
- [ ] **Hébergement Web** : Firebase Hosting ou autre ; ajouter la section `hosting` dans `firebase.json`.
- [ ] **Nom du dépôt / nouveau dépôt** : confirmer si le projet doit être déplacé vers un nouveau dépôt.
- [ ] **Branche par défaut** : `master` (la CI se déclenche sur cette branche) ; protéger la branche et passer par des PR.
- [ ] **Releases** : confirmer qu’une release publique valide existe avant d’afficher les liens de téléchargement.
- [ ] **Maquette HTML** (`public/assets/aistudio/`) : conserver, déplacer vers `docs/design/`, ou ajouter `linguist-generated`.
- [ ] **Capture d’émulateur** (`image_994c1117.png`) : supprimer ou anonymiser (e-mail visible).
- [ ] **Captures originales (WhatsApp)** : ne pas les committer ; utiliser uniquement les versions floutées.
- [ ] **Fichiers de configuration Firebase** versionnés : confirmer l’intention de les garder publics.
- [ ] **Cloud Functions** : `functions/` vide à supprimer ou à développer.
- [ ] **Commande des tests de règles** : ajouter un `package.json` avec dépendances et script `npm test`.
- [ ] **Gestion des admins** : la délégation existe dans l’application ; confirmer si la console Firebase reste une voie supportée.
- [ ] **Données de démonstration** : remplacer les médecins de test (noms en minuscules, proches de vrais utilisateurs) et les comptes réels par des données fictives.
- [ ] **Logo** : choisir entre la croix blanche (écran de connexion) et l’icône cœur + stéthoscope (lanceur) et harmoniser.
- [ ] **Formulaire médecin** : ajouter horaires, jours off et tarif (absents du formulaire actuel).
- [ ] **Édition d’un médecin existant** : confirmer la priorité (règles prêtes, logique absente).
- [ ] **Fuseau horaire** : confirmer si les créneaux doivent suivre le fuseau du médecin ou celui de l’appareil.
- [ ] **Durcissement** : règle de lecture des `bookedSlots` et adresse du superviseur.
- [ ] **Langues** : valider FR / EN / AR et l’ordre d’implémentation.
- [ ] **Signature Android** : keystore de release et empreintes SHA enregistrées dans Firebase.
- [ ] **Politique de confidentialité**, conditions d’utilisation et responsable de traitement des données.
- [ ] **Contact** pour les signalements de sécurité et les contributions.
- [ ] **Public cible / pays** : confirmer l’hypothèse Tunisie (devise `TND`, fuseau `Africa/Tunis`).
- [ ] **Contexte** (cours, démonstration, produit réel) pour adapter le ton du cahier des charges.

---

<div align="center">

**Doctor Care** — *Votre rendez-vous médical, en quelques secondes.*

</div>
