
package com.example.prestaaula.red

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class ProductoDto(
    val id: Int,
    val nombre: String,
    val categoria: String,
    val precio: Int,
    val descripcion: String
)

data class CatalogoProductosDto(val productos: List<ProductoDto>)

data class EquipoDto(
    val id: Int,
    val nombre: String,
    val disponible: Boolean,
    val ubicacion: String?
)

data class CatalogoEquiposDto(val equipos: List<EquipoDto>)

interface EduForalApi {
    @GET("productos")
    suspend fun listarProductos(
        @Query("q") busqueda: String? = null,
        @Query("categoria") categoria: String? = null
    ): CatalogoProductosDto

    @GET("productos/{id}")
    suspend fun obtenerProducto(@Path("id") id: Int): ProductoDto

    @GET("equipos")
    suspend fun listarEquipos(
        @Query("q") busqueda: String? = null,
        @Query("disponible") disponible: Boolean? = null
    ): CatalogoEquiposDto

    @GET("equipos/{id}")
    suspend fun obtenerEquipo(@Path("id") id: Int): EquipoDto
}

object ConexionEduForal {
    val api: EduForalApi by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://eduforal.com/api/practica/v1/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(EduForalApi::class.java)
    }
}

// Úsalo desde tu ViewModel, dentro de viewModelScope.launch.
// Las excepciones se manejan en el ViewModel; no se ocultan devolviendo una lista vacía.
class ProductosRemotosRepository(private val api: EduForalApi = ConexionEduForal.api) {
    suspend fun listar(busqueda: String? = null, categoria: String? = null): List<ProductoDto> = api.listarProductos(busqueda, categoria).productos
    suspend fun obtener(id: Int): ProductoDto = api.obtenerProducto(id)
}

class EquiposRemotosRepository(private val api: EduForalApi = ConexionEduForal.api) {
    suspend fun listar(busqueda: String? = null, disponible: Boolean? = null): List<EquipoDto> = api.listarEquipos(busqueda, disponible).equipos
    suspend fun obtener(id: Int): EquipoDto = api.obtenerEquipo(id)
}

