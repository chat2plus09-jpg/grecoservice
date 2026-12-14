package it.grecoservice.avvisi

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private fun needed(): List<String> {
        val l = mutableListOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG)
        if (Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS)
        return l
    }

    private fun missing(): List<String> =
        needed().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        draw()
    }

    override fun onResume() {
        super.onResume()
        draw()
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        draw()
    }

    private fun draw() {
        val pad = (24 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        fun text(t: String, size: Float, bold: Boolean = false) = TextView(this).apply {
            text = t
            textSize = size
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, pad / 2)
        }
        col.addView(text("Greco Service Avvisi", 24f, true))
        val m = missing()
        if (m.isEmpty()) {
            col.addView(text("Tutto attivo. Alla fine di ogni chiamata arriva una notifica: toccala per salvare il numero nel gestionale.", 16f))
        } else {
            col.addView(text("Servono le autorizzazioni per vedere il numero delle chiamate e mostrare le notifiche.", 16f))
            col.addView(Button(this).apply {
                text = "Concedi autorizzazioni"
                setOnClickListener { requestPermissions(m.toTypedArray(), 1) }
            })
        }
        col.addView(Button(this).apply {
            text = "Apri il gestionale"
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(APP_URL))) }
        })
        setContentView(ScrollView(this).apply { addView(col) })
    }
}
