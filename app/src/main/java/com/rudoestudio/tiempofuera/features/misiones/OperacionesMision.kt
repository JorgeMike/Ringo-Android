package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Boton3D
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IndicadorTiempo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.misiones.DificultadMinijuego
import com.rudoestudio.tiempofuera.domain.misiones.JuegoOperaciones
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.PartidaOperaciones
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.ceil
import kotlinx.coroutines.launch

/** En qué va la partida de operaciones. */
enum class FaseOperaciones { RESPONDIENDO, CORRECTO, INCORRECTO, TIEMPO_AGOTADO, COMPLETADO }

/**
 * Misión de operaciones (solo Android, 18/12/2026): sacar N cuentas bien, sin calculadora.
 * Cada cuenta tiene su tiempo límite (22/12). Si fallas o se acaba el tiempo, se te enseña la
 * respuesta y sale otra; el error no cuenta. Con la práctica ([nivel]) las cuentas pesan más
 * ([DificultadMinijuego.Operaciones]). Teclado propio para que no salga el del sistema (tapaba
 * la operación y trae letras).
 */
@Composable
internal fun OperacionesMision(mision: Mision, nivel: Double, luchador: Int?, alReclamar: () -> Unit) {
    val dificultad = remember(mision.id) { DificultadMinijuego.Operaciones.de(nivel, mision) }
    var partida by remember(mision.id) { mutableStateOf(PartidaOperaciones.nueva(mision, nivel = dificultad.nivel)) }
    var respuesta by remember(mision.id) { mutableStateOf("") }
    var fase by remember(mision.id) { mutableStateOf(FaseOperaciones.RESPONDIENDO) }
    /** La operación que se calificó, para enseñar su resultado mientras sale la siguiente. */
    var calificada by remember(mision.id) { mutableStateOf(partida.actual) }
    val total = dificultad.segundosPorCuenta.toDouble()
    var restante by remember(mision.id) { mutableDoubleStateOf(total) }
    val alcance = rememberCoroutineScope()
    val haptics = LocalHaptics.current

    /** Enseña cómo le fue a la cuenta y luego pasa a la siguiente (o al final). */
    fun pasarALaSiguiente(bien: Boolean) {
        alcance.launch {
            delay(if (bien) 900 else 1_800)
            respuesta = ""
            if (partida.completada) {
                fase = FaseOperaciones.COMPLETADO
            } else {
                partida = partida.siguiente()
                fase = FaseOperaciones.RESPONDIENDO
            }
        }
    }

    // El reloj de cada cuenta: arranca lleno con cada operación nueva y se detiene al calificar.
    LaunchedEffect(partida.actual, fase) {
        if (fase != FaseOperaciones.RESPONDIENDO) return@LaunchedEffect
        val fin = System.currentTimeMillis() + (total * 1000).toLong()
        while (isActive && fase == FaseOperaciones.RESPONDIENDO) {
            restante = (fin - System.currentTimeMillis()) / 1000.0
            if (restante <= 0) {
                restante = 0.0
                calificada = partida.actual
                partida = partida.agotarTiempo()
                haptics.notificacion(TipoNotificacion.ERROR)
                fase = FaseOperaciones.TIEMPO_AGOTADO
                pasarALaSiguiente(bien = false)
                break
            }
            delay(50)
        }
    }

    fun calificar() {
        val valor = respuesta.toIntOrNull() ?: return
        if (fase != FaseOperaciones.RESPONDIENDO) return
        calificada = partida.actual
        val (bien, nueva) = partida.responder(valor)
        partida = nueva
        haptics.notificacion(if (bien) TipoNotificacion.EXITO else TipoNotificacion.ERROR)
        fase = if (bien) FaseOperaciones.CORRECTO else FaseOperaciones.INCORRECTO
        pasarALaSiguiente(bien)
    }

    ContenidoOperaciones(
        partida = partida,
        mostrada = if (fase == FaseOperaciones.RESPONDIENDO) partida.actual.texto else calificada.texto,
        mostradaHablada = if (fase == FaseOperaciones.RESPONDIENDO) partida.actual.textoHablado else calificada.textoHablado,
        respuesta = respuesta,
        fase = fase,
        aviso = avisoOperaciones(fase, calificada.resultado),
        tiempo = (restante / total).coerceIn(0.0, 1.0).toFloat(),
        segundos = ceil(restante).toInt(),
        luchador = luchador,
        alTeclear = { digito ->
            if (fase == FaseOperaciones.RESPONDIENDO && respuesta.length < JuegoOperaciones.MAXIMO_DIGITOS) {
                respuesta = (respuesta + digito).trimStart('0').ifEmpty { "0" }
            }
        },
        alBorrar = { if (fase == FaseOperaciones.RESPONDIENDO) respuesta = respuesta.dropLast(1) },
        alCalificar = ::calificar,
        alReclamar = alReclamar,
    )
}

