package com.thousandlabs.rioponeglyph.coffre

import android.content.Context

/**
 * Mémorise, pour chaque dossier, l'endroit de la liste où vous étiez et le dernier élément ouvert
 * (identifiants neutres uniquement, jamais de nom de fichier). Au retour d'une vidéo, d'un chapitre
 * ou d'une image, la liste revient exactement à cet endroit, même après un verrouillage du coffre
 * ou une fermeture de l'application.
 */
object MemoireDefilement {
    private const val PREFS = "defilement"

    data class Position(val index: Int, val decalage: Int)

    private val positions = HashMap<String, Position>()
    private val derniers = HashMap<String, String>()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun position(context: Context, dossier: String): Position = synchronized(this) {
        positions[dossier] ?: prefs(context).getString("p_$dossier", null)?.split(':')?.let { p ->
            Position(p.getOrNull(0)?.toIntOrNull() ?: 0, p.getOrNull(1)?.toIntOrNull() ?: 0)
        }?.also { positions[dossier] = it } ?: Position(0, 0)
    }

    fun enregistrer(context: Context, dossier: String, index: Int, decalage: Int) {
        val p = Position(index.coerceAtLeast(0), decalage.coerceAtLeast(0))
        synchronized(this) {
            if (positions[dossier] == p) return
            positions[dossier] = p
        }
        prefs(context).edit().putString("p_$dossier", "${p.index}:${p.decalage}").apply()
    }

    /** Dernier élément ouvert dans ce dossier (mis à jour aussi par « épisode suivant »). */
    fun dernierOuvert(context: Context, dossier: String): String? = synchronized(this) {
        derniers[dossier] ?: prefs(context).getString("d_$dossier", null)?.also { derniers[dossier] = it }
    }

    fun noterOuvert(context: Context, noeud: Noeud) {
        val dossier = noeud.parent ?: return
        synchronized(this) { derniers[dossier] = noeud.id }
        prefs(context).edit().putString("d_$dossier", noeud.id).apply()
    }

    /** Oubli des dossiers supprimés définitivement. */
    fun oublier(context: Context, ids: Collection<String>) {
        synchronized(this) { ids.forEach { positions.remove(it); derniers.remove(it) } }
        prefs(context).edit().apply { ids.forEach { remove("p_$it"); remove("d_$it") } }.apply()
    }
}
