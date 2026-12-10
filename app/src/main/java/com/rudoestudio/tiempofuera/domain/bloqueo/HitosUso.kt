package com.rudoestudio.tiempofuera.domain.bloqueo

import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps

/**
 * Cada cuánto se avisa del uso de un grupo. En iOS: los eventos que arma
 * `SeguimientoDiarioService` (distracción y productividad: `intervaloHito`, máximo 10 al
 * día; educativas: cada 5 min sin tope, rearmando lotes de 20).
 */
object HitosUso {
    const val INTERVALO_EDUCATIVAS_SEGUNDOS = 300L
    const val MAXIMO_HITOS = 10L

    /** Deep link de la misión de liga "Rastreo educativo", como en iOS. */
    const val DEEP_LINK_EDUCATIVAS = "ringo://id-mision/102"

    /** Segundos entre hitos, o `null` si el grupo no avisa. */
    fun intervalo(config: ConfiguracionGrupoApps): Long? = when (config.tipo) {
        TipoGrupoApps.SALUD -> null
        TipoGrupoApps.EDUCATIVAS -> INTERVALO_EDUCATIVAS_SEGUNDOS
        else -> config.intervaloHito?.takeIf { it > 0 }
    }

    fun tope(tipo: TipoGrupoApps): Long = if (tipo == TipoGrupoApps.EDUCATIVAS) Long.MAX_VALUE else MAXIMO_HITOS

    /**
     * Título y cuerpo del aviso. Los de distracción se eligen al azar y son más directos mientras
     * más tiempo llevas (M15.10). En iOS: `NotificacionSeguimientoTextoProvider.contenido`.
     */
    fun contenido(
        tipo: TipoGrupoApps,
        minutos: Long,
        elegir: (List<Pair<String, String>>) -> Pair<String, String> = { it.random() },
    ): Pair<String, String> = when (tipo) {
        TipoGrupoApps.DISTRACCION -> elegir(frasesDistraccion(minutos)).let { (titulo, cuerpo) -> titulo to cuerpo.replace("{t}", duracion(minutos)) }
        TipoGrupoApps.EDUCATIVAS ->
            "¡Recompensa educativa lista! 📚" to "Acumulaste ${minutos}m en tus apps educativas. Abre Tiempo Fuera para recoger tu recompensa."
        TipoGrupoApps.PRODUCTIVIDAD -> "¡Sigue así! 💪" to "Ya acumulaste ${minutos}m de productividad hoy"
        else -> "Progreso" to "Llevas ${minutos}m de progreso hoy"
    }

    /** `{t}` se reemplaza por el tiempo ("45 min", "1 h 20 min"). En iOS: `frasesDistraccion(minutos:)`. */
    fun frasesDistraccion(minutos: Long): List<Pair<String, String>> = when {
        minutos < 60 -> listOf(
            "Ey 🫵" to "Llevas {t} en apps de distracción. Todavía vas a tiempo de soltarlo 🗿",
            "Pausa técnica 🧍" to "{t} de scroll. Párate, estírate y regresa solo si de verdad hace falta.",
            "Tu luchador te está viendo 👁️👄👁️" to "{t} en el cel y él sin entrenar. Hazle el paro.",
            "Mini check 🐸☕" to "Van {t}. ¿Lo estás disfrutando o ya es piloto automático?",
            "Fin del round 🦭" to "{t} en el ring del scroll. Ve a tu esquina a tomar aire.",
            "Dato curioso 🍵" to "{t} de distracción hoy. Con eso ya te leías unas páginas.",
            "Psst 🦦" to "{t} en el cel. Tu racha estaría muy orgullosa si lo dejas aquí.",
            "Calentamiento listo 🪿" to "Ya van {t}. Buen momento para cambiar a algo que sí sume.",
        )
        minutos < 120 -> listOf(
            "Ya fue mucho 🫠" to "{t} en apps de distracción. Tu cerebro está pidiendo tiempo fuera.",
            "Bro 💀" to "{t} de scroll. El algoritmo ya te conoce mejor que tu mejor amigo.",
            "El cel no se va a ir 🧌" to "Llevas {t}. Suéltalo un rato, va a seguir ahí cuando regreses.",
            "Reporte de daños 🫡" to "{t} y contando. Una misión cortita y te sientes mejor, en serio.",
            "Plot twist 🦧" to "{t} de distracción. ¿Y si lo siguiente es salir a caminar?",
            "Tu yo del futuro 🙏" to "Te pide que cierres esto. Ya llevas {t}.",
            "Esto no es ejercicio de pulgar 🦩" to "{t} en el cel. Mueve algo más que el dedo.",
            "Señal del universo 🪐" to "{t} de scroll. Esta notificación es tu excusa para soltarlo.",
        )
        else -> listOf(
            "Esto ya es maratón 🐌" to "{t} en apps de distracción. Ni las series te piden tanto.",
            "Te están noqueando 🪦" to "{t} de scroll y el cel va ganando por puntos. Levántate.",
            "Modo zombi activado 🧟" to "{t}. Toma agua, sal a ver el sol y respira tantito.",
            "No te juzgo pero 🥀" to "Llevas {t}. Todavía queda día para hacer algo que valga la pena.",
            "El algoritmo ganó este round 🤡" to "{t} en distracción. La pelea sigue: suelta el cel y recupérate.",
            "Tiempo fuera 😭" to "{t}. De verdad, de verdad, suéltalo un ratito.",
            "Cuenta de protección 🧯" to "{t} encima. Tu luchador ya está tirando la toalla por ti.",
            "Último aviso del réferi 🦖" to "{t} en el cel. Cierra, respira y ve por una misión.",
        )
    }

    /** "45 min", "1 h", "1 h 20 min". En iOS: `NotificacionSeguimientoTextoProvider.duracion`. */
    fun duracion(minutos: Long): String {
        if (minutos < 60) return "$minutos min"
        val resto = minutos % 60
        return if (resto == 0L) "${minutos / 60} h" else "${minutos / 60} h $resto min"
    }
}
