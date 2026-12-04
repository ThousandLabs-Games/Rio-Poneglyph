package com.thousandlabs.rioponeglyph

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class StyleAnimation(val libelle: String, val detail: String) {
    VAGUE("Vague de lumière", "La lumière descend du haut vers le bas"),
    SYMBOLES("Symboles un par un", "Chaque symbole s'allume à son tour, la serrure en dernier")
}

enum class DureeAnimation(val libelle: String, val revelationMs: Int) {
    COURTE("Courte (1,5 s)", 1500),
    NORMALE("Normale (2,5 s)", 2500),
    LONGUE("Longue (3,5 s)", 3500),
    TRES_LONGUE("Très longue (5 s)", 5000)
}

enum class DelaiVerrou(val libelle: String, val ms: Long) {
    IMMEDIAT("Immédiatement", 0L),
    S30("Après 30 secondes", 30_000L),
    M1("Après 1 minute", 60_000L),
    M5("Après 5 minutes", 5 * 60_000L)
}

/**
 * Réglages de l'application (sans aucune donnée sensible).
 * Chaque valeur est observable par l'interface et enregistrée immédiatement.
 */
object Reglages {

    private lateinit var prefs: SharedPreferences

    fun init(contexte: Context) {
        prefs = contexte.applicationContext.getSharedPreferences("reglages", Context.MODE_PRIVATE)
        animationOuverture = prefs.getBoolean(K_ANIMATION, true)
        styleAnimation = enumOu(prefs.getString(K_STYLE, null), StyleAnimation.VAGUE)
        dureeAnimation = enumOu(prefs.getString(K_DUREE, null), DureeAnimation.NORMALE)
        verrouArrierePlan = prefs.getBoolean(K_VERROU_AP, true)
        delaiVerrou = enumOu(prefs.getString(K_DELAI, null), DelaiVerrou.IMMEDIAT)
        confidentialite = prefs.getBoolean(K_CONFIDENTIALITE, true)
        episodeSuivantAuto = prefs.getBoolean(K_EPISODE, true)
        repriseVideo = prefs.getBoolean(K_REPRISE, true)
        // Ancien réglage commun repris comme valeur de départ des deux nouveaux.
        val anciensGestes = prefs.getBoolean(K_GESTES, true)
        gesteLuminosite = prefs.getBoolean(K_GESTE_LUMINOSITE, anciensGestes)
        gesteVolume = prefs.getBoolean(K_GESTE_VOLUME, anciensGestes)
        chapitreSuivant = prefs.getBoolean(K_CHAPITRE, true)
        willOfD = prefs.getBoolean(K_WILL_OF_D, true)
        retelechargement = prefs.getBoolean(K_RETELECHARGEMENT, true)
        chapitresParSerie = prefs.getBoolean(K_CHAPITRES_SERIE, false)
        infosVideoRecherche = prefs.getBoolean(K_INFOS_VIDEO, true)
        vitesseVideo = prefs.getFloat(K_VITESSE, 1f).takeIf { it in 0.25f..3f } ?: 1f
        webtoonContinu = prefs.getBoolean(K_WEBTOON, true)
        netteteRenforcee = prefs.getBoolean(K_NETTETE, true)
        ameliorationVideo = prefs.getBoolean(K_AMELIORATION, true)
        rubriqueReprendre = prefs.getBoolean(K_REPRENDRE, true)
    }

    var animationOuverture by mutableStateOf(true)
        private set
    var styleAnimation by mutableStateOf(StyleAnimation.VAGUE)
        private set
    var dureeAnimation by mutableStateOf(DureeAnimation.NORMALE)
        private set
    var verrouArrierePlan by mutableStateOf(true)
        private set
    var delaiVerrou by mutableStateOf(DelaiVerrou.IMMEDIAT)
        private set
    var confidentialite by mutableStateOf(true)
        private set
    var episodeSuivantAuto by mutableStateOf(true)
        private set
    var repriseVideo by mutableStateOf(true)
        private set
    /** Lecteur vidéo : glisser à gauche règle la luminosité. */
    var gesteLuminosite by mutableStateOf(true)
        private set
    /** Lecteur vidéo : glisser à droite règle le volume. */
    var gesteVolume by mutableStateOf(true)
        private set
    var chapitreSuivant by mutableStateOf(true)
        private set
    var willOfD by mutableStateOf(true)
        private set
    /** Vitesse de lecture vidéo, mémorisée d'une vidéo à l'autre. */
    var vitesseVideo by mutableStateOf(1f)
        private set
    /** Défilement vertical : le chapitre suivant s'ouvre tout seul en continuant à faire défiler. */
    var webtoonContinu by mutableStateOf(true)
        private set

