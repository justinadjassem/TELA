package com.tela.app

import com.tela.app.auth.AuthRepository
import com.tela.app.auth.FakeAuthRepository
import com.tela.app.di.initKoin
import org.koin.dsl.module

/** Appelé depuis iOSApp.swift. TODO: remplacer la connexion simulée par Firebase sur iOS. */
fun startKoinIos() {
    initKoin(module { single<AuthRepository> { FakeAuthRepository() } })
}
