package com.example.fragmentlogin

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.provider.Settings
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.app.NotificationCompat
import androidx.fragment.app.Fragment
import androidx.work.*
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.*
import java.io.File
import java.util.concurrent.TimeUnit

// --- Fragments ---

class LoginFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            padding(16)
        }

        fun showSuccessView(username: String) {
            root.removeAllViews()
            root.addView(TextView(context).apply {
                text = "$username!"
                textSize = 28f
                setTextColor(Color.BLACK)
                setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
            })
            root.addView(TextView(context).apply {
                text = "Login Successful!"
                textSize = 20f
                setTextColor(Color.GRAY)
                gravity = Gravity.CENTER
                setPadding(0, 10.dpToPx(), 0, 20.dpToPx())
            })
            root.addView(MaterialButton(context).apply {
                text = "OK"
                setOnClickListener {
                    (activity as? MainActivity)?.navigateToDashboard()
                }
            }, LinearLayout.LayoutParams(-2, -2))
        }

        fun showLoginForm() {
            root.removeAllViews()
            val etUsername = EditText(context).apply { hint = "Username" }
            val etPassword = EditText(context).apply {
                hint = "Password"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            val btnLogin = MaterialButton(context).apply { text = "Login" }
            root.addView(etUsername, LinearLayout.LayoutParams(-1, -2))
            root.addView(etPassword, LinearLayout.LayoutParams(-1, -2))
            root.addView(btnLogin, LinearLayout.LayoutParams(-2, -2))

            btnLogin.setOnClickListener {
                val user = etUsername.text.toString()
                if (user == "malli" && etPassword.text.toString() == "123") {
                    showSuccessView(user)
                } else Toast.makeText(context, "Invalid Credentials", Toast.LENGTH_SHORT).show()
            }
        }

        showLoginForm()
        return root
    }
}

class DashboardFragment : Fragment() {
    private lateinit var tvBatteryLevel: TextView
    private lateinit var tvChargingStatus: TextView
    private val airplaneModeReceiver = AirplaneModeReceiver()
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { updateBatteryStatus(intent) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        val scroll = ScrollView(context)
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            padding(16)
            tvBatteryLevel = TextView(context).apply { text = "Battery Level: --%" }
            tvChargingStatus = TextView(context).apply { text = "Charging: --" }
            addView(tvBatteryLevel)
            addView(tvChargingStatus)
            fun addButton(label: String, onClick: () -> Unit) {
                addView(MaterialButton(context).apply {
                    text = label
                    setOnClickListener { onClick() }
                }, LinearLayout.LayoutParams(-1, -2))
            }
            addButton("Battery Info") { showBatteryInfoDialog() }
            addButton("Start Background Worker") {
                val workRequest = OneTimeWorkRequestBuilder<MyWorker>().build()
                WorkManager.getInstance(requireContext()).enqueue(workRequest)
            }
            addButton("PDF Downloader (Periodic)") {
                val pdfWork = PeriodicWorkRequestBuilder<PdfDownloaderWorker>(15, TimeUnit.MINUTES).build()
                WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork("PdfDownload", ExistingPeriodicWorkPolicy.KEEP, pdfWork)
                Toast.makeText(context, "PDF Periodic Work Enqueued", Toast.LENGTH_SHORT).show()
            }
            addButton("Start Player") { showMediaPlayerDialog() }
            addButton("Stop Player") { context.stopService(Intent(context, MusicPlayerService::class.java)) }
            addButton("View Contacts") { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("content://contacts/people/"))) }
            addButton("Open Browser") { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))) }
            addButton("Open Dialer") { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:8555945338"))) }
            addButton("Camera") {
                try {
                    val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Camera not found", Toast.LENGTH_SHORT).show()
                }
            }
            addButton("Video") {
                try {
                    val intent = Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Video camera not found", Toast.LENGTH_SHORT).show()
                }
            }
            addButton("Start Service") { requireContext().startService(Intent(requireContext(), CounterService::class.java)) }
            addButton("Stop Service") { requireContext().stopService(Intent(requireContext(), CounterService::class.java)) }
            addButton("Go to Fragment Lab") { (activity as? MainActivity)?.navigateToLab() }
        }
        scroll.addView(layout)
        return scroll
    }

    private fun updateBatteryStatus(intent: Intent?) {
        val status: Intent? = intent ?: requireContext().registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        status?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (scale > 0) (level * 100 / scale.toFloat()).toInt() else 0
            val charging = it.getIntExtra(BatteryManager.EXTRA_STATUS, -1).let { s -> s == 2 || s == 5 }
            tvBatteryLevel.text = "Battery Level: $pct%"
            tvChargingStatus.text = "Charging: $charging"
        }
    }

    private fun showMediaPlayerDialog() {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            padding(24)
            addView(TextView(context).apply { text = "🎶 Now Playing: Default Ringtone"; textSize = 16f })
            addView(TextView(context).apply { text = "Looping: Enabled"; textSize = 14f })
            addView(TextView(context).apply { text = "Status: Active"; textSize = 14f })
        }
        AlertDialog.Builder(context).setTitle("Small Media Player").setView(layout)
            .setPositiveButton("Minimize") { d, _ -> d.dismiss() }
            .setNegativeButton("Stop Music") { _, _ ->
                context.stopService(Intent(context, MusicPlayerService::class.java))
            }.show()
        context.startService(Intent(context, MusicPlayerService::class.java))
    }

    private fun showBatteryInfoDialog() {
        val context = requireContext()
        val it = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            padding(24)
            it?.let {
                val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val pct = if (scale > 0) (level * 100 / scale.toFloat()).toInt() else 0
                val health = when(it.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) { 2 -> "Good"; 3 -> "Overheat"; else -> "Unknown" }
                val voltage = it.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
                val temp = it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) / 10.0
                val tech = it.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"
                val plugged = if (it.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) == 0) "Battery" else "Plugged"

                fun addInfo(label: String, value: String) {
                    addView(TextView(context).apply { text = "$label: $value"; textSize = 16f; setPadding(0, 4.dpToPx(), 0, 4.dpToPx()) })
                }
                addInfo("Level", "$pct%")
                addInfo("Health", health)
                addInfo("Voltage", "${voltage}mV")
                addInfo("Temperature", "$temp°C")
                addInfo("Technology", tech)
                addInfo("Power Source", plugged)
            }
        }
        AlertDialog.Builder(context).setTitle("Battery Information").setView(layout)
            .setPositiveButton("Close") { d, _ -> d.dismiss() }.show()
    }

    override fun onResume() {
        super.onResume()
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Context.RECEIVER_EXPORTED else 0
        requireContext().registerReceiver(airplaneModeReceiver, IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED), flags)
        requireContext().registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), flags)
        updateBatteryStatus(null)
    }

    override fun onPause() {
        super.onPause()
        requireContext().unregisterReceiver(airplaneModeReceiver)
        requireContext().unregisterReceiver(batteryReceiver)
    }
}

