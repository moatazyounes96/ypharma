package com.younes.pharmadex.data

import org.json.JSONObject
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * The publisher's signature over a catalogue file's own description.
 *
 * A sha256 in the same version file proves nothing about who wrote it: whoever can replace the file
 * can replace the hash beside it. So the version file now carries a signature made with a private key
 * that never leaves the release side, and the app holds only the matching public key, pinned in the
 * build. The signature covers a fixed, ordered list of fields (the same list the signing tool writes,
 * one `key=value` per line after a scheme line), including the sha256 of the compressed file, so a
 * swapped file, an edited version number and an older build all fail the same check.
 *
 * Two algorithms, named by the manifest and not by the app: `ES256` (ECDSA P-256 with SHA-256, which
 * every phone this app supports can verify) and `Ed25519` (smaller, but Android only gained a platform
 * verifier at API 33, so it is offered rather than assumed).
 *
 * What this is not: it does not hide the file (encryption does that), and it does not prove the file is
 * the newest one - a signature is valid forever, so recency is [Verdict.Rollback]'s job.
 */
object CatalogueManifest {

    /** The first line of the signed bytes. Changing the field list means changing this too. */
    const val SCHEME = "pd-db-manifest-v1"

    /** The fields, in this order, exactly as the signing tool writes them. */
    val FIELDS = listOf("part", "version", "built", "file", "codec", "bytes", "db_bytes", "sha256", "db_sha256")

    sealed class Verdict {
        /** Signature good, key known, and the file is not older than the copy on the phone. */
        object Trusted : Verdict()

        /** Not a manifest we can read: a field is missing or not a number. */
        object Malformed : Verdict()

        /** Signed by a key this build does not carry. Never a reason to delete what the phone has. */
        object UnknownKey : Verdict()

        /** A real algorithm, but not one this build verifies. */
        object UnsupportedAlgorithm : Verdict()

        /** The bytes and the signature do not agree: a changed field, a different file, or a forged sig. */
        object BadSignature : Verdict()

        /** Genuine, but older than the copy already installed: a replay, not an update. */
        class Rollback(val version: Long, val installed: Long) : Verdict()
    }

    /** The bytes the publisher signs, rebuilt from the manifest. Field order is the signature. */
    fun canonical(manifest: JSONObject): ByteArray {
        val sb = StringBuilder(SCHEME).append('\n')
        for (f in FIELDS) {
            val v = when (f) {
                "version", "bytes", "db_bytes" -> manifest.optLong(f, Long.MIN_VALUE).toString()
                else -> manifest.optString(f, "")
            }
            sb.append(f).append('=').append(v).append('\n')
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    /** A pinned key, as the app carries it: the identifier the manifest names, and the key itself. */
    class Pinned(val keyId: String, val publicKey: PublicKey)

    /** The pinned key from the base64 X.509 (SPKI) blob a build embeds. */
    fun pinnedKey(keyId: String, spkiBase64: String): Pinned {
        val der = Base64.getDecoder().decode(spkiBase64.trim())
        val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(der))
        return Pinned(keyId, key)
    }

    /**
     * The whole check, in the order that refuses cheaply first: read it, is the key ours, can we
     * verify the algorithm, do the bytes match the signature, and finally is it newer than what the
     * phone already has. Nothing here touches a file.
     */
    fun verify(
        manifestJson: String,
        pinned: Pinned,
        installedVersion: Long = 0L,
        algorithms: Set<String> = supportedAlgorithms(),
    ): Verdict {
        val manifest = try {
            JSONObject(manifestJson)
        } catch (_: Exception) {
            return Verdict.Malformed
        }
        if (FIELDS.any { !manifest.has(it) }) return Verdict.Malformed
        if (manifest.optLong("version", 0L) <= 0L) return Verdict.Malformed
        if (manifest.optString("key_id") != pinned.keyId) return Verdict.UnknownKey
        val alg = manifest.optString("alg")
        if (alg !in algorithms) return Verdict.UnsupportedAlgorithm
        val sig = try {
            Base64.getUrlDecoder().decode(manifest.optString("sig"))
        } catch (_: Exception) {
            return Verdict.Malformed
        }
        val ok = try {
            val s = Signature.getInstance(jcaName(alg))
            s.initVerify(pinned.publicKey)
            s.update(canonical(manifest))
            s.verify(sig)
        } catch (_: Exception) {
            false
        }
        if (!ok) return Verdict.BadSignature
        val version = manifest.optLong("version", 0L)
        if (installedVersion > 0L && version <= installedVersion) return Verdict.Rollback(version, installedVersion)
        return Verdict.Trusted
    }

    /** JCA names: the platform spells the same two algorithms differently from the manifest. */
    fun jcaName(alg: String): String = when (alg) {
        "ES256" -> "SHA256withECDSA"
        "Ed25519" -> "Ed25519"
        else -> alg
    }

    /** What this device can actually verify. Ed25519 needs API 33 or a backport, so it is asked for. */
    fun supportedAlgorithms(): Set<String> {
        val out = LinkedHashSet<String>()
        out.add("ES256")
        try {
            Signature.getInstance("Ed25519")
            out.add("Ed25519")
        } catch (_: Exception) {
            // Older platform: ES256 is the one that is always there.
        }
        return out
    }
}
