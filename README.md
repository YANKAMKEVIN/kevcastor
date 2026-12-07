# Ponts du castor (kevcastor)

Casse-tête de ponts entre des îles, façon « Hashi ». Chaque île porte un chiffre : le nombre de ponts
qu'elle attend. On glisse le doigt d'une île à une autre pour poser un pont, une seconde fois pour le
doubler, une troisième pour le retirer. Deux ponts au plus entre deux îles, jamais de croisement, et
toutes les îles doivent finir reliées en un seul réseau. Kossi le castor construit et commente.

« Ponts du castor » est un nom de travail : le nom public et l'icône restent à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevcastor/releases/latest/download/kevcastor.apk)

## Le parti pris

Le genre est dominé par des jeux bien faits mais plombés par la publicité. Celui-ci est aussi soigné
et plus juste :

- aucune publicité imposée, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- un pont impossible (croisement, île déjà pleine) est refusé avec la raison, et l'indice explique
  pourquoi il conseille ce pont ;
- chaque grille a une solution unique, trouvable par déduction (vérifié par le solveur dans les tests) ;
- la couleur n'est jamais seule : une île pleine reçoit une coche, une île en trop un repère, et la palette est
  vérifiée pour les trois daltonismes.

Contenu : 60 niveaux en 6 étangs (les 4 premiers apprennent les règles par l'action, une à la fois),
des niveaux sans fin ensuite, un coffre toutes les 10 victoires, des nouveautés annoncées à l'avance
(étangs plus grands, îles gourmandes, eaux profondes), et un étang du jour qui fait grandir une série.

## L'identité : rondins et pyrogravure

L'interface est fabriquée avec le chantier du castor. L'accueil est la rivière : l'enseigne du jeu,
une planche écorcée clouée sur deux pieux, porte le nom gravé au fer ; Kossi travaille à côté de son
barrage de rondins, qui gagne un pieu par niveau gagné jusqu'au prochain coffre. En bas, un ponton de
planches flotte sur l'eau, et la planche du verbe y est clouée.

- **Matière** : planches de bois (#7A4A21), bois clair écorcé (#E9D3A8) où l'on grave, eau de la
  rivière (#3F8FA8), lettres brûlées (#2C2A22) ; panneaux de planches jointes et clouées, poutre en haut
  des écrans, ponton sous les outils.
- **Lettrage** : Rubik Dirt (OFL, `composeResources/files/licences/OFL-RubikDirt.txt`) pour tout ce qui
  est gravé ; Nunito pour le texte. Les écritures non latines passent à la police du système.
- **Boutons** : planches clouées (claire pour l'action, foncée pour le reste), rondins coupés pour les
  boutons à icône ; en partie, les outils sont des objets du castor : une branche pour annuler, un
  galet pour l'indice, un rondin pour rejouer.
- **Verbe** : « Bâtir le pont », traduit dans les 12 langues.
- **Mouvement** : à l'ouverture, l'eau clapote sous le ponton et les planches tanguent, puis tout se
  pose en 2,6 s ; rien n'est redessiné au repos, et rien ne bouge quand les animations sont coupées.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur, générateur, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Tous les niveaux sont vérifiés gagnables par le solveur dans les tests.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Rubik Dirt et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
