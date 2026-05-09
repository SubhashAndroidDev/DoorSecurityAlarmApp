package com.subhash.doorsecurityalarmapp

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null

    private lateinit var mediaPlayer: MediaPlayer
    private lateinit var vibrator: Vibrator

    private var detectedState by mutableStateOf("Waiting for movement...")

    private val CHANNEL_ID = "door_alarm_channel"
    private var accelerometer: Sensor? = null
    private var appStartedTime = 0L
    private var isReadyForDetection = false
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        appStartedTime = System.currentTimeMillis()
        createNotificationChannel()

        requestNotificationPermission()

        sensorManager =
            getSystemService(Context.SENSOR_SERVICE) as SensorManager

        proximitySensor =
            sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        mediaPlayer = MediaPlayer.create(this, R.raw.door_well)

        vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator

        Log.d("DOOR_ALARM", "Application Started")
        accelerometer =
            sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER
            )
        setContent {

            MaterialTheme {

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {

                    AlarmUI(detectedState)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()

//        proximitySensor?.also { sensor ->
//
//            sensorManager.registerListener(
//                this,
//                sensor,
//                SensorManager.SENSOR_DELAY_FASTEST
//            )
//
//            Log.d("DOOR_ALARM", "Sensor Listener Registered")
//        }
        proximitySensor?.also {

            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_FASTEST
            )
            Log.d("DOOR_ALARM", "Sensor Listener Registered")
        }

        accelerometer?.also {

            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME

            )
            Log.d("DOOR_ALARM", "Sensor Listener acclermeter")
        }
    }

    override fun onPause() {
        super.onPause()

        sensorManager.unregisterListener(this)

        Log.d("DOOR_ALARM", "Sensor Listener Unregistered")
    }

//    override fun onSensorChanged(event: SensorEvent?) {
//
//        val distance = event?.values?.get(0)
//
//        Log.d("DOOR_ALARM", "Distance = $distance")
//
//        if (distance == null) return
//
//        /*
//            Most phones:
//            0.0 = Near
//            5.0 = Far
//        */
//
//        if (distance == 0.0f) {
//
//            detectedState = "⚠️ Intruder Detected"
//
//            Log.d("DOOR_ALARM", "INTRUDER DETECTED")
//
//            startAlarm()
//
//            showNotification()
//
//        } else {
//
//            detectedState = "Monitoring Door..."
//        }
//    }
override fun onSensorChanged(event: SensorEvent?) {

    val currentTime = System.currentTimeMillis()

    // Ignore startup events
    if (!isReadyForDetection) {

        if (currentTime - appStartedTime > 5000) {

            isReadyForDetection = true

            Log.d(
                "DOOR_ALARM",
                "Detection Activated"
            )

        } else {

            return
        }
    }

    when (event?.sensor?.type) {

        Sensor.TYPE_PROXIMITY -> {

            val distance = event.values[0]

            Log.d(
                "DOOR_ALARM",
                "Distance = $distance"
            )

            if (distance == 0.0f) {

                Log.d(
                    "DOOR_ALARM",
                    "INTRUDER DETECTED"
                )

                startAlarm()
            }
        }
    }
}
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {

        Log.d("DOOR_ALARM", "Accuracy Changed = $accuracy")
    }

    private fun startAlarm() {

        try {

            if (!mediaPlayer.isPlaying) {

                mediaPlayer.start()

                Log.d("DOOR_ALARM", "Alarm Started")
            }

            vibrator.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 500, 500),
                    0
                )
            )

        } catch (e: Exception) {

            Log.e("DOOR_ALARM", "Alarm Error: ${e.message}")
        }
    }
    private fun showNotification() {

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Door Alert")
            .setContentText("Someone passed near the door!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        val manager =
            getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager

        manager.notify(1, builder.build())
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Door Alarm Channel",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {

                permissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->

            Log.d("DOOR_ALARM", "Notification Permission = $isGranted")
        }
}

@Composable
fun AlarmUI(status: String) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "Door Security Alarm",
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = status,
                fontSize = 22.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Monitoring Automatically...",
                fontSize = 18.sp
            )
        }
    }
}

//import android.content.Context
//import android.hardware.Sensor
//import android.hardware.SensorEvent
//import android.hardware.SensorEventListener
//import android.hardware.SensorManager
//import android.media.MediaPlayer
//import android.os.Bundle
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.activity.enableEdgeToEdge
//import androidx.compose.foundation.layout.Arrangement
//import androidx.compose.foundation.layout.Column
//import androidx.compose.foundation.layout.Spacer
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.layout.padding
//import androidx.compose.material3.Button
//import androidx.compose.material3.Scaffold
//import androidx.compose.material3.Text
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.tooling.preview.Preview
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import com.subhash.doorsecurityalarmapp.ui.theme.DoorSecurityAlarmAppTheme

//class MainActivity : ComponentActivity(),SensorEventListener  {
//    private lateinit var sensorManager: SensorManager
//    private var proximitySensor: Sensor? = null
//    private lateinit var mediaPlayer: MediaPlayer
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
//
//        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
//
//        mediaPlayer = MediaPlayer.create(this, R.raw.door_well)
//        enableEdgeToEdge()
//        setContent {
//            AlarmScreen()
//
//        }
//    }
//
//    override fun onResume() {
//        super.onResume()
//        proximitySensor?.also { sensor ->
//            sensorManager.registerListener(
//                this,
//                sensor,
//                SensorManager.SENSOR_DELAY_NORMAL
//            )
//        }
//    }
//
//    override fun onPause() {
//        super.onPause()
//        sensorManager.unregisterListener(this)
//
//    }
//
//    override fun onSensorChanged(event: SensorEvent?) {
//        val distance = event?.values?.get(0)
//
//        if (distance != null && distance < 5) {
//            startAlarm()
//        }
//    }
//
//    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
//    private fun startAlarm() {
//        if (!mediaPlayer.isPlaying) {
//            mediaPlayer.start()
//        }
//    }
//    @Composable
//    fun AlarmScreen() {
//
//        Column(
//            modifier = Modifier
//                .fillMaxSize()
//                .padding(20.dp),
//            verticalArrangement = Arrangement.Center
//        ) {
//
//            Text(
//                text = "Door Alarm Active",
//                fontSize = 24.sp
//            )
//
//            Spacer(modifier = Modifier.height(20.dp))
//
//            Button(onClick = {
//                // Stop alarm
//            }) {
//                Text("Stop Alarm")
//            }
//        }
//    }
//}


