package com.example.chatmessenger.fragments

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.chatmessenger.*
import com.example.chatmessenger.adapter.MessageAdapter
import com.example.chatmessenger.databinding.FragmentChatBinding
import com.example.chatmessenger.mvvm.ChatAppViewModel
import de.hdodenhof.circleimageview.CircleImageView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChatFragment : Fragment() {

    lateinit var args: ChatFragmentArgs
    lateinit var binding: FragmentChatBinding
    lateinit var viewModel: ChatAppViewModel
    lateinit var adapter: MessageAdapter
    lateinit var toolbar: Toolbar

    // 🛑 هذا هو الاسم الذي ستبحث عنه في Logcat
    private val TAG = "MY_DEBUG_TAG"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_chat, container, false)
        return binding.root
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        toolbar = view.findViewById(R.id.toolBarChat)
        val circleImageView = toolbar.findViewById<CircleImageView>(R.id.chatImageViewUser)
        val textViewName = toolbar.findViewById<TextView>(R.id.chatUserName)
        val textViewStatus = view.findViewById<TextView>(R.id.chatUserStatus)
        val chatBackBtn = toolbar.findViewById<ImageView>(R.id.chatBackBtn)

        viewModel = ViewModelProvider(this).get(ChatAppViewModel::class.java)
        args = ChatFragmentArgs.fromBundle(requireArguments())
        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        Glide.with(requireContext()).load(args.users.imageUrl!!).placeholder(R.drawable.person).dontAnimate().into(circleImageView)
        textViewName.text = args.users.username
        textViewStatus.text = args.users.status

        chatBackBtn.setOnClickListener {
            view.findNavController().navigate(R.id.action_chatFragment_to_homeFragment)
        }

        adapter = MessageAdapter()
        val layoutManager = LinearLayoutManager(context)
        layoutManager.stackFromEnd = true
        binding.messagesRecyclerView.layoutManager = layoutManager
        binding.messagesRecyclerView.adapter = adapter

        // =================================================================
        // 🔥🔥🔥 دالة الإرسال (قلب النظام) 🔥🔥🔥
        // =================================================================
        fun performSendMessage() {
            val msgText = binding.etMessage.text.toString().trim()

            // 1. فحص هل النص فارغ؟
            if (msgText.isNotEmpty()) {

                // أ) إرسال الرسالة إلى Firebase (ليراها الطرف الآخر فوراً)
                viewModel.sendMessage(
                    Utils.getUidLoggedIn(),
                    args.users.userid!!,
                    args.users.username!!,
                    args.users.imageUrl!!,
                    msgText
                )
                binding.etMessage.setText("") // تفريغ الحقل

                // ب) بداية الفحص مع الباك إند
                Log.e(TAG, "🚀 1. Sending Request to Python Server: $msgText")

                val request = AnalyseRequest(text = msgText)

                // استدعاء السيرفس (PhishingService)
                PhishingService.api.checkMessage(request).enqueue(object : Callback<CombinedResponse> {

                    override fun onResponse(call: Call<CombinedResponse>, response: Response<CombinedResponse>) {
                        // وصل الرد من السيرفر (بغض النظر عن النتيجة)
                        Log.e(TAG, "🔵 2. Server responded with Code: ${response.code()}")

                        if (response.isSuccessful) {
                            val result = response.body()
                            Log.e(TAG, "✅ 3. SUCCESS! Label: ${result?.decision?.final_label}")
                            Log.e(TAG, "✅ 3. Full Result: $result")

                            // 🔥 عرض تنبيه على الشاشة للتأكد أن الاتصال نجح 🔥
                            if (result?.decision?.final_label == "PHISHING" || result?.decision?.final_label == "SPAM") {
                                Toast.makeText(context, "⚠️ Warning: ${result.decision.final_label}", Toast.LENGTH_LONG).show()
                            }

                        } else {
                            // السيرفر رد بخطأ (مثل 404 أو 500 أو 422)
                            try {
                                val errorBody = response.errorBody()?.string()
                                Log.e(TAG, "❌ 3. Server Error Body: $errorBody")
                            } catch (e: Exception) {
                                Log.e(TAG, "❌ 3. Could not parse error body")
                            }
                        }
                    }

                    override fun onFailure(call: Call<CombinedResponse>, t: Throwable) {
                        // فشل الاتصال نهائياً (لم يصل للسيرفر)
                        Log.e(TAG, "💀 4. CONNECTION FAILED: ${t.message}")
                        t.printStackTrace()

                        // تنبيه صغير عشان تعرف إنه فشل بدون ما تفتح اللوج
                        Toast.makeText(context, "Connection Failed: Check Logcat", Toast.LENGTH_SHORT).show()
                    }
                })

            } else {
                Toast.makeText(context, "Please enter text", Toast.LENGTH_SHORT).show()
            }
        }

        // ربط الزر بدالة الإرسال
        binding.sendBtn.setOnClickListener { performSendMessage() }

        // ربط زر "Enter" في الكيبورد بدالة الإرسال
        binding.etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                performSendMessage()
                return@setOnEditorActionListener true
            }
            false
        }

        // تحديث قائمة الرسائل
        viewModel.getMessages(args.users.userid!!).observe(viewLifecycleOwner, Observer { list ->
            adapter.setList(list)
            if (list.isNotEmpty()) {
                binding.messagesRecyclerView.smoothScrollToPosition(list.size - 1)
            }
        })
    }
}