package com.smartnote.app

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.app.NotificationManagerCompat
import java.time.*
import java.time.format.DateTimeFormatter

object NoteAlarm {
    private const val CHANNEL = "note_alarm_v1"
    val format: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm • dd/MM/yyyy")
    fun prefs(c: Context) = c.getSharedPreferences("note_alarms",Context.MODE_PRIVATE)
    fun time(c: Context,id: Long) = prefs(c).getLong(id.toString(),0)
    private fun operation(c: Context,id: Long) = PendingIntent.getForegroundService(c,0,
        Intent(c, RingService::class.java).setData(Uri.parse("safenote://alarm/$id")),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun exact(c: Context) = Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    fun channel(c: Context): Boolean {
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,"Báo thức ghi chú",NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null,null)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        })
        return NotificationManagerCompat.from(c).areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL).importance != NotificationManager.IMPORTANCE_NONE
    }
    fun schedule(c: Context,id: Long,at: Long): Boolean {
        if (at <= System.currentTimeMillis() || !exact(c) || !channel(c)) return false
        return try {
            val show = PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
            c.getSystemService(AlarmManager::class.java).setAlarmClock(AlarmManager.AlarmClockInfo(at,show),operation(c,id))
            prefs(c).edit().putLong(id.toString(),at).apply()
            true
        } catch (_: SecurityException) { false }
    }
    fun cancel(c: Context,id: Long) {
        if (time(c,id)==0L) return
        c.getSystemService(AlarmManager::class.java).cancel(operation(c,id))
        prefs(c).edit().remove(id.toString()).apply()
    }
    fun clear(c: Context) = prefs(c).all.keys.forEach { cancel(c,it.toLong()) }

    fun notification(c: Context,id: Long): Notification {
        fun button(label: String,action: String): Notification.Action {
            val i = Intent(c,RingService::class.java).setAction(action).setData(Uri.parse("safenote://alarm/$id"))
            return Notification.Action.Builder(null,label,PendingIntent.getService(c,0,i,PendingIntent.FLAG_IMMUTABLE)).build()
        }
        return Notification.Builder(c,CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("SafeNote • Đến giờ hẹn")
            .setContentText("Mở SafeNote để xem ghi chú của bạn.")
            .setContentIntent(PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE))
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .addAction(button("Tắt","stop")).addAction(button("Báo lại 5 phút","later")).build()
    }
}

class AlarmRestore : BroadcastReceiver() {
    override fun onReceive(context: Context,intent: Intent) {
        if (intent.action !in listOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,
                "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")) return
        for ((key,value) in NoteAlarm.prefs(context).all) {
            if (value is Long && value > System.currentTimeMillis()) NoteAlarm.schedule(context,key.toLong(),value)
            else NoteAlarm.cancel(context,key.toLong())
        }
    }
}

class RingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var current = -1L
    private val vibrator by lazy { getSystemService(Vibrator::class.java) }
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?,flags: Int,startId: Int): Int {
        val id = intent?.data?.lastPathSegment?.toLongOrNull() ?: return START_NOT_STICKY
        if (intent.action != null) {
            if (current == id) {
                if (intent.action=="later" && !NoteAlarm.schedule(this,id,System.currentTimeMillis()+300000))
                    Toast.makeText(this,"Không thể báo lại. Kiểm tra quyền báo thức.",Toast.LENGTH_LONG).show()
                stopSelf()
            } else if (current < 0) stopSelf()
            return START_NOT_STICKY
        }
        val due = NoteAlarm.time(this,id)
        if (due == 0L || due > System.currentTimeMillis()+2000) {
            if (current < 0) stopSelf()
            return START_NOT_STICKY
        }
        current = id
        NoteAlarm.channel(this)
        startForeground(705,NoteAlarm.notification(this,id))
        NoteAlarm.prefs(this).edit().remove(id.toString()).apply()
        player?.release()
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        player = MediaPlayer().apply {
            runCatching {
                setAudioAttributes(attrs)
                setWakeMode(this@RingService,PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(this@RingService, Settings.System.DEFAULT_ALARM_ALERT_URI)
                isLooping = true
                prepare()
                start()
            }.onFailure { android.util.Log.w("NoteAlarm","Alarm tone unavailable",it) }
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0,500,700),0),attrs)
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stopSelf() },120000)
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        vibrator?.cancel()
        player?.release()
        super.onDestroy()
    }
}

@Composable
fun AlarmPrompt(activity: MainActivity) {
    val pending = activity.pendingReminder.value ?: return
    val (id,at) = pending
    var error by rememberSaveable(id,at) { mutableStateOf("") }
    fun finish() {
        if (NoteAlarm.schedule(activity,id,at)) {
            activity.pendingReminder.value = null
            Toast.makeText(activity,"Đã đặt báo thức",Toast.LENGTH_SHORT).show()
        } else error = "Chưa đặt được. Kiểm tra thời gian và quyền báo thức, thông báo."
    }
    val exact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { finish() }
    fun askExact() {
        if (!NoteAlarm.channel(activity)) {
            error = "Hãy bật thông báo SafeNote trong Cài đặt và thử lại."
        } else if (NoteAlarm.exact(activity)) finish()
        else runCatching {
            exact.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+activity.packageName)))
        }.onFailure { error = "Bật quyền Báo thức và lời nhắc trong Cài đặt." }
    }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) askExact() else error = "Chưa được cấp quyền thông báo."
    }
    fun dismiss() { activity.pendingReminder.value = null }
    AlertDialog(onDismissRequest = ::dismiss, title = { Text("Đặt báo thức cho ghi chú?") },
        text = { Text(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(NoteAlarm.format) +
            "\nGhi chú đã lưu. Chuông sẽ reo đúng giờ này theo âm lượng báo thức của máy.\n$error") },
        dismissButton = { TextButton(onClick = ::dismiss) { Text("Bỏ qua") } },
        confirmButton = { Button(onClick = {
            if (Build.VERSION.SDK_INT >= 33 && !NotificationManagerCompat.from(activity).areNotificationsEnabled())
                notify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            else askExact()
        }) { Text("Đặt báo thức") } })
}
