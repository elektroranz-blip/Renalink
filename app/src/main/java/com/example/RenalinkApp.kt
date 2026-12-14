package com.example

import android.app.Application
import com.example.data.database.RenalinkDatabase
import com.example.data.remote.YouTubeDataApi
import com.example.downloader.DownloadNotificationHelper
import com.example.downloader.DownloadOrchestrator
import com.example.downloader.MediaStorageManager
import com.example.platform.PlatformAnalyzerRegistry
import com.example.platform.direct.DirectMediaAnalyzer
import com.example.platform.instagram.InstagramAnalyzer
import com.example.platform.terabox.TeraboxAnalyzer
import com.example.platform.tiktok.TikTokAnalyzer
import com.example.platform.twitter.TwitterAnalyzer
import com.example.platform.youtube.YouTubeAnalyzer
import com.example.settings.SettingsRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class RenalinkApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.ensureChannel()
    }

    class AppContainer(app: Application) {
        val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val okHttpClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                        }
                    )
                }
            }
            .build()

        private val youTubeRetrofit: Retrofit = Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        val youTubeDataApi: YouTubeDataApi = youTubeRetrofit.create(YouTubeDataApi::class.java)

        val database: RenalinkDatabase = RenalinkDatabase.getInstance(app)
        val settingsRepository: SettingsRepository = SettingsRepository(app)
        val storageManager: MediaStorageManager = MediaStorageManager(app)
        val notificationHelper: DownloadNotificationHelper = DownloadNotificationHelper(app)

        private val directMediaAnalyzer = DirectMediaAnalyzer(okHttpClient)

        val analyzerRegistry: PlatformAnalyzerRegistry = PlatformAnalyzerRegistry(
            youTubeAnalyzer = YouTubeAnalyzer(youTubeDataApi, okHttpClient, moshi),
            tikTokAnalyzer = TikTokAnalyzer(okHttpClient, moshi, directMediaAnalyzer),
            instagramAnalyzer = InstagramAnalyzer(okHttpClient, directMediaAnalyzer),
            twitterAnalyzer = TwitterAnalyzer(okHttpClient, moshi, directMediaAnalyzer),
            teraboxAnalyzer = TeraboxAnalyzer(okHttpClient, directMediaAnalyzer),
            directMediaAnalyzer = directMediaAnalyzer
        )

        val downloadOrchestrator: DownloadOrchestrator = DownloadOrchestrator(
            context = app,
            downloadDao = database.downloadDao(),
            historyDao = database.historyDao(),
            moshi = moshi
        )
    }
}
