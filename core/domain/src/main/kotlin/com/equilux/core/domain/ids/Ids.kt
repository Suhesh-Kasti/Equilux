package com.equilux.core.domain.ids

import java.security.SecureRandom

object Ids {
    private const val ID_LENGTH = 15
    private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
    private val random = SecureRandom()

    fun newId(): String {
        val chars = CharArray(ID_LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] }
        return String(chars)
    }
}
