package nl.restpartijen.app.core

import org.koin.core.qualifier.named

/**
 * The name of the CoroutineScope of the whole app in Koin; [coreModule] creates the scope itself. Work that must run
 * to the end, even when the user leaves the screen, such as deleting a product, runs in it. CoroutineScope is a
 * general type, so the name says which one is meant.
 */
val applicationScopeName = named("applicationScope")
