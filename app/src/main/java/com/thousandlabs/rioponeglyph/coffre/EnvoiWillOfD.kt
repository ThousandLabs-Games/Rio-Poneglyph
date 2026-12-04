package com.thousandlabs.rioponeglyph.coffre

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import com.thousandlabs.rioponeglyph.Reglages
import org.json.JSONArray
import org.json.JSONObject
import java.io.RandomAccessFile
import javax.crypto.Cipher

/**
 * Retéléchargement avec Will of D.
 *
 * Rio Poneglyph n'envoie aucun fichier ni aucune donnée du coffre : seulement, pour chaque élément choisi,
 * sa page d'origine (quand Will of D l'a transmise) ou un texte de recherche construit à partir de ses
 * informations (titre intégré à la vidéo, dossier, numéro, durée…). Will of D ouvre alors un onglet par élément,
 * et le nouveau téléchargement remplace l'ancien dans le coffre.
 */
object EnvoiWillOfD {

    private const val PAQUET = ReceptionWillOfD.PAQUET
    private const val ACTIVITE = "com.thousandlabs.willofd.ActiviteRetelechargement"
    private const val ACTION = "com.thousandlabs.willofd.action.RETELECHARGER"
    const val MAX = 30

    /** Un élément à retrouver : [recherche] est modifiable avant l'envoi ; [indices] montre ce qui a servi. */
    data class Demande(
        val noeud: Noeud,
        val serie: String,
        val source: String,
        val recherche: String,
        val indices: List<String>
    )

    /** Will of D est installée et porte la signature officielle de Thousand Labs. */
    fun disponible(context: Context): Boolean {
        val pm = context.packageManager
        if (runCatching { pm.getPackageInfo(PAQUET, 0) }.isFailure) return false
        return runCatching { pm.checkSignatures(context.packageName, PAQUET) == PackageManager.SIGNATURE_MATCH }.getOrDefault(false)
    }

    /** Vidéos et chapitres choisis (ceux des dossiers sélectionnés compris), au plus [MAX]. */
    fun eligibles(ids: Collection<String>): List<Noeud> =
        ids.flatMap { Coffre.avecDescendants(it) }
            .filter { (it.type == TypeNoeud.VIDEO || it.type == TypeNoeud.CHAPITRE) && !Coffre.estDansCorbeille(it.id) }
            .distinctBy { it.id }
            .take(MAX)

    /** Prépare les demandes (lecture des informations intégrées aux vidéos : à appeler hors du fil principal). */
    fun preparer(ids: Collection<String>): List<Demande> = eligibles(ids).map { n ->
        val parent = n.parent?.let { Coffre.noeud(it) }
        val serie = parent?.takeIf { !it.systeme && it.id != Coffre.ID_CORBEILLE }?.nom.orEmpty()
        val indices = ArrayList<String>()
        val infos = if (n.type == TypeNoeud.VIDEO && Reglages.infosVideoRecherche) lireInfos(n) else Infos()
        infos.titre?.let { indices.add("Titre intégré à la vidéo : $it") }
        infos.artiste?.let { indices.add("Auteur ou chaîne : $it") }
        infos.album?.let { indices.add("Album ou série : $it") }
        infos.date?.let { indices.add("Date : $it") }
        if (infos.largeur > 0) indices.add("Résolution actuelle : ${infos.largeur} × ${infos.hauteur}")
        val duree = if (n.duree > 0) n.duree else infos.duree
        if (duree > 0) indices.add("Durée : ${formaterDuree(duree)}")
        if (serie.isNotBlank()) indices.add("Dossier : $serie")
        if (n.numero >= 0) indices.add((if (n.type == TypeNoeud.CHAPITRE) "Chapitre " else "Épisode ") + formaterNumero(n.numero))
        Demande(n, serie, n.source, construireRecherche(n, serie, infos), indices)
    }

    /** Demande prête à être envoyée à Will of D (application précise, réponse attendue pour le contrôle de l'appelant). */
    fun intent(demandes: List<Demande>, recherches: List<String>): Intent {
        val a = JSONArray()
        demandes.forEachIndexed { i, d ->
            val n = d.noeud
            a.put(
                JSONObject()
                    .put("type", if (n.type == TypeNoeud.CHAPITRE) "pages" else "video")
                    .put("cle", n.cle.ifBlank { "rio:" + n.id })
                    .put("titre", n.nom)
                    .put("serie", d.serie)
                    .put("numero", n.numero)
                    .put("source", d.source)
                    .put("recherche", recherches.getOrNull(i)?.trim().orEmpty().ifBlank { d.recherche })
            )
        }
        return Intent(ACTION)
            .setComponent(ComponentName(PAQUET, ACTIVITE))
            .putExtra("demandes", a.toString())
    }

    // ------------------------------------------------------------------ Recherche

