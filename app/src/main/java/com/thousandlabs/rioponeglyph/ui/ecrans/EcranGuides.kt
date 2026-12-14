package com.thousandlabs.rioponeglyph.ui.ecrans

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

private class Rubrique(val icone: ImageVector, val titre: String, val etapes: List<String>)

private val GUIDE = listOf(
    Rubrique(
        Icons.Outlined.FileDownload, "Importer des vidéos ou des fichiers",
        listOf(
            "Ouvrez le dossier de destination (Videos ou un sous-dossier), puis appuyez sur Importer.",
            "Choisissez « Fichiers », puis sélectionnez un ou plusieurs fichiers téléchargés.",
            "Chaque fichier est chiffré, relu et vérifié. L'original n'est supprimé de la Galerie et de Google Files qu'après cette vérification.",
            "Si Android demande une confirmation, appuyez sur « Supprimer les originaux » dans le bilan, puis acceptez.",
            "Vous pouvez quitter l'application pendant l'importation : elle continue en arrière-plan, avec son avancement dans les notifications (jamais de nom de fichier). En cas d'interruption, rien n'est perdu : l'original reste en place."
        )
    ),
    Rubrique(
        Icons.AutoMirrored.Outlined.MenuBook, "Importer un chapitre (manga, webtoon)",
        listOf(
            "Ouvrez Pages (ou un sous-dossier), appuyez sur Importer puis « Dossier de pages ».",
            "Choisissez le dossier qui contient les images du chapitre, puis « Utiliser ce dossier ».",
            "Si ce dossier contient plusieurs sous-dossiers d'images, chacun devient un chapitre, regroupés dans un dossier.",
            "Les pages sont classées dans l'ordre naturel des noms (2 avant 10), ou selon le fichier poneglyph.json s'il est présent.",
            "Le dossier d'origine est supprimé seulement si tous les chapitres ont été importés sans erreur."
        )
    ),
    Rubrique(
        Icons.Outlined.MoveToInbox, "Récupérer depuis Will of D",
        listOf(
            "Téléchargez vos vidéos et chapitres dans Will of D, le navigateur sécurisé de Thousand Labs Games.",
            "Dans Rio Poneglyph, appuyez sur Importer puis « Depuis Will of D ». La liste des éléments terminés s'affiche.",
            "Depuis un dossier ou un sous-dossier : Importer puis « Depuis Will of D, dans ce dossier ». Tout ce que vous récupérez arrive directement dans ce dossier.",
            "Cochez ce que vous voulez récupérer, puis appuyez sur Récupérer. Chaque élément est chiffré et vérifié dans le coffre.",
            "Avant de récupérer, choisissez le dossier de destination avec « Changer » : un dossier pour les vidéos, un autre pour les chapitres, sous-dossiers compris (par exemple Videos › Animes › Saison 1).",
            "Vidéos et chapitres arrivent directement dans ce dossier. Pour regrouper les chapitres d'une même série dans un dossier de série, activez « Ranger les chapitres par série » dans Plus.",
            "Une suite d'un chapitre déjà présent (page 2, partie suivante) est ajoutée au même chapitre, sans doublon.",
            "Avant chaque récupération, Rio Poneglyph vérifie que Will of D porte la signature officielle de Thousand Labs Games.",
            "Une fois récupéré, l'élément disparaît de Will of D. L'échange se fait uniquement sur le téléphone, jamais par Internet.",
            "Retélécharger (qualité trop faible, par exemple) : appui long pour sélectionner des vidéos ou des chapitres, puis bouton « Retélécharger ». Vérifiez ou corrigez la recherche proposée, puis « Ouvrir dans Will of D ».",
            "Will of D ouvre un onglet par élément : la page d'origine si elle est connue, sinon une recherche construite avec les informations de la vidéo. Relancez le téléchargement dans la qualité voulue.",
            "À la récupération, la nouvelle version prend la place de l'ancienne, qui part à la corbeille. Seules des adresses et des recherches sont envoyées à Will of D, jamais un fichier du coffre."
        )
    ),
    Rubrique(
        Icons.Outlined.Folder, "Organiser vos dossiers",
        listOf(
            "Créez un dossier personnel depuis l'accueil, ou un sous-dossier avec l'icône de dossier en haut d'un dossier.",
            "Les sous-dossiers ne sont pas limités : par exemple Videos / Animés / One Piece / Arc Egghead.",
            "Triez par nom, date d'ajout, taille ou type, dans l'ordre croissant ou décroissant. Le tri est mémorisé.",
            "Recherchez par nom dans un dossier (loupe en haut) ou dans tout le coffre (barre de l'accueil).",
            "Choisissez l'affichage en liste ou en grille avec l'icône en haut d'un dossier. Le choix est mémorisé.",
            "Touchez l'épingle en haut d'un dossier pour l'afficher sur l'accueil, dans « Épinglés »."
        )
    ),
    Rubrique(
        Icons.AutoMirrored.Outlined.DriveFileMove, "Renommer, déplacer, copier, supprimer",
        listOf(
            "Appuyez longuement sur un élément pour le sélectionner, puis touchez les autres pour les ajouter.",
            "Renommer change uniquement le nom affiché : le contenu chiffré et le format réel du fichier ne sont jamais modifiés.",
            "Déplacer est instantané, même pour de gros fichiers. Copier crée un double vérifié.",
            "Supprimer met à la corbeille (en bas de l'accueil) : l'élément y reste 30 jours, puis il est effacé définitivement.",
            "Dans la corbeille, sélectionnez un élément puis « Restaurer » pour le remettre à sa place, ou videz la corbeille pour tout effacer tout de suite."
        )
    ),
    Rubrique(
        Icons.Outlined.Movie, "Regarder une vidéo",
        listOf(
            "Touchez une vidéo : elle se lit directement depuis le coffre, sans copie en clair sur le téléphone.",
            "La lecture reprend automatiquement là où vous vous étiez arrêté. Les vidéos en cours apparaissent dans « Reprendre » sur l'accueil.",
            "En sortant de la vidéo, le dossier revient à l'endroit exact où vous étiez dans la liste, avec la dernière vidéo regardée légèrement mise en évidence (même après plusieurs épisodes enchaînés).",
            "La lecture démarre toujours en vertical. Le bouton de rotation en haut passe en horizontal, puis revient en vertical.",
            "Le cadenas en haut verrouille l'écran tactile : les appuis sont ignorés. Touchez l'écran puis le cadenas ouvert pour déverrouiller.",
            "Le bouton Audio et sous-titres (si la vidéo en contient) permet de choisir la langue ou d'afficher les sous-titres.",
            "Le bouton baguette magique, en haut, améliore l'image (contours affinés, léger contraste), surtout pour les vidéos en basse définition. Touchez-le de nouveau pour revenir à l'image d'origine.",
            "Touchez l'écran pour afficher les commandes. Faites glisser la barre pour aller à un moment précis.",
            "Double appui à gauche ou à droite : recul ou avance de 10 secondes.",
            "Glissement vertical à gauche : luminosité. Glissement vertical à droite : volume. Une barre de niveau s'affiche : bleue sur la part réglée, blanche sur le reste.",
            "Chaque geste se désactive séparément dans Plus (« Luminosité au doigt », « Volume au doigt »).",
            "Le bouton Vitesse permet de lire de 0,5x à 2x. La vitesse choisie est gardée pour les vidéos suivantes.",
            "À la fin d'une vidéo, l'épisode suivant du même dossier se lance après 5 secondes. Touchez Annuler pour rester."
        )
    ),
    Rubrique(
        Icons.AutoMirrored.Outlined.MenuBook, "Lire un chapitre",
        listOf(
            "Touchez un chapitre pour l'ouvrir. La lecture reprend à la dernière page lue.",
            "Quatre modes en haut de l'écran : comme sur le site, défilement vertical (webtoon), planche par planche, aperçu de toutes les pages.",
            "« Comme sur le site » reproduit la présentation du site d'où vient le chapitre (largeur des planches, espaces, couleur de fond). Les chapitres téléchargés avec Will of D s'ouvrent dans ce mode.",
            "Réglage « Netteté renforcée » (Plus) : images en pleine résolution et contours affinés, idéal pour les webtoons. Double appui ou pincement pour zoomer : la planche reste nette.",
            "En mode planche par planche, choisissez le sens : de gauche à droite, ou de droite à gauche pour les mangas.",
            "Zoom à deux doigts ou par double appui sur une planche. Touchez l'écran pour afficher ou masquer les commandes.",
            "Dans l'aperçu, touchez une page pour y aller directement.",
            "À la dernière page, le bouton « Chapitre suivant » ouvre le chapitre suivant du même dossier.",
            "En défilement vertical, continuez à faire défiler après la dernière page : le chapitre suivant s'ouvre tout seul (réglage « Lecture continue des chapitres »)."
        )
    ),
    Rubrique(
        Icons.Outlined.Image, "Regarder des images",
        listOf(
            "Touchez une image pour l'ouvrir. Glissez à gauche ou à droite pour passer à l'image voisine du dossier.",
            "Zoom à deux doigts ou par double appui. Touchez l'image pour afficher ou masquer le nom et le compteur."
        )
    ),
    Rubrique(
        Icons.Outlined.FileUpload, "Exporter ou sortir des fichiers",
        listOf(
            "Sélectionnez des éléments, puis touchez l'icône d'exportation.",
            "Copier : les fichiers sont recopiés en clair dans le dossier choisi et restent dans le coffre.",
            "Sortir : les fichiers sont recopiés, vérifiés, puis retirés du coffre.",
            "Les chapitres sont exportés en dossiers d'images avec leur fichier poneglyph.json."
        )
    ),
    Rubrique(
        Icons.Outlined.HealthAndSafety, "Avant de désinstaller",
        listOf(
            "La clé du coffre n'existe que dans ce téléphone : désinstaller ou effacer les données de l'application détruit le coffre.",
            "Ouvrez Réglages puis Garde-fou du coffre, et touchez « Exporter tout le coffre ».",
            "Vérifiez que les fichiers exportés s'ouvrent avant de désinstaller.",
            "« Vérifier l'intégrité du coffre » relit chaque fichier et signale tout problème."
        )
    ),
    Rubrique(
        Icons.Outlined.SystemUpdate, "Mettre à jour l'application",
        listOf(
            "Ouvrez Réglages puis Mises à jour, et touchez « Activer l'accès Internet (2 minutes) ».",
            "La recherche est automatique. Si une version est disponible, touchez Télécharger puis Installer.",
            "La signature du fichier est vérifiée avant l'installation. L'accès Internet se coupe dès la fin du téléchargement.",
            "La mise à jour s'installe par-dessus l'application : le coffre et les réglages sont conservés."
        )
    ),
    Rubrique(
        Icons.Outlined.Lock, "Sécurité et verrouillage",
        listOf(
            "Par défaut, l'application se verrouille dès qu'elle passe en arrière-plan. L'icône de cadenas la verrouille immédiatement.",
            "Quand l'écran s'éteint, le coffre se verrouille immédiatement.",
            "Pendant un choix de fichiers, le coffre reste ouvert 5 minutes au plus en arrière-plan ; au-delà, le code est redemandé.",
            "Après 5 tentatives échouées, l'accès est bloqué temporairement, de plus en plus longtemps. Changer l'heure du téléphone ne raccourcit pas le blocage.",
            "Pour changer de code, de schéma ou de mot de passe : Réglages, puis Méthode de déverrouillage.",
            "Désactiver le verrouillage, allonger son délai ou désactiver la confidentialité demande votre code.",
            "L'empreinte n'est acceptée que si le capteur est de classe forte ; le déverrouillage par photo du visage est refusé.",
            "Les captures d'écran sont bloquées et l'aperçu est masqué dans les applications récentes."
        )
    ),
    Rubrique(
        Icons.Outlined.Tune, "Personnaliser l'application",
        listOf(
            "Ouvrez Réglages et outils depuis l'accueil.",
            "Sécurité : activez ou désactivez le verrouillage en arrière-plan, choisissez son délai (immédiat, 30 secondes, 1 minute ou 5 minutes) et la confidentialité (captures d'écran).",
            "Ouverture : activez ou désactivez l'animation, choisissez son style (vague de lumière ou symboles un par un) et sa durée, puis touchez « Revoir l'animation » pour un aperçu.",
            "Pendant l'animation d'ouverture, un appui sur l'écran la passe.",
            "Lecteurs : épisode suivant automatique, reprise des vidéos, rubrique « Reprendre » sur l'accueil (affichée ou masquée), luminosité au doigt et volume au doigt (séparément), bouton « Chapitre suivant », lecture continue des chapitres.",
            "Importation : affichez ou masquez l'option « Depuis Will of D », le bouton « Retélécharger avec Will of D » et l'usage des informations de la vidéo pour la recherche.",
            "Le blocage temporaire après 5 échecs reste toujours actif pour protéger le coffre."
        )
    )
)