    fun changerAnimationOuverture(v: Boolean) { animationOuverture = v; ecrire(K_ANIMATION, v) }
    fun changerStyleAnimation(v: StyleAnimation) { styleAnimation = v; ecrire(K_STYLE, v.name) }
    fun changerDureeAnimation(v: DureeAnimation) { dureeAnimation = v; ecrire(K_DUREE, v.name) }
    fun changerVerrouArrierePlan(v: Boolean) { verrouArrierePlan = v; ecrire(K_VERROU_AP, v) }
    fun changerDelaiVerrou(v: DelaiVerrou) { delaiVerrou = v; ecrire(K_DELAI, v.name) }
    fun changerConfidentialite(v: Boolean) { confidentialite = v; ecrire(K_CONFIDENTIALITE, v) }
    fun changerEpisodeSuivantAuto(v: Boolean) { episodeSuivantAuto = v; ecrire(K_EPISODE, v) }
    fun changerRepriseVideo(v: Boolean) { repriseVideo = v; ecrire(K_REPRISE, v) }
    fun changerGesteLuminosite(v: Boolean) { gesteLuminosite = v; ecrire(K_GESTE_LUMINOSITE, v) }
    fun changerGesteVolume(v: Boolean) { gesteVolume = v; ecrire(K_GESTE_VOLUME, v) }
    fun changerChapitreSuivant(v: Boolean) { chapitreSuivant = v; ecrire(K_CHAPITRE, v) }
    fun changerWillOfD(v: Boolean) { willOfD = v; ecrire(K_WILL_OF_D, v) }

    /** Récupération depuis Will of D : chapitres rangés dans un dossier par série (sinon, directement dans le dossier choisi). */
    var chapitresParSerie by mutableStateOf(false)
        private set
    fun changerChapitresParSerie(v: Boolean) { chapitresParSerie = v; ecrire(K_CHAPITRES_SERIE, v) }

    /** Sélection : bouton « Retélécharger avec Will of D ». */
    var retelechargement by mutableStateOf(true)
        private set
    fun changerRetelechargement(v: Boolean) { retelechargement = v; ecrire(K_RETELECHARGEMENT, v) }

    /** Retéléchargement : la recherche s'appuie sur les informations intégrées à la vidéo (titre, auteur, album…). */
    var infosVideoRecherche by mutableStateOf(true)
        private set
    fun changerInfosVideoRecherche(v: Boolean) { infosVideoRecherche = v; ecrire(K_INFOS_VIDEO, v) }
    fun changerVitesseVideo(v: Float) { vitesseVideo = v; prefs.edit().putFloat(K_VITESSE, v).apply() }
    fun changerWebtoonContinu(v: Boolean) { webtoonContinu = v; ecrire(K_WEBTOON, v) }

    /** Lecteur de pages : léger renforcement des contours, utile pour les images de faible résolution (webtoons). */
    var netteteRenforcee by mutableStateOf(true)
        private set
    fun changerNettete(v: Boolean) { netteteRenforcee = v; ecrire(K_NETTETE, v) }

    /** Lecteur vidéo : amélioration de l'image (contours affinés, léger contraste) calculée pendant la lecture. */
    var ameliorationVideo by mutableStateOf(true)
        private set
    fun changerAmeliorationVideo(v: Boolean) { ameliorationVideo = v; ecrire(K_AMELIORATION, v) }

    /** Accueil : rubrique « Reprendre » (vidéos et chapitres en cours). */
    var rubriqueReprendre by mutableStateOf(true)
        private set
    fun changerRubriqueReprendre(v: Boolean) { rubriqueReprendre = v; ecrire(K_REPRENDRE, v) }

    private fun ecrire(cle: String, v: Boolean) = prefs.edit().putBoolean(cle, v).apply()
    private fun ecrire(cle: String, v: String) = prefs.edit().putString(cle, v).apply()

    private inline fun <reified T : Enum<T>> enumOu(nom: String?, defaut: T): T =
        nom?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: defaut

    private const val K_ANIMATION = "animation_ouverture"
    private const val K_STYLE = "style_animation"
    private const val K_DUREE = "duree_animation"
    private const val K_VERROU_AP = "verrou_arriere_plan"
    private const val K_DELAI = "delai_verrou"
    private const val K_CONFIDENTIALITE = "confidentialite"
    private const val K_EPISODE = "episode_suivant_auto"
    private const val K_REPRISE = "reprise_video"
    private const val K_GESTES = "gestes_video"
    private const val K_GESTE_LUMINOSITE = "geste_luminosite"
    private const val K_GESTE_VOLUME = "geste_volume"
    private const val K_CHAPITRE = "chapitre_suivant"
    private const val K_WILL_OF_D = "will_of_d"
    private const val K_RETELECHARGEMENT = "retelechargement_will_of_d"
    private const val K_CHAPITRES_SERIE = "chapitres_par_serie"
    private const val K_INFOS_VIDEO = "infos_video_recherche"
    private const val K_VITESSE = "vitesse_video"
    private const val K_WEBTOON = "webtoon_continu"
    private const val K_NETTETE = "lecture_nettete"
    private const val K_AMELIORATION = "video_amelioration"
    private const val K_REPRENDRE = "rubrique_reprendre"
}
