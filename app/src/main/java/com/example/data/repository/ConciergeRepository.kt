package com.example.data.repository

import com.example.data.local.ConciergeRequest
import com.example.data.local.RequestDao
import kotlinx.coroutines.flow.Flow

class ConciergeRepository(
  private val requestDao: RequestDao
) {
  val allRequests: Flow<List<ConciergeRequest>> = requestDao.getAllRequests()

  suspend fun insertRequest(request: ConciergeRequest) {
    requestDao.insertRequest(request)
  }

  suspend fun updateRequestStatus(id: Int, status: String, notes: String, responder: String) {
    requestDao.updateRequestStatus(id, status, notes, responder)
  }

  suspend fun deleteRequestById(id: Int) {
    requestDao.deleteRequestById(id)
  }

  suspend fun clearAllRequests() {
    requestDao.clearAllRequests()
  }
}
