package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkRepository

/** In-memory files: [images] holds the artwork of each one that carries it, by `uri`. */
class FakeArtworkRepository(
    private val images: Map<String, ByteArray>,
) : ArtworkRepository {
    override suspend fun read(uri: String): ByteArray? = images[uri]
}
