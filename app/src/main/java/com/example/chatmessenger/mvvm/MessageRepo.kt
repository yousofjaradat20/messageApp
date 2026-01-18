package com.example.chatmessenger.mvvm

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.chatmessenger.Utils
import com.example.chatmessenger.modal.Messages
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query


class MessageRepo {
    val firestore = FirebaseFirestore.getInstance()
    fun getMessages(friendid: String): LiveData<List<Messages>> {
        val messages = MutableLiveData<List<Messages>>()
        val uniqueId = listOf(Utils.getUidLoggedIn(), friendid).sorted().joinToString(separator = "_")
        Log.e("REPO_DEBUG", "Searching in Room ID: $uniqueId")
        firestore.collection("Messages").document(uniqueId).collection("chats")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e("REPO_DEBUG", "Error: ${exception.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val messagesList = mutableListOf<Messages>()
                    snapshot.documents.forEach { document ->
                        try {
                            val messageModel = document.toObject(Messages::class.java)
                            if (messageModel != null) {
                                messagesList.add(messageModel)
                                if (messageModel.receiver == Utils.getUidLoggedIn() && messageModel.status != "seen") {
                                    val updateHash = HashMap<String, Any>()
                                    updateHash["status"] = "seen"
                                    firestore.collection("Messages")
                                        .document(uniqueId)
                                        .collection("chats")
                                        .document(document.id) // نستخدم ID الوثيقة لتحديثها
                                        .update(updateHash)
                                        .addOnSuccessListener {
                                            Log.e("REPO_DEBUG", "Status updated to SEEN for message: ${messageModel.message}")
                                        }
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("REPO_DEBUG", "Convert Error: ${e.message}")
                        }
                    }
                    messages.value = messagesList
                } else {
                    Log.e("REPO_DEBUG", "Snapshot is NULL")
                }
            }
        return messages
    }
}