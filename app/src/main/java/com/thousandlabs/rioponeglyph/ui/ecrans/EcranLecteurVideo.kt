package com.thousandlabs.rioponeglyph.ui.ecrans

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.thousandlabs.rioponeglyph.lecteur.AmeliorationVideo
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.PlayerView
import com.thousandlabs.rioponeglyph.Reglages
import com.thousandlabs.rioponeglyph.coffre.Coffre
import com.thousandlabs.rioponeglyph.coffre.Historique
import com.thousandlabs.rioponeglyph.coffre.Positions
import com.thousandlabs.rioponeglyph.lecteur.SourceChiffree
import com.thousandlabs.rioponeglyph.util.Formats
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private val VITESSES = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

private fun Context.activite(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Nom lisible d'une piste audio ou de sous-titres : titre, sinon langue, sinon numéro. */
private fun libellePiste(groupe: Tracks.Group, i: Int, rang: Int): String {
    val f = groupe.getTrackFormat(i)
    val langue = f.language?.takeIf { it.isNotBlank() && it != "und" }
        ?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale.FRENCH).replaceFirstChar { c -> c.uppercase() } }
    return listOfNotNull(f.label?.takeIf { it.isNotBlank() }, langue).distinct().joinToString(" · ").ifEmpty { "Piste $rang" }
}

private fun libelleVitesse(v: Float): String =
    if (v == v.toInt().toFloat()) "${v.toInt()}x" else "${v.toString().replace('.', ',')}x"

