package com.example.chatmessenger

import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface PhishingApi {
    // 1. رابط فحص الرسائل
    @POST("analyse-all")
    fun checkMessage(@Body request: AnalyseRequest): Call<CombinedResponse>

    // 2. رابط تسجيل جديد (أعدناه الآن)
    @POST("/auth/register")
    fun registerUser(@Body request: RegisterRequest): Call<AuthResponse>

    // 3. رابط التحقق من الكود (أعدناه الآن)
    @POST("/auth/verify")
    fun verifyUser(@Body request: VerifyRequest): Call<AuthResponse>
}

object PhishingService {

    // ⚠️⚠️ تأكد أن رابط صاحبك هنا صحيح وينتهي بـ / ⚠️⚠️
    private const val BASE_URL = "https://fcc4dcd02200.ngrok-free.app/"

    private val client = OkHttpClient.Builder()
        // كود تجاوز صفحة تحذير Ngrok
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("ngrok-skip-browser-warning", "true")
                .build()
            chain.proceed(request)
        }
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val api: PhishingApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PhishingApi::class.java)
    }
}