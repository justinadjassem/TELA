package com.tela.app.di

import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.GroupRepository
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.feature.signin.SignInViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::WorkshopRepository)
    singleOf(::CatalogRepository)
    singleOf(::ClientRepository)
    singleOf(::OrderRepository)
    singleOf(::GroupRepository)
}

val viewModelModule = module {
    viewModelOf(::SignInViewModel)
}

/**
 * [platformModule] fournit ce qui dépend de la plateforme : l'AuthRepository et le DocumentStore.
 */
fun initKoin(platformModule: Module) {
    startKoin {
        modules(platformModule, repositoryModule, viewModelModule)
    }
}
