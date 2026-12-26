package info.bkrs.lookup

import android.Manifest
import android.app.NotificationManager
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import java.io.File

class MainActivity : ComponentActivity() {
    private val model by viewModels<LookupModel>()
    private var enabled by mutableStateOf(false)
    private var blocked by mutableStateOf(false)
    private var pendingPhoto: File? = null
    private val permission = registerForActivityResult(RequestPermission()) { refresh() }
    private val gallery = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.recognize(uri)
    }
    private val camera = registerForActivityResult(TakePicture()) { success ->
        val file = pendingPhoto
        pendingPhoto = null
        if (success && file != null) model.recognize(Uri.fromFile(file), file)
        else file?.delete()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val state = savedInstanceState
        super.onCreate(state)
        enableEdgeToEdge()
        pendingPhoto = state?.getString("photo")?.let { File(it) }
        setContent {
            LookupScreen(model, ::takePhoto, {
                gallery.launch(androidx.activity.result.PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            }, enabled, blocked, { value ->
                ShortcutNotification.setEnabled(this, value)
                refresh()
                if (value) requestNotifications()
            }, {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            })
        }
        if (state == null) {
            handle(intent)
            if (intent.action == Intent.ACTION_MAIN && ShortcutNotification.enabled(this) &&
                !getSharedPreferences("settings", 0).getBoolean("asked", false)) requestNotifications()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val state = outState
        state.putString("photo", pendingPhoto?.path)
        super.onSaveInstanceState(state)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        ShortcutNotification.refresh(this)
        enabled = ShortcutNotification.enabled(this)
        val manager = getSystemService(NotificationManager::class.java)
        blocked = !manager.areNotificationsEnabled() ||
            manager.getNotificationChannel(ShortcutNotification.CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            getSharedPreferences("settings", 0).edit().putBoolean("asked", true).apply()
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        when (intent.action) {
            CAMERA -> takePhoto()
            SEARCH -> {
                model.reset()
                model.focus++
            }
            Intent.ACTION_SEND, Intent.ACTION_PROCESS_TEXT -> {
                if (intent.type?.startsWith("image/") == true) {
                    val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    if (uri?.scheme == "content") model.recognize(uri)
                    else model.message = "Не удалось открыть фото"
                } else {
                    val key = if (intent.action == Intent.ACTION_SEND) Intent.EXTRA_TEXT else Intent.EXTRA_PROCESS_TEXT
                    model.reset(intent.getCharSequenceExtra(key)?.toString().orEmpty())
                    model.submit()
                }
            }
        }
    }

    private fun takePhoto() {
        try {
            val dir = File(cacheDir, "camera").apply { mkdirs() }
            val file = File.createTempFile("photo", ".jpg", dir)
            pendingPhoto = file
            camera.launch(FileProvider.getUriForFile(this, "$packageName.photos", file))
        } catch (_: Exception) {
            pendingPhoto?.delete()
            pendingPhoto = null
            model.message = "Не удалось открыть камеру. Выберите фото из галереи."
        }
    }
}