private fun avisoOperaciones(fase: FaseOperaciones, resultadoAnterior: Int) = when (fase) {
    FaseOperaciones.RESPONDIENDO -> AvisoMision("¡HAZ CUENTAS!", "Sin calculadora, ¿eh?", ColoresTF.Amarillo)
    FaseOperaciones.CORRECTO -> AvisoMision("¡CAMPEÓN!", color = ColoresTF.Verde)
    FaseOperaciones.INCORRECTO -> AvisoMision("¡UPS!", "Era $resultadoAnterior. Va otra", ColoresTF.Rojo)
    FaseOperaciones.TIEMPO_AGOTADO -> AvisoMision("¡TIEMPO!", "Era $resultadoAnterior. Va otra", ColoresTF.Rojo)
    FaseOperaciones.COMPLETADO -> AvisoMision("¡LO LOGRASTE!", color = ColoresTF.Verde)
}

@Composable
private fun ContenidoOperaciones(
    partida: PartidaOperaciones,
    mostrada: String,
    mostradaHablada: String,
    respuesta: String,
    fase: FaseOperaciones,
    aviso: AvisoMision,
    /** Lo que queda del tiempo de la cuenta, de 1 a 0. */
    tiempo: Float,
    segundos: Int,
    luchador: Int?,
    alTeclear: (Char) -> Unit,
    alBorrar: () -> Unit,
    alCalificar: () -> Unit,
    alReclamar: () -> Unit,
) {
    MisionLayout(espaciado = 10.dp, contenido = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ImagenPixel(luchador ?: R.drawable.ringo, 120.dp, Modifier.rotate(-12f))
            Titulo("¡Cuentas!", "sin calculadora", Modifier.offset(x = (-40).dp))
        }
        Row(Modifier.fillMaxWidth().height(90.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                AvisoMisionVista(aviso)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BadgeIndicador("${minOf(partida.aciertos, partida.objetivo)} / ${partida.objetivo}", modifier = Modifier.scale(0.7f))
            }
        }
        if (fase != FaseOperaciones.COMPLETADO) {
            Operacion(mostrada, mostradaHablada, respuesta, fase)
            Spacer(Modifier.weight(1f))
            IndicadorTiempo(
                tiempo, segundos,
                color = when {
                    tiempo < 0.25f -> ColoresTF.RojoError
                    tiempo < 0.5f -> ColoresTF.Amarillo
                    else -> ColoresTF.Verde
                },
                // Entre una cuenta y otra se queda su lugar, para que el teclado no brinque.
                modifier = Modifier.alpha(if (fase == FaseOperaciones.RESPONDIENDO) 1f else 0f),
            )
            Teclado(habilitado = fase == FaseOperaciones.RESPONDIENDO, puedeCalificar = respuesta.isNotEmpty(), alTeclear, alBorrar, alCalificar)
        } else {
            Spacer(Modifier.weight(1f))
        }
    }, acciones = {
        AnimatedVisibility(fase == FaseOperaciones.COMPLETADO, enter = slideInVertically { it } + fadeIn()) {
            BotonL(ColoresTF.Amarillo, "RECLAMAR", alTocar = alReclamar)
        }
    })
}

