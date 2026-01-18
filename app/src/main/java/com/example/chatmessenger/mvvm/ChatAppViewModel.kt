package com.example.chatmessenger.mvvm

import android.util.Log
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatmessenger.MyApplication
import com.example.chatmessenger.SharedPrefs
import com.example.chatmessenger.Utils
import com.example.chatmessenger.modal.Messages
import com.example.chatmessenger.modal.RecentChats
import com.example.chatmessenger.modal.Users
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.*
import java.util.HashMap
import com.example.chatmessenger.EncryptionHelper

class ChatAppViewModel : ViewModel() {

    val message = MutableLiveData<String>()
    val firestore = FirebaseFirestore.getInstance()
    val name = MutableLiveData<String>()
    val imageUrl = MutableLiveData<String>()

    val usersRepo = UsersRepo()
    val messageRepo = MessageRepo()
    val chatlistRepo = ChatListRepo()

    init {
        getCurrentUser()
        getRecentUsers()
    }

    fun getUsers(): LiveData<List<Users>> {
        return usersRepo.getUsers()
    }

    // 🔥 دالة الإرسال (يتم استدعاؤها فقط من ChatFragment بعد التأكد أن الرسالة آمنة)
    fun sendMessage(sender: String, receiver: String, friendname: String, friendimage: String, messageContent: String) =
        viewModelScope.launch(Dispatchers.IO) {

            if (messageContent.isEmpty()) {
                return@launch
            }

            // 1. تشفير الرسالة قبل تخزينها في قاعدة البيانات
            // نستخدم try-catch لضمان عدم توقف التطبيق
            val encryptedMessage = try {
                EncryptionHelper.encrypt(messageContent)
            } catch (e: Exception) {
                Log.e("ChatAppViewModel", "Encryption Error: ${e.message}")
                messageContent // في حال الفشل نرسل النص كما هو
            }

            // طباعة للتأكد في اللوج
            Log.d("SEND_DEBUG", "Original: $messageContent")
            Log.d("SEND_DEBUG", "Encrypted: $encryptedMessage")

            withContext(Dispatchers.Main) {
                message.value = ""
            }

            // إرسال الرسالة المشفرة
            sendToFirebase(encryptedMessage, sender, receiver, friendname, friendimage)
        }

    private fun sendToFirebase(messageContent: String, sender: String, receiver: String, friendname: String, friendimage: String) {
        val context = MyApplication.instance.applicationContext
        val mysharedPrefs = SharedPrefs(context)
        val hashMap = HashMap<String, Any>()

        hashMap["sender"] = sender
        hashMap["receiver"] = receiver
        hashMap["message"] = messageContent // النص المشفر
        hashMap["time"] = Utils.getTime()
        hashMap["timestamp"] = System.currentTimeMillis()

        // قيم افتراضية للحالة والتحليل (لأننا تجاوزنا الفحص بنجاح)
        hashMap["status"] = "sent"
        hashMap["analysis_action"] = "allow"
        hashMap["analysis_label"] = "NORMAL"

        // تكوين معرف الغرفة (Room ID)
        val uniqueId = listOf(sender, receiver).sorted().joinToString(separator = "_")
        Log.d("SEND_DEBUG", "Room ID: $uniqueId")

        val safeFriendName = if (friendname.isNotEmpty()) friendname.split("\\s".toRegex())[0] else ""

        mysharedPrefs.setValue("friendid", receiver)
        mysharedPrefs.setValue("chatroomid", uniqueId)
        mysharedPrefs.setValue("friendname", safeFriendName)
        mysharedPrefs.setValue("friendimage", friendimage)

        // 1. تخزين الرسالة في كولكشن "Messages" (سجل المحادثات)
        firestore.collection("Messages").document(uniqueId).collection("chats")
            .document(System.currentTimeMillis().toString()).set(hashMap)
            .addOnSuccessListener {
                Log.d("SEND_DEBUG", "✅ Message stored in Firestore successfully")
            }
            .addOnFailureListener { e ->
                Log.e("SEND_DEBUG", "❌ Failed to send: ${e.message}")
            }

        // 2. تحديث "آخر محادثة" (Recent Chats) للطرفين
        val myName = name.value ?: mysharedPrefs.getValue("username") ?: "Unknown"
        val myImage = imageUrl.value ?: mysharedPrefs.getValue("myImage") ?: ""

        // أ) تحديث عندي (Sender)
        val myConversationData = HashMap<String, Any>()
        myConversationData["friendid"] = receiver
        myConversationData["time"] = Utils.getTime()
        myConversationData["sender"] = Utils.getUidLoggedIn()
        myConversationData["message"] = messageContent // يظهر آخر رسالة مشفرة
        myConversationData["friendsimage"] = friendimage
        myConversationData["name"] = friendname
        myConversationData["person"] = "you"
        firestore.collection("Conversation${Utils.getUidLoggedIn()}").document(receiver).set(myConversationData)

        // ب) تحديث عند المستقبل (Receiver)
        if (myName.isNotEmpty()) {
            val friendConversationData = HashMap<String, Any>()
            friendConversationData["friendid"] = Utils.getUidLoggedIn()
            friendConversationData["time"] = Utils.getTime()
            friendConversationData["sender"] = Utils.getUidLoggedIn()
            friendConversationData["message"] = messageContent
            friendConversationData["friendsimage"] = myImage
            friendConversationData["name"] = myName
            friendConversationData["person"] = myName
            firestore.collection("Conversation${receiver}").document(Utils.getUidLoggedIn()).set(friendConversationData)
        }
    }

    fun getMessages(friend: String): LiveData<List<Messages>> = messageRepo.getMessages(friend)

    fun getRecentUsers(): LiveData<List<RecentChats>> = chatlistRepo.getAllChatList()

    fun getCurrentUser() = viewModelScope.launch(Dispatchers.IO) {
        val context = MyApplication.instance.applicationContext
        firestore.collection("Users").document(Utils.getUidLoggedIn()).addSnapshotListener { value, _ ->
            if (value != null && value.exists()) {
                val users = value.toObject(Users::class.java)
                name.postValue(users?.username ?: "")
                imageUrl.postValue(users?.imageUrl ?: "")
                val mysharedPrefs = SharedPrefs(context)
                mysharedPrefs.setValue("username", users?.username ?: "")
                mysharedPrefs.setValue("myImage", users?.imageUrl ?: "")
            }
        }
    }

    fun updateProfile() = viewModelScope.launch(Dispatchers.IO) {
        val context = MyApplication.instance.applicationContext
        val safeName = name.value ?: ""
        val safeImage = imageUrl.value ?: ""
        val hashMapUser = HashMap<String, Any>()
        hashMapUser["username"] = safeName
        hashMapUser["imageUrl"] = safeImage
        firestore.collection("Users").document(Utils.getUidLoggedIn()).update(hashMapUser)
            .addOnCompleteListener {
                if (it.isSuccessful) {
                    val mysharedPrefs = SharedPrefs(context)
                    mysharedPrefs.setValue("username", safeName)
                    mysharedPrefs.setValue("myImage", safeImage)
                    CoroutineScope(Dispatchers.Main).launch { Toast.makeText(context, "Updated", Toast.LENGTH_SHORT).show() }
                }
            }
    }
}