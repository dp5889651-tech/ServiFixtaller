package com.servifix.app.data

import com.google.gson.Gson
import com.servifix.app.BuildConfig
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    fun create(session: SessionStore): ApiService {
        val http = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                // Evita la página intermedia de ngrok (plan gratis) si el servidor se publica por túnel.
                val builder = chain.request().newBuilder()
                    .header("ngrok-skip-browser-warning", "true")
                session.token?.let { builder.header("Authorization", "Bearer $it") }
                chain.proceed(builder.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    /** Convierte cualquier error de red/HTTP en un texto amigable para mostrar. */
    fun mensaje(t: Throwable): String = when (t) {
        is HttpException -> {
            val cuerpo = try {
                t.response()?.errorBody()?.string()
            } catch (e: Exception) {
                null
            }
            val detalle = try {
                Gson().fromJson(cuerpo, MessageResponse::class.java)?.error
            } catch (e: Exception) {
                null
            }
            detalle ?: "Error del servidor (${t.code()})"
        }
        is java.io.IOException ->
            "No se pudo conectar con el servidor. Revisa tu internet e inténtalo de nuevo (si el servidor estaba dormido puede tardar un minuto en despertar)."
        else -> t.message ?: "Error inesperado"
    }

    fun esNoAutorizado(t: Throwable) = t is HttpException && t.code() == 401
}
