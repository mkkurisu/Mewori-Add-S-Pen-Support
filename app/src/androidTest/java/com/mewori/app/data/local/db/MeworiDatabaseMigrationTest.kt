package com.mewori.app.data.local.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeworiDatabaseMigrationTest {

    @Test
    fun database_opensAndRegistersAllMigrationsCleanly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MeworiDatabase::class.java)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()

        try {
            assertEquals(16, DatabaseMigrations.ALL_MIGRATIONS.size)
            for (i in DatabaseMigrations.ALL_MIGRATIONS.indices) {
                assertEquals(i + 1, DatabaseMigrations.ALL_MIGRATIONS[i].startVersion)
                assertEquals(i + 2, DatabaseMigrations.ALL_MIGRATIONS[i].endVersion)
            }
            db.openHelper.writableDatabase
        } finally {
            db.close()
        }
    }
}