/** "23 × 7 =" y abajo la respuesta que va escribiendo, en una placa del color del resultado. */
@Composable
private fun Operacion(texto: String, textoHablado: String, respuesta: String, fase: FaseOperaciones) {
    val colorPlaca = when (fase) {
        FaseOperaciones.CORRECTO -> ColoresTF.Verde
        FaseOperaciones.INCORRECTO, FaseOperaciones.TIEMPO_AGOTADO -> ColoresTF.Rojo
        else -> ColoresTF.AzulNoche
    }
    Column(
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$textoHablado igual a ${respuesta.ifEmpty { "nada todavía" }}"
            liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextoContorno(
            "$texto =",
            TextStyle(fontFamily = PirataOne, fontSize = 52.sp),
            relleno = ColoresTF.Blanco,
            contorno = ColoresTF.AzulNoche,
            grosor = 4.dp,
            alineacion = TextAlign.Center,
        )
        val forma = RoundedCornerShape(14.dp)
        Box(
            Modifier
                .width(200.dp)
                .height(62.dp)
                .background(colorPlaca, forma)
                .border(3.dp, ColoresTF.Blanco, forma),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                respuesta.ifEmpty { "?" },
                style = TextStyle(fontFamily = PirataOne, fontSize = 48.sp),
                color = if (respuesta.isEmpty()) ColoresTF.Blanco.copy(alpha = 0.5f) else ColoresTF.Blanco,
            )
        }
    }
}

/** 1-9, borrar, 0 y listo. */
@Composable
private fun Teclado(
    habilitado: Boolean,
    puedeCalificar: Boolean,
    alTeclear: (Char) -> Unit,
    alBorrar: () -> Unit,
    alCalificar: () -> Unit,
) {
    val filas = listOf("123", "456", "789")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        filas.forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                fila.forEach { d -> Tecla(d.toString(), "$d", habilitado) { alTeclear(d) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tecla("⌫", "Borrar", habilitado, color = ColoresTF.Rojo, colorSombra = ColoresTF.RojoError, alTocar = alBorrar)
            Tecla("0", "0", habilitado) { alTeclear('0') }
            Tecla("✓", "Listo", habilitado && puedeCalificar, color = ColoresTF.Verde, colorSombra = ColoresTF.VerdeObscuro, alTocar = alCalificar)
        }
    }
}

@Composable
private fun Tecla(
    texto: String,
    descripcion: String,
    habilitado: Boolean,
    color: androidx.compose.ui.graphics.Color = ColoresTF.Celeste,
    colorSombra: androidx.compose.ui.graphics.Color = ColoresTF.AzulNoche,
    alTocar: () -> Unit,
) {
    Boton3D(
        alTocar = alTocar,
        modifier = Modifier.size(width = 84.dp, height = 54.dp).semantics { contentDescription = descripcion },
        color = if (habilitado) color else ColoresTF.GrisInactivo,
        colorSombra = colorSombra,
        habilitado = habilitado,
    ) {
        Text(texto, style = TextStyle(fontFamily = PirataOne, fontSize = 34.sp), color = ColoresTF.Blanco)
    }
}

@Preview(heightDp = 860)
@Composable
private fun OperacionesPreview() = TiempoFueraTheme {
    val mision = DatosPreview.mision(TipoMision.OPERACIONES)!!
    val partida = PartidaOperaciones.nueva(mision).copy(aciertos = 1)
    ContenidoOperaciones(
        partida, partida.actual.texto, partida.actual.textoHablado, "16", FaseOperaciones.RESPONDIENDO,
        avisoOperaciones(FaseOperaciones.RESPONDIENDO, 0), tiempo = 0.6f, segundos = 9, luchador = null, {}, {}, {}, {},
    )
}
