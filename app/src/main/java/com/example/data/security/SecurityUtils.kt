package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

object SecurityUtils {
    private val secureRandom = SecureRandom()
    private val uidAlphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val inviteAlphabet = "abcdefghjkmnpqrstuvwxyz23456789"

    fun newId(): String = UUID.randomUUID().toString()

    fun generatePublicUid(): String {
        val part1 = buildString { repeat(4) { append(uidAlphabet[secureRandom.nextInt(uidAlphabet.length)]) } }
        val part2 = buildString { repeat(4) { append(uidAlphabet[secureRandom.nextInt(uidAlphabet.length)]) } }
        return "BC-$part1-$part2"
    }

    fun normalizeUid(input: String): String =
        input.trim().uppercase().replace(" ", "")

    fun generateInviteToken(): String =
        buildString {
            repeat(12) { append(inviteAlphabet[secureRandom.nextInt(inviteAlphabet.length)]) }
        }

    fun hashSecret(plain: String): String {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val digest = sha256(salt, plain)
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val hashB64 = Base64.getEncoder().encodeToString(digest)
        return "$saltB64:$hashB64"
    }

    fun verifySecret(plain: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = Base64.getDecoder().decode(parts[0])
            val expected = Base64.getDecoder().decode(parts[1])
            val actual = sha256(salt, plain)
            MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun sha256(salt: ByteArray, value: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(value.toByteArray(Charsets.UTF_8))
        return md.digest()
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 6 && !trimmed.contains(" ")
    }

    fun isValidPassword(password: String): Boolean = password.length >= 8
}
