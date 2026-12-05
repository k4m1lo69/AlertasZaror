package cl.zaror.alertas.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    /**
     * Backend propio. Se accede por localhost gracias al túnel USB:
     * `adb reverse tcp:8080 tcp:8080` (celular físico o emulador).
     */
    private const val BASE_URL = "http://localhost:8080/"

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy {
        retrofit.create(AuthApi::class.java)
    }

    val alertasApi: AlertasApi by lazy {
        retrofit.create(AlertasApi::class.java)
    }

    /** API externa de OpenStreetMap: otra URL base y otra instancia de Retrofit. */
    val geocodingApi: GeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeocodingApi::class.java)
    }

    /** API meteorológica Open-Meteo: instancia independiente. */
    val climaApi: ClimaApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApi::class.java)
    }
}
