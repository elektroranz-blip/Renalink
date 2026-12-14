package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.DownloadEntity
import com.example.data.database.HistoryEntity
import com.example.data.database.RenalinkDatabase
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaCategory
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appName_isRenalink() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Renalink", context.getString(R.string.app_name))
    }

    @Test
    fun roomDatabase_insertsAndQueriesDownloadsAndHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, RenalinkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dl = DownloadEntity(
                id = "dl-1",
                sourceUrl = "https://cdn.example.com/sample.mp4",
                downloadUrl = "https://cdn.example.com/sample.mp4",
                fileName = "sample.mp4",
                displayTitle = "Sample Video",
                creator = "creator",
                platform = Platform.DIRECT_MEDIA,
                mediaType = MediaType.VIDEO,
                category = MediaCategory.DIRECT_VIDEO,
                status = DownloadStatus.COMPLETED,
                progress = 100,
                fileSizeBytes = 1024L,
                completedAt = 1000L
            )
            db.downloadDao().upsert(dl)
            val completed = db.downloadDao().observeCompletedDownloads().first()
            assertEquals(1, completed.size)
            assertEquals(MediaCategory.DIRECT_VIDEO, completed.first().category)

            db.historyDao().insert(
                HistoryEntity(
                    sourceUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                    platform = Platform.YOUTUBE,
                    mediaTitle = "Test Video",
                    status = DownloadStatus.METADATA_ONLY
                )
            )
            val history = db.historyDao().observeAllHistory().first()
            assertEquals(1, history.size)
            assertEquals(Platform.YOUTUBE, history.first().platform)
        } finally {
            db.close()
        }
    }

    @Test
    fun mainNavigation_switchesAcrossAllFourTabs() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("url_input_field").assertIsDisplayed()
        composeRule.onNodeWithTag("url_input_field").performTextInput("https://www.tiktok.com/@demo/video/123")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_downloads").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("downloads_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clear_cache_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("paste_url_button").assertIsDisplayed()
    }
}
