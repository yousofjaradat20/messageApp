package com.example.chatmessenger

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    // هذه الدالة تعمل تلقائياً لما يوصل إشعار جديد
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        // التحقق مما إذا كان الإشعار يحتوي على رسالة
        remoteMessage.notification?.let {
            sendNotification(it.title ?: "رسالة جديدة", it.body ?: "")
        }

        // أو إذا كانت البيانات مرسلة كـ Data Payload (وهذا الأفضل للتحكم الكامل)
        if (remoteMessage.data.isNotEmpty()) {
            val title = remoteMessage.data["title"] ?: "تطبيق المحادثة"
            val message = remoteMessage.data["message"] ?: "لديك رسالة جديدة"
            sendNotification(title, message)
        }
    }

    // هذه الدالة لتحديث التوكن (Token) الخاص بالجهاز في حال تغير
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // هنا المفروض تبعث التوكن الجديد للسيرفر تبعك (Python) عشان يخزنه
        // sendRegistrationToServer(token)
        println("New Device Token: $token")
    }

    // دالة بناء وعرض الإشعار (مثل الواتس اب)
    private fun sendNotification(title: String, messageBody: String) {
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = "MyChatChannelID"
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher) // ⚠️ تأكد من وجود أيقونة مناسبة
            .setContentTitle(title)
            .setContentText(messageBody)
            .setAutoCancel(true) // يختفي الإشعار عند الضغط عليه
            .setSound(defaultSoundUri)
            .setContentIntent(pendingIntent)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // للأندرويد 8 (Oreo) وما فوق، لازم ننشئ قناة للإشعارات
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Chat Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        notificationManager.notify(0, notificationBuilder.build())
    }
}