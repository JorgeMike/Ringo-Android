package com.rudoestudio.tiempofuera.features.privacidad

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DialogoPantallaCompleta
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.privacidad.ConsentimientoSensiblesUseCase
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoConsentimiento(
    /** El tratamiento que se está pidiendo; `null` si no hay aviso abierto. */
    val pendiente: TratamientoSensible? = null,
    val autorizando: Boolean = false,
    val error: Boolean = false,
)

/**
 * Pide el consentimiento para un dato sensible justo antes de usarlo. Cada pantalla que lo
 * necesita llama a [pedir] y pone [AvisoConsentimiento]. En iOS: `SolicitudConsentimiento` y
 * `.solicitudConsentimiento(_:)`.
 */
@HiltViewModel
class ConsentimientoViewModel @Inject constructor(
    private val consentimientos: ConsentimientoSensiblesUseCase,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoConsentimiento())
    val estado: StateFlow<EstadoConsentimiento> = _estado.asStateFlow()

    private var alAutorizar: () -> Unit = {}
    private var alRechazar: () -> Unit = {}

    /** Si ya estaba autorizado, sigue de una vez; si no, abre el aviso. */
    fun pedir(tratamiento: TratamientoSensible, alRechazar: () -> Unit = {}, alAutorizar: () -> Unit) {
        viewModelScope.launch {
            val autorizado = try {
                consentimientos.estaAutorizado(tratamiento)
            } catch (e: Exception) {
                AppLogger.error(e, "ConsentimientoViewModel")
                false
            }
            if (autorizado) {
                alAutorizar()
            } else {
                this@ConsentimientoViewModel.alAutorizar = alAutorizar
                this@ConsentimientoViewModel.alRechazar = alRechazar
                _estado.update { EstadoConsentimiento(pendiente = tratamiento) }
            }
        }
    }

    fun autorizar() {
        val tratamiento = _estado.value.pendiente ?: return
        if (_estado.value.autorizando) return
        _estado.update { it.copy(autorizando = true) }
        viewModelScope.launch {
            try {
                consentimientos.autorizar(tratamiento)
                _estado.update { EstadoConsentimiento() }
                alAutorizar()
            } catch (e: Exception) {
                AppLogger.error(e, "ConsentimientoViewModel")
                _estado.update { it.copy(autorizando = false, error = true) }
            }
        }
    }

    /** "Ahora no": se cierra y la pantalla decide qué hacer sin el dato. */
    fun rechazar() {
        if (_estado.value.autorizando) return
        _estado.update { EstadoConsentimiento() }
        alRechazar()
    }

    fun limpiarError() = _estado.update { it.copy(error = false) }
}

/** El aviso de [viewModel], si hay uno pendiente. */
@Composable
fun AvisoConsentimiento(viewModel: ConsentimientoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val tratamiento = estado.pendiente ?: return
    DialogoPantallaCompleta(alAtras = viewModel::rechazar) {
        AvisoPrivacidadSensibles(tratamiento, estado.autorizando, viewModel::autorizar, viewModel::rechazar)
        AlertaRingo(
            visible = estado.error,
            titulo = "No se pudo guardar tu autorización",
            mensaje = "Revisa tu conexión e intenta de nuevo.",
            alCerrar = viewModel::limpiarError,
        )
    }
}

/**
 * El Aviso de Privacidad Simplificado de datos sensibles y, si hay [tratamiento], qué se pide y
 * los botones para autorizarlo. En iOS: `AvisoPrivacidadSensiblesView`.
 */
@Composable
fun AvisoPrivacidadSensibles(
    tratamiento: TratamientoSensible?,
    autorizando: Boolean,
    alAutorizar: () -> Unit,
    alCerrar: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        FondoTienda()
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TituloGrande("Aviso de privacidad", 36)
            val scroll = rememberScrollState()
            Box(Modifier.weight(1f).fillMaxWidth().desvanecidoInferior(scroll.canScrollForward).verticalScroll(scroll)) {
                PanelIrregular(Modifier.fillMaxWidth().padding(end = 16.dp, bottom = 24.dp), relleno = ColoresTF.AzulNoche) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PARRAFOS.forEach { Text(html(it), style = TextStyle(fontFamily = Arvo, fontSize = 14.sp), color = ColoresTF.Blanco) }
                    }
                }
            }
            if (tratamiento != null) {
                Text(
                    tratamiento.solicitud + " ¿Autorizas este tratamiento?",
                    style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = ColoresTF.Blanco,
                    textAlign = TextAlign.Center,
                )
                BotonL(
                    ColoresTF.Amarillo, if (autorizando) "GUARDANDO…" else "AUTORIZAR TRATAMIENTO",
                    alTocar = alAutorizar, habilitado = !autorizando,
                )
            }
            Text(
                if (tratamiento == null) "Cerrar" else "Ahora no",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 18.sp, textDecoration = TextDecoration.Underline),
                color = ColoresTF.Blanco,
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clickable(enabled = !autorizando, role = Role.Button, onClick = alCerrar)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
    }
}

