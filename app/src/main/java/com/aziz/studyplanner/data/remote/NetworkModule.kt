package com.aziz.studyplanner.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Builds the Retrofit client. Called once from [com.aziz.studyplanner.data.AppContainer]. */
object NetworkModule {

    fun createOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        // Open Library asks apps to identify themselves with a User-Agent.
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "StudyPlanner/3.0 (Android student project)")
                    .build(),
            )
        }
        .build()

    fun createOpenLibraryApi(
        baseUrl: String = OpenLibraryApi.BASE_URL,
        client: OkHttpClient = createOkHttpClient(),
    ): OpenLibraryApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(OpenLibraryApi::class.java)
}
