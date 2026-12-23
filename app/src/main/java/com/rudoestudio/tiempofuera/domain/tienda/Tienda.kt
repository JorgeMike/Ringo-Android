package com.rudoestudio.tiempofuera.domain.tienda

import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

// En iOS: Domain/Entities/Tienda y TiempoExtra (Configuracion). Los precios son en
// "energía" = puntos de poder.

data class SobreTienda(
    val rareza: Rareza,
    val precioEnergia: Int,
    val nombre: String,
    val descripcion: String,
    val imagen: String,
)

data class PinataTienda(
    val nombre: String,
    val descripcion: String,
    val precioEnergia: Int,
    val numeroSobres: Int,
    val imagen: String,
)

data class TiempoExtra(val nombre: String, val descripcion: String, val segundos: Int, val precioEnergia: Int)

enum class ResultadoCompraTiempoExtra { PROTECTOR_CONSUMIDO, RACHA_PERDIDA }

/** Protector de racha a la venta: salva la racha un día sin actividad (M16.14). En iOS: `ProtectorRachaTienda`. */
data class ProtectorRachaTienda(val precioEnergia: Int)

/**
 * Bloqueo que se puede levantar comprando tiempo extra: el horario de sueño o el límite
 * del día de un grupo. En iOS: `BloqueoTiempoExtra`.
 */
data class BloqueoTiempoExtra(val grupoId: String, val esHorarioSueno: Boolean)

/** En iOS: `PrecioTiempoExtra`. */
object PrecioTiempoExtra {
    /** Cada compra del mismo día encarece la siguiente; la cuenta vuelve a cero al despertar. */
    const val FACTOR_POR_COMPRA_DEL_DIA = 1.5
    const val FACTOR_HORARIO_SUENO = 2.0

    fun calcular(base: Int, comprasPreviasHoy: Int, enHorarioSueno: Boolean): Int {
        val factorDia = FACTOR_POR_COMPRA_DEL_DIA.pow(maxOf(comprasPreviasHoy, 0))
        val factorSueno = if (enHorarioSueno) FACTOR_HORARIO_SUENO else 1.0
        return (base * factorDia * factorSueno).roundToInt()
    }
}

object CatalogoTienda {
    val precioSobrePorRareza: Map<Rareza, Int> = mapOf(
        Rareza.COMUN to 120,
        Rareza.RARO to 500,
        Rareza.EPICO to 800,
        Rareza.LEGENDARIO to 2200,
    )

    val sobres: List<SobreTienda> = Rareza.entries.map { r ->
        SobreTienda(
            rareza = r,
            precioEnergia = precioSobrePorRareza.getValue(r),
            // Igual que iOS, que usa el rawValue en minúsculas.
            nombre = "Sobre ${r.clave}",
            descripcion = "Contiene un personaje de rareza ${r.clave}.",
            imagen = "sobre_${r.clave}",
        )
    }

    /** Cuántos sobres trae una piñata. */
    const val NUMERO_SOBRES_PINATA = 5

    /** La piñata cuesta bastante más que esos sobres por separado: es lo "premium". */
    private const val MULTIPLICADOR_PREMIUM_PINATA = 2.2

    val pinata: PinataTienda = run {
        // División entera como en iOS: (120+500+800+2200)/4 = 905.
        val costoPromedioSobre = precioSobrePorRareza.values.sum() / precioSobrePorRareza.size
        val costoBase = costoPromedioSobre * NUMERO_SOBRES_PINATA
        PinataTienda(
            nombre = "Piñata Sorpresa",
            descripcion = "Rompe la piñata y recibe $NUMERO_SOBRES_PINATA sobres aleatorios de rarezas variadas.",
            precioEnergia = (costoBase * MULTIPLICADOR_PREMIUM_PINATA).roundToInt(),
            numeroSobres = NUMERO_SOBRES_PINATA,
            imagen = "pinata",
        )
    }

    /** Algo más que un día de ingreso típico: salvar la racha debe costar, pero menos que repararla (200–1,500). */
    val protectorRacha = ProtectorRachaTienda(precioEnergia = 400)

    /** Probabilidad de cada rareza en los sobres de la piñata. */
    val pesosRarezaPinata: Map<Rareza, Double> = mapOf(
        Rareza.COMUN to 50.0,
        Rareza.RARO to 30.0,
        Rareza.EPICO to 15.0,
        Rareza.LEGENDARIO to 5.0,
    )

    /** Rarezas de los sobres de una piñata, ordenadas de menor a mayor. */
    fun generarRarezasPinata(cantidad: Int = NUMERO_SOBRES_PINATA, azar: Random = Random.Default): List<Rareza> =
        List(cantidad) { rarezaAleatoriaPonderada(azar) }.sorted()

    private fun rarezaAleatoriaPonderada(azar: Random): Rareza {
        var valor = azar.nextDouble(pesosRarezaPinata.values.sum())
        for (rareza in Rareza.entries) {
            val peso = pesosRarezaPinata[rareza] ?: 0.0
            if (valor < peso) return rareza
            valor -= peso
        }
        return Rareza.COMUN // no debería alcanzarse
    }

    /** Precios base anclados al ingreso diario típico (~350 monedas): 1 h extra cuesta medio día de esfuerzo. */
    val tiemposExtra: List<TiempoExtra> = listOf(
        TiempoExtra("15 min extra", "Para terminar lo que estabas haciendo.", 15 * 60, 60),
        TiempoExtra("30 min extra", "Media hora más de pantalla.", 30 * 60, 110),
        TiempoExtra("1 hora extra", "Una hora completa adicional.", 60 * 60, 200),
    )
}
