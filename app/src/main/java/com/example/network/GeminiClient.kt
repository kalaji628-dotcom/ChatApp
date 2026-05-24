package com.example.network

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import android.util.Log

// Moshi data classes matching the Gemini structure
@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content?
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun getGeminiResponse(userPrompt: String, history: List<Content> = emptyList()): String {
        // Prepare system instructions instructing the AI to act as a friendly Arabic-speaking chat contact in a Violet WhatsApp app
        val systemInstruction = Content(
            parts = listOf(
                Part(
                    "أنت الآن محادث ذكي يُدعى 'مساعد جيميناي الذكي' مدمج داخل تطبيق واتساب البنفسجي (VioletChat). " +
                    "تحدث بلهجة ودودة وداعمة ومحترمة باللغة العربية دائماً. اختصر الإجابة لتكون مناسبة للتصفح كرسائل دردشة قصيرة " +
                    "وممتعة على الموبايل لا تتجاوز فقرة أو فقرتين، واستخدم الرموز التعبيرية (Emojis) لتجميل النصوص بشكل مناسب."
                )
            )
        )

        // Construct full conversation contents including past turns if provided
        val contentsList = if (history.isNotEmpty()) {
            history + Content(parts = listOf(Part(userPrompt)))
        } else {
            listOf(Content(parts = listOf(Part(userPrompt))))
        }

        val request = GenerateContentRequest(
            contents = contentsList,
            systemInstruction = systemInstruction
        )

        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is missing or placeholder!")
            return "مرحباً! يبدو أن مفتاح Gemini API غير مضبوط بشكل صحيح. يرجى إضافته من خلال لوحة Secrets لتفعيل الذكاء الاصطناعي بالكامل والمحادثة معي!"
        }

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "عذراً، لم أستطع فهم الرسالة بشكل صحيح أو لم يرجع أي نص. حاول ثانيةً!"
        } catch (e: Exception) {
            Log.e(TAG, "Error generating gemini response", e)
            "أواجه مشكلة بسيطة في الاتصال بالشبكة حالياً. يرجى التأكد من اتصال الإنترنت أو صحة الـ API Key وإعادة إرسال رسالتك! 💜"
        }
    }
}
