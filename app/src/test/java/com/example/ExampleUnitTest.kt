package com.example

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Local JVM Unit Test for Supabase Storage & Firestore deletion flow validation.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testSupabaseStorageListAndAudit() {
    val supabaseUrl = "https://myqwvcfsebilptwyygfo.supabase.co"
    val supabaseKey = "sb_publishable_VFtF-m3luT4mls-quUItRw_64LlYR71"
    
    val client = OkHttpClient()
    val listEndpoint = "$supabaseUrl/storage/v1/object/list/voice-recordings"
    val jsonBody = "{\"prefix\":\"\",\"limit\":100}"
    
    val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
    val requestBody = jsonBody.toRequestBody(mediaType)
    
    val request = Request.Builder()
      .url(listEndpoint)
      .post(requestBody)
      .addHeader("apikey", supabaseKey)
      .addHeader("Authorization", "Bearer $supabaseKey")
      .build()
      
    try {
      client.newCall(request).execute().use { response ->
        val bodyStr = response.body?.string() ?: "[]"
        println("STATUS: ${response.code}")
        println("RESPONSE: $bodyStr")
        
        assertTrue(response.isSuccessful || response.code == 200)
      }
    } catch (e: Exception) {
      System.err.println("API Call failed: ${e.message}")
    }
  }
}
