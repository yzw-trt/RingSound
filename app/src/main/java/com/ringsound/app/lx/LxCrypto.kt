package com.ringsound.app.lx

import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import java.util.zip.Deflater
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object LxCrypto {
    private val random = SecureRandom()

    fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    fun unb64(text: String): ByteArray = Base64.decode(text, Base64.DEFAULT)

    fun strToB64(value: String, encoding: String): String {
        val bytes = when (encoding.lowercase()) {
            "base64" -> unb64(value)
            "hex" -> hexToBytes(value)
            "binary", "latin1" -> value.toByteArray(Charsets.ISO_8859_1)
            else -> value.toByteArray(Charsets.UTF_8)
        }
        return b64(bytes)
    }

    fun b64ToBin(b64: String): String = String(unb64(b64), Charsets.ISO_8859_1)

    fun binToB64(bin: String): String = b64(bin.toByteArray(Charsets.ISO_8859_1))

    fun bytesToStr(b64: String, format: String): String {
        val bytes = unb64(b64)
        return when (format.lowercase()) {
            "hex" -> bytes.joinToString("") { "%02x".format(it) }
            "base64" -> b64(bytes)
            "binary", "latin1" -> String(bytes, Charsets.ISO_8859_1)
            else -> String(bytes, Charsets.UTF_8)
        }
    }

    fun md5(text: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun randomBytes(size: Int): String {
        val bytes = ByteArray(size.coerceIn(0, 4096))
        random.nextBytes(bytes)
        return b64(bytes)
    }

    fun aesEncrypt(dataB64: String, mode: String, keyB64: String, ivB64: String): String {
        val data = unb64(dataB64)
        val key = unb64(keyB64)
        val transformation = when (mode.lowercase()) {
            "aes-128-cbc", "aes-192-cbc", "aes-256-cbc" -> "AES/CBC/PKCS5Padding"
            "aes-128-ecb", "aes-192-ecb", "aes-256-ecb" -> "AES/ECB/PKCS5Padding"
            else -> mode.replace("aes-", "AES/").uppercase().let {
                if (it.contains("/")) it else "AES/CBC/PKCS5Padding"
            }
        }
        val cipher = Cipher.getInstance(
            when {
                mode.contains("ecb", ignoreCase = true) -> "AES/ECB/PKCS5Padding"
                mode.contains("cbc", ignoreCase = true) -> "AES/CBC/PKCS5Padding"
                else -> transformation
            },
        )
        val keySpec = SecretKeySpec(key, "AES")
        if (mode.contains("ecb", ignoreCase = true)) {
            cipher.init(Cipher.ENCRYPT_MODE, keySpec)
        } else {
            val iv = if (ivB64.isBlank()) ByteArray(16) else unb64(ivB64)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, IvParameterSpec(iv))
        }
        return b64(cipher.doFinal(data))
    }

    fun rsaEncrypt(dataB64: String, pem: String): String {
        val data = unb64(dataB64)
        val padded = ByteArray(128)
        val copy = data.size.coerceAtMost(128)
        System.arraycopy(data, 0, padded, 128 - copy, copy)
        val publicKey = parsePublicKey(pem)
        val cipher = Cipher.getInstance("RSA/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        return b64(cipher.doFinal(padded))
    }

    fun inflate(dataB64: String): String {
        val inflater = Inflater()
        inflater.setInput(unb64(dataB64))
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && inflater.needsInput()) break
            out.write(buf, 0, n)
        }
        inflater.end()
        return b64(out.toByteArray())
    }

    fun deflate(dataB64: String): String {
        val deflater = Deflater()
        deflater.setInput(unb64(dataB64))
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            out.write(buf, 0, n)
        }
        deflater.end()
        return b64(out.toByteArray())
    }

    private fun parsePublicKey(pem: String): java.security.PublicKey {
        val cleaned = pem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN RSA PUBLIC KEY-----", "")
            .replace("-----END RSA PUBLIC KEY-----", "")
            .replace("\\s".toRegex(), "")
        val decoded = Base64.decode(cleaned, Base64.DEFAULT)
        return try {
            KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(decoded))
        } catch (_: Exception) {
            // PKCS#1 fallback: wrap modulus/exponent is uncommon; retry as X509 after stripping.
            KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(decoded))
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return out
    }

    @Suppress("unused")
    private fun readFully(input: ByteArrayInputStream): ByteArray = input.readBytes()

    @Suppress("unused")
    private fun unusedBigInt(v: BigInteger) = v
}
