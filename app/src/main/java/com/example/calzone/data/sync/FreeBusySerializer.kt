package com.example.calzone.data.sync

import com.example.calzone.data.db.EventEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class FreeBusySlot(
    val dateIso    : String,
    val startHour  : Int,
    val startMinute: Int,
    val endHour    : Int,
    val endMinute  : Int,
    val titleHash  : String   // SHA-256 of title — keeps titles private
)

@Serializable
data class FreeBusyPacket(
    val ownerHash : String,   // SHA-256 of device id — anonymous
    val slots     : List<FreeBusySlot>
)

/**
 * Serializes a list of events into a compact, privacy-preserving free/busy JSON payload.
 * Titles are SHA-256 hashed. The JSON is then encrypted with AES-GCM.
 */
@Singleton
class FreeBusySerializer @Inject constructor() {

    private val json = Json { ignoreUnknownKeys = true }

    /** Converts events in [dateRange] to encrypted bytes ready for BLE/WiFi-Direct broadcast. */
    fun serialize(events: List<EventEntity>, dateRange: ClosedRange<LocalDate>): ByteArray {
        val slots = events.mapNotNull { e ->
            val date = runCatching { LocalDate.parse(e.startTimeIso.take(10)) }.getOrNull() ?: return@mapNotNull null
            if (date !in dateRange) return@mapNotNull null
            val (sh, sm) = parseHm(e.startTimeIso)
            val (eh, em) = parseHm(e.endTimeIso)
            FreeBusySlot(
                dateIso     = date.toString(),
                startHour   = sh,
                startMinute = sm,
                endHour     = eh,
                endMinute   = em,
                titleHash   = sha256(e.title)
            )
        }
        val packet  = FreeBusyPacket(ownerHash = sha256(android.os.Build.FINGERPRINT), slots = slots)
        val payload = json.encodeToString(packet).toByteArray()
        return encryptAesGcm(payload)
    }

    /** Decrypts and deserialises an incoming free/busy packet. Returns null if decryption fails. */
    fun deserialize(data: ByteArray, key: SecretKey): FreeBusyPacket? =
        runCatching {
            val plain = decryptAesGcm(data, key)
            json.decodeFromString<FreeBusyPacket>(String(plain))
        }.getOrNull()

    // ── Crypto helpers ───────────────────────────────────────────────────────

    private val sessionKey: SecretKey by lazy {
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }

    fun provideSessionKey(): SecretKey = sessionKey

    private fun encryptAesGcm(data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, sessionKey)
        val iv         = cipher.iv
        val ciphertext = cipher.doFinal(data)
        // Prepend 12-byte IV to the ciphertext
        return iv + ciphertext
    }

    private fun decryptAesGcm(data: ByteArray, key: SecretKey): ByteArray {
        require(data.size > 12) { "Ciphertext too short" }
        val iv         = data.sliceArray(0 until 12)
        val ciphertext = data.sliceArray(12 until data.size)
        val cipher     = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    // ── Parse helpers ────────────────────────────────────────────────────────

    private fun parseHm(iso: String): Pair<Int, Int> {
        return runCatching {
            val t = iso.substring(11, 16)   // "HH:mm"
            t.split(":").let { (h, m) -> h.toInt() to m.toInt() }
        }.getOrDefault(0 to 0)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes  = digest.digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
