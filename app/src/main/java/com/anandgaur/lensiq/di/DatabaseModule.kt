package com.anandgaur.lensiq.di

import android.content.Context
import androidx.room.Room
import com.anandgaur.lensiq.data.local.LensIQDatabase
import com.anandgaur.lensiq.data.local.PhotoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LensIQDatabase =
        Room.databaseBuilder(context, LensIQDatabase::class.java, "lensiq.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun providePhotoDao(db: LensIQDatabase): PhotoDao = db.photoDao()
}
