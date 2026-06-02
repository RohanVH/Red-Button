package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

data class UserAccount(
  val uid: String = "",
  val fullName: String = "",
  val email: String = "",
  val contactNumber: String = "",
  val homeAddress: String = "",
  val role: String = "User",
  val createdAt: Long = System.currentTimeMillis(),
  val lastLogin: Long = System.currentTimeMillis(),
  val alternativeNumber: String = "",
  val whatsappNumber: String = "",
  val serviceDomain: String = ""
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
