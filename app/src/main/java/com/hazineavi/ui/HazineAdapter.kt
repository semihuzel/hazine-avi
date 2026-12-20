package com.hazineavi.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.hazineavi.R
import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur

/** Hazine listesini RecyclerView'a bağlar. */
class HazineAdapter(
    private val tiklandi: (Hazine) -> Unit
) : RecyclerView.Adapter<HazineAdapter.Satir>() {

    private var hazineler: List<Hazine> = emptyList()

    class Satir(gorunum: View) : RecyclerView.ViewHolder(gorunum) {
        val ipucu: TextView = gorunum.findViewById(R.id.satirIpucu)
        val bilgi: TextView = gorunum.findViewById(R.id.satirBilgi)
        val etiket: TextView = gorunum.findViewById(R.id.satirEtiket)
    }

    fun guncelle(yeni: List<Hazine>) {
        hazineler = yeni
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = hazineler.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Satir =
        Satir(LayoutInflater.from(parent.context).inflate(R.layout.satir_hazine, parent, false))

    override fun onBindViewHolder(holder: Satir, position: Int) {
        val h = hazineler[position]
        val c = holder.itemView.context
        holder.ipucu.text = h.ipucu
        val bulunma = h.bulunma
        when {
            h.tur == Tur.BIRAKILAN -> {
                holder.bilgi.text = c.getString(R.string.satir_birakildi, tarihYaz(h.olusturma))
                holder.etiket.text = c.getString(R.string.metre, h.yaricapM)
                holder.etiket.setTextColor(c.getColor(R.color.metin_soluk))
            }
            bulunma != null -> {
                val ek = if (h.sunumModu) c.getString(R.string.sunum_eki) else ""
                holder.bilgi.text = c.getString(R.string.satir_bulundu, tarihYaz(bulunma)) + ek
                holder.etiket.setText(R.string.etiket_bulundu)
                holder.etiket.setTextColor(c.getColor(R.color.buldun))
            }
            else -> {
                holder.bilgi.text = c.getString(R.string.satir_eklendi, tarihYaz(h.olusturma))
                holder.etiket.setText(R.string.etiket_araniyor)
                holder.etiket.setTextColor(c.getColor(R.color.altin))
            }
        }
        holder.itemView.setOnClickListener { tiklandi(h) }
    }
}
