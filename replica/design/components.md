# Composants Le Borss — specs (Compose, thème sombre, focus TV prioritaire)

Règle transverse **focus TV** : tout élément sélectionnable a un état `focus-visible`
= anneau `accent` 3 dp + `scale 1.06` + élévation. C'est l'état le plus important de
l'app (navigation D-pad), jamais une arrière-pensée.

## Button
- variantes : primary (fond `accent`, texte `on-accent`), secondary (fond `surface2`,
  bord `border`), ghost (transparent), danger (fond `danger`)
- tailles : sm 32 / md 40 / lg 48 dp
- états : default, focus-visible (anneau accent 3dp), pressed, disabled (opacité .4), loading (spinner, garde le label)
- tokens : radius md, type body/SemiBold
- a11y : rôle bouton, focus visible, loading annoncé

## SourceForm (S03)
- champs selon type : M3U (URL/fichier), Xtream (serveur, user, pass), Stalker (portail, MAC)
- état : vide, erreur (bord `danger` + message), chargement, OK
- bord input `border-input` (3.9:1), focus `accent`

## ChannelCard (S04, S05, S12)
- variantes : logo rond (live), ligne (liste), grille
- contenu : logo (Coil), nom, numéro (police Roboto chiffres), badge favori
- états : default, focus-visible, en lecture (liseré accent)

## PosterCard (S04, S09, S10)
- affiche poster (ratio 2:3), titre en overlay bas, badge catégorie
- états : default, focus-visible (scale + anneau)

## HeroHeader (S04)
- grande image/backdrop, dégradé vers `bg`, titre `headline`, sous-titre `text-muted`, bouton primary « Lecture »

## EpgNowNext (S05, S06)
- ligne : programme en cours + barre de progression `accent` + « à suivre »
- état sans EPG : « Pas de guide » en `text-muted`

## CategoryRail (S05, S09, S10)
- puces horizontales, puce sélectionnée fond `accent`/texte `on-accent`, autres `surface2`
- focus-visible sur chaque puce

## PlayerControls (S06)
- live : zapping +/-, info chaîne, overlay EPG ; VOD : play/pause, seek, position
- états : lecture, pause, buffering (spinner), erreur flux (message + réessayer / VLC)

## PinPad (S02, S13)
- grille 3×4, saisie masquée, état erreur (secousse + message `danger`)

## SettingRow (S14)
- variantes : interrupteur, sélecteur (langue FR/EN/AR), action (chevron)
- focus-visible sur toute la ligne

## EmptyState (tous)
- icône (set libre : Lucide/Phosphor), titre, 1 ligne `text-muted`, action éventuelle
- écrit frais, jamais la copie de l'app d'origine

## États obligatoires par écran
Chaque écran livre : vide, chargement, rempli, erreur — plus focus-visible partout.
