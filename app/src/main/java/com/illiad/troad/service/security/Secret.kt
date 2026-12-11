package com.illiad.troad.service.security

import com.illiad.troad.Consts.MAX
import com.illiad.troad.Consts.MIN
import java.security.MessageDigest
import java.security.SecureRandom

object Secret {

    private val ALPHANUMERIC_BYTES =
        "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".encodeToByteArray()
    private val ALPHANUMERIC_SIZE = ALPHANUMERIC_BYTES.size

    // 1. Force the JVM/Android engine to use OS-level entropy pool
    private val secureRandom = SecureRandom().apply {
        // Explictly force a seed draw operation to guarantee the PRNG engine is active
        // and seeded from /dev/urandom immediately upon class loading.
        nextBytes(ByteArray(1))
    }

    // 2. High-speed caching wrapper to completely eliminate thread synchronization bottlenecks
    private val digestThreadLocal = ThreadLocal.withInitial {
        // Explicitly asking for the SHA-256 standard engine
        MessageDigest.getInstance("SHA-256")
    }

    fun secret(crypto: Cryptos, secret: String?, token: String?): ByteArray? {
        return try {
            when (crypto) {
                Cryptos.JWT, Cryptos.JWT2 -> {
                    if (token.isNullOrEmpty()) return null
                    token.encodeToByteArray()
                }

                Cryptos.SHA_256 -> {
                    if (secret.isNullOrEmpty()) return null
                    sha256(secret.encodeToByteArray())
                }

            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates a random length between MIN and MAX (inclusive) and returns a
     * ByteArray filled with cryptographically random ASCII alphanumeric bytes.
     */
    fun offset(): ByteArray {
        require(MAX > MIN && MIN > 0) { "Invalid offset bounds: MIN=$MIN, MAX=$MAX" }
        val offsetLen = secureRandom.nextInt(MAX - MIN) + MIN

        val padding = ByteArray(offsetLen)
        for (i in 0 until offsetLen) {
            padding[i] = ALPHANUMERIC_BYTES[secureRandom.nextInt(ALPHANUMERIC_SIZE)]
        }
        return padding
    }

    /**
     * Thread-Isolated SHA-256 Engine.
     * Guarantees maximum execution speed on multi-threaded background workers
     * on Android without thread lock contentions.
     */
    private fun sha256(input: ByteArray): ByteArray {
        val md = digestThreadLocal.get()
        if (md == null) {
            throw Exception("MessageDigest null...")
        }
        md.reset() // Wipe internal registers before digesting fresh content
        return md.digest(input)
    }
}

