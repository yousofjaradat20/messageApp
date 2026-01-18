@file:Suppress("DEPRECATION")

package com.example.chatmessenger.activities

import android.app.ProgressDialog
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import com.example.chatmessenger.PhishingService
import com.example.chatmessenger.R
import com.example.chatmessenger.RegisterRequest
import com.example.chatmessenger.AuthResponse
import com.example.chatmessenger.VerifyActivity
import com.example.chatmessenger.databinding.ActivitySignUpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SignUpActivity : AppCompatActivity() {

    lateinit var binding: ActivitySignUpBinding
    lateinit var pd: ProgressDialog
    lateinit var auth: FirebaseAuth
    lateinit var firestore: FirebaseFirestore

    // متغيرات لتخزين البيانات المدخلة
    lateinit var name: String
    lateinit var email: String
    lateinit var password: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_sign_up)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        pd = ProgressDialog(this)

        // الانتقال لصفحة تسجيل الدخول (إذا كان لديه حساب سابق)
        binding.signUpTextToSignIn.setOnClickListener {
            startActivity(Intent(this, SignInActivity::class.java))
        }

        // عند الضغط على زر التسجيل
        binding.signUpBtn.setOnClickListener {

            name = binding.signUpEtName.text.toString().trim()
            email = binding.signUpEmail.text.toString().trim()
            password = binding.signUpPassword.text.toString().trim()

            // التحقق من الحقول الفارغة
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter Name", Toast.LENGTH_SHORT).show()
            } else if (email.isEmpty()) {
                Toast.makeText(this, "Enter Email", Toast.LENGTH_SHORT).show()
            } else if (password.isEmpty()) {
                Toast.makeText(this, "Enter Password", Toast.LENGTH_SHORT).show()
            } else {
                // ✅ إذا كل شيء تمام، نرسل طلب للبايثون
                requestOtpFromBackend(name, password, email)
            }
        }
    }

    // 🔥 الدالة الجديدة: طلب الـ OTP من البايثون بدلاً من إنشاء الحساب فوراً
    private fun requestOtpFromBackend(name: String, password: String, email: String) {

        pd.setMessage("Connecting to Server & Sending OTP...")
        pd.show()

        // 1. تجهيز الطلب (كما برمجناه في PhishingService)
        val request = RegisterRequest(email = email, password = password)

        // 2. الاتصال بالبايثون
        PhishingService.api.registerUser(request).enqueue(object : Callback<AuthResponse> {
            override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                pd.dismiss()

                if (response.isSuccessful) {
                    // ✅ نجاح! البايثون استقبل الطلب وطبع الكود في التيرمينال
                    Toast.makeText(this@SignUpActivity, "OTP Sent! Check Python Console.", Toast.LENGTH_LONG).show()

                    // نجهز الانتقال لصفحة التحقق (VerifyActivity)
                    val intent = Intent(this@SignUpActivity, VerifyActivity::class.java)

                    // ⚠️ مهم جداً: نرسل البيانات معنا للصفحة التالية لإنشاء الحساب هناك بعد التحقق
                    intent.putExtra("username", name)
                    intent.putExtra("email", email)
                    intent.putExtra("pass", password)
                    intent.putExtra("imageUri", "https://www.pngarts.com/files/6/User-Avatar-in-Suit-PNG.png") // الصورة الافتراضية

                    startActivity(intent)
                    finish() // نغلق صفحة التسجيل

                } else {
                    // فشل (مثلاً الإيميل مسجل مسبقاً في البايثون)
                    try {
                        Toast.makeText(this@SignUpActivity, "Error: ${response.errorBody()?.string()}", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@SignUpActivity, "Registration Failed", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                pd.dismiss()
                // مشكلة في الاتصال (تأكد من تشغيل Ngrok وتحديث الرابط)
                Toast.makeText(this@SignUpActivity, "Connection Error: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}