package com.example.chatmessenger.mvvm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.chatmessenger.Utils
import com.example.chatmessenger.modal.RecentChats
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
class ChatListRepo {
    val firestore = FirebaseFirestore.getInstance()
    fun getAllChatList(): LiveData<List<RecentChats>> {
        val mainChatList = MutableLiveData<List<RecentChats>>()
        firestore.collection("Conversation${Utils.getUidLoggedIn()}")
            .orderBy("time", Query.Direction.DESCENDING) // ترتيب حسب الأحدث (تنازلي)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val list = mutableListOf<RecentChats>()
                value?.forEach { document ->
                    val recentModel = document.toObject(RecentChats::class.java)
                    if (recentModel.sender != null) {
                        list.add(recentModel)
                    }
                }
                mainChatList.value = list
            }
        return mainChatList
    }
}