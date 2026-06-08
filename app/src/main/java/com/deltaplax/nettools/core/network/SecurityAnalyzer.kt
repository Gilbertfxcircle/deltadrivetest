package com.deltaplax.nettools.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class SslCertInfo(
    val host: String,
    val subject: String,
    val issuer: String,
    val validFrom: String,
    val validTo: String,
    val daysUntilExpiry: Long,
    val expired: Boolean,
    val protocol: String,
    val cipherSuite: String,
    val signatureAlgorithm: String,
    val sans: List<String>
)

data class SecurityHeader(
    val name: String,
    val present: Boolean,
    val value: String?
)

data class HeaderReport(
    val url: String,
    val statusCode: Int,
    val server: String?,
    val headers: List<SecurityHeader>,
    val grade: String
)

/**
 * Read-only security inspection: TLS certificate details (raw [SSLSocket]) and
 * HTTP security-header analysis (OkHttp). Both are passive and safe.
 */
class SecurityAnalyzer(private val okHttpClient: OkHttpClient) {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val trackedHeaders = listOf(
        "Strict-Transport-Security",
        "Content-Security-Policy",
        "X-Frame-Options",
        "X-Content-Type-Options",
        "Referrer-Policy",
        "Permissions-Policy"
    )

    suspend fun checkCertificate(host: String, port: Int = 443): Result<SslCertInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanHost = host.removePrefix("https://").removePrefix("http://").substringBefore("/")
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                (factory.createSocket(cleanHost, port) as SSLSocket).use { socket ->
                    socket.soTimeout = 10_000
                    socket.startHandshake()
                    val session = socket.session
                    val cert = session.peerCertificates.firstOrNull() as? X509Certificate
                        ?: error("No X.509 certificate presented")
                    val now = System.currentTimeMillis()
                    val expiry = cert.notAfter.time
                    val days = (expiry - now) / (1000L * 60 * 60 * 24)
                    SslCertInfo(
                        host = cleanHost,
                        subject = cert.subjectX500Principal.name,
                        issuer = cert.issuerX500Principal.name,
                        validFrom = dateFmt.format(cert.notBefore),
                        validTo = dateFmt.format(Date(expiry)),
                        daysUntilExpiry = days,
                        expired = now > expiry || now < cert.notBefore.time,
                        protocol = session.protocol,
                        cipherSuite = session.cipherSuite,
                        signatureAlgorithm = cert.sigAlgName,
                        sans = runCatching {
                            cert.subjectAlternativeNames?.mapNotNull { it.getOrNull(1)?.toString() } ?: emptyList()
                        }.getOrDefault(emptyList())
                    )
                }
            }
        }

    suspend fun analyzeHeaders(rawUrl: String): Result<HeaderReport> = withContext(Dispatchers.IO) {
        runCatching {
            val url = if (rawUrl.startsWith("http")) rawUrl else "https://$rawUrl"
            val request = Request.Builder().url(url).head().build()
            val client = okHttpClient.newBuilder()
                .callTimeout(15, TimeUnit.SECONDS)
                .build()
            client.newCall(request).execute().use { response ->
                val headers = trackedHeaders.map { name ->
                    val value = response.header(name)
                    SecurityHeader(name, value != null, value)
                }
                val presentCount = headers.count { it.present }
                HeaderReport(
                    url = url,
                    statusCode = response.code,
                    server = response.header("Server"),
                    headers = headers,
                    grade = gradeFor(presentCount, trackedHeaders.size)
                )
            }
        }
    }

    private fun gradeFor(present: Int, total: Int): String {
        val ratio = present.toDouble() / total
        return when {
            ratio >= 0.85 -> "A"
            ratio >= 0.65 -> "B"
            ratio >= 0.45 -> "C"
            ratio >= 0.25 -> "D"
            else -> "F"
        }
    }
}
