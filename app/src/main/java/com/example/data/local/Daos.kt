package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {
  @Query("SELECT * FROM concierge_requests ORDER BY timestamp DESC")
  fun getAllRequests(): Flow<List<ConciergeRequest>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRequest(request: ConciergeRequest)

  @Query("UPDATE concierge_requests SET status = :status, responseNotes = :notes, responderName = :responder WHERE id = :id")
  suspend fun updateRequestStatus(id: Int, status: String, notes: String, responder: String)

  @Query("DELETE FROM concierge_requests WHERE id = :id")
  suspend fun deleteRequestById(id: Int)

  @Query("DELETE FROM concierge_requests")
  suspend fun clearAllRequests()
}
