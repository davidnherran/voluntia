package org.rise.app

import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator

/** Deterministic clock/ids for reproducible tests. */
fun fixedClock(millis: Long = 1_000_000L) = Clock { millis }

fun seqIds(): IdGenerator = object : IdGenerator {
    private var n = 0
    override fun newId(): String = "id-${n++}"
}
