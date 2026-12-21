package app.ribbon.crypto

import android.content.Context
import android.util.Base64
import com.lambdapioneer.argon2kt.Argon2Kt
import com.lambdapioneer.argon2kt.Argon2Mode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.math.min

class SetupResult(val dek: ByteArray, val recoveryKey: String)

/**
 * Key structure: a random 256-bit DEK encrypts the database. Each security answer
 * (Argon2id) and the recovery key wrap the DEK separately; any one unwraps it.
 * Wrapped keys, salts and question text live in key-store.json next to the database.
 */
class KeyVault(context: Context) {
    private val file = File(context.filesDir, "key-store.json")
    private val prefs = context.getSharedPreferences("lock_state", Context.MODE_PRIVATE)
    private val rng = SecureRandom()
    private val argon = Argon2Kt()

    /** Present until the person confirms they saved the recovery key. */
    private val pending = File(context.filesDir, "setup-pending")

    val isPending: Boolean get() = pending.exists()
    val isSetUp: Boolean get() = file.exists() && !isPending

    fun confirmSetup() {
        pending.delete()
    }

    fun questions(): List<String> {
        val q = JSONObject(file.readText()).getJSONArray("questions")
        return List(q.length()) { q.getJSONObject(it).getString("q") }
    }

    fun validate(pairs: List<Pair<String, String>>): String? {
        if (pairs.size < MIN_QUESTIONS) return "Add at least $MIN_QUESTIONS questions."
        if (pairs.any { it.first.isBlank() }) return "Every question needs text."
        val norm = pairs.map { normalize(it.second) }
        if (norm.any { it.length < 4 }) return "Each answer needs at least 4 characters."
        if (norm.toSet().size != norm.size) return "Each answer must be different."
        return null
    }

    fun setup(pairs: List<Pair<String, String>>): SetupResult {
        val dek = rand(32)
        val recovery = rand(32)
        val qs = JSONArray()
        for ((q, a) in pairs) {
            val salt = rand(16)
            val (nonce, ct) = wrap(kdf(a, salt, KDF_M, KDF_T), dek)
            qs.put(
                JSONObject().put("q", q.trim()).put("salt", b64(salt))
                    .put("n", b64(nonce)).put("w", b64(ct))
            )
        }
        val (rn, rc) = wrap(recovery, dek)
        val root = JSONObject().put("v", 1).put("m", KDF_M).put("t", KDF_T)
            .put("questions", qs).put("recovery", JSONObject().put("n", b64(rn)).put("w", b64(rc)))
        val tmp = File(file.parentFile, "key-store.json.tmp")
        tmp.writeText(root.toString())
        pending.createNewFile()
        check(tmp.renameTo(file)) { "Could not write key store" }
        return SetupResult(dek, formatKey(recovery))
    }

    fun unlockWithAnswer(index: Int, answer: String): ByteArray? {
        val root = JSONObject(file.readText())
        val q = root.getJSONArray("questions").getJSONObject(index)
        val kek = kdf(answer, unb64(q.getString("salt")), root.getInt("m"), root.getInt("t"))
        return unwrap(kek, unb64(q.getString("n")), unb64(q.getString("w")))
    }

    fun unlockWithRecovery(text: String): ByteArray? {
        val hex = text.filter { it.isLetterOrDigit() }
        if (hex.length != 64) return null
        val kek = try {
            ByteArray(32) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        } catch (e: NumberFormatException) {
            return null
        }
        val r = JSONObject(file.readText()).getJSONObject("recovery")
        return unwrap(kek, unb64(r.getString("n")), unb64(r.getString("w")))
    }

    // Backoff: 0, 0, 5 s, 15 s, 30 s, 1 min, then doubling to a 15-minute cap. Persists across restarts.
    fun remainingLockMs(): Long = max(0L, prefs.getLong("lock_until", 0L) - System.currentTimeMillis())

    fun recordFailure(): Int {
        val n = prefs.getInt("fails", 0) + 1
        val s = when {
            n <= 2 -> 0
            n == 3 -> 5
            n == 4 -> 15
            n == 5 -> 30
            n == 6 -> 60
            else -> min(900, 60 shl min(n - 6, 5))
        }
        prefs.edit().putInt("fails", n).putLong("lock_until", System.currentTimeMillis() + s * 1000L).commit()
        return s
    }

    fun recordSuccess() {
        prefs.edit().clear().commit()
    }

    private fun rand(n: Int) = ByteArray(n).also { rng.nextBytes(it) }

    private fun kdf(answer: String, salt: ByteArray, m: Int, t: Int): ByteArray =
        argon.hash(
            mode = Argon2Mode.ARGON2_ID,
            password = normalize(answer).toByteArray(Charsets.UTF_8),
            salt = salt,
            tCostInIterations = t,
            mCostInKibibyte = m,
            parallelism = 1,
            hashLengthInBytes = 32
        ).rawHashAsByteArray()

    private fun wrap(kek: ByteArray, dek: ByteArray): Pair<ByteArray, ByteArray> {
        val nonce = rand(12)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(kek, "AES"), GCMParameterSpec(128, nonce))
        return nonce to c.doFinal(dek)
    }

    private fun unwrap(kek: ByteArray, nonce: ByteArray, ct: ByteArray): ByteArray? = try {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(kek, "AES"), GCMParameterSpec(128, nonce))
        c.doFinal(ct)
    } catch (e: GeneralSecurityException) {
        null
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun unb64(s: String) = Base64.decode(s, Base64.NO_WRAP)
    private fun formatKey(b: ByteArray) =
        b.joinToString("") { "%02X".format(it) }.chunked(4).joinToString("-")

    companion object {
        const val MIN_QUESTIONS = 3
        private const val KDF_M = 64 * 1024
        private const val KDF_T = 3

        /** NFKC, trim, collapse whitespace, case-fold. Strict, not fuzzy. */
        fun normalize(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFKC).trim()
                .replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
    }
}
