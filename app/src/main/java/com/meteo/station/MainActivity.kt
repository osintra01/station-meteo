package com.meteo.station

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {

    private lateinit var info: TextView

    private fun ok(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)

        info = TextView(this)
        info.textSize = 16f
        root.addView(info)

        val b1 = Button(this)
        b1.text = "Activer la météo toutes les heures"
        b1.setOnClickListener { demanderPermissions() }
        root.addView(b1)

        val b2 = Button(this)
        b2.text = "Envoyer une météo maintenant (test)"
        b2.setOnClickListener {
            Loc.refresh(this)
            info.text = "Récupération de ta position…"
            Handler(Looper.getMainLooper()).postDelayed({
                WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<MeteoWorker>().build())
                majInfo()
            }, 4000)
        }
        root.addView(b2)

        val b3 = Button(this)
        b3.text = "Arrêter les notifications"
        b3.setOnClickListener {
            WorkManager.getInstance(this).cancelUniqueWork("meteo")
            majInfo()
        }
        root.addView(b3)

        val sv = ScrollView(this)
        sv.addView(root)
        setContentView(sv)
        majInfo()
    }

    override fun onResume() {
        super.onResume()
        majInfo()
    }

    private fun majInfo() {
        val pos = Loc.saved(this)
        val s = StringBuilder()
        s.append("Localisation : ")
        s.append(if (ok(Manifest.permission.ACCESS_FINE_LOCATION)) "autorisée ✅" else "non autorisée ❌")
        s.append("\nPosition enregistrée : ")
        s.append(if (pos != null) "${pos.first}, ${pos.second}" else "aucune pour l'instant")
        s.append("\n\nAppuie sur le premier bouton pour démarrer, puis sur le test.")
        info.text = s.toString()
    }

    private fun demanderPermissions() {
        val liste = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) liste.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(liste.toTypedArray(), 1)
    }

    private fun demanderArrierePlan() {
        if (Build.VERSION.SDK_INT >= 29 &&
            !ok(Manifest.permission.ACCESS_BACKGROUND_LOCATION) &&
            ok(Manifest.permission.ACCESS_FINE_LOCATION)
        ) {
            AlertDialog.Builder(this)
                .setTitle("Position en arrière-plan")
                .setMessage("Pour te donner la météo de là où tu es toutes les heures, même appli fermée, choisis « Toujours autoriser » à l'écran suivant.")
                .setPositiveButton("Continuer") { _, _ ->
                    requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 2)
                }
                .setNegativeButton("Plus tard") { _, _ -> demarrer() }
                .show()
        } else {
            demarrer()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1) demanderArrierePlan() else demarrer()
    }

    private fun demarrer() {
        Loc.refresh(this)
        val req = PeriodicWorkRequestBuilder<MeteoWorker>(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("meteo", ExistingPeriodicWorkPolicy.UPDATE, req)
        majInfo()
        info.append("\n\n✅ Météo horaire activée. Appuie sur le test pour vérifier.")
    }
}
