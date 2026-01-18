package com.example.chatmessenger

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
object EncryptionHelper {

    private const val SECRET_KEY = "1234567890123456" // 16 حرفاً
    private const val ALGORITHM = "AES"

    fun encrypt(data: String): String {
        try {
            val key = SecretKeySpec(SECRET_KEY.toByteArray(), ALGORITHM)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val encryptedBytes = cipher.doFinal(data.toByteArray())
            return Base64.encodeToString(encryptedBytes, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            return data
        }
    }
    fun decrypt(data: String): String {
        try {
            val key = SecretKeySpec(SECRET_KEY.toByteArray(), ALGORITHM)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key)
            val decodedBytes = Base64.decode(data, Base64.DEFAULT)
            return String(cipher.doFinal(decodedBytes))
        } catch (e: Exception) {
            return data
        }
    }
}