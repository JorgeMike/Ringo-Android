package com.rudoestudio.tiempofuera.core.teclas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Quién atiende el botón físico de subir volumen. `MainActivity` le pregunta antes de
 * subir el volumen: si alguna pantalla lo pidió con [AlSubirVolumen], se lo queda ella.
 * Solo Android (en iOS no se puede leer ese botón sin trucos).
 */
object TeclaSubirVolumen {
    private var manejador: (() -> Unit)? = null

    /** `true` si alguien lo atendió (y el volumen no debe cambiar). */
    fun atender(): Boolean {
        val m = manejador ?: return false
        m()
        return true
    }

    /** Si una pantalla lo está usando (para no cambiar el volumen al soltarlo). */
    val ocupado: Boolean get() = manejador != null

    internal fun registrar(m: () -> Unit) {
        manejador = m
    }

    internal fun quitar(m: () -> Unit) {
        if (manejador === m) manejador = null
    }
}

/** Mientras [habilitado], subir volumen hace [accion] en vez de subir el volumen. */
@Composable
fun AlSubirVolumen(habilitado: Boolean, accion: () -> Unit) {
    val actual by rememberUpdatedState(accion)
    DisposableEffect(habilitado) {
        if (!habilitado) return@DisposableEffect onDispose { }
        val m: () -> Unit = { actual() }
        TeclaSubirVolumen.registrar(m)
        onDispose { TeclaSubirVolumen.quitar(m) }
    }
}
