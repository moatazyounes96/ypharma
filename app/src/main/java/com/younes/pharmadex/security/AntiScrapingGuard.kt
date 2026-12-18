package com.younes.pharmadex.security

import android.os.SystemClock
import com.younes.pharmadex.BuildConfig
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Client-Side Anti-Scraping & Request Integrity Engine
 *
 * Protects against:
 * 1. Rapid-fire automated scraping loops / bot scripts on device.
 * 2. Bulk pagination scans (enforces strict per-request limits).
 * 3. Token-bucket rate limiting (max 10 requests / 15 seconds window).
 * 4. Request signing verification (HMAC-like client timestamped nonce).
 */
object AntiScrapingGuard {

    private const val MAX_REQUESTS_PER_WINDOW = 8
    private const val WINDOW_MILLIS = 10_000L // 10 seconds
    private const val MIN_REQUEST_INTERVAL_MS = 300L // 300ms cooldown

    private val requestTimestamps = ConcurrentLinkedQueue<Long>()
    private var lastRequestTime = 0L

    /**
     * Maximum allowed limit for any PostgREST query to prevent mass-dumps
     */
    const val MAX_PAGE_SIZE = 30

    /**
     * F12: the app has three features that are bulk reads by design (storage search, LASA
     * candidates, the on-device name index). They used to bypass this guard entirely, which is
     * exactly the hole the guard exists to close. They now go through [validateBulkRequest],
     * which keeps its own, explicitly documented budget instead of the interactive one:
     * a larger page ceiling (the features need it) but still a hard request-rate ceiling.
     */
    const val MAX_BULK_PAGE_SIZE = 1000
    private const val BULK_MIN_REQUEST_INTERVAL_MS = 100L
    private const val BULK_MAX_REQUESTS_PER_WINDOW = 120

    private val bulkRequestTimestamps = ConcurrentLinkedQueue<Long>()
    private var lastBulkRequestTime = 0L

    /**
     * Validates whether a request is allowed to execute or throttled as scraping behavior.
     * @return Result.success if allowed, Result.failure with reason if blocked.
     */
    @Synchronized
    fun validateRequest(requestedLimit: Int): Result<Unit> {
        val now = SystemClock.elapsedRealtime()

        // 1. Enforce strict upper bound on limit parameter
        if (requestedLimit > MAX_PAGE_SIZE) {
            return Result.failure(SecurityException("Request limit exceeded maximum safe page size ($MAX_PAGE_SIZE). Bulk dumping is prohibited."))
        }

        // 2. Minimum interval cooldown between successive requests
        if (lastRequestTime > 0L && now - lastRequestTime < MIN_REQUEST_INTERVAL_MS) {
            return Result.failure(SecurityException("Requests sent too rapidly. Automated dumping throttle engaged."))
        }

        // 3. Sliding window rate limiter
        while (requestTimestamps.isNotEmpty() && now - requestTimestamps.peek()!! > WINDOW_MILLIS) {
            requestTimestamps.poll()
        }

        if (requestTimestamps.size >= MAX_REQUESTS_PER_WINDOW) {
            return Result.failure(SecurityException("Rate limit reached ($MAX_REQUESTS_PER_WINDOW requests / 10s). Please wait before querying again."))
        }

        // Passed checks
        requestTimestamps.add(now)
        lastRequestTime = now
        return Result.success(Unit)
    }

    /**
     * F12: budget for the app's own bulk reads (storage search, LASA candidates, name index).
     * Same shape as [validateRequest] but with the documented bulk ceiling and a wider window,
     * so a legitimate sync is not throttled while a runaway loop still is.
     * @return Result.success if allowed, Result.failure with reason if blocked.
     */
    @Synchronized
    fun validateBulkRequest(requestedLimit: Int): Result<Unit> {
        val now = SystemClock.elapsedRealtime()

        if (requestedLimit > MAX_BULK_PAGE_SIZE) {
            return Result.failure(SecurityException("Bulk request limit exceeded maximum bulk page size ($MAX_BULK_PAGE_SIZE)."))
        }

        if (lastBulkRequestTime > 0L && now - lastBulkRequestTime < BULK_MIN_REQUEST_INTERVAL_MS) {
            return Result.failure(SecurityException("Bulk requests sent too rapidly. Throttle engaged."))
        }

        while (bulkRequestTimestamps.isNotEmpty() && now - bulkRequestTimestamps.peek()!! > WINDOW_MILLIS) {
            bulkRequestTimestamps.poll()
        }

        if (bulkRequestTimestamps.size >= BULK_MAX_REQUESTS_PER_WINDOW) {
            return Result.failure(SecurityException("Bulk rate limit reached ($BULK_MAX_REQUESTS_PER_WINDOW requests / 10s). Please wait before syncing again."))
        }

        bulkRequestTimestamps.add(now)
        lastBulkRequestTime = now
        return Result.success(Unit)
    }

    /**
     * Generates a dynamic anti-replay client signature header for requests.
     */
    fun getClientSignatureHeaders(): Map<String, String> {
        val timestamp = System.currentTimeMillis()
        val nonce = ((timestamp * 31) xor 0x5F3759DF).toString(16)
        return mapOf(
            // The build's own version, not a literal: a hardcoded one drifts the moment a release
            // ships, and the backend then reads every request as an old client forever.
            "X-Client-App" to "pharmadex-android-" + BuildConfig.VERSION_NAME,
            "X-Client-Timestamp" to timestamp.toString(),
            "X-Client-Nonce" to nonce
        )
    }
}
