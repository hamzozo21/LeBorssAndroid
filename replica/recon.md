# Recon map : lecteur IPTV type « Le Borss 1.3.4 » (Android / Android TV)

Scope : le cœur d'un lecteur IPTV — ajout de source, live + EPG, VOD/séries, licence.
For : produit à vendre sous la marque Le Borss, reconstruit clean-room (code à moi).
Date : 2026-12-22

> Méthode : clean-room. On reproduit **fonctions et parcours**, jamais le code ni
> les assets de l'app d'origine. Les écrans ci-dessous sont **inférés** du domaine
> IPTV et de la liste de fonctions ; ils sont à confirmer par des captures de la
> 1.3.4 en fonctionnement (à déposer dans `replica/screens/`).

## Sources

| # | source | URL | notes |
| --- | --- | --- | --- |
| 1 | APK 1.3.4 (fonctions observées) | local | liste de fonctions, pas de code copié |
| 2 | ton app v5.4 | github.com/hamzozo21/LeBorssAndroid | base à réutiliser |
| 3 | backend licence | leborss-licence.web.app | essai + activation |
| 4 | captures 1.3.4 | replica/screens/ | **à fournir** |
| 5 | walkthrough public (si dispo) | — | à confirmer |

## Core loop

L'utilisateur ajoute sa source (M3U ou Xtream), parcourt les chaînes live / films /
séries, et regarde — l'essai gratuit puis la licence unique débloquent l'usage.

## Screens (inférés — à confirmer par captures)

| ID | écran | accès | but | composants clés | états |
| --- | --- | --- | --- | --- | --- |
| S01 | Splash | lancement | chargement + routage licence/source | logo, loader | loading |
| S02 | Licence / essai | 1er lancement, réglages | essai gratuit, activation | compte à rebours, champ code, bouton achat | essai actif, expiré, activé |
| S03 | Ajout de source | 1er lancement, réglages | M3U / Xtream / Stalker | radios type, champs URL/serveur/user/pass | vide, erreur, OK |
| S04 | Accueil | onglet Accueil | récents, favoris, reprise | hero header, rails de cartes | vide, rempli |
| S05 | Live | onglet Live | chaînes par groupe + now/next | rail catégories, liste chaînes, barre EPG | vide, chargement, rempli |
| S06 | Lecteur live | depuis une chaîne | lecture + zapping + EPG overlay | contrôles Media3, overlay EPG, numéro | lecture, buffering, erreur flux |
| S07 | Guide EPG | onglet/bouton Guide | grille programmes | grille temps × chaînes | vide, rempli |
| S08 | Catch-up | depuis un programme passé | revoir | liste programmes datés | dispo, indispo |
| S09 | Films (VOD) | onglet Films | grille posters + fiche | grille posters, fiche détail | vide, rempli |
| S10 | Séries | onglet Séries | saisons / épisodes | liste saisons, liste épisodes | vide, rempli |
| S11 | Recherche | icône recherche | trouver chaîne/film/série | champ, résultats | vide, résultats, aucun |
| S12 | Favoris | onglet/bouton | accès rapide | grille/liste favoris | vide, rempli |
| S13 | Parental | réglages | PIN + verrou catégories | pavé PIN, liste catégories | verrouillé, déverrouillé |
| S14 | Réglages | onglet Config | langue, playlists, EPG, sauvegarde | lignes de réglage, sélecteur langue | — |
| S15 | Sauvegarde/restauration | réglages | export/import | boutons export/import | OK, backup invalide |

## Flows

```
F01 Premier lancement -> regarder
    S01 -> S02 (essai) -> S03 (ajout Xtream) -> S05 (live) -> S06 (lecture)
    happy path clics : ~5
    edge : serveur Xtream injoignable, identifiants faux, playlist vide

F02 Activer la licence
    S02 -> saisie code / achat -> licence active
    edge : code invalide, hors-ligne (cache), essai expiré

F03 Zapper en live avec EPG
    S05 -> S06 -> zap +/- -> overlay now/next
    edge : pas d'EPG pour la chaîne

F04 Regarder un film
    S09 -> fiche -> lecture -> reprendre plus tard
    edge : flux VOD mort

F05 Regarder une série
    S10 -> saison -> épisode -> lecture -> épisode suivant

F06 Revoir en catch-up
    S05/S07 -> programme passé -> S08 -> lecture

F07 Verrouiller une catégorie adulte
    S14 -> S13 -> définir PIN -> verrouiller catégorie
```

## Components

| composant | variantes | états | écrans |
| --- | --- | --- | --- |
| Formulaire de source | M3U URL, M3U fichier, Xtream, Stalker | vide, erreur, chargement, OK | S03 |
| Carte chaîne | logo rond, grille, ligne | défaut, focus (TV), lecture | S04, S05, S12 |
| Carte poster | film, série | défaut, focus | S04, S09, S10 |
| Hero header | — | — | S04 |
| Barre EPG now/next | — | avec/sans EPG | S05, S06 |
| Rail de catégories | — | défaut, sélectionné | S05, S09, S10 |
| Contrôles lecteur | live, VOD | lecture, pause, buffering, erreur | S06 |
| Pavé PIN | — | saisie, erreur | S02, S13 |
| Ligne de réglage | interrupteur, sélecteur, action | — | S14 |

## Inferred data model

```
Source      id, type (m3u|xtream|stalker), url, server, user, pass, active
            evidence : S03, fonctions M3U/Xtream/Stalker
            confidence : high

ChannelGroup id, source_id, name, order
Channel      id, source_id, group_id, number, name, logo, stream_url, is_adult
            evidence : S05, zapping, parental
            confidence : high

EpgSource    id, url, offset
EpgProgramme id, channel_id, start, stop, title, desc
            evidence : S05 now/next, S07 guide
            confidence : high

Movie(VOD)   id, source_id, title, poster, stream_url, category
Series       id, source_id, title, poster
Season       id, series_id, number
Episode      id, season_id, number, title, stream_url
            evidence : S09, S10
            confidence : medium

Favorite     id, channel_id | movie_id
Recent       id, item_ref, position, watched_at    (reprise de lecture)
License      kind (trial|paid), expires_at, trial_ends, device_id, signature
            evidence : S02, backend leborss-licence
            confidence : high
Setting      key, value   (langue, EPG, parental PIN, catégories verrouillées)
```

Relations : Source 1-n ChannelGroup, Source 1-n Channel, Channel 1-n EpgProgramme,
Series 1-n Season, Season 1-n Episode.

## Feature matrix

Voir `features.csv`. Must : 13, should : 8, could : 6, skip : 3.

## Out of scope

- Les **flux et le contenu IPTV** : fournis par l'utilisateur, jamais inclus.
- Le **DRM Widevine** : optionnel, dépend des sources, non prioritaire.
- La **marque et les assets** de l'app d'origine : on utilise la marque Le Borss.

## Size

Écrans 15, flux 7, entités ~11. Parties dures : EPG (grille + rafraîchissement),
Xtream/Stalker complet, lecture robuste multi-flux, focus TV. Taille : **L** (un
trimestre pour une parité complète ; une première version live+licence en quelques
semaines).

## Prochaine étape

`/replica-architect` — transformer ce modèle en schéma Room + API, et ordonner le
build (slice verticale : licence + 1 source + live d'abord).
