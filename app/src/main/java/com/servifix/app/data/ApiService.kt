package com.servifix.app.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @GET("api/v1/dashboard")
    suspend fun dashboard(): DashboardDto

    @GET("api/v1/tickets")
    suspend fun tickets(): TicketsResponse

    @POST("api/v1/tickets")
    suspend fun crearTicket(@Body body: NewTicketRequest): MessageResponse

    @PATCH("api/v1/tickets/{id}")
    suspend fun cambiarEstado(@Path("id") id: Int, @Body body: EstadoRequest): MessageResponse

    @GET("api/v1/catalogos")
    suspend fun catalogos(): CatalogDto

    @GET("api/v1/lista/{recurso}")
    suspend fun lista(@Path("recurso") recurso: String): ItemsResponse

    // ---- CRUD genérico ----
    @GET("api/v1/crud/{key}")
    suspend fun crudLista(@Path("key") key: String, @Query("padre") padre: String?): CrudListDto

    @GET("api/v1/crud/{key}/form")
    suspend fun crudForm(
        @Path("key") key: String,
        @Query("id") id: String?,
        @Query("padre") padre: String?
    ): FormDto

    @POST("api/v1/crud/{key}")
    suspend fun crudCrear(@Path("key") key: String, @Body body: Map<String, String>): MessageResponse

    @PUT("api/v1/crud/{key}/{id}")
    suspend fun crudEditar(
        @Path("key") key: String,
        @Path("id") id: String,
        @Body body: Map<String, String>
    ): MessageResponse

    @POST("api/v1/crud/{key}/{id}/activo")
    suspend fun crudActivo(
        @Path("key") key: String,
        @Path("id") id: String,
        @Body body: Map<String, Boolean>
    ): MessageResponse

    @DELETE("api/v1/crud/{key}/{id}")
    suspend fun crudEliminar(@Path("key") key: String, @Path("id") id: String): MessageResponse
}
