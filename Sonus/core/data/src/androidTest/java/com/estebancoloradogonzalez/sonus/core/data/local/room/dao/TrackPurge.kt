package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

/** Removes every track but those of [uris], as a scan that finds only their files. */
suspend fun TrackDao.deleteExcept(uris: List<String>): Int =
    deleteByIds(locations().filter { it.uri !in uris }.map { it.id })
