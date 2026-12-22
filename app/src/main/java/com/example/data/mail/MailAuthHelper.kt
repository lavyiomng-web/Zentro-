package com.example.data.mail

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Security helper for local Mr Mail (@mrsearcher.mail) accounts.
 * Uses per-account CSPRNG salt + SHA-256 hashing so plaintext passwords are never stored.
 */
object MailAuthHelper {

  const val MAIL_DOMAIN = "zentro.mail"
  private val USERNAME_REGEX = Regex("^[a-z0-9][a-z0-9._-]{2,29}$")

  fun normalizeEmail(input: String): String {
    val clean = input.trim().lowercase()
    return if (clean.contains('@')) clean else "$clean@$MAIL_DOMAIN"
  }

  fun validateUsername(raw: String): String? {
    val clean = raw.trim().lowercase().substringBefore('@')
    if (clean.length < 3) return "Username must be at least 3 characters."
    if (!USERNAME_REGEX.matches(clean)) {
      return "Use letters, numbers, dots, hyphens, or underscores only."
    }
    return null
  }

  fun generateSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashPassword(password: String, saltBase64: String): String {
    val md = MessageDigest.getInstance("SHA-256")
    md.update(Base64.decode(saltBase64, Base64.NO_WRAP))
    val digest = md.digest(password.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(digest, Base64.NO_WRAP)
  }

  fun verifyPassword(password: String, saltBase64: String, expectedHash: String): Boolean {
    val actual = hashPassword(password, saltBase64)
    return MessageDigest.isEqual(
      actual.toByteArray(Charsets.UTF_8),
      expectedHash.toByteArray(Charsets.UTF_8),
    )
  }
}
