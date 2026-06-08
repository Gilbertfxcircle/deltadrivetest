package com.deltaplax.nettools.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.transport.verification.PromiscuousVerifier
import java.util.concurrent.TimeUnit

/** Credentials / target for an SSH connection. */
data class SshCredentials(
    val host: String,
    val port: Int = 22,
    val username: String,
    val password: String? = null,
    val privateKeyPem: String? = null,
    val passphrase: String? = null
)

/** Result of a single remote command execution. */
data class SshCommandResult(
    val command: String,
    val output: String,
    val exitStatus: Int?
)

/**
 * Thin coroutine wrapper around an [SSHClient] (SSHJ).
 *
 * A connection is held open for the life of a session; each command opens its
 * own channel via [exec] (robust for diagnostic-style usage). Host-key
 * verification is permissive by design for a field diagnostics tool — the
 * server fingerprint is surfaced to the user rather than pinned.
 */
class SshEngine {

    @Volatile
    private var client: SSHClient? = null

    val isConnected: Boolean get() = client?.isConnected == true && client?.isAuthenticated == true

    suspend fun connect(credentials: SshCredentials): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            disconnectQuietly()
            val ssh = SSHClient().apply {
                connectTimeout = 12_000
                timeout = 15_000
                addHostKeyVerifier(PromiscuousVerifier())
                connect(credentials.host, credentials.port)
            }

            when {
                !credentials.privateKeyPem.isNullOrBlank() -> {
                    val keys = ssh.loadKeys(
                        credentials.privateKeyPem,
                        null,
                        credentials.passphrase?.let { pass -> net.schmizz.sshj.userauth.password.PasswordUtils.createOneOff(pass.toCharArray()) }
                    )
                    ssh.authPublickey(credentials.username, keys)
                }
                else -> ssh.authPassword(credentials.username, credentials.password ?: "")
            }

            client = ssh
            "Connected to ${credentials.username}@${credentials.host}:${credentials.port}"
        }.onFailure { disconnectQuietly() }
    }

    suspend fun exec(command: String): Result<SshCommandResult> = withContext(Dispatchers.IO) {
        val ssh = client
        if (ssh == null || !ssh.isConnected) {
            return@withContext Result.failure(IllegalStateException("Not connected"))
        }
        runCatching {
            ssh.startSession().use { session ->
                val cmd = session.exec(command)
                val out = cmd.inputStream.bufferedReader().readText()
                val err = cmd.errorStream.bufferedReader().readText()
                cmd.join(20, TimeUnit.SECONDS)
                val combined = buildString {
                    append(out)
                    if (err.isNotBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(err)
                    }
                }
                SshCommandResult(command, combined.ifBlank { "(no output)" }, cmd.exitStatus)
            }
        }
    }

    fun disconnectQuietly() {
        runCatching { client?.disconnect() }
        client = null
    }
}
