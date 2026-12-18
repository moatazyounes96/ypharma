package com.younes.pharmadex.data

/**
 * The hosts the owner retired on 2026-12-15: the catalogue API, the details project, the leaflet
 * project and the clinical project. What the app needs now comes from the file on the phone, plus
 * the users project for Talk.
 *
 * The names stay so the old code paths still compile and short-circuit on a blank base instead of
 * reaching for a server. Nothing here is a fallback: a blank base means the read answers "no data".
 */
object RetiredHosts {
    const val BASE = ""
    const val KEY = ""
}
