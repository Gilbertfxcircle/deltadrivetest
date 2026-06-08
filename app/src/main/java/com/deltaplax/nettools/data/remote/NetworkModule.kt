package com.deltaplax.nettools.data.remote

import com.deltaplax.nettools.BuildConfig
import com.deltaplax.nettools.data.remote.api.DohApi
import com.deltaplax.nettools.data.remote.api.IpInfoApi
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/** Builds shared Retrofit/OkHttp/Moshi instances for the app's remote APIs. */
object NetworkModule {

    // All model classes use @JsonClass(generateAdapter = true); adapters are
    // generated at compile time by the Moshi KSP processor (no reflection).
    private val moshi: Moshi by lazy { Moshi.Builder().build() }

    private val okHttp: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    /** Shared OkHttp client for non-Retrofit consumers (e.g. security analysis, speed probe). */
    fun provideOkHttp(): OkHttpClient = okHttp

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            // Base URL is unused because the API methods use absolute @Url values,
            // but Retrofit requires a valid placeholder.
            .baseUrl("https://ipwho.is/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun provideIpInfoApi(): IpInfoApi = retrofit.create(IpInfoApi::class.java)

    private val dohRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://cloudflare-dns.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun provideDohApi(): DohApi = dohRetrofit.create(DohApi::class.java)
}
