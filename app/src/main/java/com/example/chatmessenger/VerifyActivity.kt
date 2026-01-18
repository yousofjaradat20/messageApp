package com.example.chatmessenger

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.chatmessenger.modal.Users
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class VerifyActivity : AppCompatActivity() {

    lateinit var etOtp: EditText
    lateinit var btnVerify: Button

    // متغيرات لتخزين البيانات القادمة من صفحة التسجيل
    var email: String? = null
    var pass: String? = null
    var username: String? = null
    var imageUri: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify)

        // تعريف العناصر
        etOtp = findViewById(R.id.etOtpCode)
        btnVerify = findViewById(R.id.btnVerify)

        // استلام البيانات من الصفحة السابقة (RegisterActivity)
        val intent = intent
        email = intent.getStringExtra("email")
        pass = intent.getStringExtra("pass")
        username = intent.getStringExtra("username")
        imageUri = intent.getStringExtra("imageUri")

        btnVerify.setOnClickListener {
            val otp = etOtp.text.toString().trim()
            if (otp.isNotEmpty()) {
                verifyOtpWithPython(otp)
            } else {
                Toast.makeText(this, "Please enter the OTP code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 1. التحقق من الرمز عن طريق البايثون
    private fun verifyOtpWithPython(otp: String) {
        val request = VerifyRequest(email = email!!, otp = otp)

        PhishingService.api.verifyUser(request).enqueue(object : Callback<AuthResponse> {
            override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                if (response.isSuccessful) {
                    // ✅ البايثون وافق على الكود!
                    Toast.makeText(this@VerifyActivity, "Code Verified! Creating Account...", Toast.LENGTH_SHORT).show()

                    // الآن نبدأ إنشاء الحساب الفعلي على فايربيس
                    createFirebaseAccount()
                } else {
                    Toast.makeText(this@VerifyActivity, "❌ Wrong Code!", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                Toast.makeText(this@VerifyActivity, "Server Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // 2. إنشاء الحساب على Firebase Authentication
    private fun createFirebaseAccount() {
        val auth = FirebaseAuth.getInstance()
        auth.createUserWithEmailAndPassword(email!!, pass!!).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val uid = task.result?.user?.uid
                saveUserToFirestore(uid!!)
            } else {
                Toast.makeText(this, "Firebase Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 3. حفظ بيانات المستخدم في Firestore وتسجيل الدخول
    private fun saveUserToFirestore(uid: String) {
        val firestore = FirebaseFirestore.getInstance()

        // تجهيز كائن المستخدم (تأكد أن كلاس Users عندك يطابق هذه الحقول)
        val user = Users(uid, username, imageUri, "Hey there! I am using App", email)

        firestore.collection("Users").document(uid).set(user).addOnSuccessListener {
            Toast.makeText(this, "Welcome to the App!", Toast.LENGTH_SHORT).show()

            // الانتقال للصفحة الرئيسية وحذف الصفحات السابقة من الخلفية
            val mainIntent = Intent(this, MainActivity::class.java)
            mainIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(mainIntent)
            finish()
        }.addOnFailureListener {
            Toast.makeText(this, "Error saving profile: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }
}