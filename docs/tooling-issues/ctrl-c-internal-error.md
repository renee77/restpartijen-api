# Internal error when you stop a run with Ctrl+C

**Seen:** 29 November 2026, stopping `./kotlin run -m server`. Kotlin Toolchain 0.14.1. Seen twice, also without a `./kotlin clean` in between.

## What you see

You press `Ctrl+C` to stop a run. The server stops, but the toolchain prints a long trace:

```
Internal error:
kotlinx.coroutines.JobCancellationException: ScopeCoroutine was cancelled; job=ScopeCoroutine{Cancelled}@…
        at kotlinx.coroutines.JobKt.cancelAndJoin(Unknown Source)
        at org.jetbrains.amper.cli.MainKt$main$2$2$1.invokeSuspend(main.kt:75)
        …
        at org.jetbrains.amper.cli.shutdown.CliShutdownManager.shutdownCli(CliShutdownManager.kt:62)
        …
Please file a bug report at https://youtrack.jetbrains.com/newIssue?project=KTC
```

Sometimes followed by `LOGGER ERROR: Failed to write log entry 'Internal error:' (java.io.IOException: Stream Closed)`.

## Cause

A bug in the toolchain, not in our code: no line of the trace comes from `restpartijen`. On shutdown the toolchain cancels its own command scope with `cancelAndJoin`. The `CancellationException` that comes out of it is not handled separately, so the general `catch (e: Exception)` in `main.kt` (v0.14.1) prints it as an internal error. The `LOGGER ERROR` lines appear because the log stream is already closed at that moment.

JetBrains tracks it as KTC-6178 and fixed it on 25 November 2026 in commit [`3206b36a`](https://github.com/JetBrains/kotlin-toolchain/commit/3206b36a) ("[cli] KTC-6178 Fix internal error on Ctrl+C outside raw mode"). The fix is not in 0.14.1 (released 19 November 2026).

## Workaround

None needed. The run has stopped; nothing is lost or broken. Ignore the trace.

## Status

Reported and fixed by JetBrains (KTC-6178). Expected to disappear with the first release after 0.14.1; update the toolchain then and remove this file.
