package com.younes.pharmadex.data

/**
 * One place for the username rules, shared by signup, profile settings and the first-run prompt.
 * The server keeps the same shape (3-30 characters, lowercase letters, digits, dot and underscore,
 * unique, some words reserved) and owns uniqueness plus the 40-day change cooldown, so the app and
 * the server can never disagree about what a valid username looks like.
 */
object Username {
    const val MIN = 3
    const val MAX = 30
    const val COOLDOWN_DAYS = 40

    // Names that must not be claimed by a member: routes, support identities and admin words.
    private val reserved = setOf(
        "admin", "administrator", "root", "support", "help", "pharmadex", "talk", "system",
        "moderator", "mod", "staff", "team", "official", "security", "api", "null", "undefined",
        "me", "you", "user", "guest", "settings", "profile", "login", "signup"
    )

    /**
     * For a text field while the person types: same as [normalize] but a trailing dot or underscore is kept,
     * otherwise the separator is eaten the moment it is typed and "karim_fathy" can never be entered.
     * [error] still rejects a name that ends with one, so it is never saved by accident.
     */
    fun typing(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.trim().lowercase()) {
            if (ch in 'a'..'z' || ch in '0'..'9' || ch == '.' || ch == '_') sb.append(ch)
        }
        var s = sb.toString()
        while (s.startsWith(".") || s.startsWith("_")) s = s.drop(1)
        while (s.contains("..")) s = s.replace("..", ".")
        while (s.contains("__")) s = s.replace("__", "_")
        return s
    }

    /** Lowercases and strips everything the rules do not allow, so typing Arabic or capitals is not an error. */
    fun normalize(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.trim().lowercase()) {
            if (ch in 'a'..'z' || ch in '0'..'9' || ch == '.' || ch == '_') sb.append(ch)
        }
        var s = sb.toString()
        while (s.startsWith(".") || s.startsWith("_")) s = s.drop(1)
        while (s.endsWith(".") || s.endsWith("_")) s = s.dropLast(1)
        while (s.contains("..")) s = s.replace("..", ".")
        while (s.contains("__")) s = s.replace("__", "_")
        return s
    }

    /** Null when the username is usable, otherwise the reason, in the app's language. */
    fun error(raw: String, arabic: Boolean): String? {
        val s = raw.trim()
        if (s.isEmpty()) return if (arabic) "اكتب اسم المستخدم." else "Enter a username."
        if (s.length < MIN) return if (arabic) "اسم المستخدم 3 أحرف على الأقل." else "A username needs at least 3 characters."
        if (s.length > MAX) return if (arabic) "اسم المستخدم 30 حرفًا كحد أقصى." else "A username can be at most 30 characters."
        if (s[0] !in 'a'..'z') return if (arabic) "يبدأ بحرف إنجليزي." else "Start it with a letter."
        if (s.last() == '.' || s.last() == '_') return if (arabic) "لا ينتهي بنقطة أو شرطة سفلية." else "It cannot end with a dot or underscore."
        if (s.contains("..") || s.contains("__")) return if (arabic) "لا يمكن تكرار النقطة أو الشرطة السفلية متتاليتين." else "Cannot contain consecutive dots or underscores."
        for (ch in s) {
            if (!(ch in 'a'..'z' || ch in '0'..'9' || ch == '.' || ch == '_')) {
                return if (arabic) "حروف إنجليزية صغيرة وأرقام ونقطة أو شرطة سفلية فقط."
                else "Lowercase letters, digits, dot or underscore only."
            }
        }
        if (s in reserved) return if (arabic) "اسم المستخدم هذا محجوز للنظام." else "That username is reserved."
        return null
    }

    /** Days left before the username may change again, from a HANDLE_COOLDOWN:<days> server error. */
    fun cooldownDays(error: String?): Int? {
        val e = error ?: return null
        val i = e.indexOf("HANDLE_COOLDOWN:")
        if (i < 0) return null
        return e.substring(i + "HANDLE_COOLDOWN:".length).takeWhile { it.isDigit() }.toIntOrNull()
    }
}
