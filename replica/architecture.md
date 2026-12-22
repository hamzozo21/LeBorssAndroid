# Architecture : Le Borss (reconstruction Compose des fonctions type 1.3.4)

Projet : `com.leborss.app` (dépôt LeBorssAndroid), migration de v5.4 (Views) vers Compose.
Principe : code et assets à nous. On réutilise le backend licence et les briques
qui marchent dans v5.4.

## Stack

| couche | choix | pourquoi |
| --- | --- | --- |
| Langage/UI | Kotlin + Jetpack Compose | cible 1.3.4, fluidité, focus TV plus simple qu'en Views |
| Navigation | Navigation Compose | une pile claire, deep-links licence/source |
| État | ViewModel + StateFlow | standard, testable |
| Base locale | Room (SQLite) | chaînes/EPG/VOD cachés sur l'appareil |
| Parsing réseau | kotlinx.serialization | Xtream/Stalker JSON ; M3U/XMLTV en parseurs maison |
| HTTP | OkHttp | déjà dans v5.4 |
| Lecture | Media3 / ExoPlayer (+ HLS) | déjà dans v5.4 ; fallback décodeur à prévoir |
| Jobs | WorkManager | rafraîchissement EPG, rappels |
| Images | Coil (Compose) | remplace Glide côté Compose |
| Licence/compte | Firebase (leborss-licence) | essai + activation unique déjà en place |
| DI | AppContainer manuel | léger, pas de Hilt au départ |
| Mise à jour | UpdateChecker (repris de v5.4) | distribution hors store |
| TV | androidx.tv (focus D-pad) | parité télé |

Un seul module app. Pas de microservices. Pas de base serveur de contenu : le
contenu vient de la source de l'utilisateur.

## Schema

12 tables Room — voir `replica/schema.sql`. Règles d'accès : pas de multi-tenant
(base locale mono-utilisateur) ; intégrité par clés étrangères + `ON DELETE CASCADE`.
Entités : source, channel_group, channel, epg_source, epg_programme, movie, series,
season, episode, favorite, recent, setting.

## API (protocoles consommés + backend licence)

| appel | fait | qui | entrée | sortie | flux |
| --- | --- | --- | --- | --- | --- |
| Xtream `player_api.php?action=...` | catégories/chaînes/VOD/séries/EPG | app | server,user,pass | JSON | F01,F03,F04,F05 |
| Xtream stream URL | flux live/VOD | lecteur | creds | TS/HLS | F03,F04 |
| Stalker `?type=stb&action=...` | handshake + listes | app | portail,MAC | JSON | F01 |
| M3U GET + XMLTV GET | playlist + EPG | app | URL | texte | F01,F03 |
| Firebase licence `check` | état essai/licence | app | deviceId | jeton signé | F02 |
| Firebase licence `activate` | activer code | app | code,deviceId | jeton signé | F02 |

Protocoles publics (Xtream Codes, Stalker, M3U/XMLTV), contre **les serveurs de
l'utilisateur** — jamais les endpoints privés d'une app tierce. Le jeton de licence
est **signé côté serveur et vérifié dans l'app avec une clé publique embarquée** (le
correctif P1 intégré dès le départ).

## Les parties qui mordent

- **EPG** : XMLTV volumineux → parsing en flux, purge des programmes passés, index
  (epg_channel_id, start_at), rafraîchissement WorkManager quotidien.
- **Lecture multi-flux** : ExoPlayer échoue sur certains TS/audio → prévoir un
  fallback décodeur (libVLC/mpv ou extension FFmpeg) dès la slice lecteur.
- **Fuseaux/heure** : EPG en UTC en base, affiché en heure locale + offset réglable.
- **Focus TV** : géré dès les premiers composants Compose (pas rajouté après).
- **Licence hors-ligne** : cache du jeton signé + fenêtre de grâce, vérif signature.
- **Sécurité** : identifiants Xtream en clair (HTTP) → avertir l'utilisateur ;
  R8 + obfuscation activés dès le départ.

## Build order

1. **Slice verticale (preuve de bout en bout)** : Splash → licence/essai (Firebase)
   → ajout source Xtream → liste chaînes live → lecteur Media3.
   Écrans S01,S02,S03,S05,S06 · tables source,channel_group,channel,setting ·
   appels Xtream + licence.
2. **Must** : M3U, groupes, EPG now/next (S05), Films + fiche (S09), Séries (S10),
   FR/EN/AR, focus TV, UpdateChecker. Tables epg_*, movie, series/season/episode.
3. **Should** : guide EPG complet (S07) + worker, Stalker, catch-up (S08),
   favoris (S12), parental (S13), recherche (S11). Tables favorite.
4. **Could** : récents/reprise (recent), sauvegarde/restauration (S15),
   enregistrement (RecordingService), DRM.

## Résumé

Stack : Kotlin + Compose + Room + Media3 + Firebase licence, un module.
12 tables, 6 familles d'appels. Les 3 risques : EPG (volume + rafraîchissement),
lecture robuste multi-flux, exactitude Xtream/Stalker.
Prochaine étape : `/replica-design` (design system vert menthe + composants).
