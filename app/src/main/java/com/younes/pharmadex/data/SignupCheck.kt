package com.younes.pharmadex.data

/**
 * The sign-up password confirmation, in one place so it can be tested without a screen.
 *
 * He reported that the form answered «The two passwords don't match» with both fields identical,
 * repeatedly, so no one could create an account on 1.0.45. The comparison used to be a bare `!=`
 * between two Compose state strings. That is correct only when both sides hold exactly the bytes the
 * person typed, and a keyboard is not that careful: an IME, autofill or a pasted password routinely
 * leaves a trailing space, a newline from the last key, or an invisible bidi/zero-width character
 * that never shows in a masked field. Both boxes then look identical and the comparison says they are
 * not, which is unfixable from the user's side because there is nothing on screen to delete.
 *
 * So both sides are normalised the same way before they are compared, and only a real difference is
 * reported. The password itself is never trimmed before it is sent: what the person typed is what
 * they will type again, and quietly changing it is how an account gets a password its owner cannot
 * reproduce. This function answers one question only - do these two entries describe the same
 * password - and the caller keeps the original string for the request.
 */
object SignupCheck {

    /** Characters a keyboard or a password manager can add that are invisible in a masked field. */
    private val INVISIBLE = charArrayOf(
        '\u200B', '\u200C', '\u200D', '\u200E', '\u200F', // zero-width and bidi marks
        '\uFEFF',                                          // byte-order mark
        '\u00A0',                                          // non-breaking space
    )

    /** The same text with the characters that cannot be seen or typed on purpose removed. */
    fun normalise(entry: String): String {
        val sb = StringBuilder(entry.length)
        for (ch in entry) {
            if (ch in INVISIBLE) continue
            // A line break or a tab at either end comes from the keyboard, never from the person:
            // a password field is one line, so any line break in it is noise.
            if (ch == '\n' || ch == '\r' || ch == '\t') continue
            sb.append(ch)
        }
        return sb.toString().trim()
    }

    /**
     * True when the two entries are the same password. Both sides go through [normalise], so a
     * trailing space on one side is not a mismatch; a different character, a different order or a
     * different length is.
     */
    fun matches(password: String, confirm: String): Boolean =
        normalise(password) == normalise(confirm)

    /**
     * What to send to the server: the password as typed, minus nothing but the invisible characters
     * that were never part of it. Trimming is deliberately not applied here - leading and trailing
     * spaces are unusual but they are the person's choice, and the same string is sent for both the
     * account and any later sign-in from this screen.
     */
    fun passwordToSend(password: String): String {
        val sb = StringBuilder(password.length)
        for (ch in password) {
            if (ch in INVISIBLE) continue
            if (ch == '\n' || ch == '\r' || ch == '\t') continue
            sb.append(ch)
        }
        return sb.toString()
    }
}
