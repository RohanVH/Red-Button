package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertUser(user: UserAccount)

  @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
  suspend fun getUserByEmail(email: String): UserAccount?

  @Query("SELECT COUNT(*) FROM users")
  suspend fun getUserCount(): Int
}

@Dao
interface RequestDao {
  @Query("SELECT * FROM concierge_requests ORDER BY timestamp DESC")
  fun getAllRequests(): Flow<List<ConciergeRequest>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRequest(request: ConciergeRequest)

  @Query("DELETE FROM concierge_requests WHERE id = :id")
  suspend fun deleteRequestById(id: Int)

  @Query("DELETE FROM concierge_requests")
  suspend fun clearAllRequests()
}
