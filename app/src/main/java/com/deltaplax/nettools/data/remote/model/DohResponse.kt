package com.deltaplax.nettools.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** Cloudflare / Google DNS-over-HTTPS JSON response. */
@JsonClass(generateAdapter = true)
data class DohResponse(
    @Json(name = "Status") val status: Int = 0,
    @Json(name = "Answer") val answer: List<Answer>? = null,
    @Json(name = "Authority") val authority: List<Answer>? = null
) {
    @JsonClass(generateAdapter = true)
    data class Answer(
        @Json(name = "name") val name: String? = null,
        @Json(name = "type") val type: Int = 0,
        @Json(name = "TTL") val ttl: Int = 0,
        @Json(name = "data") val data: String? = null
    )
}
