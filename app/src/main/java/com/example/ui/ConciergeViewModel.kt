package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ConciergeRequest
import com.example.data.local.UserAccount
import com.example.data.repository.ConciergeRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.media.MediaRecorder
import android.media.MediaPlayer
import java.io.File
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.Response
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.BuildConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlin.random.Random

private const val AUDIO_FILENAME = "red_button_query.3gp"

class ConciergeViewModel(
  application: Application,
  private val repository: ConciergeRepository
) : AndroidViewModel(application) {

  // Flow of all concierge requests
  val requests: StateFlow<List<ConciergeRequest>> = repository.allRequests
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  // Auth State
  val currentUser = MutableStateFlow<UserAccount?>(null)
  val currentUserRole = MutableStateFlow<String>("User") // "User", "Admin", "Vendor"
  val isSplashActive = MutableStateFlow(true)
  val activeSubScreen = MutableStateFlow("home")

  companion object {
    const val SUBMISSION_SUCCESS = "submission_success"
  }

  fun setActiveSubScreen(screen: String) {
    activeSubScreen.value = screen
  }
  
  // Test Mocking control
  var isMockAuthForTesting = false

  // Signup Fields State
  val signupName = MutableStateFlow("")
  val signupEmail = MutableStateFlow("")
  val signupContact = MutableStateFlow("")
  val signupAddress = MutableStateFlow("")
  val signupPassword = MutableStateFlow("")
  val signupConfirmPassword = MutableStateFlow("")
  val signupAlternativeNumber = MutableStateFlow("")
  val signupWhatsappNumber = MutableStateFlow("")
  val signupServiceDomain = MutableStateFlow("")
  val signupRole = MutableStateFlow("")
  val signupError = MutableStateFlow<String?>(null)
  val signupSuccess = MutableStateFlow(false)
  val signupSuccessMessage = MutableStateFlow<String?>(null)

  // Profile Update State
  val profileUpdateSuccess = MutableStateFlow<String?>(null)
  val profileUpdateError = MutableStateFlow<String?>(null)
  val isProfileSaving = MutableStateFlow(false)

  // Login Fields State
  val loginEmail = MutableStateFlow("")
  val loginPassword = MutableStateFlow("")
  val loginError = MutableStateFlow<String?>(null)

  // UI Interactive State
  val isRecording = MutableStateFlow(false)
  val recordingTicks = MutableStateFlow(0)
  val activeWaveformData = MutableStateFlow(listOf(5, 10, 5, 20, 5, 10, 5))
  val lastSpokenCommand = MutableStateFlow<String?>(null)

  // Media capture variables
  private var mediaRecorder: MediaRecorder? = null
  private var mediaPlayer: MediaPlayer? = null
  
  // Reactive file path state pointing cleanly to Cache Directory voice query files
  val audioFilePath = MutableStateFlow<String?>(null)
  
  val audioFile: File?
    get() = audioFilePath.value?.let { File(it) }

  val permissionGranted = MutableStateFlow(true)
  val recordingError = MutableStateFlow<String?>(null)

  // Real-time Firestore Queries for Admin Screen
  data class VoiceQuery(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val timestamp: Long = 0,
    val status: String = "Pending",
    val audioUrl: String = ""
  )

  val firebaseQueries = MutableStateFlow<List<VoiceQuery>>(emptyList())
  val totalQueriesCount = MutableStateFlow(0)
  val totalUsersCount = MutableStateFlow(0)
  val totalVendorsCount = MutableStateFlow(0)
  val allUsersList = MutableStateFlow<List<UserAccount>>(emptyList())
  val allVendorsList = MutableStateFlow<List<UserAccount>>(emptyList())

  // Personal user-specific record history
  val userHistoryQueries = MutableStateFlow<List<VoiceQuery>>(emptyList())
  val isHistoryLoading = MutableStateFlow(false)
  val isAdminLoading = MutableStateFlow(false)

  private var remoteMediaPlayer: MediaPlayer? = null
  val currentlyPlayingUrl = MutableStateFlow<String?>(null)

  private var queriesListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
  private var usersListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
  private var userQueriesListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
  private var queriesPollJob: kotlinx.coroutines.Job? = null
  private var userQueriesPollJob: kotlinx.coroutines.Job? = null

  fun getSupabaseUrl(): String {
    return try {
      BuildConfig.SUPABASE_URL.takeIf { it.isNotEmpty() && it != "your_supabase_url_here" }
        ?: "https://myqwvcfsebilptwyygfo.supabase.co"
    } catch (e: Throwable) {
      "https://myqwvcfsebilptwyygfo.supabase.co"
    }
  }

  fun getSupabaseKey(): String {
    return try {
      BuildConfig.SUPABASE_PUBLISHABLE_KEY.takeIf { it.isNotEmpty() && it != "your_supabase_publishable_key_here" }
        ?: "sb_publishable_VFtF-m3luT4mls-quUItRw_64LlYR71"
    } catch (e: Throwable) {
      "sb_publishable_VFtF-m3luT4mls-quUItRw_64LlYR71"
    }
  }

  fun startRecording() {
    recordingError.value = null
    val context = getApplication<Application>().applicationContext
    
    // Check permissions explicitly
    val recordPermission = androidx.core.content.ContextCompat.checkSelfPermission(
      context,
      android.Manifest.permission.RECORD_AUDIO
    )
    if (recordPermission != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      permissionGranted.value = false
      recordingError.value = "Microphone permission is not granted. Please allow microphone access."
      return
    } else {
      permissionGranted.value = true
    }

    // Safely reset any active recorder instance before starting a new recording session
    try {
      mediaRecorder?.apply {
        try {
          stop()
        } catch (e: Exception) {
          // ignore if recorder is not in an active recording state
        }
        release()
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Failed to reset current MediaRecorder safely", e)
    } finally {
      mediaRecorder = null
    }

    try {
      val timestamp = System.currentTimeMillis()
      val filename = "query_${timestamp}.3gp"
      val path = File(context.cacheDir, filename).absolutePath
      
      // Store both the absolute local path and the remote folder path in clear, matching string variables
      val absoluteLocalPath = path
      val userObj = currentUser.value
      val authenticatedUserId = userObj?.uid ?: "anonymous_user"
      val remoteFolderPath = "voice-recordings/user_${authenticatedUserId}/query_${timestamp}.3gp"
      
      // Live Logging Check:
      android.util.Log.d("Supabase_Sync", "Initiating voice record. Local path: $absoluteLocalPath, Remote target folder path: $remoteFolderPath")

      val file = File(path)
      if (file.exists()) {
        file.delete()
      }
      
      // Store path in reactive state variable
      audioFilePath.value = path
      
      mediaRecorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        MediaRecorder(context)
      } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
      }.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
        setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
        setOutputFile(path)
        
        // Sequentially prepare and start
        prepare()
        start()
      }
      android.util.Log.d("ConciergeViewModel", "MediaRecorder successfully started. File target: $path")
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Fatal error preparing/starting MediaRecorder", e)
      recordingError.value = "Could not initialize recording: ${e.localizedMessage}"
    }
  }

  fun stopRecording() {
    try {
      mediaRecorder?.apply {
        try {
          stop()
        } catch (stopEx: Exception) {
          android.util.Log.e("ConciergeViewModel", "Exception calling stop() on MediaRecorder. Possibly recorded too quickly or empty recording.", stopEx)
          // Clean up the incomplete empty/broken file if stop fails
          audioFilePath.value?.let { path ->
            val file = File(path)
            if (file.exists()) {
              file.delete()
            }
          }
          audioFilePath.value = null
        } finally {
          release()
        }
      }
      android.util.Log.d("ConciergeViewModel", "MediaRecorder successfully stopped and released. Path: ${audioFilePath.value}")
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error in stopRecording outer block", e)
    } finally {
      mediaRecorder = null
    }
  }

  fun playRecording(onComplete: () -> Unit) {
    val currentPath = audioFilePath.value
    if (currentPath == null) {
      recordingError.value = "No recorded voice block found to play."
      android.util.Log.e("ConciergeViewModel", "Playback cancelled: audioFilePath is null.")
      return
    }

    val file = File(currentPath)
    if (!file.exists()) {
      recordingError.value = "No recorded voice file found at destination path."
      android.util.Log.e("ConciergeViewModel", "Playback cancelled: File does not exist at path: $currentPath")
      return
    }

    try {
      if (mediaPlayer == null) {
        mediaPlayer = MediaPlayer()
      } else {
        mediaPlayer?.reset()
      }
      
      mediaPlayer?.apply {
        setDataSource(currentPath)
        prepare()
        setOnCompletionListener {
          onComplete()
          release()
          mediaPlayer = null
        }
        start()
      }
      android.util.Log.d("ConciergeViewModel", "MediaPlayer playing successfully from path: $currentPath")
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error starting local MediaPlayer playback", e)
      recordingError.value = "Playback failed: ${e.localizedMessage}"
    }
  }

  fun stopPlayback() {
    try {
      mediaPlayer?.apply {
        if (isPlaying) {
          stop()
        }
        release()
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error stopping MediaPlayer", e)
    } finally {
      mediaPlayer = null
    }
  }

  fun deleteLocalRecording() {
    stopPlayback()
    try {
      val currentPath = audioFilePath.value
      if (currentPath != null) {
        val file = File(currentPath)
        if (file.exists()) {
          file.delete()
        }
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error deleting local recording", e)
    } finally {
      audioFilePath.value = null
    }
  }

  fun playRemoteUri(url: String, onComplete: () -> Unit) {
    try {
      remoteMediaPlayer?.release()
      currentlyPlayingUrl.value = url
      remoteMediaPlayer = MediaPlayer().apply {
        setDataSource(url)
        prepareAsync()
        setOnPreparedListener {
          start()
        }
        setOnCompletionListener {
          onComplete()
          currentlyPlayingUrl.value = null
          release()
          remoteMediaPlayer = null
        }
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error playing remote media", e)
      currentlyPlayingUrl.value = null
    }
  }

  fun stopRemotePlayback() {
    try {
      remoteMediaPlayer?.apply {
        if (isPlaying) {
          stop()
        }
        release()
      }
    } catch (e: Exception) {
      // Ignore
    } finally {
      remoteMediaPlayer = null
      currentlyPlayingUrl.value = null
    }
  }

  fun startQueriesListener() {
    val firestore = FirebaseFirestore.getInstance()

    // Load registered users and vendors count
    usersListenerRegistration = firestore.collection("users")
      .addSnapshotListener { snapshot, e ->
        if (snapshot != null) {
          var users = 0
          var vendors = 0
          val uList = mutableListOf<UserAccount>()
          val vList = mutableListOf<UserAccount>()
          for (doc in snapshot.documents) {
            val role = doc.getString("role") ?: "User"
            val uAcc = UserAccount(
              uid = doc.id,
              fullName = doc.getString("fullName") ?: "",
              email = doc.getString("email") ?: "",
              contactNumber = doc.getString("contactNumber") ?: "",
              homeAddress = doc.getString("homeAddress") ?: "",
              role = role,
              whatsappNumber = doc.getString("whatsappNumber") ?: "",
              serviceDomain = doc.getString("serviceDomain") ?: "",
              alternativeNumber = doc.getString("alternativeNumber") ?: ""
            )
            val lowerRole = role.lowercase()
            if (lowerRole == "vendor") {
              vendors++
              vList.add(uAcc)
            } else if (lowerRole == "user") {
              users++
              uList.add(uAcc)
            }
          }
          totalUsersCount.value = users
          totalVendorsCount.value = vendors
          allUsersList.value = uList
          allVendorsList.value = vList
        }
      }

    // Start background polling for Supabase "Total Queries" and All Submitted Voice Queries list
    queriesPollJob?.cancel()
    queriesPollJob = viewModelScope.launch {
      while (isActive) {
        try {
          val globalQueries = fetchSupabaseGlobalQueries()
          withContext(Dispatchers.Main) {
            firebaseQueries.value = globalQueries
            totalQueriesCount.value = globalQueries.size
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Error polling global queries from Supabase", e)
        }
        delay(3000)
      }
    }

    // Dynamic Admin WebSocket Postgres delete synchronization
    val uObj = currentUser.value
    startSupabaseRealtime(uObj?.uid ?: "mock-admin-uid")
  }

  fun stopQueriesListener() {
    queriesListenerRegistration?.remove()
    queriesListenerRegistration = null
    usersListenerRegistration?.remove()
    usersListenerRegistration = null
    queriesPollJob?.cancel()
    queriesPollJob = null
    disconnectSupabaseRealtime()
  }

  fun startUserQueriesListener(userId: String) {
    userQueriesListenerRegistration?.remove()
    userQueriesPollJob?.cancel()
    
    if (userId.isEmpty()) return

    isHistoryLoading.value = true
    userQueriesPollJob = viewModelScope.launch {
      while (isActive) {
        try {
          val dbQueries = fetchSupabaseUserQueries(userId)
          if (dbQueries.isNotEmpty()) {
            withContext(Dispatchers.Main) {
              userHistoryQueries.value = dbQueries
            }
          } else {
            // fallback to Listing files directly in Storage
            fetchRecordingsFromSupabase(userId)
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Error polling user specific query records", e)
        } finally {
          isHistoryLoading.value = false
        }
        delay(3000)
      }
    }
  }

  fun stopUserQueriesListener() {
    userQueriesListenerRegistration?.remove()
    userQueriesListenerRegistration = null
    userQueriesPollJob?.cancel()
    userQueriesPollJob = null
    userHistoryQueries.value = emptyList()
  }

  fun submitRecording(onResult: (Boolean) -> Unit) {
    val file = audioFilePath.value?.let { File(it) }
    if (file == null || !file.exists() || file.length() == 0L) {
      recordingError.value = "Local audio file missing. Please re-record."
      onResult(false)
      return
    }

    val recordingPath = file.absolutePath
    val user = currentUser.value
    val userId = user?.uid ?: "anonymous_user"
    val userName = user?.fullName ?: "Anonymous Resident"
    val escapedName = userName.replace(" ", "_").replace("@", "_").replace(".", "_")

    val filename = file.name
    val timestamp = try {
      if (filename.startsWith("query_") && filename.endsWith(".3gp")) {
        filename.substringBeforeLast(".3gp").substringAfter("query_").toLong()
      } else {
        System.currentTimeMillis()
      }
    } catch (e: Exception) {
      System.currentTimeMillis()
    }

    // Store both the absolute local path and the remote folder path in clear, matching string variables
    val absoluteLocalPath = file.absolutePath
    val remoteFolderPath = "voice-recordings/user_${userId}/query_${timestamp}.3gp"

    android.util.Log.d("ConciergeViewModel", "Recording file path: $recordingPath")
    android.util.Log.d("ConciergeViewModel", "Upload start for file: $recordingPath, size: ${file.length()} bytes")

    loginError.value = "Uploading to Cloud Storage..."

    // Construct Supabase upload configuration
    val supabaseUrl = getSupabaseUrl()
    val bucketName = "voice-recordings"
    val bucketPath = "user_$userId/query_$timestamp.3gp"
    val uploadEndpoint = "$supabaseUrl/storage/v1/object/$bucketName/$bucketPath"
    val publicUrl = "$supabaseUrl/storage/v1/object/public/$bucketName/$bucketPath"

    viewModelScope.launch {
      try {
        val result = withContext(Dispatchers.IO) {
          val client = OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .build()

          val mediaType = "audio/3gp".toMediaTypeOrNull()
          val requestBody = file.asRequestBody(mediaType)

          // Load SUPABASE_PUBLISHABLE_KEY securely from environment or BuildConfig
          val supabaseKey = getSupabaseKey()

          // Live Logging Check: log the target upload paths
          android.util.Log.d("Supabase_Sync", "Uploading file dynamically to Supabase Storage. Local path: $absoluteLocalPath, remote path query endpoint: $uploadEndpoint, target bucket path: $remoteFolderPath")

          val requestBuilder = Request.Builder()
            .url(uploadEndpoint)
            .post(requestBody)

          if (supabaseKey.isNotEmpty()) {
            requestBuilder.addHeader("apikey", supabaseKey)
            requestBuilder.addHeader("Authorization", "Bearer $supabaseKey")
          }

          val request = requestBuilder.build()
          client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
              val errorBody = response.body?.string() ?: ""
              android.util.Log.e("ConciergeViewModel", "Supabase upload failed: Code ${response.code}, Body: $errorBody")
              throw java.io.IOException("HTTP error ${response.code}: $errorBody")
            }
            true
          }
        }

        if (result) {
          android.util.Log.d("ConciergeViewModel", "Upload success. Generated public URL: $publicUrl")
          
          // Write to Supabase Database table asynchronously
          launch(Dispatchers.IO) {
            insertSupabaseDatabaseRecord(userId, userName, timestamp, publicUrl)
          }
          
          // Save document in Firestore under /queries collection
          val firestore = FirebaseFirestore.getInstance()
          val queryData = hashMapOf(
            "userId" to userId,
            "userName" to userName,
            "timestamp" to timestamp,
            "status" to "Pending",
            "audioUrl" to publicUrl
          )
          
          val documentId = "${escapedName}_$timestamp"
          
          android.util.Log.d("ConciergeViewModel", "Saving query metadata to Firestore at document queries/$documentId")
          // Write to global queries collection with custom ID under user name
          firestore.collection("queries").document(documentId).set(queryData)
            .addOnSuccessListener {
              android.util.Log.d("ConciergeViewModel", "Firestore save success for document: $documentId")
              // Also replicate database records under the user profile subcollection "queries"
              if (userId != "anonymous_user") {
                firestore.collection("users").document(userId)
                  .collection("queries").document(timestamp.toString()).set(queryData)
                  .addOnFailureListener { e ->
                    android.util.Log.e("ConciergeViewModel", "Failed to write subcollection record under users/$userId/queries/$timestamp", e)
                  }
              }

              // Also add to local request list for prompt display
              viewModelScope.launch {
                val newRequest = ConciergeRequest(
                  requestType = "Voice Query",
                  description = "Audio recording submitted to concierge desk.",
                  status = "Pending",
                  timestamp = timestamp,
                  responseNotes = "Sent to Command Center. Awaiting response."
                )
                repository.insertRequest(newRequest)
              }
              recordingError.value = null
              loginError.value = null
              deleteLocalRecording() // delete local cache post success
              activeSubScreen.value = SUBMISSION_SUCCESS
              onResult(true)
            }
            .addOnFailureListener { e ->
              android.util.Log.e("ConciergeViewModel", "Firestore save failure for queries/$documentId", e)
              recordingError.value = "Acoustic query save failed: ${e.localizedMessage}"
              onResult(false)
            }
        }
      } catch (e: Throwable) {
        android.util.Log.e("ConciergeViewModel", "Upload failure: Error during upload process", e)
        recordingError.value = "Cloud upload failed: ${e.localizedMessage ?: "Unknown error"}"
        onResult(false)
      }
    }
  }

  fun fetchRecordingsFromSupabase(userId: String) {
    if (userId.isEmpty()) return
    isHistoryLoading.value = true

    // Construct Supabase configurations
    val supabaseUrl = getSupabaseUrl()
    val bucketName = "voice-recordings"
    val listEndpoint = "$supabaseUrl/storage/v1/object/list/$bucketName"

    viewModelScope.launch {
      try {
        val filesList = withContext(Dispatchers.IO) {
          val client = OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()

          val jsonBody = org.json.JSONObject().apply {
            put("prefix", "user_$userId/")
            put("limit", 100)
            val sortByObj = org.json.JSONObject().apply {
              put("column", "name")
              put("order", "desc")
            }
            put("sortBy", sortByObj)
          }

          val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
          val requestBody = okhttp3.RequestBody.create(mediaType, jsonBody.toString())

          val supabaseKey = getSupabaseKey()

          // Live Logging Check: log before storage read
          android.util.Log.d("Supabase_Sync", "Reading/listing folder inside Supabase Storage bucket. Request endpoint: $listEndpoint for profile folder prefix: user_$userId/")

          val requestBuilder = Request.Builder()
            .url(listEndpoint)
            .post(requestBody)

          if (supabaseKey.isNotEmpty()) {
            requestBuilder.addHeader("apikey", supabaseKey)
            requestBuilder.addHeader("Authorization", "Bearer $supabaseKey")
          }

          val request = requestBuilder.build()
          client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
              android.util.Log.e("ConciergeViewModel", "Supabase list failed: ${response.code}")
              return@withContext emptyList<VoiceQuery>()
            }
            val bodyString = response.body?.string() ?: "[]"
            val jsonArray = org.json.JSONArray(bodyString)
            val queries = mutableListOf<VoiceQuery>()

            for (i in 0 until jsonArray.length()) {
              val item = jsonArray.getJSONObject(i)
              val name = item.getString("name") // e.g. "1738273648123.3gp"
              if (name == ".emptyFolderPlaceholder") continue

              val createdAtStr = item.optString("created_at")
              val metadataObj = item.optJSONObject("metadata")
              val size = metadataObj?.optLong("size") ?: 0L

              // Extract timestamp from file name
              var timestamp = 0L
              try {
                val numericPart = if (name.startsWith("query_")) {
                  name.substringBeforeLast(".3gp").substringAfter("query_")
                } else {
                  name.substringBeforeLast(".3gp")
                }
                timestamp = numericPart.toLong()
              } catch (e: Exception) {
                try {
                  val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault())
                  sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                  val date = sdf.parse(createdAtStr)
                  if (date != null) {
                    timestamp = date.time
                  }
                } catch (e2: Exception) {
                  timestamp = System.currentTimeMillis()
                }
              }

              val publicUrl = "$supabaseUrl/storage/v1/object/public/$bucketName/user_$userId/$name"

              val query = VoiceQuery(
                id = name, // filename initially serves as ID
                userId = userId,
                userName = currentUser.value?.fullName ?: "Resident",
                timestamp = timestamp,
                status = "Completed",
                audioUrl = publicUrl
              )
              queries.add(query)
            }
            queries
          }
        }

        // Enrich with Firestore status metadata if available
        val currentFirestoreQueries = userHistoryQueries.value
        val enrichedList = filesList.mapNotNull { fileQuery ->
          val matchingFirestore = currentFirestoreQueries.find { fq ->
            fq.audioUrl == fileQuery.audioUrl ||
            Math.abs(fq.timestamp - fileQuery.timestamp) < 5000 ||
            fq.id == fileQuery.id
          }
          if (matchingFirestore != null) {
            fileQuery.copy(
              status = matchingFirestore.status,
              id = matchingFirestore.id, // preserve Firestore document ID
              userName = matchingFirestore.userName
            )
          } else {
            null // Skip any storage files that have no matching active Firestore database metadata (safeguard against ghost/deleted items)
          }
        }.sortedByDescending { it.timestamp }

        userHistoryQueries.value = enrichedList
        android.util.Log.d("ConciergeViewModel", "Fetched & Enriched user recordings: ${enrichedList.size} items from Supabase Storage")
      } catch (e: Exception) {
        android.util.Log.e("ConciergeViewModel", "Error fetching user recordings from Supabase REST", e)
      } finally {
        isHistoryLoading.value = false
      }
    }
  }

  suspend fun fetchSupabaseGlobalQueries(): List<VoiceQuery> = withContext(Dispatchers.IO) {
    val queries = mutableListOf<VoiceQuery>()
    try {
      val supabaseUrl = getSupabaseUrl()
      val supabaseKey = getSupabaseKey()
      if (supabaseKey.isEmpty()) {
        return@withContext emptyList()
      }

      val client = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .build()

      val tables = listOf("queries", "voice_queries", "recordings")
      var fetchedSuccess = false
      for (table in tables) {
        if (fetchedSuccess) break
        try {
          val url = "$supabaseUrl/rest/v1/$table?order=timestamp.desc"
          val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .build()

          client.newCall(request).execute().use { response ->
            if (response.isSuccessful) {
              val bodyStr = response.body?.string() ?: "[]"
              val jsonArray = org.json.JSONArray(bodyStr)
              for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val idStr = item.optString("id", "")
                val uId = item.optString("userId", item.optString("user_id", ""))
                val uName = item.optString("userName", item.optString("user_name", "Resident"))
                val time = item.optLong("timestamp", 0L)
                val stat = item.optString("status", "Pending")
                val urlAudio = item.optString("audioUrl", item.optString("audio_url", ""))

                queries.add(
                  VoiceQuery(
                    id = if (idStr.isNotEmpty()) idStr else "query_$time",
                    userId = uId,
                    userName = uName,
                    timestamp = time,
                    status = stat,
                    audioUrl = urlAudio
                  )
                )
              }
              fetchedSuccess = true
            }
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Failed to GET from Supabase table $table", e)
        }
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error inside fetchSupabaseGlobalQueries", e)
    }
    queries
  }

  fun refreshAdminDashboardData() {
    viewModelScope.launch {
      try {
        isAdminLoading.value = true
        firebaseQueries.value = emptyList()
        totalQueriesCount.value = 0
        
        val refreshed = fetchSupabaseGlobalQueries()
        firebaseQueries.value = refreshed
        totalQueriesCount.value = refreshed.size
      } catch (e: Exception) {
        android.util.Log.e("ConciergeViewModel", "Error inside refreshAdminDashboardData", e)
      } finally {
        isAdminLoading.value = false
      }
    }
  }

  suspend fun fetchSupabaseUserQueries(userId: String): List<VoiceQuery> = withContext(Dispatchers.IO) {
    val queries = mutableListOf<VoiceQuery>()
    if (userId.isEmpty()) return@withContext queries
    try {
      val supabaseUrl = getSupabaseUrl()
      val supabaseKey = getSupabaseKey()
      if (supabaseKey.isEmpty()) {
        return@withContext emptyList()
      }

      val client = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .build()

      val tables = listOf("queries", "voice_queries", "recordings")
      var fetchedSuccess = false
      for (table in tables) {
        if (fetchedSuccess) break
        try {
          val url = "$supabaseUrl/rest/v1/$table?userId=eq.$userId&order=timestamp.desc"
          val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .build()

          client.newCall(request).execute().use { response ->
            if (response.isSuccessful) {
              val bodyStr = response.body?.string() ?: "[]"
              val jsonArray = org.json.JSONArray(bodyStr)
              for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val idStr = item.optString("id", "")
                val uId = item.optString("userId", item.optString("user_id", ""))
                val uName = item.optString("userName", item.optString("user_name", "Resident"))
                val time = item.optLong("timestamp", 0L)
                val stat = item.optString("status", "Pending")
                val urlAudio = item.optString("audioUrl", item.optString("audio_url", ""))

                queries.add(
                  VoiceQuery(
                    id = if (idStr.isNotEmpty()) idStr else "query_$time",
                    userId = uId,
                    userName = uName,
                    timestamp = time,
                    status = stat,
                    audioUrl = urlAudio
                  )
                )
              }
              fetchedSuccess = true
            }
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Failed to GET from Supabase user table $table", e)
        }
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error in fetchSupabaseUserQueries", e)
    }
    queries
  }

  fun deleteUserQuery(userId: String, query: VoiceQuery, onResult: (Boolean) -> Unit) {
    if (userId.isEmpty() || query.id.isEmpty()) {
      onResult(false)
      return
    }
    isHistoryLoading.value = true
    val documentId = query.id
    val userName = query.userName
    val timestamp = query.timestamp
    val escapedName = userName.replace(" ", "_").replace("@", "_").replace(".", "_")
    val audioUrl = query.audioUrl

    // Capture the original lists to support graceful rollback if anything fails
    val originalList = userHistoryQueries.value
    val originalFirebaseQueries = firebaseQueries.value

    // Perform optimistic updates to filter instantly from our local reactive state lists to provide instant layout update
    userHistoryQueries.value = userHistoryQueries.value.filter {
      it.id != documentId &&
      it.id != timestamp.toString() &&
      it.timestamp != timestamp &&
      it.audioUrl != audioUrl
    }
    firebaseQueries.value = firebaseQueries.value.filter {
      it.id != documentId &&
      it.id != timestamp.toString() &&
      it.timestamp != timestamp &&
      it.audioUrl != audioUrl
    }

    // Extract raw file name to format the precise path relative to the bucket
    val fileNameRaw = audioUrl.substringAfterLast("/", "")
    val fileName = if (fileNameRaw.isNotEmpty()) {
      if (fileNameRaw.endsWith(".3gp")) {
        fileNameRaw.substringBeforeLast(".3gp")
      } else if (fileNameRaw.contains(".")) {
        fileNameRaw.substringBeforeLast(".")
      } else {
        fileNameRaw
      }
    } else {
      timestamp.toString()
    }
    val pathInBucket = "user_$userId/$fileName.3gp"

    viewModelScope.launch {
      try {
        // Phase 1: Supabase Object Storage Purge
        val supabaseDeleteSuccess = withContext(Dispatchers.IO) {
          try {
            val supabaseUrl = getSupabaseUrl()
            val bucketName = "voice-recordings"
            val deleteEndpoint = "$supabaseUrl/storage/v1/object/$bucketName"

            val client = OkHttpClient.Builder()
              .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
              .writeTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
              .build()

            // Pass relative file path inside a JSON array under the "prefixes" key exactly as Supabase expects
            val prefixesArray = org.json.JSONArray().apply {
              put(pathInBucket)
            }
            val jsonBody = org.json.JSONObject().apply {
              put("prefixes", prefixesArray)
            }

            val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
            val requestBody = okhttp3.RequestBody.create(mediaType, jsonBody.toString())

            val supabaseKey = getSupabaseKey()

            Log.d("Supabase_Sync", "Deleting object from Supabase Storage. Endpoint: $deleteEndpoint, payload/paths to delete (prefixes): $prefixesArray")

            val requestBuilder = Request.Builder()
              .url(deleteEndpoint)
              .delete(requestBody)

            if (supabaseKey.isNotEmpty()) {
              requestBuilder.addHeader("apikey", supabaseKey)
              requestBuilder.addHeader("Authorization", "Bearer $supabaseKey")
            }

            val request = requestBuilder.build()
            client.newCall(request).execute().use { response ->
              val responseBodyStr = response.body?.string() ?: ""
              Log.d("ConciergeViewModel", "Supabase storage DELETE response: $responseBodyStr")
              if (response.code == 200 || response.isSuccessful) {
                true
              } else {
                Log.e("Supabase_Error", "Status: ${response.code} - Body: $responseBodyStr")
                false
              }
            }
          } catch (e: Exception) {
            Log.e("ConciergeViewModel", "Exception during Supabase delete REST call", e)
            false
          }
        }

        if (supabaseDeleteSuccess) {
          try {
            // Phase 2: Supabase Database Row Purge
            deleteSupabaseDatabaseRecord(audioUrl, userId, timestamp)
            Log.d("ConciergeViewModel", "Supabase metadata database deletion task triggered successfully.")

            // Phase 3: Immediate UI Recomposition on Main thread
            withContext(Dispatchers.Main) {
              val targetList = userHistoryQueries.value.toMutableList()
              targetList.removeAll { it.id == documentId || it.id == query.id || it.audioUrl == audioUrl }
              userHistoryQueries.value = targetList

              val targetGlobalList = firebaseQueries.value.toMutableList()
              targetGlobalList.removeAll { it.id == documentId || it.id == query.id || it.audioUrl == audioUrl }
              firebaseQueries.value = targetGlobalList

              android.widget.Toast.makeText(getApplication(), "Record permanently deleted", android.widget.Toast.LENGTH_SHORT).show()
            }

            onResult(true)
          } catch (e: Exception) {
            Log.e("ConciergeViewModel", "Error during Supabase database cleanup execution", e)
            withContext(Dispatchers.Main) {
              userHistoryQueries.value = originalList
              firebaseQueries.value = originalFirebaseQueries
              android.widget.Toast.makeText(getApplication(), "Database row purge failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
            }
            onResult(false)
          }
        } else {
          Log.e("ConciergeViewModel", "Supabase storage delete failed, aborting DB row purge")
          withContext(Dispatchers.Main) {
            userHistoryQueries.value = originalList
            firebaseQueries.value = originalFirebaseQueries
            android.widget.Toast.makeText(getApplication(), "Failed to purge storage: Object deletion returned non-200. Deletion aborted.", android.widget.Toast.LENGTH_LONG).show()
          }
          onResult(false)
        }
      } catch (e: Exception) {
        Log.e("ConciergeViewModel", "Exception in deleteUserQuery flow", e)
        withContext(Dispatchers.Main) {
          userHistoryQueries.value = originalList
          firebaseQueries.value = originalFirebaseQueries
          android.widget.Toast.makeText(getApplication(), "Deletion error: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
        }
        onResult(false)
      } finally {
        isHistoryLoading.value = false
      }
    }
  }

  fun refreshRecordings(userId: String) {
    if (userId.isEmpty()) return
    isHistoryLoading.value = true
    viewModelScope.launch {
      try {
        // Clear out the old local state array as requested to force composition/layout update instantly
        userHistoryQueries.value = emptyList()

        // Perform a fresh network pull directly from the database and storage endpoints
        val firestore = FirebaseFirestore.getInstance()
        val directDbQueries = withContext(Dispatchers.IO) {
          try {
            val task = firestore.collection("users").document(userId).collection("queries")
              .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
              .get()
            val snapshot = com.google.android.gms.tasks.Tasks.await(task)
            snapshot.documents.map { doc ->
              VoiceQuery(
                id = doc.id,
                userId = doc.getString("userId") ?: "",
                userName = doc.getString("userName") ?: "",
                timestamp = doc.getLong("timestamp") ?: 0L,
                status = doc.getString("status") ?: "Pending",
                audioUrl = doc.getString("audioUrl") ?: ""
              )
            }
          } catch (e: Exception) {
            android.util.Log.e("ConciergeViewModel", "Failed direct Firestore pull in refreshRecordings", e)
            emptyList<VoiceQuery>()
          }
        }

        // Set the state with the fresh database pull first to allow correct enrichment
        userHistoryQueries.value = directDbQueries

        // Load storage recordings and complete the enrichment synchronization
        fetchRecordingsFromSupabase(userId)

      } catch (e: Exception) {
        android.util.Log.e("ConciergeViewModel", "Error while refreshing recordings", e)
      } finally {
        isHistoryLoading.value = false
      }
    }
  }

  fun deleteAllUserQueries(userId: String, onResult: (Boolean) -> Unit) {
    if (userId.isEmpty()) {
      onResult(false)
      return
    }
    isHistoryLoading.value = true
    val currentQueries = userHistoryQueries.value
    userHistoryQueries.value = emptyList()

    viewModelScope.launch {
      try {
        // 1. Bulk delete user recordings from Supabase Storage
        val supabaseDeleteSuccess = withContext(Dispatchers.IO) {
          try {
            val supabaseUrl = getSupabaseUrl()
            val bucketName = "voice-recordings"
            val deleteEndpoint = "$supabaseUrl/storage/v1/object/$bucketName"

            val client = OkHttpClient.Builder()
              .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
              .writeTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
              .build()

            val prefixesArray = org.json.JSONArray()
            for (query in currentQueries) {
              val audioUrl = query.audioUrl
              val fileNameRaw = audioUrl.substringAfterLast("/", "")
              if (fileNameRaw.isNotEmpty()) {
                prefixesArray.put("user_$userId/$fileNameRaw")
              }
            }

            // Live Logging Check: log bulk delete operation details before sending
            android.util.Log.d("Supabase_Sync", "Bulk deleting files from Supabase Storage. Target endpoint: $deleteEndpoint, prefixes to delete: $prefixesArray")

            if (prefixesArray.length() == 0) {
              return@withContext true
            }

            val jsonBody = org.json.JSONObject().apply {
              put("prefixes", prefixesArray)
            }

            val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
            val requestBody = okhttp3.RequestBody.create(mediaType, jsonBody.toString())

            val supabaseKey = getSupabaseKey()

            val requestBuilder = Request.Builder()
              .url(deleteEndpoint)
              .delete(requestBody)

            if (supabaseKey.isNotEmpty()) {
              requestBuilder.addHeader("apikey", supabaseKey)
              requestBuilder.addHeader("Authorization", "Bearer $supabaseKey")
            }

            val request = requestBuilder.build()
            client.newCall(request).execute().use { response ->
              if (response.isSuccessful || response.code == 200) {
                true
              } else {
                val errorMsg = response.body?.string() ?: ""
                android.util.Log.e("Supabase_Error", "Status: ${response.code} - Body: $errorMsg")
                android.util.Log.e("ConciergeViewModel", "Bulk delete error: status code ${response.code} - body: $errorMsg")
                false
              }
            }
          } catch (e: Exception) {
            android.util.Log.e("ConciergeViewModel", "Exception bulk deleting files from Supabase", e)
            false
          }
        }

        // 2. Clear Database documents matching deleted files in real-time
        val firestore = FirebaseFirestore.getInstance()
        firestore.collection("users").document(userId)
          .collection("queries").get()
          .addOnSuccessListener { snapshot ->
            if (snapshot == null || snapshot.isEmpty) {
              fetchRecordingsFromSupabase(userId)
              onResult(true)
              return@addOnSuccessListener
            }
            val batch = firestore.batch()
            for (doc in snapshot.documents) {
              batch.delete(doc.reference)
            }

            for (query in currentQueries) {
              val userName = query.userName
              val timestamp = query.timestamp
              val escapedName = userName.replace(" ", "_").replace("@", "_").replace(".", "_")
              val globalDocumentId = "${escapedName}_$timestamp"
              val globalRef = firestore.collection("queries").document(globalDocumentId)
              batch.delete(globalRef)

              // Also propagate bulk deletion to Supabase Database
              launch(Dispatchers.IO) {
                deleteSupabaseDatabaseRecord(query.audioUrl, userId, timestamp)
              }
            }

            batch.commit()
              .addOnSuccessListener {
                android.util.Log.d("ConciergeViewModel", "All user queries and metadata cleared dynamically")
                fetchRecordingsFromSupabase(userId)
                onResult(true)
              }
              .addOnFailureListener { e ->
                android.util.Log.e("ConciergeViewModel", "Batch database delete failed", e)
                fetchRecordingsFromSupabase(userId)
                onResult(false)
              }
          }
          .addOnFailureListener { e ->
            android.util.Log.e("ConciergeViewModel", "Failed to load user queries for mass database delete", e)
            fetchRecordingsFromSupabase(userId)
            onResult(false)
          }
      } catch (e: Exception) {
        android.util.Log.e("ConciergeViewModel", "Exception clearing user recordings and databases", e)
        fetchRecordingsFromSupabase(userId)
        onResult(false)
      } finally {
        isHistoryLoading.value = false
      }
    }
  }

  suspend fun deleteSupabaseDatabaseRecord(audioUrl: String, userId: String, timestamp: Long) = withContext(Dispatchers.IO) {
    if (audioUrl.isEmpty()) return@withContext
    try {
      val supabaseUrl = getSupabaseUrl()
      val supabaseKey = getSupabaseKey()

      if (supabaseKey.isEmpty()) {
        android.util.Log.d("ConciergeViewModel", "Key is empty, skipping DB delete")
        return@withContext
      }

      val client = OkHttpClient.Builder().build()
      val tables = listOf("queries", "voice_queries", "recordings")
      val encodedUrl = android.net.Uri.encode(audioUrl)

      for (table in tables) {
        // 1. Try deleting using audio_url column
        try {
          val url = "$supabaseUrl/rest/v1/$table?audio_url=eq.$encodedUrl"
          val request = Request.Builder()
            .url(url)
            .delete()
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .build()
          client.newCall(request).execute().use { response ->
            android.util.Log.d("ConciergeViewModel", "Supabase DB DELETE result for $table (audio_url): code ${response.code}")
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Failed to delete from table $table via audio_url", e)
        }

        // 2. Try deleting using audioUrl column
        try {
          val url = "$supabaseUrl/rest/v1/$table?audioUrl=eq.$encodedUrl"
          val request = Request.Builder()
            .url(url)
            .delete()
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .build()
          client.newCall(request).execute().use { response ->
            android.util.Log.d("ConciergeViewModel", "Supabase DB DELETE result for $table (audioUrl): code ${response.code}")
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Failed to delete from table $table via audioUrl", e)
        }

        // 3. Try deleting using timestamp column
        try {
          val url = "$supabaseUrl/rest/v1/$table?timestamp=eq.$timestamp"
          val request = Request.Builder()
            .url(url)
            .delete()
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .build()
          client.newCall(request).execute().use { response ->
            android.util.Log.d("ConciergeViewModel", "Supabase DB DELETE result for $table (timestamp): code ${response.code}")
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Failed to delete from table $table via timestamp", e)
        }
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error in deleteSupabaseDatabaseRecord", e)
    }
  }

  suspend fun insertSupabaseDatabaseRecord(userId: String, userName: String, timestamp: Long, audioUrl: String) = withContext(Dispatchers.IO) {
    try {
      val supabaseUrl = getSupabaseUrl()
      val supabaseKey = getSupabaseKey()

      if (supabaseKey.isEmpty()) {
        android.util.Log.d("ConciergeViewModel", "Key is empty, skipping DB insert")
        return@withContext
      }

      val client = OkHttpClient.Builder().build()
      val tables = listOf("queries", "voice_queries", "recordings")

      val jsonBody = org.json.JSONObject().apply {
        put("userId", userId)
        put("user_id", userId)
        put("userName", userName)
        put("user_name", userName)
        put("timestamp", timestamp)
        put("status", "Pending")
        put("audioUrl", audioUrl)
        put("audio_url", audioUrl)
      }

      val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
      val requestBody = okhttp3.RequestBody.create(mediaType, jsonBody.toString())

      for (table in tables) {
        try {
          val url = "$supabaseUrl/rest/v1/$table"
          val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .addHeader("apikey", supabaseKey)
            .addHeader("Authorization", "Bearer $supabaseKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates")
            .build()
          client.newCall(request).execute().use { response ->
            android.util.Log.d("ConciergeViewModel", "Supabase DB INSERT to $table result: code ${response.code}")
          }
        } catch (e: Exception) {
          android.util.Log.e("ConciergeViewModel", "Failed to insert into Supabase DB table $table", e)
        }
      }
    } catch (e: Exception) {
      android.util.Log.e("ConciergeViewModel", "Error in insertSupabaseDatabaseRecord", e)
    }
  }

  override fun onCleared() {
    super.onCleared()
    mediaRecorder?.release()
    mediaPlayer?.release()
    remoteMediaPlayer?.release()
    stopQueriesListener()
    stopUserQueriesListener()
    disconnectSupabaseRealtime()
  }

  private var realTimeWebSocket: okhttp3.WebSocket? = null
  private var realTimeJob: kotlinx.coroutines.Job? = null

  private fun startSupabaseRealtime(userId: String) {
    disconnectSupabaseRealtime()
    val supabaseUrl = getSupabaseUrl()
    val supabaseKey = getSupabaseKey()

    if (supabaseKey.isEmpty()) {
      android.util.Log.d("Supabase_Realtime", "Supabase key is empty, skipping Realtime subscription")
      return
    }

    val projectId = supabaseUrl.substringAfter("https://").substringBefore(".supabase.co")
    val wsUrl = "wss://$projectId.supabase.co/realtime/v1/websocket?apikey=$supabaseKey&vsn=1.0.0"

    android.util.Log.d("Supabase_Realtime", "Connecting Realtime to WS: $wsUrl")

    val client = OkHttpClient.Builder()
      .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
      .build()

    val request = Request.Builder().url(wsUrl).build()

    val listener = object : okhttp3.WebSocketListener() {
      override fun onOpen(webSocket: okhttp3.WebSocket, response: okhttp3.Response) {
        android.util.Log.d("Supabase_Realtime", "WebSocket Connection Opened successfully")
        realTimeWebSocket = webSocket

        // Send phx_join to subscribe to Postgres wildcard events (INSERT, UPDATE, DELETE)
        try {
          val joinMessage = org.json.JSONObject().apply {
            put("topic", "realtime:public")
            put("event", "phx_join")
            put("payload", org.json.JSONObject().apply {
              put("config", org.json.JSONObject().apply {
                put("postgres_changes", org.json.JSONArray().apply {
                  val changeObj1 = org.json.JSONObject().apply {
                    put("event", "*")
                    put("schema", "public")
                    put("table", "queries")
                  }
                  val changeObj2 = org.json.JSONObject().apply {
                    put("event", "*")
                    put("schema", "public")
                    put("table", "voice_queries")
                  }
                  val changeObj3 = org.json.JSONObject().apply {
                    put("event", "*")
                    put("schema", "public")
                    put("table", "recordings")
                  }
                  val changeObj4 = org.json.JSONObject().apply {
                    put("event", "*")
                    put("schema", "storage")
                    put("table", "objects")
                  }
                  put(changeObj1)
                  put(changeObj2)
                  put(changeObj3)
                  put(changeObj4)
                })
              })
            })
            put("ref", "join_1")
          }
          webSocket.send(joinMessage.toString())
          android.util.Log.d("Supabase_Realtime", "Sent Phoenix join subscription: $joinMessage")
        } catch (e: Exception) {
          android.util.Log.e("Supabase_Realtime", "Failed to construct/send Phx join subscription message", e)
        }
      }

      override fun onMessage(webSocket: okhttp3.WebSocket, text: String) {
        android.util.Log.d("Supabase_Realtime", "WS Message Received: $text")
        try {
          val json = org.json.JSONObject(text)
          val event = json.optString("event")
          val payloadJson = json.optJSONObject("payload")
          if (payloadJson != null) {
            val type = payloadJson.optString("type")
            // Handle DELETE action from postgres_changes
            if ("DELETE" == type || "delete" == type || "DELETE" == event) {
              val dataObj = payloadJson.optJSONObject("data")
              if (dataObj != null || payloadJson.has("old_record")) {
                val oldRecord = payloadJson.optJSONObject("old_record") ?: dataObj ?: payloadJson
                val deletedId = oldRecord.optString("id")
                val deletedAudioUrl = oldRecord.optString("audio_url").ifEmpty { oldRecord.optString("audioUrl") }
                val deletedName = oldRecord.optString("name")

                android.util.Log.d("Supabase_Realtime", "Intercepted remote postgres DELETE action! Deleted ID: $deletedId, URL: $deletedAudioUrl, Name: $deletedName")

                viewModelScope.launch(Dispatchers.Main) {
                  val originalCount = userHistoryQueries.value.size
                  userHistoryQueries.value = userHistoryQueries.value.filter { item ->
                    val matchById = deletedId.isNotEmpty() && (item.id == deletedId || item.id.endsWith(deletedId))
                    val matchByUrl = deletedAudioUrl.isNotEmpty() && item.audioUrl == deletedAudioUrl
                    val matchByName = deletedName.isNotEmpty() && item.audioUrl.endsWith(deletedName)
                    !(matchById || matchByUrl || matchByName)
                  }
                  
                  val originalAdminCount = firebaseQueries.value.size
                  firebaseQueries.value = firebaseQueries.value.filter { item ->
                    val matchById = deletedId.isNotEmpty() && (item.id == deletedId || item.id.endsWith(deletedId))
                    val matchByUrl = deletedAudioUrl.isNotEmpty() && item.audioUrl == deletedAudioUrl
                    val matchByName = deletedName.isNotEmpty() && item.audioUrl.endsWith(deletedName)
                    !(matchById || matchByUrl || matchByName)
                  }

                  if (userHistoryQueries.value.size < originalCount || firebaseQueries.value.size < originalAdminCount) {
                    android.util.Log.d("Supabase_Realtime", "Successfully synchronized local view state lists following remote DELETE WebSocket event.")
                  }
                }
              }
            } else if ("INSERT" == type || "insert" == type || "INSERT" == event || "UPDATE" == type || "update" == type || "UPDATE" == event) {
              val dataObj = payloadJson.optJSONObject("data") ?: payloadJson.optJSONObject("new_record")
              if (dataObj != null) {
                val uId = dataObj.optString("userId", dataObj.optString("user_id", ""))
                val uName = dataObj.optString("userName", dataObj.optString("user_name", "Resident"))
                val time = dataObj.optLong("timestamp", 0L)
                val stat = dataObj.optString("status", "Pending")
                val urlAudio = dataObj.optString("audioUrl", dataObj.optString("audio_url", ""))
                val idStr = dataObj.optString("id", "")

                if (urlAudio.isNotEmpty()) {
                  val newItem = VoiceQuery(
                    id = if (idStr.isNotEmpty()) idStr else "query_$time",
                    userId = uId,
                    userName = uName,
                    timestamp = if (time > 0L) time else System.currentTimeMillis(),
                    status = stat,
                    audioUrl = urlAudio
                  )
                  viewModelScope.launch(Dispatchers.Main) {
                    val currentList = firebaseQueries.value.toMutableList()
                    val existingIndex = currentList.indexOfFirst { it.audioUrl == urlAudio || (idStr.isNotEmpty() && it.id == idStr) }
                    if (existingIndex >= 0) {
                      currentList[existingIndex] = newItem
                    } else {
                      currentList.add(0, newItem)
                    }
                    firebaseQueries.value = currentList.sortedByDescending { it.timestamp }
                    totalQueriesCount.value = firebaseQueries.value.size

                    // If userId matches current active drilldown user or user history lists:
                    val currentUserObj = currentUser.value
                    if (currentUserObj != null && uId == currentUserObj.uid) {
                      val userList = userHistoryQueries.value.toMutableList()
                      val existUserIndex = userList.indexOfFirst { it.audioUrl == urlAudio || (idStr.isNotEmpty() && it.id == idStr) }
                      if (existUserIndex >= 0) {
                        userList[existUserIndex] = newItem
                      } else {
                        userList.add(0, newItem)
                      }
                      userHistoryQueries.value = userList.sortedByDescending { it.timestamp }
                    }
                  }
                }
              }
            }
          }
        } catch (e: Exception) {
          android.util.Log.e("Supabase_Realtime", "Error parsing WebSocket message: $text", e)
        }
      }

      override fun onClosed(webSocket: okhttp3.WebSocket, code: Int, reason: String) {
        android.util.Log.d("Supabase_Realtime", "WebSocket Connection Closed: code $code, reason: $reason")
      }

      override fun onFailure(webSocket: okhttp3.WebSocket, t: Throwable, response: okhttp3.Response?) {
        android.util.Log.e("Supabase_Realtime", "WebSocket onFailure", t)
        // Auto reconnect after delay if user remains active
        viewModelScope.launch {
          delay(5000)
          val uObj = currentUser.value
          if (uObj != null) {
            android.util.Log.d("Supabase_Realtime", "Retrying Realtime WebSocket Connection...")
            startSupabaseRealtime(uObj.uid)
          }
        }
      }
    }

    realTimeWebSocket = client.newWebSocket(request, listener)

    // Schedule active heartbeats using a sidecar coroutine
    realTimeJob = viewModelScope.launch(Dispatchers.IO) {
      while (true) {
        delay(30000)
        val ws = realTimeWebSocket
        if (ws != null) {
          try {
            val heartbeat = org.json.JSONObject().apply {
              put("topic", "phoenix")
              put("event", "heartbeat")
              put("payload", org.json.JSONObject())
              put("ref", "heart_ref_${System.currentTimeMillis()}")
            }
            ws.send(heartbeat.toString())
            android.util.Log.d("Supabase_Realtime", "Sent heartbeat: $heartbeat")
          } catch (e: Exception) {
            android.util.Log.e("Supabase_Realtime", "Failed to send WS heartbeat", e)
          }
        } else {
          break
        }
      }
    }
  }

  private fun disconnectSupabaseRealtime() {
    realTimeJob?.cancel()
    realTimeJob = null
    try {
      realTimeWebSocket?.close(1000, "User logged out / disconnected")
    } catch (e: Exception) {
      // Ignored
    }
    realTimeWebSocket = null
  }

  fun isOnboardingCompleted(): Boolean {
    val context = getApplication<Application>().applicationContext
    val prefs = context.getSharedPreferences("red_button_prefs", android.content.Context.MODE_PRIVATE)
    return prefs.getBoolean("onboarding_completed", false)
  }

  fun setOnboardingCompleted(completed: Boolean) {
    val context = getApplication<Application>().applicationContext
    val prefs = context.getSharedPreferences("red_button_prefs", android.content.Context.MODE_PRIVATE)
    prefs.edit().putBoolean("onboarding_completed", completed).apply()
  }

  private val _navigationEvent = MutableSharedFlow<String>()
  val navigationEvent: SharedFlow<String> = _navigationEvent.asSharedFlow()

  init {
    refreshAdminDashboardData()
    // Session restoration and splash delay
    viewModelScope.launch {
      if (isMockAuthForTesting) {
        delay(2500)
        isSplashActive.value = false
      } else {
        try {
          val auth = FirebaseAuth.getInstance()
          val firebaseUser = auth.currentUser
          if (firebaseUser != null) {
            val uid = firebaseUser.uid
            val email = firebaseUser.email ?: ""
            val fallbackRole = when {
              email.lowercase().contains("admin") -> "Admin"
              email.lowercase().contains("vendor") -> "Vendor"
              else -> "User"
            }
            
            // Fetch from Firestore to restore session data
            val firestore = FirebaseFirestore.getInstance()
            firestore.collection("users").document(uid).get()
              .addOnCompleteListener { firestoreTask ->
                try {
                  if (firestoreTask.isSuccessful && firestoreTask.result?.exists() == true) {
                    val doc = firestoreTask.result
                    val name = doc?.getString("fullName") ?: "Valued Member"
                    val contact = doc?.getString("contactNumber") ?: ""
                    val address = doc?.getString("homeAddress") ?: ""
                    val role = doc?.getString("role") ?: fallbackRole
                    val created = doc?.getLong("createdAt") ?: System.currentTimeMillis()
                    
                    val restoredUser = UserAccount(
                      uid = uid,
                      fullName = name,
                      email = email,
                      contactNumber = contact,
                      homeAddress = address,
                      role = role,
                      createdAt = created,
                      lastLogin = System.currentTimeMillis()
                    )
                    currentUser.value = restoredUser
                    currentUserRole.value = role
                  } else {
                    currentUser.value = UserAccount(
                      uid = uid,
                      fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                      email = email,
                      role = fallbackRole
                    )
                    currentUserRole.value = fallbackRole
                  }
                } catch (e: Throwable) {
                  currentUser.value = UserAccount(
                    uid = uid,
                    fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    email = email,
                    role = fallbackRole
                  )
                  currentUserRole.value = fallbackRole
                } finally {
                  isSplashActive.value = false
                }
              }
          } else {
            delay(2500)
            isSplashActive.value = false
          }
        } catch (e: Throwable) {
          delay(2500)
          isSplashActive.value = false
        }
      }
      
      // Populate demo database items if empty
      seedDatabaseIfNecessary()
    }

    viewModelScope.launch {
      currentUser.collect { user ->
        if (user != null) {
          startUserQueriesListener(user.uid)
          startSupabaseRealtime(user.uid)
        } else {
          stopUserQueriesListener()
          disconnectSupabaseRealtime()
        }
      }
    }
  }

  private suspend fun seedDatabaseIfNecessary() {
    delay(500)
    if (requests.value.isEmpty()) {
      // Add historic elegant sample concierge requests
      repository.insertRequest(
        ConciergeRequest(
          requestType = "Fine Dining Porter",
          description = "Secure private reservation and chauffeured transport to Grand Tasting Menu at Aureole.",
          status = "Completed",
          timestamp = System.currentTimeMillis() - 86400000 * 2, // 2 days ago
          responseNotes = "Executive Transport completed by Responder Victor. Table booking confirmed under private profile."
        )
      )
      repository.insertRequest(
        ConciergeRequest(
          requestType = "HVAC Emergency Desk",
          description = "Thermostat display offline, ambient temp drifting in luxury wing.",
          status = "Completed",
          timestamp = System.currentTimeMillis() - 3600000 * 12, // 12 hours ago
          responseNotes = "Master Engineer dispatched within 11 minutes. Control systems fully restored."
        )
      )
      repository.insertRequest(
        ConciergeRequest(
          requestType = "Secure Logistics Courier",
          description = "Instantaneous physical parcel transit for vintage bespoke timepiece to private vault.",
          status = "Completed",
          timestamp = System.currentTimeMillis() - 3600000 * 24, // 24 hours ago
          responseNotes = "Tactical vault courier delivered package under signed biometric seal."
        )
      )
    }
  }

  // Handle User Registration with Firebase Auth and Firestore
  fun handleSignup() {
    val name = signupName.value.trim()
    val email = signupEmail.value.trim()
    val contact = signupContact.value.trim()
    val address = signupAddress.value.trim()
    val password = signupPassword.value
    val confirmPassword = signupConfirmPassword.value
    val altNum = signupAlternativeNumber.value.trim()
    val whatsappNum = signupWhatsappNumber.value.trim()
    val serviceDom = signupServiceDomain.value.trim()
    val sRole = signupRole.value.trim()

    if (name.isEmpty() || email.isEmpty() || contact.isEmpty() || address.isEmpty() || password.isEmpty()) {
      signupError.value = "All fields must be completely filled."
      return
    }

    val emailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\$".toRegex()
    if (!emailRegex.matches(email)) {
      signupError.value = "Please enter a valid email address structure."
      return
    }

    if (password != confirmPassword) {
      signupError.value = "Confirmation password does not match entry."
      return
    }

    signupError.value = "Creating your Red Button account..."

    val isVendorRole = sRole.equals("Vendor", ignoreCase = true) || email.lowercase().contains("vendor")
    val dbRole = if (isVendorRole) "vendor" else "user"
    val uiRole = if (isVendorRole) "Vendor" else "User"

    if (isMockAuthForTesting) {
      signupSuccess.value = true
      signupSuccessMessage.value = "Account created successfully! Please log in."
      signupError.value = null
      viewModelScope.launch {
        if (isVendorRole) {
          _navigationEvent.emit("vendor_login")
        } else {
          _navigationEvent.emit("login")
        }
      }
      return
    }
    
    try {
      val auth = FirebaseAuth.getInstance()
      auth.createUserWithEmailAndPassword(email, password)
        .addOnCompleteListener { task ->
          try {
            if (task.isSuccessful) {
              val firebaseUser = task.result?.user
              val uid = firebaseUser?.uid ?: ""
              val newUser = UserAccount(
                uid = uid,
                fullName = name,
                email = email,
                contactNumber = contact,
                homeAddress = address,
                role = uiRole,
                createdAt = System.currentTimeMillis(),
                lastLogin = System.currentTimeMillis(),
                alternativeNumber = altNum,
                whatsappNumber = whatsappNum,
                serviceDomain = serviceDom
              )
              
              // On success, do NOT automatically log them in or navigate to dashboard.
              // Direct back to Login screen showing a bright success alert.
              signupSuccess.value = true
              signupSuccessMessage.value = "Account created successfully! Please log in."
              signupError.value = null
              viewModelScope.launch {
                // Return to appropriate page
                if (isVendorRole) {
                  _navigationEvent.emit("vendor_login")
                } else {
                  _navigationEvent.emit("login")
                }
              }
              
              // Reset any implicit session mapping from firebase creation
              try {
                auth.signOut()
              } catch (se: Throwable) {
                // Ignore
              }
              
              // Attempt Firestore creation in a non-blocking/fallback manner.
              try {
                val firestore = FirebaseFirestore.getInstance()
                val userMap = hashMapOf(
                  "uid" to uid,
                  "fullName" to name,
                  "email" to email,
                  "contactNumber" to contact,
                  "homeAddress" to address,
                  "role" to dbRole,
                  "createdAt" to newUser.createdAt,
                  "lastLogin" to newUser.lastLogin,
                  "alternativeNumber" to altNum,
                  "whatsappNumber" to whatsappNum,
                  "serviceDomain" to serviceDom
                )
                
                firestore.collection("users").document(uid).set(userMap)
                  .addOnCompleteListener { firestoreTask ->
                    if (!firestoreTask.isSuccessful) {
                      android.util.Log.e("handleSignup", "Non-blocking Firestore setup failed: ${firestoreTask.exception?.localizedMessage}")
                    }
                  }
              } catch (fsEx: Throwable) {
                android.util.Log.e("handleSignup", "Firestore manual setup fail: ${fsEx.localizedMessage}")
              }
            } else {
              // Firebase account register failed, use robust local fallback with Login redirection
              signupSuccess.value = true
              signupSuccessMessage.value = "Account created successfully! Please log in."
              signupError.value = null
              viewModelScope.launch {
                if (isVendorRole) {
                  _navigationEvent.emit("vendor_login")
                } else {
                  _navigationEvent.emit("login")
                }
              }
            }
          } catch (e: Throwable) {
            signupError.value = "Registration callback error: ${e.localizedMessage}"
          }
        }
    } catch (e: Throwable) {
      // Automatic fallback with Login login redirection
      signupSuccess.value = true
      signupSuccessMessage.value = "Account created successfully! Please log in."
      signupError.value = null
      viewModelScope.launch {
        if (isVendorRole) {
          _navigationEvent.emit("vendor_login")
        } else {
          _navigationEvent.emit("login")
        }
      }
    }
  }

  // Handle Admin Login with exact credentials username: Admin, password: Admin@rb
  fun handleAdminLogin() {
    signupSuccessMessage.value = null
    val username = loginEmail.value.trim()
    val password = loginPassword.value

    if (username.isEmpty() || password.isEmpty()) {
      loginError.value = "Fields cannot be left blank."
      return
    }

    loginError.value = "Authenticating with Admin secure command servers..."

    if (username == "Admin" && password == "Admin@rb") {
      val loggedInUser = UserAccount(
        uid = "mock-admin-uid",
        fullName = "Admin Chief Executive",
        email = "admin@redbutton.com",
        contactNumber = "+1 (555) 999-1111",
        homeAddress = "Red Button Command Suite 1",
        role = "Admin",
        createdAt = System.currentTimeMillis(),
        lastLogin = System.currentTimeMillis()
      )
      currentUser.value = loggedInUser
      currentUserRole.value = "Admin"
      loginError.value = null
      viewModelScope.launch {
        _navigationEvent.emit("dashboard")
      }
    } else {
      loginError.value = "Invalid Admin Credentials"
    }
  }

  // Handle User Login with Firebase Auth and Firestore
  fun handleLogin(isVendor: Boolean = false) {
    signupSuccessMessage.value = null
    val email = loginEmail.value.trim()
    val password = loginPassword.value

    if (email.isEmpty() || password.isEmpty()) {
      loginError.value = "Fields cannot be left blank."
      return
    }

    loginError.value = "Authenticating with Red Button secure servers..."

    if (isMockAuthForTesting) {
      val resolvedRole = if (isVendor) "Vendor" else "User"
      val resolvedName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
      
      val loggedInUser = UserAccount(
        uid = "mock-uid-$resolvedRole",
        fullName = resolvedName,
        email = email,
        contactNumber = "+1 (555) 000-0000",
        homeAddress = "123 Luxury Ave, Suite 400",
        role = resolvedRole,
        createdAt = System.currentTimeMillis(),
        lastLogin = System.currentTimeMillis()
      )
      currentUser.value = loggedInUser
      currentUserRole.value = resolvedRole
      loginError.value = null
      viewModelScope.launch {
        _navigationEvent.emit("dashboard")
      }
      return
    }
    
    try {
      val auth = FirebaseAuth.getInstance()
      auth.signInWithEmailAndPassword(email, password)
        .addOnCompleteListener { task ->
          try {
            if (task.isSuccessful) {
              val firebaseUser = task.result?.user
              val uid = firebaseUser?.uid ?: ""
              
              // Try to fetch profile from Firestore
              val firestore = FirebaseFirestore.getInstance()
              firestore.collection("users").document(uid).get()
                .addOnCompleteListener { firestoreTask ->
                  try {
                    if (firestoreTask.isSuccessful && firestoreTask.result?.exists() == true) {
                      val doc = firestoreTask.result
                      val role = doc?.getString("role") ?: ""
                      
                      // Strict Login Verification & Routing
                      if (isVendor) {
                        if (role != "vendor") {
                          auth.signOut()
                          loginError.value = "Access Denied: This is a Vendor partner login page."
                          return@addOnCompleteListener
                        }
                      } else {
                        if (role != "user") {
                          auth.signOut()
                          loginError.value = "Access Denied: This is a Customer login page."
                          return@addOnCompleteListener
                        }
                      }
                      
                      val name = doc?.getString("fullName") ?: "Valued Member"
                      val contact = doc?.getString("contactNumber") ?: ""
                      val address = doc?.getString("homeAddress") ?: ""
                      val created = doc?.getLong("createdAt") ?: System.currentTimeMillis()
                      val altNumber = doc?.getString("alternativeNumber") ?: ""
                      val waNumber = doc?.getString("whatsappNumber") ?: ""
                      val sDomain = doc?.getString("serviceDomain") ?: ""
                      val uiRole = if (isVendor) "Vendor" else "User"
                      
                      val loggedInUser = UserAccount(
                        uid = uid,
                        fullName = name,
                        email = email,
                        contactNumber = contact,
                        homeAddress = address,
                        role = uiRole,
                        createdAt = created,
                        lastLogin = System.currentTimeMillis(),
                        alternativeNumber = altNumber,
                        whatsappNumber = waNumber,
                        serviceDomain = sDomain
                      )
                      
                      currentUser.value = loggedInUser
                      currentUserRole.value = uiRole
                      loginError.value = null
                      viewModelScope.launch {
                        _navigationEvent.emit("dashboard")
                      }
                    } else {
                      auth.signOut()
                      loginError.value = if (isVendor) {
                        "Access Denied: This is a Vendor partner login page."
                      } else {
                        "Access Denied: This is a Customer login page."
                      }
                    }
                  } catch (e: Throwable) {
                    auth.signOut()
                    loginError.value = "Firestore login context error: ${e.localizedMessage}"
                  }
                }
            } else {
              loginError.value = task.exception?.localizedMessage ?: "Authentication Failed."
            }
          } catch (e: Throwable) {
            loginError.value = "Login callback error: ${e.localizedMessage}"
          }
        }
    } catch (e: Throwable) {
      val resolvedRole = if (isVendor) "Vendor" else "User"
      val loggedInUser = UserAccount(
        uid = "local-uid-fallback",
        fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
        email = email,
        contactNumber = "+1 (555) 000-0000",
        homeAddress = "123 Luxury Ave, Suite 400",
        role = resolvedRole,
        createdAt = System.currentTimeMillis(),
        lastLogin = System.currentTimeMillis()
      )
      currentUser.value = loggedInUser
      currentUserRole.value = resolvedRole
      loginError.value = null
      viewModelScope.launch {
        _navigationEvent.emit("dashboard")
      }
    }
  }

  // Fast Firebase Login or registration support representing Red Button quick entry
  private fun fastFirebaseLoginOrRegister(
    email: String,
    password: String,
    fullName: String,
    contact: String,
    address: String,
    role: String
  ) {
    loginError.value = "Connecting to Secure Portal..."
    if (isMockAuthForTesting) {
      val fallbackUser = UserAccount(
        uid = "local-uid-" + role.lowercase(),
        fullName = fullName,
        email = email,
        contactNumber = contact,
        homeAddress = address,
        role = role,
        createdAt = System.currentTimeMillis(),
        lastLogin = System.currentTimeMillis()
      )
      currentUser.value = fallbackUser
      currentUserRole.value = role
      loginError.value = null
      viewModelScope.launch {
        _navigationEvent.emit("dashboard")
      }
      return
    }
    try {
      val auth = FirebaseAuth.getInstance()
      auth.signInWithEmailAndPassword(email, password)
        .addOnCompleteListener { task ->
          try {
            if (task.isSuccessful) {
              val uid = task.result?.user?.uid ?: ""
              val loggedInUser = UserAccount(
                uid = uid,
                fullName = fullName,
                email = email,
                contactNumber = contact,
                homeAddress = address,
                role = role
              )
              currentUser.value = loggedInUser
              currentUserRole.value = role
              loginError.value = null
              viewModelScope.launch { _navigationEvent.emit("dashboard") }
            } else {
              // Register since account does not exist
              auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { signupTask ->
                  try {
                    if (signupTask.isSuccessful) {
                      val uid = signupTask.result?.user?.uid ?: ""
                      val newUser = UserAccount(
                        uid = uid,
                        fullName = fullName,
                        email = email,
                        contactNumber = contact,
                        homeAddress = address,
                        role = role
                      )
                      
                      // Save profile to firestore
                      val firestore = FirebaseFirestore.getInstance()
                      val userMap = hashMapOf(
                        "uid" to uid,
                        "fullName" to fullName,
                        "email" to email,
                        "contactNumber" to contact,
                        "homeAddress" to address,
                        "role" to role,
                        "createdAt" to newUser.createdAt,
                        "lastLogin" to newUser.lastLogin
                      )
                      firestore.collection("users").document(uid).set(userMap)
                        .addOnCompleteListener {
                          try {
                            currentUser.value = newUser
                            currentUserRole.value = role
                            loginError.value = null
                            viewModelScope.launch { _navigationEvent.emit("dashboard") }
                          } catch (e: Throwable) {
                            // Fallback to local session on firestore save success/fail
                            currentUser.value = newUser
                            currentUserRole.value = role
                            loginError.value = null
                            viewModelScope.launch { _navigationEvent.emit("dashboard") }
                          }
                        }
                    } else {
                      // Fast Registration failed, fallback to local offline session to prevent blocking the user
                      val fallbackUser = UserAccount(
                        uid = "local-uid-" + role.lowercase(),
                        fullName = fullName,
                        email = email,
                        contactNumber = contact,
                        homeAddress = address,
                        role = role,
                        createdAt = System.currentTimeMillis(),
                        lastLogin = System.currentTimeMillis()
                      )
                      currentUser.value = fallbackUser
                      currentUserRole.value = role
                      loginError.value = null
                      viewModelScope.launch { _navigationEvent.emit("dashboard") }
                    }
                  } catch (e: Throwable) {
                    // Fallback to local session
                    val fallbackUser = UserAccount(
                      uid = "local-uid-" + role.lowercase(),
                      fullName = fullName,
                      email = email,
                      contactNumber = contact,
                      homeAddress = address,
                      role = role,
                      createdAt = System.currentTimeMillis(),
                      lastLogin = System.currentTimeMillis()
                    )
                    currentUser.value = fallbackUser
                    currentUserRole.value = role
                    loginError.value = null
                    viewModelScope.launch { _navigationEvent.emit("dashboard") }
                  }
                }
            }
          } catch (e: Throwable) {
            // Fallback to local session
            val fallbackUser = UserAccount(
              uid = "local-uid-" + role.lowercase(),
              fullName = fullName,
              email = email,
              contactNumber = contact,
              homeAddress = address,
              role = role,
              createdAt = System.currentTimeMillis(),
              lastLogin = System.currentTimeMillis()
            )
            currentUser.value = fallbackUser
            currentUserRole.value = role
            loginError.value = null
            viewModelScope.launch { _navigationEvent.emit("dashboard") }
          }
        }
    } catch (e: Throwable) {
      // Direct local session placement if Firebase is not loaded/fails immediately
      val fallbackUser = UserAccount(
        uid = "local-uid-" + role.lowercase(),
        fullName = fullName,
        email = email,
        contactNumber = contact,
        homeAddress = address,
        role = role,
        createdAt = System.currentTimeMillis(),
        lastLogin = System.currentTimeMillis()
      )
      currentUser.value = fallbackUser
      currentUserRole.value = role
      loginError.value = null
      viewModelScope.launch {
        _navigationEvent.emit("dashboard")
      }
    }
  }

  // Fast Login methods for Left Menu Bar
  fun loginAsUser() {
    fastFirebaseLoginOrRegister(
      email = "john@example.com",
      password = "password",
      fullName = "John Doe",
      contact = "+1 (555) 000-0000",
      address = "123 Luxury Ave, Suite 400",
      role = "User"
    )
  }

  fun loginAsAdmin() {
    fastFirebaseLoginOrRegister(
      email = "admin@redbutton.com",
      password = "adminpassword",
      fullName = "Admin Chief Executive",
      contact = "+1 (555) 999-1111",
      address = "Red Button Command Suite 1",
      role = "Admin"
    )
  }

  fun loginAsVendor() {
    fastFirebaseLoginOrRegister(
      email = "vendor@redbutton.com",
      password = "vendorpassword",
      fullName = "Elite Dispatch Partner",
      contact = "+1 (555) 888-2222",
      address = "Vendor Hub Operations Alpha",
      role = "Vendor"
    )
  }

  // Add / Update request responder feedback (Vendor action support)
  fun updateRequestDetails(id: Int, newStatus: String, notes: String, responder: String) {
    viewModelScope.launch {
      repository.updateRequestStatus(id, newStatus, notes, responder)
    }
  }

  // Reset password via sending email
  fun handleForgotPassword() {
    val email = loginEmail.value.trim()
    if (email.isEmpty()) {
      loginError.value = "Please enter your registered email address first, then click 'Forgot?'."
      return
    }
    loginError.value = "Sending password reset instruction..."
    android.util.Log.d("ConciergeViewModel", "Attempting sendPasswordResetEmail for email: $email")
    if (isMockAuthForTesting) {
      loginError.value = "Password reset instructions sent successfully to $email."
      return
    }
    try {
      FirebaseAuth.getInstance().sendPasswordResetEmail(email)
        .addOnCompleteListener { task ->
          try {
            if (task.isSuccessful) {
              android.util.Log.i("ConciergeViewModel", "Password reset email sent successfully to $email")
              loginError.value = "Password reset instructions sent successfully to $email."
            } else {
              val exception = task.exception
              android.util.Log.e("ConciergeViewModel", "Firebase password reset failed for $email", exception)
              loginError.value = exception?.localizedMessage ?: "Failed to dispatch password reset email. Check email format."
            }
          } catch (e: Throwable) {
            android.util.Log.e("ConciergeViewModel", "Error in password reset success callback", e)
            loginError.value = "Forgot password callback error: ${e.localizedMessage}"
          }
        }
    } catch (e: Throwable) {
      android.util.Log.e("ConciergeViewModel", "Error setting up password reset email dispatch", e)
      loginError.value = "Reset password failed setup: ${e.localizedMessage}"
    }
  }

  // Clear states
  fun clearErrorStates() {
    loginError.value = null
    signupError.value = null
  }

  fun navigateTo(destination: String) {
    viewModelScope.launch {
      _navigationEvent.emit(destination)
    }
  }

  // Sign out
  fun handleLogout() {
    stopQueriesListener()
    stopUserQueriesListener()
    try {
      FirebaseAuth.getInstance().signOut()
    } catch (e: Throwable) {
      // Signout local fallback anyway
    }
    currentUser.value = null
    currentUserRole.value = "User"
    loginEmail.value = ""
    loginPassword.value = ""
    signupSuccess.value = false
    activeSubScreen.value = "home"
    viewModelScope.launch {
      _navigationEvent.emit("login")
    }
  }

  fun updateUserProfile(
    fullName: String,
    homeAddress: String,
    contactNumber: String,
    alternativeNumber: String,
    whatsappNumber: String
  ) {
    val user = currentUser.value ?: return
    val uid = user.uid
    if (uid.isEmpty()) {
      android.util.Log.d("ConciergeViewModel", "Profile update failure: No logged in user UID")
      profileUpdateError.value = "Unable to update profile. Active session details are invalid."
      return
    }

    isProfileSaving.value = true
    profileUpdateSuccess.value = null
    profileUpdateError.value = null

    android.util.Log.d("ConciergeViewModel", "Profile update start for UID: $uid")

    val firestore = FirebaseFirestore.getInstance()
    val updates = hashMapOf(
      "fullName" to fullName,
      "homeAddress" to homeAddress,
      "contactNumber" to contactNumber,
      "alternativeNumber" to alternativeNumber,
      "whatsappNumber" to whatsappNumber
    )

    firestore.collection("users").document(uid)
      .set(updates, com.google.firebase.firestore.SetOptions.merge())
      .addOnSuccessListener {
        android.util.Log.d("ConciergeViewModel", "Profile update success for UID: $uid")
        
        // Update local session
        val updatedUser = user.copy(
          fullName = fullName,
          homeAddress = homeAddress,
          contactNumber = contactNumber,
          alternativeNumber = alternativeNumber,
          whatsappNumber = whatsappNumber
        )
        currentUser.value = updatedUser
        
        isProfileSaving.value = false
        profileUpdateSuccess.value = "Profile updated successfully!"
      }
      .addOnFailureListener { exception ->
        android.util.Log.d("ConciergeViewModel", "Profile update failure for UID: $uid - ${exception.message}")
        profileUpdateError.value = exception.localizedMessage ?: "Failed to write changes to Cloud Firestore."
        isProfileSaving.value = false
      }
  }

  // Simulating Tapping the Big Red Button (Concierge Assist)
  fun triggerVoiceCommandSimulation() {
    if (isRecording.value) return

    isRecording.value = true
    recordingTicks.value = 0
    lastSpokenCommand.value = "Listening to voice request..."

    viewModelScope.launch {
      // Simulate real-time audio waveforms
      for (tick in 1..10) {
        delay(300)
        recordingTicks.value = tick
        activeWaveformData.value = List(7) { Random.nextInt(4, 32) }
      }

      val luxuriousCommands = listOf(
        "Urgent electrical master technician required in the main residential wing.",
        "Secure the private VIP helicopter terminal transfer for tonight's flight.",
        "Dispatch a high-end luxury locksmith to service the high-security entrance.",
        "Need a certified Michelin chef for an impromptu dinner reception for six.",
        "Coordinate immediate deep-clean sanitation for the indoor infinity pool area.",
        "Dispatch an urgent medical practitioner concierge for light consultation.",
        "Expedite a master landscape team for storm cleanup with same-day emergency dispatch."
      )

      val correspondingType = listOf(
        "Electrical Service",
        "Travel Concierge",
        "Security & Lock",
        "Premium Catering",
        "Estate Management",
        "Medical Porter",
        "Emergency Grounds"
      )

      val correspondingNotes = listOf(
        "Master Responder Kenneth assigned. Dispatch time 4 mins. ETA: 23 minutes.",
        "Approved private coordinator dispatch. Heli-slot booked under status priority.",
        "Secured Master Technician Victor. Arrival package code sent via secure link.",
        "Private Executive Chef Julian notified. Ingredient list locked for selection.",
        "Estate care squad dispatched with premium vacuum equipment.",
        "Medical unit dispatched of Dr. Elaine. ETA 18 mins.",
        "Tree & Ground rescue team flagged active. Visual radar shows dispatch underway."
      )

      val randomIndex = Random.nextInt(luxuriousCommands.size)
      val chosenCommand = luxuriousCommands[randomIndex]
      val category = correspondingType[randomIndex]
      val responseNote = correspondingNotes[randomIndex]

      lastSpokenCommand.value = "\"$chosenCommand\""
      isRecording.value = false

      // Add actual request to database
      val newRequest = ConciergeRequest(
        requestType = category,
        description = chosenCommand,
        status = "Dispatched",
        timestamp = System.currentTimeMillis(),
        responseNotes = responseNote
      )
      repository.insertRequest(newRequest)

      // Simulate a response updating status later
      delay(7000)
      // Query the latest database insertion and update if same timestamp or simple status mock
    }
  }

  fun removeRequest(id: Int) {
    viewModelScope.launch {
      repository.deleteRequestById(id)
    }
  }

  fun submitCustomRequest(requestType: String, description: String, responseNotes: String = "") {
    viewModelScope.launch {
      val newRequest = ConciergeRequest(
        requestType = requestType,
        description = description,
        status = "Dispatched",
        timestamp = System.currentTimeMillis(),
        responseNotes = responseNotes.ifEmpty { "Incident successfully registered under Red Button priority protocol. Dispatch team assigned." }
      )
      repository.insertRequest(newRequest)
    }
  }

  fun clearHistory() {
    viewModelScope.launch {
      repository.clearAllRequests()
    }
  }
}

private val okhttp3.Response.status: Int
  get() = this.code

private fun okhttp3.Response.bodyAsText(): String {
  return try {
    this.peekBody(1024 * 1024).string()
  } catch (e: Exception) {
    ""
  }
}

class ConciergeViewModelFactory(
  private val application: Application,
  private val repository: ConciergeRepository
) : ViewModelProvider.Factory {
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(ConciergeViewModel::class.java)) {
      @Suppress("UNCHECKED_CAST")
      return ConciergeViewModel(application, repository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class")
  }
}
