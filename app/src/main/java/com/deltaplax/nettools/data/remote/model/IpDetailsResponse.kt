package com.deltaplax.nettools.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Response model for https://ipwho.is/ (free, HTTPS, no API key).
 * Provides public IP + geolocation + ASN information in a single call.
 */
@JsonClass(generateAdapter = true)
data class IpDetailsResponse(
    @Json(name = "ip") val ip: String? = null,
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "type") val type: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "region") val region: String? = null,
    @Json(name = "city") val city: String? = null,
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "connection") val connection: Connection? = null,
    @Json(name = "timezone") val timezone: Timezone? = null
) {
    @JsonClass(generateAdapter = true)
    data class Connection(
        @Json(name = "asn") val asn: Long? = null,
        @Json(name = "org") val org: String? = null,
        @Json(name = "isp") val isp: String? = null,
        @Json(name = "domain") val domain: String? = null
    )

    @JsonClass(generateAdapter = true)
    data class Timezone(
        @Json(name = "id") val id: String? = null,
        @Json(name = "utc") val utc: String? = null
    )
}

/** Response model for https://api.ipify.org?format=json (public IP fallback). */
@JsonClass(generateAdapter = true)
data class IpifyResponse(
    @Json(name = "ip") val ip: String? = null
)
