package com.tela.app.di

import com.tela.app.feature.signin.SignInViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModelOf(::SignInViewModel)
}

/** [platformModule] fournit ce qui dépend de la plateforme, dont l'AuthRepository. */
fun initKoin(platformModule: Module) {
    startKoin {
        modules(platformModule, viewModelModule)
    }
}
