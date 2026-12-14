package com.thousandlabs.rioponeglyph.coffre

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf

/**
 * Suivi de lecture et dossiers épinglés. Seuls des identifiants neutres sont enregistrés,
 * jamais un nom ni un contenu : rien n'est lisible sans le coffre.
 */
object Historique {

    private const val PREFS = "historique"
    private const val VU = "vu:"
    private const val OUVERT = "ouvert:"
    private const val EPINGLE = "epingle:"

    /** Change à chaque modification : l'interface s'en sert pour se rafraîchir. */
    val version = mutableIntStateOf(0)

    private fun prefs(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun changer(c: Context, bloc: SharedPreferences.Editor.() -> Unit) {
        prefs(c).edit().apply(bloc).apply()
        version.intValue++
    }

    // ---------------------------------------------------------------- Lecture

    fun marquerOuvert(c: Context, id: String) = changer(c) { putLong(OUVERT + id, System.currentTimeMillis()) }

    fun marquerVu(c: Context, id: String, vu: Boolean) {
        if (estVu(c, id) == vu) return
        changer(c) { if (vu) putBoolean(VU + id, true) else remove(VU + id) }
    }

    fun estVu(c: Context, id: String): Boolean = prefs(c).getBoolean(VU + id, false)

    /** Avancement de 0 à 1 (null si jamais commencé) : position de la vidéo ou page du chapitre. */
    fun avancement(c: Context, n: Noeud): Float? = when (n.type) {
        TypeNoeud.VIDEO -> {
            val p = Positions.lire(c, n.id)
            if (p <= 0L || n.duree <= 0L) null else (p.toFloat() / n.duree).coerceIn(0f, 1f)
        }
        TypeNoeud.CHAPITRE -> {
            if (!prefs(c).contains(OUVERT + n.id) || n.pages.isEmpty()) null
            else ((Positions.lire(c, "pages:${n.id}") + 1).toFloat() / n.pages.size).coerceIn(0f, 1f)
        }
        else -> null
    }

    /** Éléments commencés et non terminés, du plus récent au plus ancien. */
    fun aReprendre(c: Context, limite: Int = 6): List<Noeud> {
        val p = prefs(c)
        return p.all.keys
            .filter { it.startsWith(OUVERT) }
            .map { it.removePrefix(OUVERT) to p.getLong(it, 0L) }
            .sortedByDescending { it.second }
            .mapNotNull { (id, _) -> Coffre.noeud(id) }
            .filter { (it.type == TypeNoeud.VIDEO || it.type == TypeNoeud.CHAPITRE) && !Coffre.estDansCorbeille(it.id) && !estVu(c, it.id) }
            .take(limite)
    }

    fun retirerDeReprendre(c: Context, id: String) = changer(c) { remove(OUVERT + id) }

    // ---------------------------------------------------------------- Épingles

    fun estEpingle(c: Context, id: String): Boolean = prefs(c).getBoolean(EPINGLE + id, false)

    fun epingler(c: Context, id: String, oui: Boolean) = changer(c) { if (oui) putBoolean(EPINGLE + id, true) else remove(EPINGLE + id) }

    fun epingles(c: Context): List<Noeud> {
        val p = prefs(c)
        return p.all.keys
            .filter { it.startsWith(EPINGLE) }
            .mapNotNull { Coffre.noeud(it.removePrefix(EPINGLE)) }
            .filter { it.estDossier && !Coffre.estDansCorbeille(it.id) }
            .sortedWith(compareBy(TriNaturel) { it.nom })
    }

    /** Oubli des éléments supprimés définitivement. */
    fun oublier(c: Context, ids: Collection<String>) {
        if (ids.isEmpty()) return
        changer(c) { ids.forEach { remove(VU + it); remove(OUVERT + it); remove(EPINGLE + it) } }
        val pos = c.applicationContext.getSharedPreferences("positions", Context.MODE_PRIVATE)
        pos.edit().apply { ids.forEach { remove(it); remove("pages:$it") } }.apply()
        MemoireDefilement.oublier(c.applicationContext, ids)
    }
}