private val ESTILO_ENLACES = TextLinkStyles(SpanStyle(color = ColoresTF.Amarillo, textDecoration = TextDecoration.Underline))

private fun html(parrafo: String): AnnotatedString = AnnotatedString.fromHtml(parrafo, ESTILO_ENLACES)

// Texto del aviso tal cual lo entregó el área legal (el mismo de iOS).
private val PARRAFOS = listOf(
    "<b>AVISO DE PRIVACIDAD SIMPLIFICADO</b><br>Tratamiento de datos personales sensibles",
    "RUDO ESTUDIO S.A.S., nombre comercial “Rudo Estudio”, con domicilio en Norte 46, número 3614, Colonia 7 de Noviembre, Alcaldía Gustavo A. Madero, C.P. 07840, Ciudad de México, México, es responsable del tratamiento de sus datos personales. Este aviso se refiere exclusivamente a los datos sensibles utilizados en las funcionalidades de Ringo que se describen a continuación.",
    "Según las funciones que utilice, podremos tratar datos relacionados con sus hábitos de sueño, actividad física, recorridos, pasos, velocidad, repeticiones de ejercicios, localización vinculada con registros de salud y perfil de personalidad seleccionado para personalizar misiones. Al utilizar el analizador de ejercicios mediante la cámara, la aplicación podrá procesar imágenes o videos e información sobre sus movimientos o condición física.",
    "<b>FINALIDADES:</b>",
    "Utilizaremos estos datos únicamente para configurar las funcionalidades solicitadas, registrar sus avances, personalizar misiones, analizar repeticiones de ejercicios, establecer horarios de descanso o bloqueo de aplicaciones y mostrar información relacionada con sus metas personales. No se utilizarán para publicidad, perfiles comerciales, decisiones discriminatorias ni finalidades distintas de las informadas. Su tratamiento se limitará al periodo mínimo necesario para proporcionar dichas funcionalidades.",
    "El procesamiento de imágenes y videos de ejercicios se realizará exclusivamente dentro de su dispositivo. Las imágenes y videos no serán almacenados ni transmitidos a servidores de Rudo Estudio o de terceros y serán descartados al concluir el análisis. Esta condición se refiere a las imágenes y videos utilizados por el analizador de ejercicios.",
    "<b>CONSENTIMIENTO.</b>",
    "Antes de iniciar el tratamiento de datos sensibles, solicitaremos su consentimiento expreso y por escrito mediante un mecanismo electrónico de autenticación, salvo excepción legal aplicable. Podrá decidir si autoriza el tratamiento; si no lo autoriza, no podrán habilitarse las funcionalidades que necesariamente dependan de esos datos. La consulta de este aviso y los permisos de cámara o localización del dispositivo no sustituyen dicho consentimiento.",
    "Puede solicitar acceso, rectificación, cancelación u oposición al tratamiento, revocar su consentimiento o limitar el uso o divulgación de sus datos escribiendo a <a href=\"mailto:contacto@rudoestudio.com.mx\">contacto@rudoestudio.com.mx</a>. Indique su nombre, medio para recibir respuesta y el tratamiento o derecho al que se refiere su solicitud. Los requisitos de identificación, procedimientos, plazos y límites legales se describen en el <b>Aviso de Privacidad Integral</b>. La revocación no tendrá efectos retroactivos y podrá impedir la continuidad de las funciones que requieran los datos involucrados.",
    "Consulte las condiciones completas, las transferencias aplicables y las actualizaciones en el <a href=\"https://www.rudoestudio.com.mx/privacy-policy\">Aviso de Privacidad Integral</a>, dentro de <a href=\"https://www.rudoestudio.com.mx\">www.rudoestudio.com.mx</a>. El tratamiento de otros datos de cuenta, contacto o uso de la aplicación se informa en los avisos correspondientes a esos procesos.",
)
