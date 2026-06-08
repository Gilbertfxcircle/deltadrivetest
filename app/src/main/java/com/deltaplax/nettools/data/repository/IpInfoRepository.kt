package com.deltaplax.nettools.data.repository

import com.deltaplax.nettools.core.model.IpInfo
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.data.remote.api.IpInfoApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fetches public IP / geolocation / ASN details with a graceful fallback. */
class IpInfoRepository(
    private val api: IpInfoApi,
    private val networkInfoProvider: NetworkInfoProvider
) {

    /** Returns details for the device's own public IP, or a specific [ip] if given. */
    suspend fun lookup(ip: String? = null): Result<IpInfo> = withContext(Dispatchers.IO) {
        val url = if (ip.isNullOrBlank()) "https://ipwho.is/" else "https://ipwho.is/$ip"
        runCatching {
            val r = api.ipDetails(url)
            val resolvedIp = r.ip ?: api.publicIp().ip ?: "Unknown"
            IpInfo(
                publicIp = resolvedIp,
                type = r.type,
                city = r.city,
                region = r.region,
                country = r.country,
                countryCode = r.countryCode,
                latitude = r.latitude,
                longitude = r.longitude,
                asn = r.connection?.asn,
                org = r.connection?.org,
                isp = r.connection?.isp,
                timezone = r.timezone?.id
            )
        }.recoverCatching {
            // Last-resort fallback: at least surface the public IP.
            val ipOnly = api.publicIp().ip ?: throw it
            IpInfo(publicIp = ipOnly)
        }
    }
}