private class Version(val numero: String, val points: List<String>)

private val NOUVEAUTES = listOf(
    Version(
        "1.10.0",
        listOf(
            "Fini le retour en haut de la liste : en sortant d'une vidéo, d'un chapitre ou d'une image, le dossier revient exactement là où vous étiez (par exemple au 250e épisode), en liste comme en grille.",
            "Le dernier élément ouvert est mis en évidence par une teinte légère, et reste visible au retour même après plusieurs « épisode suivant ».",
            "La position de chaque dossier est gardée même après un verrouillage du coffre ou une fermeture de l'application (identifiants neutres uniquement, aucun nom de fichier)."
        )
    ),
    Version(
        "1.9.0",
        listOf(
            "Les chapitres récupérés depuis Will of D arrivent directement dans le dossier choisi, comme des chapitres, et non plus chacun dans un dossier de série à ouvrir.",
            "Les dossiers de série créés automatiquement qui ne contiennent qu'un seul chapitre disparaissent à la prochaine récupération : le chapitre remonte d'un niveau.",
            "Nouveau réglage « Ranger les chapitres par série » dans Plus (désactivé par défaut) pour retrouver l'ancien regroupement.",
            "Importer depuis Will of D dans n'importe quel dossier : dans un dossier ou un sous-dossier, Importer puis « Depuis Will of D, dans ce dossier ». Vidéos et chapitres y arrivent directement (destination toujours modifiable avant de récupérer)."
        )
    ),
    Version(
        "1.8.0",
        listOf(
            "Nouveau mode de lecture « Comme sur le site » : les planches s'affichent comme sur le site d'origine, avec la même largeur, la même position, les mêmes espaces et la même couleur de fond.",
            "Les chapitres téléchargés avec Will of D 1.10 s'ouvrent directement dans ce mode. Les trois autres modes restent disponibles en haut de l'écran.",
            "Chapitres plus anciens : le mode affiche les planches les unes sous les autres, sans espace. Retéléchargez-les pour retrouver la présentation exacte du site.",
            "La présentation est conservée à l'exportation d'un chapitre et relue à son importation."
        )
    ),
    Version(
        "1.7.0",
        listOf(
            "Vidéos : la lecture démarre toujours en vertical. Le bouton de rotation, en haut, passe en horizontal (et inversement).",
            "Luminosité et volume au doigt : une barre de niveau apparaît pendant le glissement, bleue sur la part réglée et blanche sur le reste. Plus vous baissez, plus la part blanche grandit.",
            "Deux réglages séparés dans Plus : « Luminosité au doigt » et « Volume au doigt », chacun activable ou désactivable.",
            "Retélécharger avec Will of D : sélectionnez des vidéos ou des chapitres, puis « Retélécharger ». Will of D ouvre un onglet par élément, sur sa page d'origine quand elle est connue, sinon sur une recherche.",
            "Sans page d'origine, la recherche s'appuie sur les informations intégrées à la vidéo (titre, auteur, album), sur le dossier, le numéro et la durée ; elle reste modifiable avant l'envoi. Réglage « Rechercher avec les informations de la vidéo » dans Plus.",
            "La nouvelle version téléchargée remplace l'ancienne au même endroit ; l'ancienne part à la corbeille (récupérable 30 jours).",
            "La page d'origine des éléments récupérés depuis Will of D est désormais mémorisée."
        )
    ),
    Version(
        "1.6.1",
        listOf(
            "Nouveau réglage dans Plus › Lecteurs : « Rubrique « Reprendre » sur l'accueil ». Désactivé, l'accueil n'affiche plus les vidéos et chapitres en cours ; la reprise de lecture continue de fonctionner."
        )
    ),
    Version(
        "1.6.0",
        listOf(
            "Récupération depuis Will of D : choix du dossier de destination avant de récupérer, sous-dossiers compris (par exemple Videos › Animes › Saison 1), séparément pour les vidéos et pour les chapitres.",
            "Les vidéos récupérées s'affichent directement comme des vidéos dans le dossier choisi, et non plus chacune dans son propre dossier.",
            "Anciennes récupérations : une vidéo seule dans un dossier de série créé automatiquement remonte d'un niveau, et le dossier vide disparaît."
        )
    ),
    Version(
        "1.5.0",
        listOf(
            "Amélioration de l'image des vidéos : contours affinés et léger contraste calculés pendant la lecture, plus marqués pour les vidéos en basse définition. Le fichier n'est jamais modifié.",
            "Bouton baguette magique en haut du lecteur pour l'activer ou la couper à tout moment ; réglage « Amélioration de l'image des vidéos » dans Plus (activé par défaut).",
            "Si la puce graphique du téléphone ne la supporte pas, la lecture continue normalement, sans amélioration."
        )
    ),
    Version(
        "1.4.0",
        listOf(
            "Pages plus nettes : chaque planche est affichée à la largeur exacte de l'écran avec un filtrage de qualité, au lieu d'une image réduite de moitié ; les longues bandes webtoon gardent leur pleine résolution.",
            "Nouveau réglage « Netteté renforcée » (activé par défaut) : contours affinés, surtout pour les webtoons de faible résolution.",
            "Mode planche par planche : planches chargées au double de la résolution de l'écran, nettes même en zoomant.",
            "Chapitres incomplets reçus de Will of D (pages manquantes conservées volontairement) : seules les pages présentes sont importées."
        )
    ),
    Version(
        "1.3.0",
        listOf(
            "Accueil : rubrique « Reprendre » avec les vidéos et chapitres en cours, et dossiers épinglés (icône d'épingle en haut d'un dossier).",
            "Avancement visible : barre de progression sur les vidéos commencées et les chapitres en cours, mention « Terminé » une fois fini.",
            "Corbeille : un élément supprimé y reste 30 jours, récupérable avec « Restaurer », puis est effacé définitivement. Corbeille accessible en bas de l'accueil.",
            "Opérations en arrière-plan : importation, récupération, exportation et copie continuent quand vous quittez l'application, avec leur avancement dans les notifications (sans aucun nom de fichier).",
            "Lecteur vidéo : orientation automatique selon la vidéo (les vidéos verticales s'affichent en portrait), bouton de rotation, verrouillage de l'écran tactile, choix de la piste audio et des sous-titres, vitesse mémorisée.",
            "Visionneuse d'images : glissez à gauche ou à droite pour passer à l'image voisine du dossier.",
            "Affichage en grille avec grandes miniatures, au choix avec la liste (icône en haut de chaque dossier).",
            "Lecture continue des chapitres : en défilement vertical, le chapitre suivant s'ouvre tout seul à la fin du chapitre (désactivable dans les réglages).",
            "Sécurité renforcée après un test d'intrusion complet : blocage après 5 échecs insensible aux changements d'heure, verrouillage immédiat à l'extinction de l'écran, code demandé pour réduire la protection, empreinte de classe forte uniquement, signature de Will of D vérifiée, importations protégées contre les fichiers piégés."
        )
    ),
    Version(
        "1.2.0",
        listOf(
            "Nouveau style d'animation « Symboles un par un » : chaque symbole du poneglyph s'allume à son tour, la serrure en dernier.",
            "Animation plus longue par défaut, durée réglable (de 1,5 à 5 secondes), animation désactivable, aperçu dans les réglages et appui pour la passer.",
            "Verrouillage en arrière-plan désactivable, avec délai au choix : immédiat, 30 secondes, 1 minute ou 5 minutes.",
            "Confidentialité (captures d'écran et aperçu masqué) désactivable.",
            "Fonctions des lecteurs activables une à une : épisode suivant automatique, reprise des vidéos, gestes, bouton « Chapitre suivant ».",
            "Option « Depuis Will of D » masquable dans le menu Importer."
        )
    ),
    Version(
        "1.1.1",
        listOf(
            "Nouvelle icône : la face du poneglyph, droite et en plein cadre, sans fond noir.",
            "Animation d'ouverture refaite : la pierre de l'icône s'allume du haut vers le bas, avec exactement les mêmes symboles, la serrure et le cadenas.",
            "Le même poneglyph apparaît sur les écrans de verrouillage et en haut de l'accueil."
        )
    ),
    Version(
        "1.1.0",
        listOf(
            "Récupération depuis Will of D : Importer puis « Depuis Will of D », échange local à sens unique protégé par la signature Thousand Labs.",
            "Rangement automatique par série dans Videos et Pages, et fusion sans doublon des suites d'un même chapitre.",
            "Lecteur de pages : bouton « Chapitre suivant » à la dernière page.",
            "Lecteur vidéo : épisode suivant automatique, recherche précise dans les vidéos issues de flux de streaming (format TS)."
        )
    ),
    Version(
        "1.0.0",
        listOf(
            "Lecteur de pages : défilement vertical, planche par planche (gauche-droite ou droite-gauche), aperçu des pages.",
            "Reprise à la dernière page lue, zoom à deux doigts et par double appui.",
            "Mises à jour intégrées : accès Internet limité à 2 minutes, téléchargement vérifié depuis le dépôt officiel.",
            "Guide « Comment faire » et écran Nouveautés."
        )
    ),
    Version(
        "0.2.0",
        listOf(
            "Coffre chiffré et importation par déplacement avec vérification d'intégrité.",
            "Dossiers et sous-dossiers, renommage sans risque, déplacement, copie, tri et recherche.",
            "Lecteur vidéo avec reprise, barre précise, gestes de luminosité et de volume, vitesse de lecture.",
            "Garde-fou : exportation complète et vérification du coffre."
        )
    ),
    Version(
        "0.1.0",
        listOf(
            "Animation d'ouverture du cube Rio Poneglyph.",
            "Déverrouillage par code PIN, schéma, mot de passe ou empreinte, blocage temporaire après 5 échecs.",
            "Verrouillage automatique, captures d'écran bloquées, aperçu masqué."
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EcranTexte(titre: String, onRetour: () -> Unit, contenu: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titre) },
                navigationIcon = {
                    IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { marges ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(marges),
            content = contenu
        )
    }
}

@Composable
fun EcranGuide(onRetour: () -> Unit) {
    EcranTexte("Comment faire", onRetour) {
        items(GUIDE) { r -> CarteRubrique(r) }
    }
}

@Composable
private fun CarteRubrique(r: Rubrique) {
    var ouverte by remember { mutableStateOf(false) }
    Card(
        onClick = { ouverte = !ouverte },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(r.icone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(14.dp))
                Text(r.titre, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(if (ouverte) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
            if (ouverte) {
                r.etapes.forEachIndexed { i, e ->
                    Row(Modifier.padding(top = 10.dp)) {
                        Text("${i + 1}.", color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(24.dp))
                        Text(e, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun EcranNouveautes(onRetour: () -> Unit) {
    EcranTexte("Nouveautés", onRetour) {
        items(NOUVEAUTES) { v ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NewReleases, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Version ${v.numero}", style = MaterialTheme.typography.titleSmall)
                    }
                    v.points.forEach { p ->
                        Row(Modifier.padding(top = 8.dp)) {
                            Text("–", color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(18.dp))
                            Text(p, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
