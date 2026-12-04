// Work handed to a background thread: an error there has no screen to land on, so Android ends the whole app (and a
// caller waiting for an answer, an extension's call, waits forever). Every executor task runs through [safely].
package com.jlees.mibrowser.logic

import java.util.concurrent.Executor

/** Runs [work] on this executor; if it throws, [onFailure] hears why instead of the app crashing. */
fun Executor.safely(onFailure: (Throwable) -> Unit = {}, work: () -> Unit) = execute { runCatching(work).onFailure(onFailure) }
