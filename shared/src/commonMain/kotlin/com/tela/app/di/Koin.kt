package com.tela.app.di

import com.tela.app.auth.AuthRepository
import com.tela.app.auth.FakeAuthRepository
import com.tela.app.feature.signin.SignInViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val dataModule = module {
    single<AuthRepository> { FakeAuthRepository() }
}

val viewModelModule = module {
    viewModelOf(::SignInViewModel)
}

fun initKoin() {
    startKoin {
        modules(dataModule, viewModelModule)
    }
}
