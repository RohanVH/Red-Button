package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.ConciergeRepository
import com.example.ui.ConciergeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var database: AppDatabase
  private lateinit var repository: ConciergeRepository
  private lateinit var viewModel: ConciergeViewModel
  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
    // 1. Initialize an in-memory database configuration with synchronized thread executors
    val directExecutor = java.util.concurrent.Executor { command -> command.run() }
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .setQueryExecutor(directExecutor)
      .setTransactionExecutor(directExecutor)
      .build()
    repository = ConciergeRepository(database.requestDao())
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
    database.close()
  }

  @Test
  fun readStringFromContext() {
    val appName = context.getString(R.string.app_name)
    assertEquals("Red Button", appName)
  }

  @Test
  fun testSimpleInstantiation() {
    try {
      println("--- START SIMPLE INSTANTIATION TEST ---")
      val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
      val repo = ConciergeRepository(db.requestDao())
      val vm = ConciergeViewModel(context as Application, repo)
      println("--- VM INSTANTIATED SUCCESSFUL! ---")
      db.close()
    } catch (e: Throwable) {
      System.err.println("--- SIMPLE INSTANTIATION CRASH:")
      e.printStackTrace()
      throw e
    }
  }

  @Test
  fun testSeedingAndAuthenticationFlow() = runTest(testDispatcher) {
    try {
      viewModel = ConciergeViewModel(context as Application, repository)
      // let splash delay and database seeding run
      advanceUntilIdle()

      val currentRequests = viewModel.requests.first { it.isNotEmpty() }
      assertTrue("Default requests should be seeded", currentRequests.isNotEmpty())
    } catch (t: Throwable) {
      System.err.println("--- TEST SEEDING FAILED STACKTRACE:")
      t.printStackTrace()
      throw t
    }
  }

  @Test
  fun testSignupAndConciergeRequestFlow() = runTest(testDispatcher) {
    try {
      viewModel = ConciergeViewModel(context as Application, repository)
      advanceUntilIdle()

      // Test voice command simulation
      viewModel.triggerVoiceCommandSimulation()
      advanceUntilIdle()

      // Wait for Flow to emit the populated list once database insertion completes
      val currentRequests = viewModel.requests.first { it.isNotEmpty() }
      val lastReq = currentRequests.first()
      assertEquals("Dispatched", lastReq.status)
    } catch (t: Throwable) {
      System.err.println("--- TEST SIGNUP FAILED STACKTRACE:")
      t.printStackTrace()
      throw t
    }
  }
}