class FragmentLab : Fragment() {
    private var count = 0
    private val list = mutableListOf<String>()
    private lateinit var adapter: ArrayAdapter<String>
    private val containerId = View.generateViewId()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            padding(16)
            val top = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val btn = MaterialButton(context).apply { text = "Add Fragment" }
                val spinner = Spinner(context)
                adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, list)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = adapter
                btn.setOnClickListener {
                    count++
                    list.add("$count")
                    adapter.notifyDataSetChanged()
                    childFragmentManager.beginTransaction().replace(containerId, NestedFragment.newInstance(count)).commit()
                    spinner.setSelection(list.size - 1)
                }
                spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                        childFragmentManager.beginTransaction().replace(containerId, NestedFragment.newInstance(pos + 1)).commit()
                    }
                    override fun onNothingSelected(p0: AdapterView<*>?) {}
                }
                addView(btn)
                addView(spinner)
            }
            val frame = FrameLayout(context).apply { id = containerId; setBackgroundColor(Color.WHITE) }
            val btnBack = MaterialButton(context).apply { text = "Back to Dashboard"; setOnClickListener { (activity as? MainActivity)?.navigateToDashboard() } }
            addView(top, LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = 16.dpToPx() })
            addView(frame, LinearLayout.LayoutParams(200.dpToPx(), 200.dpToPx()).apply { bottomMargin = 16.dpToPx() })
            addView(btnBack)
        }
    }
}

class NestedFragment : Fragment() {
    companion object { fun newInstance(c: Int) = NestedFragment().apply { arguments = Bundle().apply { putInt("c", c) } } }
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return FrameLayout(requireContext()).apply {
            setBackgroundColor(Color.LTGRAY)
            addView(TextView(context).apply { text = "Fragment ${arguments?.getInt("c") ?: 0}"; textSize = 20f; gravity = Gravity.CENTER }, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        }
    }
}

// --- Helpers & Others ---

fun View.padding(dp: Int) { val px = (dp * resources.displayMetrics.density).toInt(); setPadding(px, px, px, px) }
fun Int.dpToPx(): Int = (this * android.content.res.Resources.getSystem().displayMetrics.density).toInt()

class AirplaneModeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_AIRPLANE_MODE_CHANGED) {
            Toast.makeText(context, "Airplane Mode: ${intent.getBooleanExtra("state", false)}", Toast.LENGTH_SHORT).show()
        }
    }
}

class CounterService : Service() {
    private var job = Job()
    private val scope = CoroutineScope(Dispatchers.Default + job)
    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        scope.launch { var c = 0; while (isActive) { Log.d("CounterService", "Counter: ${c++}"); delay(1000) } }
        return START_STICKY
    }
    override fun onDestroy() { super.onDestroy(); job.cancel() }
    override fun onBind(i: Intent?): IBinder? = null
}

class MusicPlayerService : Service() {
    private var player: MediaPlayer? = null
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chan = NotificationChannel("music", "Music", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(chan)
        }
        val notif = NotificationCompat.Builder(this, "music")
            .setContentTitle("Small Media Player")
            .setContentText("Playing: Default Ringtone")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(1, notif)
        }
        player = MediaPlayer.create(this, Settings.System.DEFAULT_RINGTONE_URI)?.apply { isLooping = true; start() }
    }
    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int = START_STICKY
    override fun onDestroy() { player?.stop(); player?.release(); super.onDestroy() }
    override fun onBind(i: Intent?): IBinder? = null
}

class MyWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result { Log.d("MyWorker", "Work Start"); Thread.sleep(3000); Log.d("MyWorker", "Work End"); return Result.success() }
}

class PdfDownloaderWorker(val context: Context, p: WorkerParameters) : Worker(context, p) {
    override fun doWork(): Result {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse("https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf"))
            .setTitle("Sample PDF").setDescription("Downloading...").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "sample.pdf")
        dm.enqueue(request)
        return Result.success()
    }
}
