package com.tela.app.feature.signin

import com.tela.app.auth.FakeAuthRepository
import com.tela.app.data.Mappers
import com.tela.app.data.Workshop
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.data.store.InMemoryDocumentStore
import com.tela.app.data.store.Write
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SignInFlowTest {
    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.signIn(vm: SignInViewModel) {
        vm.onPhoneChange("90000000")
        assertTrue(vm.state.value.canRequestCode, "le numéro suffit pour recevoir le code")
        vm.requestCode()
        advanceUntilIdle()
        vm.onCodeChange(FakeAuthRepository.ACCEPTED_CODE)
        advanceUntilIdle()
    }

    @Test
    fun firstSignInAsksNameOnceThenCreatesWorkshop() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = InMemoryDocumentStore()
        val workshops = WorkshopRepository(store)
        val vm = SignInViewModel(FakeAuthRepository(), workshops)
        signIn(vm)
        assertTrue(vm.state.value.needsName)
        assertFalse(vm.state.value.signedIn)

        vm.onNameChange("Mawuli Adjovi")
        vm.submitName()
        advanceUntilIdle()
        assertTrue(vm.state.value.signedIn)
        assertEquals("Mawuli Adjovi", workshops.observeWorkshop().first()?.ownerName)
    }

    @Test
    fun returningOwnerGoesStraightIn() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = InMemoryDocumentStore()
        store.write(listOf(Write.Set(null, null, Mappers.workshopToMap(Workshop("Atelier Test", "+22890000000", 1)))))
        val vm = SignInViewModel(FakeAuthRepository(), WorkshopRepository(store))
        signIn(vm)
        assertFalse(vm.state.value.needsName)
        assertTrue(vm.state.value.signedIn)
    }
}
