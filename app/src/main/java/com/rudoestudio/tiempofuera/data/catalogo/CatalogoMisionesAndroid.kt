package com.rudoestudio.tiempofuera.data.catalogo

import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.NivelOperaciones
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision

/**
 * Misiones diarias que **solo existen en Android**. La 9001 es el minijuego de operaciones de
 * Inicio (sube de nivel con la práctica); la 9002 y la 9003 solo salen en las herramientas de prueba. A diferencia de los otros catálogos, este
 * se escribe a mano: `importar_semillas_ios.py` no lo toca. Sus ids van desde
 * [PRIMER_ID_ANDROID] para no chocar nunca con los de iOS (las diarias de iOS van del 1000
 * en adelante; hoy llegan al 1049).
 */
const val PRIMER_ID_ANDROID = 9001

val CATALOGO_MISIONES_ANDROID: List<Mision> = listOf(
    Mision(
        id = 9001,
        titulo = "Cuentas de calentamiento",
        descripcion = "Saca 3 cuentas bien antes de que se acabe el reloj de cada una. Entre más practiques, más pesadas.",
        recompensa = RecompensaMision(puntosPoder = 15, monedas = 20),
        categoria = "Diplomáticos",
        configuracion = ConfiguracionMision(operacionesObjetivo = 3, nivelOperaciones = NivelOperaciones.FACIL),
        tipoMision = TipoMision.OPERACIONES,
        division = DivisionMision.JUEGOS_MENTALES,
    ),
    Mision(
        id = 9002,
        titulo = "Llave al cálculo",
        descripcion = "3 operaciones con números de dos cifras y tablas hasta el 9. Sin calculadora, campeón.",
        recompensa = RecompensaMision(puntosPoder = 20, monedas = 25),
        categoria = "Centinelas",
        configuracion = ConfiguracionMision(operacionesObjetivo = 3, nivelOperaciones = NivelOperaciones.MEDIO),
        tipoMision = TipoMision.OPERACIONES,
        division = DivisionMision.JUEGOS_MENTALES,
    ),
    Mision(
        id = 9003,
        titulo = "La quebradora de números",
        descripcion = "3 operaciones de tres cifras y multiplicaciones pesadas. Aquí se ve quién es rudo.",
        recompensa = RecompensaMision(puntosPoder = 25, monedas = 35),
        categoria = "Analíticos",
        configuracion = ConfiguracionMision(operacionesObjetivo = 3, nivelOperaciones = NivelOperaciones.DIFICIL),
        tipoMision = TipoMision.OPERACIONES,
        division = DivisionMision.JUEGOS_MENTALES,
    ),
)
