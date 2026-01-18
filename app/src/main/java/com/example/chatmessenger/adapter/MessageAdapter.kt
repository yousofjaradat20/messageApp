package com.example.chatmessenger.adapter

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.chatmessenger.EncryptionHelper
import com.example.chatmessenger.R
import com.example.chatmessenger.Utils
import com.example.chatmessenger.modal.Messages

class MessageAdapter : RecyclerView.Adapter<MessageAdapter.MyViewHolder>() {

    private var messageList = listOf<Messages>()
    private val MESSAGE_RIGHT = 0 // رسالتي
    private val MESSAGE_LEFT = 1  // رسالة المستقبل

    @SuppressLint("NotifyDataSetChanged")
    fun setList(list: List<Messages>) {
        this.messageList = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        return if (viewType == MESSAGE_RIGHT) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.chatitemright, parent, false)
            MyViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.chatitemleft, parent, false)
            MyViewHolder(view)
        }
    }

    override fun getItemCount(): Int {
        return messageList.size
    }

    override fun getItemViewType(position: Int): Int {
        return if (messageList[position].sender == Utils.getUidLoggedIn()) {
            MESSAGE_RIGHT
        } else {
            MESSAGE_LEFT
        }
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val message = messageList[position]

        // فك التشفير للعرض
        val decryptedText = try {
            EncryptionHelper.decrypt(message.message ?: "")
        } catch (e: Exception) {
            message.message ?: ""
        }

        holder.messageText.text = decryptedText
        holder.timeText.text = message.time?.substring(0, 5) ?: ""

        // 🔥 المنطق المسؤول عن اللون الأحمر 🔥
        if (message.status == "blocked") {
            holder.messageText.setTextColor(Color.RED)
            // إضافة نص توضيحي بجانب الرسالة
            holder.messageText.text = "$decryptedText\n(🚫 BLOCKED - Spam)"
        } else {
            // اللون الأبيض الطبيعي
            holder.messageText.setTextColor(Color.WHITE)
        }
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // تأكد أن أسماء الآيدي في الـ XML هي show_message و timeView
        val messageText: TextView = itemView.findViewById(R.id.show_message)
        val timeText: TextView = itemView.findViewById(R.id.timeView)
    }
}