    private val BRUIT = Regex(
        "(?i)\\b(2160p|1080p|720p|480p|360p|4k|uhd|fhd|hd|x26[45]|h\\.?26[45]|hevc|avc|aac|ac3|web[- ]?dl|web[- ]?rip|webrip|" +
            "bluray|blu[- ]?ray|bdrip|brrip|hdtv|10bit|8bit|multi|vostfr|vf|vost|subbed|dubbed|mp4|mkv|ts)\\b"
    )
    private val GENERIQUE = Regex("(?i)^(video|vidéo|untitled|sans titre|movie|clip|media|vid[_ -]?\\d+|img[_ -]?\\d+|\\d+|[a-f0-9]{16,})$")

    /** Nettoie un nom : extension, crochets techniques, séparateurs, mentions de qualité. */
    private fun nettoyer(t: String): String =
        t.replace(Regex("\\.(mp4|mkv|ts|webm|avi|mov|m4v)$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[[^\\]]*\\]|\\([^)]*(?:p|bit|x26|hevc)[^)]*\\)", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("[._]+"), " ")
            .replace(BRUIT, " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim(' ', '-', '–', '|')

    private fun utile(t: String?): String? = t?.let { nettoyer(it) }?.takeIf { it.length >= 3 && !GENERIQUE.matches(it) }

    private fun contient(a: String, b: String) = a.lowercase().contains(b.lowercase())

    private fun construireRecherche(n: Noeud, serie: String, infos: Infos): String {
        val morceaux = ArrayList<String>()
        fun ajouter(t: String?) {
            val u = utile(t) ?: return
            if (morceaux.none { contient(it, u) }) morceaux.add(u)
        }
        // Le titre intégré au fichier est souvent bien plus précis que le nom affiché.
        ajouter(infos.titre)
        ajouter(infos.album)
        ajouter(serie)
        ajouter(n.nom)
        if (infos.titre != null) ajouter(infos.artiste)
        val texte = morceaux.joinToString(" ")
        val num = if (n.numero >= 0) formaterNumero(n.numero) else null
        val suffixe = when {
            num != null && !Regex("(?<!\\d)" + Regex.escape(num) + "(?!\\d)").containsMatchIn(texte) ->
                if (n.type == TypeNoeud.CHAPITRE) " chapitre $num" else " épisode $num"
            else -> ""
        }
        val genre = if (n.type == TypeNoeud.CHAPITRE && !contient(texte, "scan") && !contient(texte, "chap")) " scan" else ""
        return (texte + suffixe + genre).ifBlank { n.nom }.take(200)
    }

    private fun formaterNumero(n: Double): String = if (n == Math.floor(n)) n.toLong().toString() else n.toString()

    private fun formaterDuree(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "%d h %02d min".format(s / 3600, (s % 3600) / 60) else "%d min %02d s".format(s / 60, s % 60)
    }

    // ------------------------------------------------------------------ Informations intégrées à la vidéo

    private class Infos(
        val titre: String? = null,
        val artiste: String? = null,
        val album: String? = null,
        val date: String? = null,
        val largeur: Int = 0,
        val hauteur: Int = 0,
        val duree: Long = 0L
    )

    /**
     * Lit les informations intégrées à la vidéo directement dans le fichier chiffré : seuls les passages
     * nécessaires sont déchiffrés, en mémoire, rien n'est écrit en clair.
     */
    private fun lireInfos(n: Noeud): Infos = runCatching {
        val source = SourceDechiffree(Coffre.fichierObjet(n.id), Coffre.cle())
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(source)
            fun m(k: Int) = r.extractMetadata(k)?.trim()?.takeIf { it.isNotEmpty() }?.take(160)
            Infos(
                titre = m(MediaMetadataRetriever.METADATA_KEY_TITLE),
                artiste = m(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: m(MediaMetadataRetriever.METADATA_KEY_AUTHOR),
                album = m(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                date = m(MediaMetadataRetriever.METADATA_KEY_DATE)?.takeUnless { it.startsWith("1904") || it.startsWith("1970") },
                largeur = m(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                hauteur = m(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
                duree = m(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            )
        } finally {
            r.release()
            source.close()
        }
    }.getOrDefault(Infos())

    /** Lecture à la demande d'un fichier du coffre (AES-CTR : chaque passage se déchiffre indépendamment). */
    private class SourceDechiffree(fichier: java.io.File, private val cle: ByteArray) : MediaDataSource() {
        private val raf = RandomAccessFile(fichier, "r")
        private val nonce = FormatChiffre.lireNonce(raf)
        private val taille = raf.length() - FormatChiffre.TAILLE_ENTETE

        @Synchronized
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (position >= taille || size <= 0) return -1
            val n = minOf(size.toLong(), taille - position).toInt()
            val chiffre = ByteArray(n)
            raf.seek(FormatChiffre.TAILLE_ENTETE + position)
            raf.readFully(chiffre)
            val clair = FormatChiffre.chiffreur(cle, nonce, position, Cipher.DECRYPT_MODE).update(chiffre) ?: return -1
            System.arraycopy(clair, 0, buffer, offset, clair.size)
            return clair.size
        }

        override fun getSize(): Long = taille

        override fun close() = raf.close()
    }
}