@OptIn(UnstableApi::class)
@Composable
fun EcranLecteurVideo(id: String, onRetour: () -> Unit, onSuivant: (com.thousandlabs.rioponeglyph.coffre.Noeud) -> Unit = {}) {
    val contexte = LocalContext.current
    val activite = remember { contexte.activite() }
    val noeud = remember(id) { Coffre.noeud(id) }
    if (noeud == null) {
        LaunchedEffect(Unit) { onRetour() }
        return
    }

    val lecteur = remember(id) {
        ExoPlayer.Builder(contexte).build().apply {
            val cle = Coffre.cle()
            val fabrique = DataSource.Factory { SourceChiffree(cle) }
            // Recherche dans les flux sans index (TS issus de flux HLS, MP3, AAC) : vidéos de Will of D comprises.
            val extracteurs = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
            val source = ProgressiveMediaSource.Factory(fabrique, extracteurs)
                .createMediaSource(MediaItem.fromUri(Uri.fromFile(Coffre.fichierObjet(id))))
            val reprise = if (Reglages.repriseVideo) Positions.lire(contexte, id) else 0L
            setMediaSource(source, if (noeud.duree <= 0 || reprise < noeud.duree - 5_000) reprise else 0L)
            setPlaybackSpeed(Reglages.vitesseVideo)
            // Amélioration de l'image calculée pendant la lecture (le fichier n'est jamais modifié).
            if (Reglages.ameliorationVideo) runCatching { setVideoEffects(AmeliorationVideo.effets()) }
            prepare()
            playWhenReady = true
        }
    }

    var amelioration by remember(id) { mutableStateOf(Reglages.ameliorationVideo) }

    /** Active ou coupe l'amélioration de l'image en gardant la position et l'état de lecture. */
    fun appliquerAmelioration(actif: Boolean) {
        amelioration = actif
        val position = lecteur.currentPosition
        val jouer = lecteur.playWhenReady
        lecteur.stop()
        runCatching { lecteur.setVideoEffects(if (actif) AmeliorationVideo.effets() else emptyList()) }
        lecteur.prepare()
        lecteur.seekTo(position)
        lecteur.playWhenReady = jouer
    }

    fun enregistrerPosition() {
        val fin = lecteur.playbackState == Player.STATE_ENDED
        Positions.enregistrer(contexte, id, if (fin) 0L else lecteur.currentPosition)
    }

    DisposableEffect(lecteur) {
        onDispose {
            enregistrerPosition()
            lecteur.release()
        }
    }

    LaunchedEffect(id) { Historique.marquerOuvert(contexte, id) }

    // Orientation : la lecture démarre toujours en vertical ; le bouton de rotation passe en horizontal (et inversement).
    var portraitForce by remember(id) { mutableStateOf<Boolean?>(null) }
    val portrait = portraitForce ?: true
    LaunchedEffect(portrait) {
        activite?.requestedOrientation =
            if (portrait) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    // Plein écran pendant la lecture.
    DisposableEffect(Unit) {
        val fenetre = activite?.window
        val ancienneOrientation = activite?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val controleur = fenetre?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controleur?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controleur?.hide(WindowInsetsCompat.Type.systemBars())
        fenetre?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activite?.requestedOrientation = ancienneOrientation
            controleur?.show(WindowInsetsCompat.Type.systemBars())
            fenetre?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            fenetre?.let { f ->
                f.attributes = f.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            }
        }
    }

    // Pause et sauvegarde dès que l'application passe en arrière-plan.
    val cycle = LocalLifecycleOwner.current
    DisposableEffect(cycle) {
        val observateur = LifecycleEventObserver { _, evenement ->
            if (evenement == Lifecycle.Event.ON_STOP) {
                lecteur.pause()
                enregistrerPosition()
            }
        }
        cycle.lifecycle.addObserver(observateur)
        onDispose { cycle.lifecycle.removeObserver(observateur) }
    }

    var erreur by remember { mutableStateOf<String?>(null) }
    val suivant = remember(id) { Coffre.suivant(id) }
    var termine by remember { mutableStateOf(false) }
    var compteRebours by remember { mutableStateOf<Int?>(null) }
    var pistes by remember(lecteur) { mutableStateOf(Tracks.EMPTY) }
    DisposableEffect(lecteur) {
        val ecouteur = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                termine = playbackState == Player.STATE_ENDED
                if (termine) Historique.marquerVu(contexte, id, true)
            }

            override fun onTracksChanged(tracks: Tracks) {
                pistes = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                // Puce graphique incompatible avec l'amélioration : lecture normale, sans amélioration.
                if (amelioration && (error.errorCode == PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED)
                ) {
                    appliquerAmelioration(false)
                    return
                }
                erreur = "Lecture impossible (${error.errorCodeName}). Le format de cette vidéo n'est peut-être pas pris en charge."
            }
        }
        lecteur.addListener(ecouteur)
        onDispose { lecteur.removeListener(ecouteur) }
    }

    LaunchedEffect(termine) {
        if (!termine || suivant == null || !Reglages.episodeSuivantAuto) {
            compteRebours = null
            return@LaunchedEffect
        }
        compteRebours = 5
        while (true) {
            val reste = compteRebours ?: return@LaunchedEffect
            if (reste <= 0) break
            delay(1000)
            if (compteRebours == null) return@LaunchedEffect
            compteRebours = reste - 1
        }
        onSuivant(suivant)
    }

    var position by remember { mutableLongStateOf(0L) }
    var duree by remember { mutableLongStateOf(0L) }
    var enLecture by remember { mutableStateOf(true) }
    LaunchedEffect(lecteur) {
        var tours = 0
        while (true) {
            position = lecteur.currentPosition
            duree = lecteur.duration.takeIf { it > 0 } ?: 0L
            enLecture = lecteur.isPlaying
            delay(200)
            if (++tours % 50 == 0) enregistrerPosition()
        }
    }

    var controles by remember { mutableStateOf(true) }
    var activiteUtilisateur by remember { mutableLongStateOf(0L) }
    LaunchedEffect(controles, activiteUtilisateur, enLecture) {
        if (controles && enLecture) {
            delay(3500)
            controles = false
        }
    }
    var indicateur by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(indicateur) {
        if (indicateur != null) {
            delay(900)
            indicateur = null
        }
    }
    // Barre de niveau (luminosité ou volume) affichée pendant le glissement, masquée peu après.
    var niveau by remember { mutableStateOf<Pair<Int, Float>?>(null) }
    var niveauMaj by remember { mutableLongStateOf(0L) }
    LaunchedEffect(niveauMaj) {
        if (niveau != null) {
            delay(1000)
            niveau = null
        }
    }
    var glissement by remember { mutableStateOf<Float?>(null) }
    var vitesse by remember { mutableFloatStateOf(Reglages.vitesseVideo) }
    var menuVitesse by remember { mutableStateOf(false) }
    var menuPistes by remember { mutableStateOf(false) }
    // Verrouillage tactile : l'écran ignore les appuis (lecture dans une poche, par un enfant…).
    var verrouTactile by remember { mutableStateOf(false) }
    var montrerCadenas by remember { mutableStateOf(false) }
    LaunchedEffect(montrerCadenas) {
        if (montrerCadenas) {
            delay(2500)
            montrerCadenas = false
        }
    }
    BackHandler(enabled = verrouTactile) { montrerCadenas = true }
    val groupesAudio = pistes.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val groupesTexte = pistes.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val nbAudio = groupesAudio.sumOf { g -> (0 until g.length).count { g.isTrackSupported(it) } }
    val nbTexte = groupesTexte.sumOf { g -> (0 until g.length).count { g.isTrackSupported(it) } }
    val sousTitresActifs = groupesTexte.any { it.isSelected }

    val audio = remember { contexte.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val volumeMax = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    fun sauter(ecart: Long) {
        val cible = (lecteur.currentPosition + ecart).coerceIn(0L, if (duree > 0) duree else Long.MAX_VALUE)
        lecteur.seekTo(cible)
        indicateur = (if (ecart > 0) "+" else "−") + "${kotlin.math.abs(ecart) / 1000} s"
        activiteUtilisateur = System.nanoTime()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = lecteur
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Couche des gestes : appui, double appui, glissements verticaux.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            controles = !controles
                            activiteUtilisateur = System.nanoTime()
                        },
                        onDoubleTap = { o -> sauter(if (o.x < size.width / 2f) -10_000L else 10_000L) }
                    )
                }
                .pointerInput(Reglages.gesteLuminosite, Reglages.gesteVolume) {
                    if (!Reglages.gesteLuminosite && !Reglages.gesteVolume) return@pointerInput
                    var cote = 0
                    var valeur = 0f
                    detectVerticalDragGestures(
                        onDragStart = { o ->
                            cote = if (o.x < size.width / 2f) -1 else 1
                            // Geste désactivé dans les paramètres pour ce côté : aucun effet.
                            if ((cote < 0 && !Reglages.gesteLuminosite) || (cote > 0 && !Reglages.gesteVolume)) cote = 0
                            valeur = if (cote < 0) {
                                val actuelle = activite?.window?.attributes?.screenBrightness ?: -1f
                                if (actuelle >= 0f) actuelle else runCatching {
                                    Settings.System.getInt(contexte.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
                                }.getOrDefault(0.5f)
                            } else {
                                audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / volumeMax
                            }
                        },
                        onDragEnd = { cote = 0; niveauMaj = System.nanoTime() },
                        onDragCancel = { cote = 0; niveauMaj = System.nanoTime() },
                        onVerticalDrag = { changement, delta ->
                            if (cote == 0) return@detectVerticalDragGestures
                            changement.consume()
                            valeur = (valeur - delta / (size.height * 0.8f)).coerceIn(0f, 1f)
                            if (cote < 0) {
                                activite?.window?.let { f ->
                                    f.attributes = f.attributes.apply { screenBrightness = valeur.coerceAtLeast(0.01f) }
                                }
                                niveau = -1 to valeur; niveauMaj = System.nanoTime()
                            } else if (cote > 0) {
                                audio.setStreamVolume(AudioManager.STREAM_MUSIC, (valeur * volumeMax).roundToInt(), 0)
                                niveau = 1 to valeur; niveauMaj = System.nanoTime()
                            }
                        }
                    )
                }
        )

        niveau?.let { (cote, v) ->
            BarreNiveau(
                valeur = v,
                luminosite = cote < 0,
                modifier = Modifier
                    .align(if (cote < 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 28.dp)
            )
        }

        indicateur?.let {
            Text(
                it,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        erreur?.let {
            Text(
                it,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(16.dp)
            )
        }

        // Épisode suivant du même dossier, lancé automatiquement après 5 secondes.
        if (termine && suivant != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(16.dp)
            ) {
                Text(
                    if (compteRebours != null) "Épisode suivant dans ${compteRebours} s" else "Épisode suivant",
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    suivant.nom,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .width(220.dp)
                )
                Row {
                    if (compteRebours != null) {
                        TextButton(onClick = { compteRebours = null }) { Text("Annuler", color = Color.White) }
                    }
                    TextButton(onClick = { onSuivant(suivant) }) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = null, tint = Color.White)
                        Text(" Lire", color = Color.White)
                    }
                }
            }
        }

        AnimatedVisibility(controles, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                // Barre du haut
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onRetour) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                    Text(
                        noeud.nom,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        appliquerAmelioration(!amelioration)
                        activiteUtilisateur = System.nanoTime()
                    }) {
                        Icon(
                            if (amelioration) Icons.Outlined.AutoFixHigh else Icons.Outlined.AutoFixOff,
                            contentDescription = if (amelioration) "Désactiver l'amélioration de l'image" else "Améliorer l'image",
                            tint = if (amelioration) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    IconButton(onClick = {
                        portraitForce = !portrait
                        activiteUtilisateur = System.nanoTime()
                    }) {
                        Icon(Icons.Outlined.ScreenRotation, contentDescription = "Pivoter l'écran", tint = Color.White)
                    }
                    IconButton(onClick = {
                        verrouTactile = true
                        controles = false
                        montrerCadenas = true
                    }) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Verrouiller l'écran tactile", tint = Color.White)
                    }
                    if (nbAudio > 1 || nbTexte > 0) {
                        Box {
                            IconButton(onClick = { menuPistes = true; activiteUtilisateur = System.nanoTime() }) {
                                Icon(Icons.Outlined.Subtitles, contentDescription = "Audio et sous-titres", tint = Color.White)
                            }
                            DropdownMenu(expanded = menuPistes, onDismissRequest = { menuPistes = false }) {
                                if (nbAudio > 1) {
                                    Text(
                                        "Audio",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                    var rang = 0
                                    groupesAudio.forEach { g ->
                                        for (i in 0 until g.length) {
                                            if (!g.isTrackSupported(i)) continue
                                            rang++
                                            val libelle = libellePiste(g, i, rang)
                                            DropdownMenuItem(
                                                text = { Text((if (g.isTrackSelected(i)) "• " else "") + libelle) },
                                                onClick = {
                                                    lecteur.trackSelectionParameters = lecteur.trackSelectionParameters.buildUpon()
                                                        .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
                                                        .build()
                                                    menuPistes = false
                                                }
                                            )
                                        }
                                    }
                                }
                                if (nbTexte > 0) {
                                    if (nbAudio > 1) HorizontalDivider()
                                    Text(
                                        "Sous-titres",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                    DropdownMenuItem(
                                        text = { Text((if (!sousTitresActifs) "• " else "") + "Désactivés") },
                                        onClick = {
                                            lecteur.trackSelectionParameters = lecteur.trackSelectionParameters.buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                .build()
                                            menuPistes = false
                                        }
                                    )
                                    var rangTexte = 0
                                    groupesTexte.forEach { g ->
                                        for (i in 0 until g.length) {
                                            if (!g.isTrackSupported(i)) continue
                                            rangTexte++
                                            val libelle = libellePiste(g, i, rangTexte)
                                            DropdownMenuItem(
                                                text = { Text((if (g.isTrackSelected(i)) "• " else "") + libelle) },
                                                onClick = {
                                                    lecteur.trackSelectionParameters = lecteur.trackSelectionParameters.buildUpon()
                                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                        .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
                                                        .build()
                                                    menuPistes = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Box {
                        TextButton(onClick = { menuVitesse = true; activiteUtilisateur = System.nanoTime() }) {
                            Text("Vitesse ${libelleVitesse(vitesse)}", color = Color.White)
                        }
                        DropdownMenu(expanded = menuVitesse, onDismissRequest = { menuVitesse = false }) {
                            VITESSES.forEach { v ->
                                DropdownMenuItem(
                                    text = { Text((if (v == vitesse) "• " else "") + libelleVitesse(v)) },
                                    onClick = {
                                        vitesse = v
                                        lecteur.setPlaybackSpeed(v)
                                        Reglages.changerVitesseVideo(v)
                                        menuVitesse = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Commandes centrales
                Row(
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    IconButton(onClick = { sauter(-10_000L) }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Outlined.Replay10, contentDescription = "Reculer de 10 secondes", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                    IconButton(
                        onClick = {
                            if (lecteur.playbackState == Player.STATE_ENDED) lecteur.seekTo(0L)
                            if (lecteur.isPlaying) lecteur.pause() else lecteur.play()
                            activiteUtilisateur = System.nanoTime()
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            if (enLecture) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (enLecture) "Pause" else "Lecture",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    IconButton(onClick = { sauter(10_000L) }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Outlined.Forward10, contentDescription = "Avancer de 10 secondes", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }

                // Barre de progression
                Column(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    val affichee = glissement?.toLong() ?: position
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Formats.duree(affichee), color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(12.dp))
                        Slider(
                            value = (glissement ?: position.toFloat()).coerceIn(0f, duree.toFloat().coerceAtLeast(1f)),
                            onValueChange = {
                                glissement = it
                                activiteUtilisateur = System.nanoTime()
                            },
                            onValueChangeFinished = {
                                glissement?.let { lecteur.seekTo(it.toLong()) }
                                glissement = null
                            },
                            valueRange = 0f..duree.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(Formats.duree(duree), color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    
        // Écran tactile verrouillé : tous les appuis sont ignorés, seul le cadenas permet de déverrouiller.
        if (verrouTactile) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { montrerCadenas = true } }
            ) {
                AnimatedVisibility(montrerCadenas, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.Center)) {
                    IconButton(
                        onClick = {
                            verrouTactile = false
                            montrerCadenas = false
                            controles = true
                            activiteUtilisateur = System.nanoTime()
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = "Déverrouiller l'écran tactile", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }
}

/**
 * Barre de niveau verticale : bleue sur la part réglée, blanche sur le reste. Plus on baisse,
 * plus la part blanche grandit. Icône au trait et pourcentage en dessous.
 */
@Composable
private fun BarreNiveau(valeur: Float, luminosite: Boolean, modifier: Modifier = Modifier) {
    val v = valeur.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Icon(
            when {
                luminosite && v < 0.34f -> Icons.Outlined.BrightnessLow
                luminosite && v < 0.67f -> Icons.Outlined.BrightnessMedium
                luminosite -> Icons.Outlined.BrightnessHigh
                v == 0f -> Icons.AutoMirrored.Outlined.VolumeOff
                v < 0.5f -> Icons.AutoMirrored.Outlined.VolumeDown
                else -> Icons.AutoMirrored.Outlined.VolumeUp
            },
            contentDescription = if (luminosite) "Luminosité" else "Volume",
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .width(8.dp)
                .height(150.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
        ) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(v)
                    .background(BLEU_NIVEAU)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("${(v * 100).roundToInt()} %", color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

private val BLEU_NIVEAU = Color(0xFF2F8CFF)
