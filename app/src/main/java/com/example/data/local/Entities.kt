package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserAccount(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val fullName: String,
  val email: String,
  val contactNumber: String,
  val homeAddress: String,
  val passwordHash: String
)

@Entity(tableName = "concierge_requests")
data class ConciergeRequest(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val requestType: String,
  val description: String,
  val status: String,
  val timestamp: Long = System.currentTimeMillis(),
  val responseNotes: String,
  val responderName: String = "Red Button Protocol Unit"
)
