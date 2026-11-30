package com.thousandlabs.rioponeglyph

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/** État de la session en mémoire uniquement : rien n'est conservé après fermeture. */
object Session {

    private val _deverrouille = MutableStateFlow(false)
    val deverrouille: StateFlow<Boolean> = _deverrouille.asStateFlow()

    @Volatile
    var introJouee: Boolean = false

    /**
     * Durée maximale pendant laquelle un sélecteur système (choix de fichiers, de dossier,
     * confirmation de suppression) peut garder le coffre ouvert en arrière-plan.
     */
    private const val LIMITE_SUSPENSION_MS = 5 * 60_000L

    /** Permet de suspendre le verrouillage automatique (sélecteur de fichiers système, etc.). */
    private val suspensions = AtomicInteger(0)

    /** Actions exécutées à chaque verrouillage (vidage des images déchiffrées gardées en mémoire). */
    private val auVerrouillage = CopyOnWriteArrayList<() -> Unit>()

    fun surVerrouillage(action: () -> Unit) {
        auVerrouillage.add(action)
    }

    fun deverrouiller() {
        _deverrouille.value = true
    }

    fun verrouiller() {
        arrierePlanDepuis = 0L
        _deverrouille.value = false
        auVerrouillage.forEach { runCatching { it() } }
    }

    fun suspendreVerrouAuto() {
        suspensions.incrementAndGet()
    }

    fun reprendreVerrouAuto() {
        suspensions.updateAndGet { if (it > 0) it - 1 else 0 }
    }

    /** Moment du passage en arrière-plan (0 si aucun verrouillage différé n'est en attente). */
    @Volatile
    private var arrierePlanDepuis = 0L

    /** Vrai si le passage en arrière-plan a eu lieu pendant un sélecteur système. */
    @Volatile
    private var departPendantSuspension = false

    fun surPassageArrierePlan() {
        if (!Reglages.verrouArrierePlan) return
        val suspendu = suspensions.get() != 0
        if (!suspendu && Reglages.delaiVerrou.ms == 0L) {
            verrouiller()
            return
        }
        if (arrierePlanDepuis == 0L) arrierePlanDepuis = SystemClock.elapsedRealtime()
        departPendantSuspension = suspendu
    }

    fun surRetourPremierPlan() {
        val depuis = arrierePlanDepuis
        arrierePlanDepuis = 0L
        if (depuis == 0L || !Reglages.verrouArrierePlan) return
        val limite = if (departPendantSuspension) maxOf(LIMITE_SUSPENSION_MS, Reglages.delaiVerrou.ms)
        else Reglages.delaiVerrou.ms
        if (SystemClock.elapsedRealtime() - depuis >= limite) verrouiller()
    }

    /**
     * Écran éteint : verrouillage immédiat, même pendant un sélecteur de fichiers ou un délai,
     * pour qu'un téléphone posé ne laisse jamais le coffre ouvert.
     */
    fun surEcranEteint() {
        if (Reglages.verrouArrierePlan && _deverrouille.value) verrouiller()
    }
}
