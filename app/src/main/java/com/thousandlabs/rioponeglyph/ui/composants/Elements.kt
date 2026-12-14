package com.thousandlabs.rioponeglyph.ui.composants

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thousandlabs.rioponeglyph.coffre.Coffre
import com.thousandlabs.rioponeglyph.coffre.FormatChiffre
import com.thousandlabs.rioponeglyph.Session
import com.thousandlabs.rioponeglyph.coffre.Noeud
import com.thousandlabs.rioponeglyph.coffre.TypeNoeud
import com.thousandlabs.rioponeglyph.util.Formats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Miniatures déchiffrées, gardées uniquement en mémoire. */
object CacheMiniatures {
    private val cache = LruCache<String, ImageBitmap>(250)

    init {
        // Aucune miniature déchiffrée ne reste en mémoire une fois le coffre verrouillé.
        Session.surVerrouillage { vider() }
    }

    fun lire(id: String?): ImageBitmap? = id?.let { cache.get(it) }

    fun charger(id: String): ImageBitmap? {
        cache.get(id)?.let { return it }
        val image = runCatching {
            val octets = FormatChiffre.dechiffrerOctets(Coffre.cle(), Coffre.fichierObjet(id))
            BitmapFactory.decodeByteArray(octets, 0, octets.size)?.asImageBitmap()
        }.getOrNull()
        if (image != null) cache.put(id, image)
        return image
    }

    fun vider() = cache.evictAll()
}

fun iconeType(type: TypeNoeud): ImageVector = when (type) {
    TypeNoeud.DOSSIER -> Icons.Outlined.Folder
    TypeNoeud.VIDEO -> Icons.Outlined.Movie
    TypeNoeud.IMAGE -> Icons.Outlined.Image
    TypeNoeud.CHAPITRE -> Icons.AutoMirrored.Outlined.MenuBook
    TypeNoeud.FICHIER -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

fun detailNoeud(n: Noeud): String = when (n.type) {
    TypeNoeud.DOSSIER -> Coffre.nombreEnfants(n.id).let { if (it <= 1) "$it élément" else "$it éléments" }
    TypeNoeud.VIDEO -> listOfNotNull(
        "Vidéo",
        n.duree.takeIf { it > 0 }?.let { Formats.duree(it) },
        Formats.taille(n.taille)
    ).joinToString(" · ")
    TypeNoeud.IMAGE -> "Image · ${n.extension.uppercase()} · ${Formats.taille(n.taille)}"
    TypeNoeud.CHAPITRE -> "Chapitre · ${n.pages.size} pages · ${Formats.taille(n.taille)}"
    TypeNoeud.FICHIER -> "${n.extension.uppercase().ifEmpty { "Fichier" }} · ${Formats.taille(n.taille)}"
}

/** Message à afficher si l'élément ne peut pas encore être ouvert, sinon null. */
fun messageNonOuvrable(n: Noeud): String? = when (n.type) {
    TypeNoeud.FICHIER -> "Ce type de fichier ne s'ouvre pas dans Rio Poneglyph. Vous pouvez l'exporter."
    else -> null
}

@Composable
fun Miniature(noeud: Noeud, taille: Dp = 56.dp) {
    val image by produceState(CacheMiniatures.lire(noeud.miniature), noeud.miniature) {
        val id = noeud.miniature
        if (id != null && value == null) value = withContext(Dispatchers.IO) { CacheMiniatures.charger(id) }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(taille)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        val bitmap = image
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(iconeType(noeud.type), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LigneNoeud(
    noeud: Noeud,
    detail: String,
    modeSelection: Boolean,
    selectionne: Boolean,
    onClic: () -> Unit,
    onClicLong: () -> Unit,
    avancement: Float? = null,
    termine: Boolean = false,
    enEvidence: Boolean = false
) {
    val couleurs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    selectionne -> couleurs.primaryContainer.copy(alpha = 0.35f)
                    enEvidence -> couleurs.secondaryContainer.copy(alpha = 0.28f)
                    else -> couleurs.background
                }
            )
            .combinedClickable(onClick = onClic, onLongClick = onClicLong)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Miniature(noeud)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(noeud.nom, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = couleurs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IndicateurAvancement(avancement, termine, Modifier.padding(top = 4.dp))
        }
        if (modeSelection) {
            Spacer(Modifier.width(10.dp))
            Icon(
                if (selectionne) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selectionne) couleurs.primary else couleurs.outline
            )
        }
    }
}

/** « Terminé » ou barre d'avancement (vidéo commencée, chapitre en cours). */
@Composable
fun IndicateurAvancement(avancement: Float?, termine: Boolean, modifier: Modifier = Modifier) {
    when {
        termine -> Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
            Icon(Icons.Outlined.DoneAll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Terminé", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        avancement != null && avancement > 0f -> LinearProgressIndicator(
            progress = { avancement },
            modifier = modifier
                .fillMaxWidth(0.6f)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
        )
        else -> Unit
    }
}

/** Case de la vue en grille : grande miniature, nom et avancement. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CaseNoeud(
    noeud: Noeud,
    modeSelection: Boolean,
    selectionne: Boolean,
    onClic: () -> Unit,
    onClicLong: () -> Unit,
    avancement: Float? = null,
    termine: Boolean = false,
    enEvidence: Boolean = false
) {
    val couleurs = MaterialTheme.colorScheme
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    selectionne -> couleurs.primaryContainer.copy(alpha = 0.35f)
                    enEvidence -> couleurs.secondaryContainer.copy(alpha = 0.28f)
                    else -> couleurs.background
                }
            )
            .combinedClickable(onClick = onClic, onLongClick = onClicLong)
            .padding(6.dp)
    ) {
        Box {
            Box(Modifier.fillMaxWidth().aspectRatio(if (noeud.type == TypeNoeud.VIDEO) 16f / 10f else 0.75f)) {
                MiniatureRemplie(noeud)
            }
            if (modeSelection) {
                Icon(
                    if (selectionne) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selectionne) couleurs.primary else couleurs.onSurface,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(couleurs.background.copy(alpha = 0.7f))
                )
            }
        }
        Text(
            noeud.nom,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        IndicateurAvancement(avancement, termine, Modifier.padding(top = 3.dp))
    }
}

@Composable
fun MiniatureRemplie(noeud: Noeud) {
    val image by produceState(CacheMiniatures.lire(noeud.miniature), noeud.miniature) {
        val id = noeud.miniature
        if (id != null && value == null) value = withContext(Dispatchers.IO) { CacheMiniatures.charger(id) }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        val bitmap = image
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(iconeType(noeud.type), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
        }
    }
}
