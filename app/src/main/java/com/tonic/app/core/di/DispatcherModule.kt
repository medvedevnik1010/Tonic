package com.tonic.app.core.di

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.qualifier.named
import org.koin.dsl.module

const val IO_DISPATCHER_QUALIFIER = "ioDispatcher"
const val DEFAULT_DISPATCHER_QUALIFIER = "defaultDispatcher"

val dispatcherModule = module {
    single<CoroutineDispatcher>(named(IO_DISPATCHER_QUALIFIER)) { Dispatchers.IO }
    single<CoroutineDispatcher>(named(DEFAULT_DISPATCHER_QUALIFIER)) { Dispatchers.Default }
}
