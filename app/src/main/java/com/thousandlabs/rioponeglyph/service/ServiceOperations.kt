package com.thousandlabs.rioponeglyph.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.thousandlabs.rioponeglyph.MainActivity
import com.thousandlabs.rioponeglyph.R
import com.thousandlabs.rioponeglyph.coffre.EtatOperation
import com.thousandlabs.rioponeglyph.coffre.Operations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Garde une opération longue (importation, récupération, exportation, copie) en vie quand
 * l'application quitte l'écran, avec une notification d'avancement.
 * La notification n'affiche jamais de nom de fichier : seulement le type d'opération et le pourcentage.
 */
class ServiceOperations : Service() {

    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var derniereMaj = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        creerCanaux(this)
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, ID_EN_COURS, notificationEnCours(Operations.etat.value), type)
        portee.launch {
            Operations.etat.collect { e ->
                when {
                    e == null -> arreter(null)
                    e.termine -> arreter(e)
                    else -> {
                        val maintenant = SystemClock.elapsedRealtime()
                        if (maintenant - derniereMaj >= 1000) {
                            derniereMaj = maintenant
                            gestionnaire().notify(ID_EN_COURS, notificationEnCours(e))
                        }
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onDestroy() {
        portee.cancel()
        super.onDestroy()
    }

    private fun arreter(fin: EtatOperation?) {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // Bilan affiché seulement si l'application n'est pas à l'écran (sinon le bilan s'affiche déjà dedans).
        val auPremierPlan = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (fin != null && !auPremierPlan) {
            val n = NotificationCompat.Builder(this, CANAL_BILAN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("${fin.titre} terminée")
                .setContentText(fin.bilan)
                .setStyle(NotificationCompat.BigTextStyle().bigText(fin.bilan))
                .setContentIntent(intentionOuverture())
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .build()
            runCatching { gestionnaire().notify(ID_BILAN, n) }
        }
        stopSelf()
    }

    private fun notificationEnCours(e: EtatOperation?): Notification {
        val progression = e?.progression
        return NotificationCompat.Builder(this, CANAL_EN_COURS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(e?.titre ?: "Opération en cours")
            .setContentText(
                if (progression != null) "${(progression * 100).toInt()} % · vous pouvez quitter l'application"
                else "En cours · vous pouvez quitter l'application"
            )
            .setProgress(100, ((progression ?: 0f) * 100).toInt(), progression == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(intentionOuverture())
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
    }

    private fun intentionOuverture(): PendingIntent = PendingIntent.getActivity(
        this, 0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun gestionnaire(): NotificationManager = getSystemService(NotificationManager::class.java)

    companion object {
        private const val CANAL_EN_COURS = "operations"
        private const val CANAL_BILAN = "bilans"
        private const val ID_EN_COURS = 41
        private const val ID_BILAN = 42

        private fun creerCanaux(c: Context) {
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CANAL_EN_COURS, "Opérations en cours", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Avancement des importations, récupérations et exportations"
                    setShowBadge(false)
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CANAL_BILAN, "Fin des opérations", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Bilan d'une opération terminée pendant que l'application était fermée"
                    setShowBadge(false)
                }
            )
        }

        /** Lance le service ; sans effet si Android le refuse (l'opération continue alors tant que l'application vit). */
        fun demarrer(c: Context) {
            runCatching { ContextCompat.startForegroundService(c, Intent(c, ServiceOperations::class.java)) }
        }
    }
}
