package com.bekaryab.qadamevents.di

import androidx.lifecycle.SavedStateHandle
import com.bekaryab.qadamevents.data.analytics.FirebaseAnalyticsRepository
import com.bekaryab.qadamevents.data.location.DeviceLocationRepository
import com.bekaryab.qadamevents.data.repository.ApiEventRepository
import com.bekaryab.qadamevents.data.repository.AuthRepositoryImpl
import com.bekaryab.qadamevents.data.repository.FcmTokenRepository
import com.bekaryab.qadamevents.data.repository.FirestoreEventRepository
import com.bekaryab.qadamevents.data.repository.InMemoryEventInteractionRepository
import com.bekaryab.qadamevents.domain.repository.AnalyticsRepository
import com.bekaryab.qadamevents.domain.repository.AuthRepository
import com.bekaryab.qadamevents.domain.repository.EventInteractionRepository
import com.bekaryab.qadamevents.domain.repository.EventRepository
import com.bekaryab.qadamevents.domain.repository.LocationRepository
import com.bekaryab.qadamevents.domain.repository.RemoteEventRepository
import com.bekaryab.qadamevents.domain.usecase.GetEventDetailsUseCase
import com.bekaryab.qadamevents.domain.usecase.GetEventsUseCase
import com.bekaryab.qadamevents.domain.usecase.SearchEventsUseCase
import com.bekaryab.qadamevents.ui.auth.LoginViewModel
import com.bekaryab.qadamevents.ui.auth.RegisterViewModel
import com.bekaryab.qadamevents.ui.events.create.CreateEventViewModel
import com.bekaryab.qadamevents.ui.events.list.EventsViewModel
import com.bekaryab.qadamevents.ui.events.manage.EventManageViewModel
import com.bekaryab.qadamevents.ui.explore.ExploreViewModel
import com.bekaryab.qadamevents.ui.profile.ProfileViewModel
import com.bekaryab.qadamevents.ui.reels.ReelsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val appModule = module {


    singleOf(::AuthRepositoryImpl) bind AuthRepository::class
    singleOf(::FirestoreEventRepository) bind EventRepository::class
    singleOf(::InMemoryEventInteractionRepository) bind EventInteractionRepository::class
    singleOf(::FirebaseAnalyticsRepository) bind AnalyticsRepository::class
    singleOf(::FcmTokenRepository)
    singleOf(::ApiEventRepository) bind RemoteEventRepository::class
    singleOf(::DeviceLocationRepository) bind LocationRepository::class

    singleOf(::GetEventsUseCase)
    singleOf(::SearchEventsUseCase)
    singleOf(::GetEventDetailsUseCase)

    viewModel { LoginViewModel(get()) }
    viewModel { RegisterViewModel(get()) }
    viewModel { EventsViewModel(get(), get<SavedStateHandle>()) }
    viewModel { CreateEventViewModel(get(), get(), get()) }
    viewModel { ExploreViewModel(get(), get(), get(), get()) }
    viewModel { EventManageViewModel(get(), get()) }
    viewModel { ProfileViewModel(get(), get(), get(), androidContext()) }
    viewModel { ReelsViewModel() }
}
