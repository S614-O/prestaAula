package com.example.prestaaula.red

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// Cambie la API, por la nueva del profe
data class EquipoEduForalDto(
    val id: Int,
    val nombre: String,
    val disponible: Boolean,
    val ubicacion: String? = null,
    val codigo: String,
    val categoria: String,
    val estado: String,
    val descripcion: String,
    val imagenUrl: String? = null
)

data class CatalogoEquiposDto(val equipos: List<EquipoEduForalDto>)

interface EduForalApi {
    @GET("equipos")
    suspend fun listarEquipos(
        @Query("categoria") categoria: String? = null,
        @Query("disponible") disponible: Boolean? = null
    ): CatalogoEquiposDto

    @DELETE("equipos/{id}")
    suspend fun eliminarEquipo(@Path("id") id: Int): Response<Unit>
}

object ConexionEduForal {
    const val URL_BASE = "https://eduforal.com/api/practica/v2/"


    fun crearApi(urlBase: String = URL_BASE): EduForalApi {
        val urlCorrecta = if (urlBase.endsWith("/")) urlBase else "$urlBase/"
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(urlCorrecta)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(EduForalApi::class.java)
    }

    val api: EduForalApi by lazy { crearApi() }
}
