package org.rise.app.core

import java.util.UUID

/**
 * Clock abstraction so time-dependent logic (TTL, mission timing, badges) is testable
 * without touching the system clock.
 */
fun interface Clock {
    fun nowMillis(): Long

    companion object {
        val System = Clock { java.lang.System.currentTimeMillis() }
    }
}

/** ID generation, isolated behind an interface so tests can produce deterministic ids. */
fun interface IdGenerator {
    fun newId(): String

    companion object {
        val Uuid = IdGenerator { UUID.randomUUID().toString() }
    }
}

/** Convenience for prefixed, human-legible ids (e.g. "case_ab12cd34"). */
fun IdGenerator.prefixed(prefix: String): String =
    "${prefix}_${newId().replace("-", "").take(8)}"
