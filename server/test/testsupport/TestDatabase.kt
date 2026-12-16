package com.restpartijen.api.testsupport

import com.restpartijen.api.config.DatabaseSettings
import com.restpartijen.api.config.DbMode
import com.restpartijen.api.persistence.DatabaseFactory
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database

/** Counts the test databases created so far; each call raises it, so every name is new. */
private var databaseCount = 0

/**
 * Gives the calling test its own empty in-memory database with [tables] (decision 6.6).
 *
 * Every call uses a new database name, and H2 treats every name as a separate
 * database, so no test can see rows from another test. Production config is not touched.
 */
fun createEmptyTestDatabase(vararg tables: Table) {
    databaseCount++
    DatabaseFactory.init(
        // filePath is only used in file mode, so it stays empty here.
        DatabaseSettings(mode = DbMode.MEMORY, filePath = ""),
        *tables,
        name = "test-$databaseCount",
    )
}

/**
 * Like [createEmptyTestDatabase], but a transaction that fails is not tried again.
 *
 * Exposed retries a failed transaction by default (DatabaseConfig.defaultMaxAttempts), which can hide a
 * concurrency bug: the second attempt succeeds and the test passes anyway. A test of a lock uses this
 * database, so a missing lock shows up as a failure. It connects to the same in-memory database a second
 * time with defaultMaxAttempts = 1; a transaction without a database argument, like dbQuery, uses the
 * database that was connected last (Exposed docs, "Transactions", "Working with multiple databases").
 */
fun createEmptyTestDatabaseWithoutRetry(vararg tables: Table) {
    createEmptyTestDatabase(*tables)
    // Same URL as DatabaseFactory.init builds in memory mode, so this is the database created above.
    Database.connect(
        url = "jdbc:h2:mem:test-$databaseCount;DB_CLOSE_DELAY=-1",
        driver = "org.h2.Driver",
        databaseConfig = DatabaseConfig { defaultMaxAttempts = 1 },
    )
}
