package com.deltaplax.nettools.core.model

/** Aggregated public-IP details surfaced by the IP Tools and Dashboard. */
data class IpInfo(
    val publicIp: String,
    val type: String? = null,
    val city: String? = null,
    val region: String? = null,
    val country: String? = null,
    val countryCode: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val asn: Long? = null,
    val org: String? = null,
    val isp: String? = null,
    val timezone: String? = null
) {
    val location: String
        get() = listOfNotNull(city, region, country).filter { it.isNotBlank() }.joinToString(", ")
}
