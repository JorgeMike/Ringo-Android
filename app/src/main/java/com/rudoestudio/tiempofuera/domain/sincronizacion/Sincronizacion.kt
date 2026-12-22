package com.rudoestudio.tiempofuera.domain.sincronizacion

import com.rudoestudio.tiempofuera.domain.onboarding.LuchadorProgresoRemoto
import com.rudoestudio.tiempofuera.domain.onboarding.ProgresoLigaRemoto
import java.security.MessageDigest
import java.time.Instant

// En iOS: Configuracion/SincronizacionProgreso.swift. Lo que se manda a
// `PUT /me/sincronizacion` (M1.5).

data class ProgresoUsuarioRemoto(
    val luchadorId: Int,
    val puntosPoder: Int,
    val monedas: Int,
    val diasRacha: Int,
    val protectoresRacha: Int,
    val lastActivityDate: Instant?,
)

data class SincronizacionProgreso(
    val ligas: List<ProgresoLigaRemoto>,
    val luchadores: List<LuchadorProgresoRemoto>,
    val progreso: ProgresoUsuarioRemoto,
)

/**
 * Huella de lo que se sube: igual si y solo si el contenido es igual, sin importar el orden en
 * que la base devuelva ligas, luchadores o niveles. Sirve para no volver a subir lo mismo
 * (M16.13); en iOS se compara el `SincronizacionProgreso` completo (`Equatable`).
 */
fun SincronizacionProgreso.huella(): String {
    val texto = buildString {
        ligas.sortedBy { it.ligaId }.forEach { append("L${it.ligaId}|${it.totalExp}|${it.nivelActualId}|${it.nivelesDesbloqueados.sorted()};") }
        luchadores.sortedBy { it.luchadorId }.forEach {
            append("F${it.luchadorId}|${it.cantidad}|${it.nivel}|${it.puntosPoder}|${it.rareza}|${it.skinEquipada}|${it.desbloqueadoEn};")
        }
        with(progreso) { append("P$luchadorId|$puntosPoder|$monedas|$diasRacha|$protectoresRacha|$lastActivityDate") }
    }
    return MessageDigest.getInstance("SHA-256").digest(texto.toByteArray()).joinToString("") { "%02x".format(it) }
}

/** Lo último que el servidor confirmó, como [huella]. En iOS: `UserDefaults` "sincronizacion.ultimaSubida". */
interface RegistroSubidas {
    suspend fun ultimaHuella(): String?
    suspend fun recordar(huella: String)
}
