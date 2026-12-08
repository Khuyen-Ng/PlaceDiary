package com.placediary

import android.app.Application
import com.placediary.data.NetworkMonitor
import com.placediary.data.PhotoStorage
import com.placediary.data.SessionStore
import com.placediary.data.local.AppDatabase
import com.placediary.data.notify.SystemNotifier
import com.placediary.data.place.LocationProvider
import com.placediary.data.place.PlaceSearchRepository
import com.placediary.data.remote.RemoteDataSource
import com.placediary.data.remote.SupabaseProvider
import com.placediary.data.repository.AuthRepository
import com.placediary.data.repository.AuthState
import com.placediary.data.repository.DiaryRepository
import com.placediary.data.repository.GroupRepository
import com.placediary.data.repository.NotificationRepository
import com.placediary.data.repository.ProfileRepository
import com.placediary.data.sync.SyncManager
import com.placediary.data.sync.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration

class PlaceDiaryApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.systemNotifier.createChannel()
        // osmdroid: dùng thư mục cache của app, không cần quyền ghi bộ nhớ ngoài
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = cacheDir.resolve("osmdroid")
            osmdroidTileCache = cacheDir.resolve("osmdroid/tiles")
        }
    }
}

/** Nơi khởi tạo và chia sẻ các thành phần dùng chung của app (đủ gọn nên không cần thư viện DI). */
class AppContainer(app: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = AppDatabase.create(app)
    private val supabase = SupabaseProvider()
    private val remote = RemoteDataSource(supabase)

    val sessionStore = SessionStore(app)
    val photoStorage = PhotoStorage(app)
    val networkMonitor = NetworkMonitor(app, appScope)
    val syncScheduler = SyncScheduler(app)
    val locationProvider = LocationProvider(app)
    val placeSearch = PlaceSearchRepository()
    val systemNotifier = SystemNotifier(app)

    val syncManager = SyncManager(database, remote, photoStorage, sessionStore, supabase)
    val authRepository = AuthRepository(supabase, remote, sessionStore, database, photoStorage)
    val diaryRepository = DiaryRepository(database, photoStorage, syncScheduler)
    val groupRepository = GroupRepository(database, remote, syncManager, sessionStore, photoStorage)
    val notificationRepository = NotificationRepository(database, remote)
    val profileRepository = ProfileRepository(database, remote, sessionStore, photoStorage)

    init {
        appScope.launch {
            authRepository.validateSession()
            // Mỗi khi đăng nhập (hoặc mở app khi đã đăng nhập) xếp lịch đồng bộ; WorkManager chờ có mạng.
            authRepository.state.distinctUntilChanged().collect { state ->
                if (state is AuthState.SignedIn) {
                    syncScheduler.schedule()
                    syncScheduler.schedulePeriodicNotifications()
                }
            }
        }
    }
}
