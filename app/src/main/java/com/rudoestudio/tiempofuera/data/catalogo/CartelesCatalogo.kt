package com.rudoestudio.tiempofuera.data.catalogo

import com.rudoestudio.tiempofuera.domain.carteleras.CartelPelea
import com.rudoestudio.tiempofuera.domain.carteleras.CartelesRepository
import javax.inject.Inject

/** Los carteles viven en código, como el resto del catálogo. */
class CartelesCatalogo @Inject constructor() : CartelesRepository {
    override fun todos(): List<CartelPelea> = CATALOGO_CARTELERAS
}
