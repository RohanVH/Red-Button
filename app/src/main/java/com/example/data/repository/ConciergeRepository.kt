package com.example.data.repository

import com.example.data.local.UserAccount
import com.example.data.local.ConciergeRequest
import com.example.data.local.UserDao
import com.example.data.local.RequestDao
import kotlinx.coroutines.flow.Flow

class ConciergeRepository(
  private val userDao: UserDao,
  private val requestDao: RequestDao
) {
  val allRequests: Flow<List<ConciergeRequest>> = requestDao.getAllRequests()

  suspend fun insertUser(user: UserAccount) {
    userDao.insertUser(user)
  }

  suspend fun getUserByEmail(email: String): UserAccount? {
    return userDao.getUserByEmail(email)
  }

  suspend fun insertRequest(request: ConciergeRequest) {
    requestDao.insertRequest(request)
  }

  suspend fun deleteRequestById(id: Int) {
    requestDao.deleteRequestById(id)
  }

  suspend fun clearAllRequests() {
    requestDao.clearAllRequests()
  }

  suspend fun getUserCount(): Int {
    return userDao.getUserCount()
  }
}
