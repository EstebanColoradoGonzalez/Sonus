package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LibraryUpdateCoordinator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher

/** The automatic update over fakes. With its own [dispatcher], whose time nobody moves, it does nothing. */
fun libraryUpdatesWith(
    catalog: FakeCatalogRepository = FakeCatalogRepository(),
    settings: FakeSettingsRepository = FakeSettingsRepository(initialCompleted = true),
    lock: LibraryWriteLock = LibraryWriteLock(),
    dispatcher: CoroutineDispatcher = StandardTestDispatcher(),
) = LibraryUpdateCoordinator(
    sourceFolderRepository = FakeSourceFolderRepository(),
    catalogRepository = catalog,
    metadataEditor = FakeMetadataEditor(),
    libraryWriteLock = lock,
    settingsRepository = settings,
    changeSource = FakeLibraryChangeSource(),
    updateKeeper = {},
    playbackController = FakePlaybackController(),
    dispatcherProvider = TestDispatcherProvider(dispatcher),
)
