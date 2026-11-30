package com.thousandlabs.rioponeglyph

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.thousandlabs.rioponeglyph.securite.GestionVerrou

class RioApp : Application() {

    lateinit var verrou: GestionVerrou
        private set

    override fun onCreate() {
        super.onCreate()
        Reglages.init(this)
        com.thousandlabs.rioponeglyph.coffre.Operations.init(this)
        verrou = GestionVerrou(this)
        // Verrouillage quand l'application quitte l'écran (immédiat ou différé selon les réglages).
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            LifecycleEventObserver { _, evenement ->
                when (evenement) {
                    Lifecycle.Event.ON_STOP -> Session.surPassageArrierePlan()
                    Lifecycle.Event.ON_START -> Session.surRetourPremierPlan()
                    else -> Unit
                }
            }
        )
        // Écran éteint (bouton marche/arrêt ou mise en veille) : verrouillage immédiat.
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == Intent.ACTION_SCREEN_OFF) Session.surEcranEteint()
                }
            },
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
