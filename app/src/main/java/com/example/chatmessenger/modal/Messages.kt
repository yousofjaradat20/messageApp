package com.example.chatmessenger.modal

data class Messages(
    var sender: String? = null,
    var receiver: String? = null,
    var message: String? = null,
    var time: String? = null,
    var imageUrl: String? = null,
    var messageId: String? = null,

    // هذا الحقل هو المسؤول عن تلوين الرسالة بالأحمر عند الحظر
    var status: String? = "sent"
) {
    // خاصية مساعدة لتوليد آيدي فريد (اختياري)
    val id : String get() = "$sender-$receiver-$message-$time"
}