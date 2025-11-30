package com.example.lab_week_08

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class NotificationService : Service() {
    //Create the notification builder
    private lateinit var notificationBuilder: NotificationCompat.Builder
    //Create a system handler
    private lateinit var serviceHandler: Handler

    //Bind function - return null for one-way communication
    override fun onBind(intent: Intent): IBinder? = null

    //Called when service is created
    override fun onCreate() {
        super.onCreate()

        //Create notification
        notificationBuilder = startForegroundService()

        //Create handler for different thread
        val handlerThread = HandlerThread("SecondThread").apply { start() }
        serviceHandler = Handler(handlerThread.looper)
    }

    //Create notification with all configurations
    private fun startForegroundService(): NotificationCompat.Builder {
        //Create pending intent
        val pendingIntent = getPendingIntent()

        //Create notification channel
        val channelId = createNotificationChannel()

        //Build notification
        val notificationBuilder = getNotificationBuilder(pendingIntent, channelId)

        //Start foreground service
        startForeground(NOTIFICATION_ID, notificationBuilder.build())
        return notificationBuilder
    }

    //Create pending intent for notification click
    private fun getPendingIntent(): PendingIntent {
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_IMMUTABLE else 0

        return PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), flag
        )
    }

    //Create notification channel
    private fun createNotificationChannel(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "001"
            val channelName = "001 Channel"
            val channelPriority = NotificationManager.IMPORTANCE_DEFAULT

            val channel = NotificationChannel(
                channelId,
                channelName,
                channelPriority
            )

            val service = ContextCompat.getSystemService(this, NotificationManager::class.java)
            service?.createNotificationChannel(channel)

            channelId
        } else { "" }

    //Build notification with contents
    private fun getNotificationBuilder(pendingIntent: PendingIntent, channelId: String) =
        NotificationCompat.Builder(this, channelId)
            .setContentTitle("Second worker process is done")
            .setContentText("Check it out!")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setTicker("Second worker process is done, check it out!")
            .setOngoing(true)

    //Called when service is started
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val returnValue = super.onStartCommand(intent, flags, startId)

        //Get channel ID from intent
        val id = intent?.getStringExtra(EXTRA_ID)
            ?: throw IllegalStateException("Channel ID must be provided")

        //Post notification task to handler
        serviceHandler.post {
            //Count down from 10 to 0
            countDownFromTenToZero(notificationBuilder)
            //Notify completion
            notifyCompletion(id)
            //Stop foreground service
            stopForeground(STOP_FOREGROUND_REMOVE)
            //Stop service
            stopSelf()
        }

        return returnValue
    }

    //Update notification with countdown
    private fun countDownFromTenToZero(notificationBuilder: NotificationCompat.Builder) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        //Count down from 10 to 0
        for (i in 10 downTo 0) {
            Thread.sleep(1000L)
            //Update notification content
            notificationBuilder.setContentText("$i seconds until last warning")
                .setSilent(true)
            //Notify update
            notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
        }
    }

    //Update LiveData with completion
    private fun notifyCompletion(id: String) {
        Handler(Looper.getMainLooper()).post {
            mutableID.value = id
        }
    }

    companion object {
        const val NOTIFICATION_ID = 0xCA7
        const val EXTRA_ID = "Id"

        //LiveData for tracking completion
        private val mutableID = MutableLiveData<String>()
        val trackingCompletion: LiveData<String> = mutableID
    }
}