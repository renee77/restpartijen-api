package com.restpartijen.api.config

import io.ktor.server.config.ApplicationConfig
import io.ktor.server.engine.ApplicationEngine

// SKELETON: only so the test compiles and can be seen failing. The real connector comes later.
@Suppress("UNUSED_PARAMETER")
fun ApplicationEngine.Configuration.configureHttps(config: ApplicationConfig) = Unit
