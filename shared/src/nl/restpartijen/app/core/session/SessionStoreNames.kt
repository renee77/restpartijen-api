package nl.restpartijen.app.core.session

import org.koin.core.qualifier.named

/**
 * The name of the ordinary encrypted store of the device in Koin (US-14, option 1). The [SessionStore] without a name
 * is the session in use: always memory, and the one that the whole app reads (K-A4). Only AuthViewModel asks for the
 * persisted one, by this name.
 */
val persistedSessionStoreName = named("persistedSessionStore")
