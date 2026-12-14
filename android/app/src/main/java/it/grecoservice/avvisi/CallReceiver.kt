package it.grecoservice.avvisi

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.telephony.TelephonyManager

const val APP_URL = "https://chat2plus09-jpg.github.io/grecoservice/"

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val sp = ctx.getSharedPreferences("gs", Context.MODE_PRIVATE)
        val prev = sp.getString("state", TelephonyManager.EXTRA_STATE_IDLE)
        sp.edit().putString("state", state).apply()
        if (state == TelephonyManager.EXTRA_STATE_IDLE && prev != TelephonyManager.EXTRA_STATE_IDLE) {
            val pending = goAsync()
            // il registro chiamate si aggiorna con un piccolo ritardo
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    notifyLastCall(ctx, sp)
                } finally {
                    pending.finish()
                }
            }, 2500)
        }
    }

    private fun notifyLastCall(ctx: Context, sp: SharedPreferences) {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return
        val args = Bundle().apply {
            putInt(ContentResolver.QUERY_ARG_LIMIT, 1)
            putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(CallLog.Calls.DATE))
            putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
        }
        val cols = arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE)
        ctx.contentResolver.query(CallLog.Calls.CONTENT_URI, cols, args, null)?.use { c ->
            if (!c.moveToFirst()) return
            val number = c.getString(0) ?: ""
            val type = c.getInt(1)
            val date = c.getLong(2)
            if (date == sp.getLong("last", 0L)) return
            sp.edit().putLong("last", date).apply()
            val dir = when (type) {
                CallLog.Calls.OUTGOING_TYPE -> "out"
                CallLog.Calls.INCOMING_TYPE -> "in"
                else -> "miss"
            }
            show(ctx, number, dir)
        }
    }

    private fun show(ctx: Context, number: String, dir: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("calls", "Chiamate", NotificationManager.IMPORTANCE_HIGH)
        )
        val url = APP_URL + "?call=" + Uri.encode(number) + "&t=" + dir
        val id = (System.currentTimeMillis() and 0xfffffff).toInt()
        val pi = PendingIntent.getActivity(
            ctx, id, Intent(Intent.ACTION_VIEW, Uri.parse(url)),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = when (dir) {
            "in" -> "Chiamata ricevuta"
            "out" -> "Chiamata effettuata"
            else -> "Chiamata persa"
        }
        val body = if (number.isEmpty()) "Numero nascosto" else "$number: tocca per salvare nel gestionale"
        val n = Notification.Builder(ctx, "calls")
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
