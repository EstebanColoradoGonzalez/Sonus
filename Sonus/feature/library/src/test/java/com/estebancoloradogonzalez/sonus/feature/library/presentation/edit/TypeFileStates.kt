package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveTypeFileStateUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf

/** The type of any track is always as [state] says. */
fun typeFileStateOf(state: TypeFileState): ObserveTypeFileStateUseCase {
    val states = flowOf(state)
    return mockk<ObserveTypeFileStateUseCase>().also { useCase -> every { useCase(any()) } returns states }
}
