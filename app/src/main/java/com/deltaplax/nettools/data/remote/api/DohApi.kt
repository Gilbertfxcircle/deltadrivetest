package com.deltaplax.nettools.data.remote.api

import com.deltaplax.nettools.data.remote.model.DohResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/** DNS-over-HTTPS JSON API (Cloudflare). Works on any network without root. */
interface DohApi {

    @GET("dns-query")
    suspend fun resolve(
        @Query("name") name: String,
        @Query("type") type: String,
        @Header("Accept") accept: String = "application/dns-json"
    ): DohResponse
}
