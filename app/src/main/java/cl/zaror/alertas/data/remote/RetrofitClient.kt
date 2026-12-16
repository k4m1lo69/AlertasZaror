package cl.zaror.alertas.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    /**
     * Microservicios propios, desplegados en una instancia EC2 (Amazon Linux 2023)
     * con Elastic IP fija 52.70.12.24, ejecutandose como servicios systemd con
     * perfil h2 (base de datos en archivo, sin Oracle):
     *   auth-service     puerto 8081
     *   alertas-service  puerto 8082
     * Trafico por HTTP sin cifrar hacia una IP publica: aceptable para un
     * proyecto academico, documentado en el README.
     */
    private const val AUTH_URL = "http://52.70.12.24:8081/"
    private const val ALERTAS_URL = "http://52.70.12.24:8082/"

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