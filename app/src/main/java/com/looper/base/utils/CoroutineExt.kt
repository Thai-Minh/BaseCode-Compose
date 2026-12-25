/**
*Created by: ThaiND
*/

package com.looper.base.utils

import kotlinx.coroutines.CancellableContinuation
import kotlin.coroutines.resume

/** Resumes only while the continuation is still waiting: a callback may fire after cancellation. */
fun <T> CancellableContinuation<T>.safeResume(value: T) {
    if (isActive) {
        resume(value = value)
    }
}
