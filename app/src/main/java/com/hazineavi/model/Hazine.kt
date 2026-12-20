package com.hazineavi.model

/** Hazine kimin elinde? Kendi bıraktığın mı, arkadaşından gelip aradığın mı. */
enum class Tur { BIRAKILAN, ARANAN }

data class Hazine(
    val id: Long = 0,
    val kod: String,          // paylaşılan kodlarda hazineyi tanıtan kısa kimlik
    val tur: Tur,
    val ipucu: String,
    val mesaj: String,        // bulunca açılan gizli mesaj
    val enlem: Double,
    val boylam: Double,
    val yaricapM: Int,        // bu kadar yaklaşınca hazine açılır
    val olusturma: Long,
    val bulunma: Long? = null,
    val sunumModu: Boolean = false
) {
    val bulundu: Boolean
        get() = bulunma != null
}
