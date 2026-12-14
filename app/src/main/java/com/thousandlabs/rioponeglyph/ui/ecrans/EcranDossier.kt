package com.thousandlabs.rioponeglyph.ui.ecrans

import android.net.Uri
import androidx.activity.compose.BackHandler
import com.thousandlabs.rioponeglyph.Reglages
import com.thousandlabs.rioponeglyph.coffre.EnvoiWillOfD
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import com.thousandlabs.rioponeglyph.coffre.MemoireDefilement
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as itemsGrille
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.rioponeglyph.Session
import com.thousandlabs.rioponeglyph.coffre.Coffre
import com.thousandlabs.rioponeglyph.coffre.Exportation
import com.thousandlabs.rioponeglyph.coffre.Historique
import com.thousandlabs.rioponeglyph.coffre.Noeud
import com.thousandlabs.rioponeglyph.coffre.Operations
import com.thousandlabs.rioponeglyph.ui.composants.CaseNoeud
import com.thousandlabs.rioponeglyph.ui.composants.CritereTri
import com.thousandlabs.rioponeglyph.ui.composants.DialogueConfirmation
import com.thousandlabs.rioponeglyph.ui.composants.DialogueDestination
import com.thousandlabs.rioponeglyph.ui.composants.DialogueNom
import com.thousandlabs.rioponeglyph.ui.composants.LigneNoeud
import com.thousandlabs.rioponeglyph.ui.composants.PreferencesTri
import com.thousandlabs.rioponeglyph.ui.composants.detailNoeud
import com.thousandlabs.rioponeglyph.ui.composants.messageNonOuvrable
import com.thousandlabs.rioponeglyph.ui.composants.rememberImporteurs
import com.thousandlabs.rioponeglyph.ui.composants.trier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Transfert { DEPLACER, COPIER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranDossier(id: String, onRetour: () -> Unit, onOuvrir: (Noeud) -> Unit, onPlus: () -> Unit, onWillOfD: () -> Unit = {}) {
    val contexte = LocalContext.current
    val portee = rememberCoroutineScope()
    val messages = remember { SnackbarHostState() }
    val version by Coffre.version.collectAsState()
    val dossier = remember(version, id) { Coffre.noeud(id) }
    if (dossier == null) {
        LaunchedEffect(Unit) { onRetour() }
        return
    }

    var critere by remember { mutableStateOf(PreferencesTri.critere(contexte)) }
    var croissant by remember { mutableStateOf(PreferencesTri.croissant(contexte)) }
    var recherche by remember { mutableStateOf<String?>(null) }
    val selection = remember(id) { mutableStateListOf<String>() }
    val elements = remember(version, id, critere, croissant, recherche) {
        val tous = trier(Coffre.enfants(id), critere, croissant)
        val r = recherche?.trim().orEmpty().lowercase()
        if (r.isEmpty()) tous else tous.filter { it.nomComplet.lowercase().contains(r) }
    }
    val chemin = remember(version, id) { Coffre.chemin(id).dropLast(1).joinToString(" / ") { it.nom } }
    val estCorbeille = id == Coffre.ID_CORBEILLE
    var grille by remember { mutableStateOf(PreferencesTri.grille(contexte)) }
    // Position dans la liste : retrouvée au retour d'une vidéo, d'un chapitre, d'une image ou d'un sous-dossier.
    val depart = remember(id) { MemoireDefilement.position(contexte, id) }
    val etatListe = rememberLazyListState(depart.index, depart.decalage)
    val etatGrille = rememberLazyGridState(depart.index, depart.decalage)
    val dernierOuvert = remember(id) { MemoireDefilement.dernierOuvert(contexte, id) }
    LaunchedEffect(id, grille) {
        snapshotFlow {
            if (grille) etatGrille.firstVisibleItemIndex to etatGrille.firstVisibleItemScrollOffset
            else etatListe.firstVisibleItemIndex to etatListe.firstVisibleItemScrollOffset
        }.collect { (i, d) -> if (recherche.isNullOrBlank()) MemoireDefilement.enregistrer(contexte, id, i, d) }
    }
    val versionHistorique = Historique.version.intValue
    var epingle by remember(id, versionHistorique) { mutableStateOf(Historique.estEpingle(contexte, id)) }
    var confirmerVider by remember { mutableStateOf(false) }

    fun detail(n: Noeud): String =
        if (estCorbeille && n.supprimeLe > 0L) {
            val jours = ((n.supprimeLe + Coffre.DUREE_CORBEILLE_MS - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
            "Effacé définitivement dans $jours jour(s) · ${detailNoeud(n)}"
        } else detailNoeud(n)

    var menuTri by remember { mutableStateOf(false) }
    var menuImport by remember { mutableStateOf(false) }
    var nouveauDossier by remember { mutableStateOf(false) }
    var aRenommer by remember { mutableStateOf<Noeud?>(null) }
    var transfert by remember { mutableStateOf<Transfert?>(null) }
    var confirmerSuppression by remember { mutableStateOf(false) }
    var choixSortie by remember { mutableStateOf(false) }
    var idsExport by remember { mutableStateOf(emptyList<String>()) }
    var retirerExport by remember { mutableStateOf(false) }
    // Retéléchargement avec Will of D : demandes préparées, en attente de confirmation.
    var envoi by remember { mutableStateOf<List<EnvoiWillOfD.Demande>?>(null) }
    var preparationEnvoi by remember { mutableStateOf(false) }
    val envoyerWillOfD = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) {
            selection.clear()
        } else {
            portee.launch { messages.showSnackbar("Will of D n'a pas accepté la demande. Mettez Will of D à jour (version 1.8.0 ou plus).") }
        }
    }
    val eligiblesEnvoi = remember(version, selection.toList()) {
        if (selection.isEmpty()) 0 else EnvoiWillOfD.eligibles(selection.toList()).size
    }

    // Retire de la sélection ce qui n'existe plus.
    LaunchedEffect(version) { selection.retainAll { Coffre.noeud(it) != null } }

    val importeurs = rememberImporteurs(contexte) { id }
    val choixExport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        Session.reprendreVerrouAuto()
        if (uri != null) {
            if (Exportation.exporter(contexte.applicationContext, idsExport, uri, retirerExport)) selection.clear()
        }
    }

    fun signaler(texte: String) {
        portee.launch { messages.showSnackbar(texte) }
    }

    fun executer(action: () -> Unit, message: String? = null) {
        portee.launch {
            val r = withContext(Dispatchers.IO) { runCatching { action() } }
            r.onSuccess { message?.let { signaler(it) } }
                .onFailure { signaler(it.message ?: "Opération impossible") }
        }
    }

    BackHandler(enabled = selection.isNotEmpty() || recherche != null) {
        if (selection.isNotEmpty()) selection.clear() else recherche = null
    }

    val modeSelection = selection.isNotEmpty()

    Scaffold(
        snackbarHost = { SnackbarHost(messages) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (modeSelection) {
                        IconButton(onClick = { selection.clear() }) { Icon(Icons.Outlined.Close, contentDescription = "Annuler la sélection") }
                    } else {
                        IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") }
                    }
                },
                title = {
                    if (modeSelection) {
                        Text("${selection.size} sélectionné(s)")
                    } else {
                        Column {
                            Text(dossier.nom, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (chemin.isNotEmpty()) {
                                Text(
                                    chemin,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (modeSelection) {
                        IconButton(onClick = {
                            selection.clear(); selection.addAll(elements.map { it.id })
                        }) { Icon(Icons.Outlined.SelectAll, contentDescription = "Tout sélectionner") }
                        if (estCorbeille) {
                            IconButton(onClick = {
                                val ids = selection.toList()
                                selection.clear()
                                executer({ Coffre.restaurer(ids) }, "Restauré")
                            }) { Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restaurer") }
                        }
                        if (selection.size == 1 && !estCorbeille) {
                            IconButton(onClick = { aRenommer = Coffre.noeud(selection.first()) }) {
                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Renommer")
                            }
                        }
                        if (!estCorbeille) {
                            IconButton(onClick = { transfert = Transfert.DEPLACER }) {
                                Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = "Déplacer")
                            }
                            IconButton(onClick = { transfert = Transfert.COPIER }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copier")
                            }
                        }
                        IconButton(onClick = { choixSortie = true }) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = "Exporter")
                        }
                        IconButton(onClick = { confirmerSuppression = true }) {
                            Icon(
                                if (estCorbeille) Icons.Outlined.DeleteForever else Icons.Outlined.Delete,
                                contentDescription = if (estCorbeille) "Supprimer définitivement" else "Mettre à la corbeille"
                            )
                        }
                    } else {
                        IconButton(onClick = { recherche = if (recherche == null) "" else null }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Rechercher")
                        }
                        IconButton(onClick = { grille = !grille; PreferencesTri.enregistrerGrille(contexte, grille) }) {
                            Icon(
                                if (grille) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                contentDescription = if (grille) "Affichage en liste" else "Affichage en grille"
                            )
                        }
                        Box {
                            IconButton(onClick = { menuTri = true }) { Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Trier") }
                            DropdownMenu(expanded = menuTri, onDismissRequest = { menuTri = false }) {
                                CritereTri.entries.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text((if (c == critere) "• " else "") + c.libelle) },
                                        onClick = {
                                            critere = c
                                            PreferencesTri.enregistrer(contexte, critere, croissant)
                                            menuTri = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(if (croissant) "Ordre : croissant" else "Ordre : décroissant") },
                                    onClick = {
                                        croissant = !croissant
                                        PreferencesTri.enregistrer(contexte, critere, croissant)
                                        menuTri = false
                                    }
                                )
                            }
                        }
                        if (estCorbeille) {
                            if (elements.isNotEmpty()) {
                                IconButton(onClick = { confirmerVider = true }) {
                                    Icon(Icons.Outlined.DeleteForever, contentDescription = "Vider la corbeille")
                                }
                            }
                        } else {
                            IconButton(onClick = {
                                epingle = !epingle
                                Historique.epingler(contexte, id, epingle)
                                signaler(if (epingle) "Épinglé sur l'accueil" else "Retiré de l'accueil")
                            }) {
                                Icon(
                                    Icons.Outlined.PushPin,
                                    contentDescription = if (epingle) "Retirer de l'accueil" else "Épingler sur l'accueil",
                                    tint = if (epingle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { nouveauDossier = true }) {
                                Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Nouveau sous-dossier")
                            }
                        }
                        IconButton(onClick = onPlus) { Icon(Icons.Outlined.Settings, contentDescription = "Réglages et outils") }
                    }
                }
            )
        },
        floatingActionButton = {
            if (modeSelection && !estCorbeille && Reglages.retelechargement && eligiblesEnvoi > 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (preparationEnvoi) return@ExtendedFloatingActionButton
                        if (!EnvoiWillOfD.disponible(contexte)) {
                            signaler("Will of D n'est pas installée, ou ne porte pas la signature officielle de Thousand Labs.")
                            return@ExtendedFloatingActionButton
                        }
                        preparationEnvoi = true
                        val ids = selection.toList()
                        portee.launch {
                            val l = withContext(Dispatchers.IO) { runCatching { EnvoiWillOfD.preparer(ids) }.getOrDefault(emptyList()) }
                            preparationEnvoi = false
                            if (l.isEmpty()) signaler("Choisissez des vidéos ou des chapitres.") else envoi = l
                        }
                    },
                    icon = { Icon(Icons.Outlined.TravelExplore, contentDescription = null) },
                    text = { Text(if (preparationEnvoi) "Lecture des informations…" else "Retélécharger ($eligiblesEnvoi)") }
                )
            }
            if (!modeSelection && !estCorbeille) {
                Box {
                    ExtendedFloatingActionButton(
                        onClick = { if (!Operations.enCours) menuImport = true else signaler("Une opération est déjà en cours.") },
                        icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        text = { Text("Importer") }
                    )
                    DropdownMenu(expanded = menuImport, onDismissRequest = { menuImport = false }) {
                        DropdownMenuItem(
                            text = { Text("Fichiers (vidéos, images…)") },
                            onClick = { menuImport = false; importeurs.fichiers() }
                        )
                        DropdownMenuItem(
                            text = { Text("Dossier de pages (chapitre)") },
                            onClick = { menuImport = false; importeurs.dossier() }
                        )
                        if (Reglages.willOfD) {
                            DropdownMenuItem(
                                text = { Text("Depuis Will of D, dans ce dossier") },
                                onClick = { menuImport = false; onWillOfD() }
                            )
                        }
                    }
                }
            }
        }
    ) { marges ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(marges)
        ) {
            if (recherche != null) {
                OutlinedTextField(
                    value = recherche.orEmpty(),
                    onValueChange = { recherche = it },
                    singleLine = true,
                    placeholder = { Text("Rechercher dans ce dossier") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (elements.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Icon(
                        Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        when {
                            !recherche.isNullOrBlank() -> "Aucun résultat"
                            estCorbeille -> "La corbeille est vide"
                            else -> "Ce dossier est vide"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (recherche.isNullOrBlank()) {
                        Text(
                            if (estCorbeille) "Les éléments supprimés y restent 30 jours avant d'être effacés définitivement."
                            else "Appuyez sur Importer pour y déplacer des fichiers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                fun clic(n: Noeud) {
                    val choisi = n.id in selection
                    when {
                        modeSelection -> if (choisi) selection.remove(n.id) else selection.add(n.id)
                        else -> messageNonOuvrable(n)?.let { signaler(it) } ?: onOuvrir(n)
                    }
                }
                // Le dernier élément ouvert (par exemple le dernier épisode regardé) reste visible au retour.
                LaunchedEffect(id, grille, dernierOuvert) {
                    val i = elements.indexOfFirst { it.id == dernierOuvert }
                    if (i < 0 || !recherche.isNullOrBlank()) return@LaunchedEffect
                    // attendre que la liste soit affichée à sa position mémorisée
                    snapshotFlow { if (grille) etatGrille.layoutInfo.totalItemsCount else etatListe.layoutInfo.totalItemsCount }.first { it > 0 }
                    val visibles = if (grille) etatGrille.layoutInfo.visibleItemsInfo.map { it.index } else etatListe.layoutInfo.visibleItemsInfo.map { it.index }
                    val entierementVisible = visibles.size > 2 && i in visibles.drop(1).dropLast(1)
                    if (!entierementVisible) {
                        if (grille) etatGrille.scrollToItem((i - 3).coerceAtLeast(0)) else etatListe.scrollToItem((i - 2).coerceAtLeast(0))
                    }
                }
                if (grille) {
                    LazyVerticalGrid(
                        state = etatGrille,
                        columns = GridCells.Adaptive(112.dp),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 96.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsGrille(elements, key = { it.id }) { n ->
                            CaseNoeud(
                                noeud = n,
                                enEvidence = n.id == dernierOuvert,
                                modeSelection = modeSelection,
                                selectionne = n.id in selection,
                                onClic = { clic(n) },
                                onClicLong = { if (n.id !in selection) selection.add(n.id) },
                                avancement = remember(n.id, versionHistorique) { Historique.avancement(contexte, n) },
                                termine = remember(n.id, versionHistorique) { Historique.estVu(contexte, n.id) }
                            )
                        }
                    }
                } else {
                    LazyColumn(state = etatListe, contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.fillMaxSize()) {
                        items(elements, key = { it.id }) { n ->
                            LigneNoeud(
                                noeud = n,
                                enEvidence = n.id == dernierOuvert,
                                detail = detail(n),
                                modeSelection = modeSelection,
                                selectionne = n.id in selection,
                                onClic = { clic(n) },
                                onClicLong = { if (n.id !in selection) selection.add(n.id) },
                                avancement = remember(n.id, versionHistorique) { Historique.avancement(contexte, n) },
                                termine = remember(n.id, versionHistorique) { Historique.estVu(contexte, n.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (nouveauDossier) {
        DialogueNom("Nouveau sous-dossier", "", "Créer", onValider = { nom ->
            nouveauDossier = false
            executer({ Coffre.creerDossier(id, nom) })
        }, onAnnuler = { nouveauDossier = false })
    }

    aRenommer?.let { n ->
        DialogueNom("Renommer", n.nom, "Renommer", onValider = { nom ->
            aRenommer = null
            executer({ Coffre.renommer(n.id, nom) }, "Renommé")
            selection.clear()
        }, onAnnuler = { aRenommer = null })
    }

    transfert?.let { t ->
        val ids = selection.toList()
        DialogueDestination(
            titre = if (t == Transfert.DEPLACER) "Déplacer vers" else "Copier vers",
            exclus = if (t == Transfert.DEPLACER) ids.toSet() else emptySet(),
            onChoisir = { destination ->
                transfert = null
                if (t == Transfert.DEPLACER) {
                    executer({
                        val n = Coffre.deplacer(ids, destination)
                        if (n == 0) throw IllegalStateException("Aucun élément n'a pu être déplacé à cet endroit")
                    }, "Déplacement effectué")
                    selection.clear()
                } else {
                    val lance = Operations.lancer("Copie") { suivi ->
                        val total = ids.sumOf { i -> Coffre.avecDescendants(i).sumOf { it.taille } }.coerceAtLeast(1L)
                        val n = Coffre.copier(ids, destination) { o -> suivi.maj("Copie en cours…", o.toFloat() / total) }
                        com.thousandlabs.rioponeglyph.coffre.EtatOperation("Copie", bilan = "$n élément(s) copié(s).")
                    }
                    if (lance) selection.clear() else signaler("Une opération est déjà en cours.")
                }
            },
            onAnnuler = { transfert = null }
        )
    }

    if (confirmerSuppression) {
        if (estCorbeille) {
            DialogueConfirmation(
                titre = "Supprimer définitivement",
                texte = "Effacer définitivement ${selection.size} élément(s) et tout leur contenu ? Cette action est irréversible.",
                bouton = "Supprimer",
                onConfirmer = {
                    confirmerSuppression = false
                    val ids = selection.toList()
                    selection.clear()
                    executer({ Coffre.supprimer(ids) }, "Suppression définitive effectuée")
                },
                onAnnuler = { confirmerSuppression = false }
            )
        } else {
            DialogueConfirmation(
                titre = "Mettre à la corbeille",
                texte = "Mettre ${selection.size} élément(s) à la corbeille ? Ils restent récupérables pendant 30 jours " +
                    "(Corbeille, en bas de l'accueil), puis sont effacés définitivement.",
                bouton = "Mettre à la corbeille",
                onConfirmer = {
                    confirmerSuppression = false
                    val ids = selection.toList()
                    selection.clear()
                    executer({ Coffre.mettreALaCorbeille(ids) }, "Mis à la corbeille")
                },
                onAnnuler = { confirmerSuppression = false }
            )
        }
    }

    if (confirmerVider) {
        DialogueConfirmation(
            titre = "Vider la corbeille",
            texte = "Effacer définitivement les ${elements.size} élément(s) de la corbeille ? Cette action est irréversible.",
            bouton = "Vider",
            onConfirmer = {
                confirmerVider = false
                executer({ Coffre.viderCorbeille() }, "Corbeille vidée")
            },
            onAnnuler = { confirmerVider = false }
        )
    }

    if (choixSortie) {
        AlertDialog(
            onDismissRequest = { choixSortie = false },
            title = { Text("Exporter hors du coffre") },
            text = {
                Text(
                    "Copier : les fichiers restent aussi dans le coffre.\n\n" +
                        "Sortir : les fichiers sont retirés du coffre, uniquement après vérification de la copie.\n\n" +
                        "Vous allez ensuite choisir le dossier de destination sur le téléphone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    choixSortie = false
                    idsExport = selection.toList(); retirerExport = true
                    Session.suspendreVerrouAuto()
                    try { choixExport.launch(null) } catch (e: Exception) { Session.reprendreVerrouAuto() }
                }) { Text("Sortir") }
            },
            dismissButton = {
                TextButton(onClick = {
                    choixSortie = false
                    idsExport = selection.toList(); retirerExport = false
                    Session.suspendreVerrouAuto()
                    try { choixExport.launch(null) } catch (e: Exception) { Session.reprendreVerrouAuto() }
                }) { Text("Copier") }
            }
        )
    }

    envoi?.let { liste ->
        val recherches = remember(liste) { mutableStateListOf(*liste.map { it.recherche }.toTypedArray()) }
        AlertDialog(
            onDismissRequest = { envoi = null },
            title = { Text("Retélécharger avec Will of D") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "Will of D ouvre un onglet par élément. Relancez le téléchargement dans la qualité voulue : " +
                            "la nouvelle version remplace l'ancienne ici (l'ancienne part à la corbeille). Seules les adresses " +
                            "et les recherches ci-dessous sont transmises, aucun fichier du coffre.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    liste.forEachIndexed { i, d ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(d.noeud.nom, style = MaterialTheme.typography.titleSmall)
                            if (d.source.isNotBlank()) {
                                Text(
                                    "Page d'origine : " + (runCatching { Uri.parse(d.source).host }.getOrNull() ?: d.source),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                OutlinedTextField(
                                    value = recherches[i],
                                    onValueChange = { recherches[i] = it.take(200) },
                                    label = { Text("Recherche") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                d.indices.forEach { indice ->
                                    Text(indice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val l = liste
                    envoi = null
                    try {
                        envoyerWillOfD.launch(EnvoiWillOfD.intent(l, recherches.toList()))
                    } catch (e: Exception) {
                        signaler("Will of D n'a pas pu être ouverte. Mettez Will of D à jour (version 1.8.0 ou plus).")
                    }
                }) { Text("Ouvrir dans Will of D") }
            },
            dismissButton = { TextButton(onClick = { envoi = null }) { Text("Annuler") } }
        )
    }
}
