package com.example.pulsesense.data.repository

import com.example.pulsesense.data.local.SessionDao
import com.example.pulsesense.data.local.SessionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Nguồn sự thật duy nhất (single source of truth) cho phiên đo.
 * ViewModel phụ thuộc vào interface này → unit test thay bằng bản fake trong bộ nhớ.
 */
interface SessionRepository {
    fun observeAll(): Flow<List<SessionEntity>>
    fun observe(id: Long): Flow<SessionEntity?>
    fun observeSince(from: Long): Flow<List<SessionEntity>>
    fun observeRecent(limit: Int): Flow<List<SessionEntity>>
    suspend fun get(id: Long): SessionEntity?
    suspend fun save(session: SessionEntity): Long
    suspend fun update(session: SessionEntity)
    suspend fun delete(session: SessionEntity)
    suspend fun deleteAll()
}

class RoomSessionRepository(private val dao: SessionDao) : SessionRepository {
    override fun observeAll() = dao.observeAll()
    override fun observe(id: Long) = dao.observeById(id)
    override fun observeSince(from: Long) = dao.observeSince(from)
    override fun observeRecent(limit: Int) = dao.observeRecent(limit)
    override suspend fun get(id: Long) = dao.getById(id)
    override suspend fun save(session: SessionEntity) = dao.insert(session)
    override suspend fun update(session: SessionEntity) = dao.update(session)
    override suspend fun delete(session: SessionEntity) = dao.delete(session)
    override suspend fun deleteAll() = dao.deleteAll()
}
