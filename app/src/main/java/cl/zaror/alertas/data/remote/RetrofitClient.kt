package cl.zaror.alertas.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    /**
     * Microservicios propios. Se acceden por localhost gracias al tunel USB
     * (celular fisico o emulador):
     *   adb reverse tcp:8081 tcp:8081   (auth-service)
     *   adb reverse tcp:8082 tcp:8082   (alertas-service)
     */
    private const val AUTH_URL = "http://localhost:8081/"
    private const val ALERTAS_URL = "http://localhost:8082/"

    private fun retrofitPara(urlBase: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    /** Microservicio de autenticacion y administracion de usuarios. */
    val authApi: AuthApi by lazy {
        retrofitPara(AUTH_URL).create(AuthApi::class.java)
    }

    /** Microservicio de alertas y fotos. Valida el mismo token que emite auth-service. */
    val alertasApi: AlertasApi by lazy {
        retrofitPara(ALERTAS_URL).create(AlertasApi::class.java)
    }

    /** API externa de OpenStreetMap: otra URL base y otra instancia de Retrofit. */
    val geocodingApi: GeocodingApi by lazy {
        retrofitPara("https://nominatim.openstreetmap.org/").create(GeocodingApi::class.java)
    }

    /** API meteorologica Open-Meteo: instancia independiente. */
    val climaApi: ClimaApi by lazy {
        retrofitPara("https://api.open-meteo.com/").create(ClimaApi::class.java)
    }
}