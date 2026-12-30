package com.tonic.app.feature.tonic.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tonic.app.core.audio.AndroidAudioFrameSource
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.core.di.DEFAULT_DISPATCHER_QUALIFIER
import com.tonic.app.core.di.IO_DISPATCHER_QUALIFIER
import com.tonic.app.core.di.dispatcherModule
import com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCase
import com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModel
import kotlinx.coroutines.CoroutineDispatcher
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication

@RunWith(AndroidJUnit4::class)
class TonicModuleTest {

    @Test
    fun `tonic_module_and_dispatcher_module_resolve_all_bindings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val koin = koinApplication {
            androidContext(context)
            modules(dispatcherModule, tonicModule)
        }.koin

        try {
            val frameSource = koin.get<AudioFrameSource>()
            assertTrue(frameSource is AndroidAudioFrameSource)

            val useCase = koin.get<ObserveTonicAnalysisUseCase>()
            assertNotNull(useCase)

            val viewModel = koin.get<TonicViewModel>()
            assertNotNull(viewModel)

            assertNotNull(koin.get<CoroutineDispatcher>(named(IO_DISPATCHER_QUALIFIER)))
            assertNotNull(koin.get<CoroutineDispatcher>(named(DEFAULT_DISPATCHER_QUALIFIER)))
        } finally {
            koin.close()
        }
    }
}
