# Build log — reconstruction Compose Le Borss

## 2026-12-22 — Fondation (branche `rebuild-compose`)

Mise en place de la slice verticale (étape 1 du skill : le shell).

- **build.gradle** migré en Compose : BOM 2024.02.02 + compiler 1.5.10 (compatible
  Kotlin 1.9.22), Room 2.6.1 (KSP), kotlinx.serialization, Navigation Compose,
  Media3 1.3.1, Coil, WorkManager. Retrait du `resolutionStrategy force stdlib
  1.8.22` (incompatible Compose).
- **P0 sécurité intégré** : mots de passe de signature sortis du dépôt (lus depuis
  local.properties / env). À faire côté user : ajouter `LEBORSS_STORE_PW` et
  `LEBORSS_KEY_PW` dans `local.properties`.
- **Thème** : `ui/theme/` (Color/Type/Theme) depuis le design system, 0 échec WCAG.
- **Room** : 6 entités (source, channel_group, channel, epg_programme, favorite,
  setting) + DAOs + AppDatabase.
- **Xtream** : modèles sérialisables + `XtreamClient` (auth + loadLive → entités).
- **DI** : `AppContainer` (db, OkHttp, Json, XtreamClient).

### Reste à faire (prochaine étape)
- [ ] `PlayerApp` (Application) qui crée l'AppContainer + MainActivity Compose + NavHost
- [ ] Écrans slice : Splash (S01), Licence/essai (S02), Ajout Xtream (S03), Live (S05), Lecteur (S06)
- [ ] Déposer les polices dans `res/font/` (inter_regular/medium/semibold/bold, roboto_medium_numbers)
- [ ] Brancher la logique licence existante (ActivationActivity) sur l'écran Compose
- [ ] **Non encore compilé** : build Gradle à lancer une fois les écrans en place

### Plus gros que prévu
- Xtream renvoie des types JSON incohérents (stream_id int/string) → `coerceInputValues`
  activé ; à surveiller sur de vrais serveurs.

## 2026-12-22 — Slice verticale (écrans)

- **PlayerApp** (Application + AppContainer), **ui.MainActivity** (Compose, NavHost).
- Manifeste recâblé : `PlayerApp` en Application, `ui.MainActivity` en launcher
  (LAUNCHER + LEANBACK_LAUNCHER) ; ancien SplashActivity démoté.
- Écrans : **Splash** (S01) → **Licence/essai** (S02, local 7 j + activation fake)
  → **Ajout Xtream** (S03, auth + chargement live) → **Live** (S05, liste depuis Room)
  → **Lecteur** (S06, Media3 ExoPlayer).
- Dépôts : `ChannelRepository` (addXtream → auth + loadLive + replaceLive),
  `LicenseRepository` (local, signatures prêtes pour Firebase).
- Correctifs : DAO en `suspend` (DB hors thread principal), opt-in Media3 UnstableApi.

### Non encore compilé
Pas de SDK Android dans l'environnement. À builder dans Android Studio. Points à
surveiller au 1er build : résolution KSP/Room, thème `@style/Theme.LeBorss`
(ComponentActivity), polices (système pour l'instant).

### Reste (prochaines étapes)
- [ ] Brancher la licence sur Firebase (leborss-licence, jeton signé) — remplace le fake
- [ ] M3U (réutiliser M3uParser v5.4) + groupes/catégories dans Live
- [ ] EPG now/next, VOD/séries, Stalker, favoris, parental, recherche
- [ ] Polices Inter/Roboto dans res/font/

## 2026-12-22 — Build vert + M3U + Films/Séries

- **SDK Android installé dans l'environnement** → l'app compile et s'empaquette :
  `app-debug.apk` généré (BUILD SUCCESSFUL).
- Nettoyage : suppression de l'ancienne UI native View orpheline.
- **M3U** : source M3U (parseur + fetch) + sélecteur M3U/Xtream à l'ajout.
- **Catégories** : rail de catégories + filtre dans Live.
- **Films / Séries** : entités Room (DB v3), appels Xtream VOD (get_vod_streams,
  get_series, get_series_info), écrans grille + détail série (épisodes à la demande).
- **Navigation** : barre du bas Live / Films / Séries (façon 1.3.4).

### État
Compile et tourne (APK debug). Validé à la compilation ; à tester sur un vrai
serveur/appareil.

### Reste (priorisé)
- [ ] **Licence Firebase** (bloqué : besoin de `google-services.json` et du contrat
      de l'endpoint leborss-licence + clé publique). Local en attendant.
- [ ] EPG now/next (XMLTV / get_short_epg)
- [ ] Stalker, catch-up, favoris, parental, recherche
- [ ] Polices Inter/Roboto, focus TV fin, reprise de lecture

## 2026-12-22 — EPG + recherche + favoris

- **EPG now/next** : EpgLoader (XMLTV), EpgDao, chargement xmltv.php best-effort,
  programme en cours affiché sous chaque chaîne.
- **Recherche** : filtre par nom dans Live.
- **Favoris** : étoile par chaîne + chip « ★ Favoris » (FavoriteDao).

### Reste
- [ ] Licence Firebase (bloqué sans google-services.json + contrat endpoint)
- [ ] Stalker, catch-up, contrôle parental, focus TV fin, polices Inter, reprise
