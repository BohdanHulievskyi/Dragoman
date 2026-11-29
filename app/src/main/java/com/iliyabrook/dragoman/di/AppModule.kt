package com.iliyabrook.dragoman.di

import com.iliyabrook.dragoman.asr.SherpaOnnxRecognizer
import com.iliyabrook.dragoman.asr.SpeechRecognizer
import com.iliyabrook.dragoman.translation.MlKitTranslator
import com.iliyabrook.dragoman.translation.TextTranslator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindSpeechRecognizer(impl: SherpaOnnxRecognizer): SpeechRecognizer

    @Binds
    @Singleton
    abstract fun bindTextTranslator(impl: MlKitTranslator): TextTranslator
}
