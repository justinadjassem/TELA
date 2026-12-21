package com.tela.app.di

import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.GroupRepository
import com.tela.app.data.repository.ApprenticeshipRepository
import com.tela.app.data.repository.RoleRepository
import com.tela.app.data.repository.SalaryRepository
import com.tela.app.data.repository.TaskRepository
import com.tela.app.data.repository.TeamRepository
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.feature.clients.ClientDetailViewModel
import com.tela.app.feature.clients.ClientsViewModel
import com.tela.app.feature.clients.ContactPickerViewModel
import com.tela.app.feature.clients.EditMeasurementsViewModel
import com.tela.app.feature.clients.MeasurementHistoryViewModel
import com.tela.app.feature.group.GroupPaymentViewModel
import com.tela.app.feature.home.HomeViewModel
import com.tela.app.feature.team.ContractViewModel
import com.tela.app.feature.team.MemberViewModel
import com.tela.app.feature.team.RolesViewModel
import com.tela.app.feature.team.TeamViewModel
import com.tela.app.feature.group.GroupViewModel
import com.tela.app.feature.group.NewGroupViewModel
import com.tela.app.feature.order.NewOrderViewModel
import com.tela.app.feature.orders.EditOrderMeasurementsViewModel
import com.tela.app.feature.orders.OrderDetailViewModel
import com.tela.app.feature.orders.OrdersViewModel
import com.tela.app.feature.search.SearchViewModel
import com.tela.app.feature.settings.ProfileViewModel
import com.tela.app.feature.settings.SettingsViewModel
import com.tela.app.feature.clients.NewClientViewModel
import com.tela.app.feature.signin.SignInViewModel
import com.tela.app.feature.templates.TemplateEditorViewModel
import com.tela.app.feature.templates.TemplatesViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import com.tela.app.data.repository.AccessRepository
import com.tela.app.data.repository.FinanceMigration
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::WorkshopRepository)
    singleOf(::CatalogRepository)
    singleOf(::ClientRepository)
    singleOf(::OrderRepository)
    singleOf(::GroupRepository)
    singleOf(::TeamRepository)
    singleOf(::TaskRepository)
    singleOf(::ApprenticeshipRepository)
    singleOf(::SalaryRepository)
    singleOf(::RoleRepository)
    singleOf(::AccessRepository)
    singleOf(::FinanceMigration)
}

val viewModelModule = module {
    viewModelOf(::SignInViewModel)
    viewModelOf(::ClientsViewModel)
    viewModelOf(::NewClientViewModel)
    viewModelOf(::ContactPickerViewModel)
    viewModel { params -> com.tela.app.feature.home.AgendaViewModel(params.values.getOrNull(0) as kotlinx.datetime.LocalDate?, get(), get()) }
    viewModel { params -> ClientDetailViewModel(params.get<String>(0), get(), get(), get()) }
    viewModelOf(::TemplatesViewModel)
    viewModelOf(::OrdersViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::TeamViewModel)
    viewModelOf(::RolesViewModel)
    viewModel { params -> ContractViewModel(params.get<String>(0), get()) }
    viewModel { params -> MemberViewModel(params.get<String>(0), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModelOf(::NewGroupViewModel)
    viewModel { params -> GroupViewModel(params.get<String>(0), get(), get(), get(), get()) }
    viewModel { params -> GroupPaymentViewModel(params.get<String>(0), get()) }
    viewModel { params -> OrderDetailViewModel(params.get<String>(0), get(), get(), get(), get(), get()) }
    viewModel { params -> EditOrderMeasurementsViewModel(params.get<String>(0), get(), get(), get()) }
    viewModel { params -> MeasurementHistoryViewModel(params.get<String>(0), get(), get()) }
    viewModel { params -> NewOrderViewModel(params.values.getOrNull(0) as String?, get(), get(), get(), get(), get()) }
    viewModel { params -> TemplateEditorViewModel(params.values.getOrNull(0) as String?, get()) }
    viewModel { params ->
        EditMeasurementsViewModel(params.get<String>(0), params.values.getOrNull(1) as String?, get(), get())
    }
}

/**
 * [platformModule] fournit ce qui dépend de la plateforme : l'AuthRepository, le DocumentStore
 * et l'accès aux contacts.
 */
fun initKoin(platformModule: Module) {
    startKoin {
        modules(platformModule, repositoryModule, viewModelModule)
    }
}
