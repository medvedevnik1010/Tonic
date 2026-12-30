package com.tonic.app.feature.tonic.di

import com.tonic.app.core.audio.AndroidAudioFrameSource
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.core.di.DEFAULT_DISPATCHER_QUALIFIER
import com.tonic.app.core.di.IO_DISPATCHER_QUALIFIER
import com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCase
import com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val tonicModule = module {
    single<AudioFrameSource> {
        AndroidAudioFrameSource(
            context = androidContext(),
            ioDispatcher = get(named(IO_DISPATCHER_QUALIFIER)),
        )
    }
    factory {
        ObserveTonicAnalysisUseCase(
            audioFrameSource = get(),
            analysisDispatcher = get(named(DEFAULT_DISPATCHER_QUALIFIER)),
        )
    }
    viewModel {
        TonicViewModel(
            observeTonicAnalysisUseCase = get(),
        )
    }
}
