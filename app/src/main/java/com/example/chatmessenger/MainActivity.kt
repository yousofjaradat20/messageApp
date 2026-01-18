package com.example.chatmessenger

import android.Manifest
import android.content.pm.PackageManager
import android.media.RingtoneManager // ✅ إضافة مكتبة الصوت
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog // ✅ إضافة مكتبة النافذة المنبثقة
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging

@Suppress("DEPRECATION")
class MainActivity : AppCompatActivity() {
    private lateinit var navController: NavController
    lateinit var auth: FirebaseAuth
    lateinit var firestore: FirebaseFirestore
    var token: String = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        // توليد التوكن وحفظه
        generateToken()

        // طلب إذن الإشعارات للأندرويد 13+
        requestNotificationPermission()
    }
    // دالة طلب الإذن
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
    // التعامل مع رد المستخدم (وافق أم رفض)
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // المستخدم وافق - ممتاز!
            } else {
                Toast.makeText(this, "لن تصلك إشعارات بالرسائل الجديدة", Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun generateToken() {
        val firebaseInstance = FirebaseInstallations.getInstance()
        firebaseInstance.id.addOnSuccessListener { installationid ->
            FirebaseMessaging.getInstance().token.addOnSuccessListener { gettocken ->
                token = gettocken

                if (auth.currentUser != null) {
                    val hasHamp = hashMapOf<String, Any>("token" to token)
                    firestore.collection("Tokens").document(Utils.getUidLoggedIn()).set(hasHamp)
                        .addOnSuccessListener {
                            // Token Saved
                        }
                }
            }
        }.addOnFailureListener {
            // Handle failure
        }
    }
    // 🔥🔥🔥 هذه هي الدالة المفقودة التي كانت تسبب الخطأ الأحمر 🔥🔥🔥
    fun showFloodWarning(reason: String) {
        // 1. تشغيل صوت تنبيه
        try {
            val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val r = RingtoneManager.getRingtone(applicationContext, notification)
            r.play()
        } catch (e: Exception) { e.printStackTrace() }

        // 2. عرض النافذة المنبثقة
        AlertDialog.Builder(this)
            .setTitle("🚫 تم إيقاف الإرسال مؤقتاً")
            .setMessage("⚠️ لقد تجاوزت الحد المسموح من الرسائل!\n\nالسبب: $reason\n\nيرجى الانتظار قليلاً قبل المحاولة مرة أخرى.")
            .setPositiveButton("حسناً") { dialog, _ ->
                dialog.dismiss()
            }
            .setIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCancelable(false)
            .show()
    }
    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null) {
            firestore.collection("Users").document(Utils.getUidLoggedIn()).update("status", "Online")
        }
    }
    override fun onPause() {
        super.onPause()
        if (auth.currentUser != null) {
            firestore.collection("Users").document(Utils.getUidLoggedIn()).update("status", "Offline")
        }
    }
    override fun onStart() {
        super.onStart()
        if (auth.currentUser != null) {
            firestore.collection("Users").document(Utils.getUidLoggedIn()).update("status", "Online")
        }
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (supportFragmentManager.backStackEntryCount > 0) {
            super.onBackPressed()
        } else {
            if (navController.currentDestination?.id == R.id.homeFragment) {
                moveTaskToBack(true)
            } else {
                super.onBackPressed()
            }
        }
    }
}