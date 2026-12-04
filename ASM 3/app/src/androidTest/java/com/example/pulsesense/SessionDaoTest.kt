package com.example.pulsesense

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulsesense.data.local.AppDatabase
import com.example.pulsesense.data.local.SessionDao
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.SessionSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** CRUD thật trên SQLite (in-memory) – kiểm chứng TypeConverter và các truy vấn. */
@RunWith(AndroidJUnit4::class)
class SessionDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: SessionDao

    private fun s(at: Long, avg: Int, note: String = "") = SessionEntity(
        startedAt = at, durationSec = 30, avgBpm = avg, minBpm = avg - 2, maxBpm = avg + 2, spo2 = 97,
        activity = ActivityTag.EXERCISE, source = SessionSource.SENSOR, note = note, samples = listOf(avg, avg + 1),
        temperatureC = 21.5, aqi = 33,
    )

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = db.sessionDao()
    }

    @After fun tearDown() = db.close()

    @Test fun insertAndReadBack() = runTest {
        val id = dao.insert(s(1000, 80, "run"))
        val read = dao.getById(id)!!
        assertEquals(80, read.avgBpm)
        assertEquals(listOf(80, 81), read.samples)
        assertEquals(ActivityTag.EXERCISE, read.activity)
        assertEquals(21.5, read.temperatureC!!, 0.0)
    }

    @Test fun observeAllIsNewestFirst() = runTest {
        dao.insert(s(1000, 70)); dao.insert(s(3000, 90)); dao.insert(s(2000, 80))
        assertEquals(listOf(90, 80, 70), dao.observeAll().first().map { it.avgBpm })
        assertEquals(listOf(90, 80), dao.observeRecent(2).first().map { it.avgBpm })
        assertEquals(listOf(80, 90), dao.observeSince(2000).first().map { it.avgBpm })
    }

    @Test fun updateAndDelete() = runTest {
        val id = dao.insert(s(1000, 70))
        dao.update(dao.getById(id)!!.copy(note = "edited", avgBpm = 72))
        assertEquals("edited", dao.getById(id)!!.note)
        dao.delete(dao.getById(id)!!)
        assertNull(dao.getById(id))
    }

    @Test fun undoReinsertKeepsSameId() = runTest {
        val id = dao.insert(s(1000, 70))
        val row = dao.getById(id)!!
        dao.delete(row)
        dao.insert(row)
        assertEquals(id, dao.getById(id)!!.id)
    }

    @Test fun deleteAllEmptiesTable() = runTest {
        dao.insert(s(1, 70)); dao.insert(s(2, 71))
        dao.deleteAll()
        assertEquals(0, dao.count())
    }
}
