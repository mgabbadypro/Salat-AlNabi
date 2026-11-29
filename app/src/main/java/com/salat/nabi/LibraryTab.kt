package com.salat.nabi

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton

class LibraryTab(main: MainActivity) : Tab(main) {

    override val layout = R.layout.tab_library

    override fun bind() {
        fill(find(R.id.virtuesContainer), Content.virtues, withCount = false)
        fill(find(R.id.formulasContainer), Content.formulas, withCount = true)
    }

    override fun refresh() = Unit

    private fun fill(container: LinearLayout, cards: List<TextCard>, withCount: Boolean) {
        val inflater = LayoutInflater.from(main)
        for (card in cards) {
            val v = inflater.inflate(R.layout.item_card, container, false)
            val title = v.findViewById<TextView>(R.id.cardTitle)
            if (card.title != null) title.text = card.title else title.visibility = View.GONE
            v.findViewById<TextView>(R.id.cardText).text = card.text
            v.findViewById<TextView>(R.id.cardSource).text = card.source

            val full = buildString {
                append(card.text)
                append("\n— ").append(card.source)
            }
            v.findViewById<MaterialButton>(R.id.btnCopy).setOnClickListener {
                val cm = main.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("salat", full))
                Toast.makeText(main, R.string.copied, Toast.LENGTH_SHORT).show()
            }
            v.findViewById<MaterialButton>(R.id.btnShareCard).setOnClickListener {
                main.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, full),
                        main.getString(R.string.share)
                    )
                )
            }
            val count = v.findViewById<MaterialButton>(R.id.btnCountCard)
            if (withCount) {
                count.setOnClickListener { main.record(1) }
            } else {
                count.visibility = View.GONE
            }
            container.addView(v)
        }
    }
}
