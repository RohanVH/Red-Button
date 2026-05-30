package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ConciergeRequest
import com.example.data.local.UserAccount
import com.example.data.repository.ConciergeRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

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
  val isSplashActive = MutableStateFlow(true)

  // Signup Fields State
  val signupName = MutableStateFlow("")
  val signupEmail = MutableStateFlow("")
  val signupContact = MutableStateFlow("")
  val signupAddress = MutableStateFlow("")
  val signupPassword = MutableStateFlow("")
  val signupConfirmPassword = MutableStateFlow("")
  val signupError = MutableStateFlow<String?>(null)
  val signupSuccess = MutableStateFlow(false)

  // Login Fields State
  val loginEmail = MutableStateFlow("")
  val loginPassword = MutableStateFlow("")
  val loginError = MutableStateFlow<String?>(null)

  // UI Interactive State
  val isRecording = MutableStateFlow(false)
  val recordingTicks = MutableStateFlow(0)
  val activeWaveformData = MutableStateFlow(listOf(5, 10, 5, 20, 5, 10, 5))
  val lastSpokenCommand = MutableStateFlow<String?>(null)

  private val _navigationEvent = MutableSharedFlow<String>()
  val navigationEvent: SharedFlow<String> = _navigationEvent.asSharedFlow()

  init {
    // Start splash delay and auto-transition to login
    viewModelScope.launch {
      delay(2500)
      isSplashActive.value = false
      // Populate demo database items if empty
      seedDatabaseIfNecessary()
    }
  }

  private suspend fun seedDatabaseIfNecessary() {
    viewModelScope.launch {
      val existingCount = repository.getUserCount()
      if (existingCount == 0) {
        // Create a default administrator/demonstration account
        repository.insertUser(
          UserAccount(
            fullName = "John Doe",
            email = "john@example.com",
            contactNumber = "+1 (555) 000-0000",
            homeAddress = "123 Luxury Ave, Suite 400",
            passwordHash = "password"
          )
        )
        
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
  }

  // Handle User Registration
  fun handleSignup() {
    val name = signupName.value.trim()
    val email = signupEmail.value.trim()
    val contact = signupContact.value.trim()
    val address = signupAddress.value.trim()
    val password = signupPassword.value
    val confirmPassword = signupConfirmPassword.value

    if (name.isEmpty() || email.isEmpty() || contact.isEmpty() || address.isEmpty() || password.isEmpty()) {
      signupError.value = "All fields must be completely filled."
      return
    }

    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
      signupError.value = "Please enter a valid email address structure."
      return
    }

    if (password != confirmPassword) {
      signupError.value = "Confirmation password does not match entry."
      return
    }

    signupError.value = null
    viewModelScope.launch {
      val existing = repository.getUserByEmail(email)
      if (existing != null) {
        signupError.value = "An account with this email address already exists."
      } else {
        val newUser = UserAccount(
          fullName = name,
          email = email,
          contactNumber = contact,
          homeAddress = address,
          passwordHash = password
        )
        repository.insertUser(newUser)
        signupSuccess.value = true
        currentUser.value = newUser
        _navigationEvent.emit("dashboard")
      }
    }
  }

  // Handle User Login
  fun handleLogin() {
    val email = loginEmail.value.trim()
    val password = loginPassword.value

    if (email.isEmpty() || password.isEmpty()) {
      loginError.value = "Fields cannot be left blank."
      return
    }

    loginError.value = null
    viewModelScope.launch {
      val user = repository.getUserByEmail(email)
      if (user == null || user.passwordHash != password) {
        loginError.value = "Invalid credentials combination."
      } else {
        currentUser.value = user
        _navigationEvent.emit("dashboard")
      }
    }
  }

  // Clear states
  fun clearErrorStates() {
    loginError.value = null
    signupError.value = null
  }

  // Sign out
  fun handleLogout() {
    currentUser.value = null
    loginEmail.value = ""
    loginPassword.value = ""
    signupSuccess.value = false
    viewModelScope.launch {
      _navigationEvent.emit("login")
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

  fun clearHistory() {
    viewModelScope.launch {
      repository.clearAllRequests()
    }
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
