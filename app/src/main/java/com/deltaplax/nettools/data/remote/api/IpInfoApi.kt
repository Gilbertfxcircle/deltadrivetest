package com.deltaplax.nettools.data.remote.api

import com.deltaplax.nettools.data.remote.model.IpDetailsResponse
import com.deltaplax.nettools.data.remote.model.IpifyResponse
import retrofit2.http.GET
import retrofit2.http.Url

/**
 * Public IP / geolocation lookups. Uses absolute @Url values so multiple free
 * HTTPS providers can be queried without a shared base URL.
 */
interface IpInfoApi {

    /** Full public IP details (geo + ASN). Pass empty for "my IP" or a specific IP. */
    @GET
    suspend fun ipDetails(@Url url: String = "https://ipwho.is/"): IpDetailsResponse

    /** Lightweight public IP fallback. */
    @GET
    suspend fun publicIp(@Url url: String = "https://api.ipify.org?format=json"): IpifyResponse
}
