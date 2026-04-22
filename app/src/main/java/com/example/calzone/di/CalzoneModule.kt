package com.example.calzone.di

import android.content.Context
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.CalzoneDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CalzoneModule {

    @Provides
    @Singleton
    fun provideCalzoneDatabase(@ApplicationContext context: Context): CalzoneDatabase =
        CalzoneDatabase.getInstance(context)

    @Provides
    @Singleton
    fun provideCalzoneDao(db: CalzoneDatabase): CalzoneDao = db.calzoneDao()

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }
}

