package com.thousandlabs.rioponeglyph.ui.ecrans

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.rioponeglyph.coffre.Coffre
import com.thousandlabs.rioponeglyph.coffre.FormatChiffre
import com.thousandlabs.rioponeglyph.coffre.TypeNoeud
import com.thousandlabs.rioponeglyph.ui.composants.PreferencesTri
import com.thousandlabs.rioponeglyph.ui.composants.trier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface EtatImage {
    data object Chargement : EtatImage
    data class Prete(val image: ImageBitmap) : EtatImage
    data object Erreur : EtatImage
}

/**
 * Visionneuse d'images : déchiffrement en mémoire uniquement.
 * Glisser vers la gauche ou la droite passe à l'image voisine du même dossier, dans l'ordre de tri choisi.
 */
@Composable
fun EcranImage(id: String, onRetour: () -> Unit) {
    val contexte = LocalContext.current
    val images = remember(id) {
        val n = Coffre.noeud(id)
        val freres = Coffre.enfants(n?.parent).filter { it.type == TypeNoeud.IMAGE }
        trier(freres, PreferencesTri.critere(contexte), PreferencesTri.croissant(contexte)).ifEmpty { listOfNotNull(n) }
    }
    if (images.isEmpty()) {
        LaunchedEffect(Unit) { onRetour() }
        return
    }
    val depart = remember(id) { images.indexOfFirst { it.id == id }.coerceAtLeast(0) }
    val etatPager = rememberPagerState(depart) { images.size }
    val zoomees = remember { mutableStateMapOf<Int, Boolean>() }
    var commandes by remember { mutableStateOf(true) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = etatPager,
            beyondViewportPageCount = 1,
            userScrollEnabled = zoomees[etatPager.currentPage] != true,
            key = { images[it].id },
            modifier = Modifier.fillMaxSize()
        ) { i ->
            ImageZoomable(
                id = images[i].id,
                onZoom = { zoomees[i] = it },
                onAppui = { commandes = !commandes }
            )
        }

        if (commandes) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
                    .systemBarsPadding()
                    .padding(4.dp)
            ) {
                IconButton(onClick = onRetour) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour", tint = Color.White)
                }
                val courante = images.getOrNull(etatPager.currentPage)
                Text(
                    courante?.nom.orEmpty(),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (images.size > 1) {
                    Text(
                        "${etatPager.currentPage + 1} / ${images.size}",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

/** Une image : zoom à deux doigts et double appui ; à l'échelle 1, le glissement à un doigt change d'image. */
@Composable
private fun ImageZoomable(id: String, onZoom: (Boolean) -> Unit, onAppui: () -> Unit) {
    val etat by produceState<EtatImage>(EtatImage.Chargement, id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val octets = FormatChiffre.dechiffrerOctets(Coffre.cle(), Coffre.fichierObjet(id))
                val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(octets, 0, octets.size, limites)
                var echantillon = 1
                while (maxOf(limites.outWidth, limites.outHeight) / echantillon > 4096) echantillon *= 2
                val image = BitmapFactory.decodeByteArray(octets, 0, octets.size, BitmapFactory.Options().apply { inSampleSize = echantillon })
                if (image != null) EtatImage.Prete(image.asImageBitmap()) else EtatImage.Erreur
            }.getOrDefault(EtatImage.Erreur)
        }
    }
    var echelle by remember { mutableFloatStateOf(1f) }
    var decalage by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(echelle > 1f) { onZoom(echelle > 1f) }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onAppui() },
                    onDoubleTap = {
                        if (echelle > 1f) { echelle = 1f; decalage = Offset.Zero } else echelle = 2.5f
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val evenement = awaitPointerEvent()
                        val plusieurs = evenement.changes.count { it.pressed } > 1
                        if (plusieurs || echelle > 1f) {
                            echelle = (echelle * evenement.calculateZoom()).coerceIn(1f, 6f)
                            val maxX = (echelle - 1f) * size.width / 2f
                            val maxY = (echelle - 1f) * size.height / 2f
                            decalage = if (echelle == 1f) Offset.Zero else {
                                val d = decalage + evenement.calculatePan()
                                Offset(d.x.coerceIn(-maxX, maxX), d.y.coerceIn(-maxY, maxY))
                            }
                            evenement.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (evenement.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when (val e = etat) {
            EtatImage.Chargement -> CircularProgressIndicator()
            EtatImage.Erreur -> Text("Impossible d'afficher cette image.", color = Color.White)
            is EtatImage.Prete -> Image(
                e.image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = echelle, scaleY = echelle, translationX = decalage.x, translationY = decalage.y)
            )
        }
    }
}
