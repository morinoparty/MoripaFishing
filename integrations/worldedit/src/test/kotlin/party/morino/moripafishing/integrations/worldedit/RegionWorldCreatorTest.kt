package party.morino.moripafishing.integrations.worldedit

import org.bukkit.Location
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.mockbukkit.mockbukkit.MockBukkit
import org.mockbukkit.mockbukkit.MockBukkitExtension
import org.mockbukkit.mockbukkit.MockBukkitInject
import org.mockbukkit.mockbukkit.ServerMock
import org.mockbukkit.mockbukkit.entity.PlayerMock
import org.mockbukkit.mockbukkit.world.WorldMock
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.WorldBinding
import party.morino.moripafishing.api.model.world.FishingWorldId
import party.morino.moripafishing.api.model.world.SpawnPoint
import java.io.File

@ExtendWith(MockBukkitExtension::class)
class RegionWorldCreatorTest {
    @MockBukkitInject
    lateinit var server: ServerMock

    @TempDir
    lateinit var folder: File

    private val id = FishingWorldId("pond")
    private val bounds = RegionBounds(0, 60, 0, 19, 80, 9)
    private lateinit var source: WorldMock
    private lateinit var player: PlayerMock
    private lateinit var worlds: FakeWorldManager
    private lateinit var copier: RegionCopier
    private var selection: Selection? = null

    @BeforeEach
    fun setUp() {
        source = server.addSimpleWorld("source")
        player = server.addPlayer()
        player.teleport(Location(source, 3.5, 70.0, 4.5, 90f, 10f))
        worlds = FakeWorldManager(server)
        copier = RegionCopier(MockBukkit.createMockPlugin())
        selection = FakeSelection(source, bounds)
    }

    private fun create(
        worlds: FakeWorldManager = this.worlds,
        maxBlocks: Long = bounds.volume,
    ): CreateResult =
        RegionWorldCreator(worlds, { selection }, copier, RegionWorldConfig(maxBlocks)) { folder.resolve(it.value) }
            .create(player, id) {}

    @Test
    fun `creates a void world with the border and the spawn of the selection`() {
        assertEquals(CreateResult.STARTED, create())
        assertEquals(
            WorldBinding.Managed("void", SpawnPoint(3.5, 70.0, 4.5, 90f, 10f), BorderConfig(10.0, 5.0, 20.0), null),
            worlds.configs.getValue(id).world,
        )
        assertTrue(copier.isRunning)
    }

    @Test
    fun `rejects a missing or too large selection`() {
        assertEquals(CreateResult.TOO_LARGE, create(maxBlocks = bounds.volume - 1))
        selection = null
        assertEquals(CreateResult.NO_SELECTION, create())
        assertTrue(worlds.configs.isEmpty())
    }

    @Test
    fun `rejects a player outside the selection`() {
        player.teleport(Location(source, 20.0, 70.0, 4.5))
        assertEquals(CreateResult.OUTSIDE_SELECTION, create())
        player.teleport(Location(server.addSimpleWorld("other"), 3.5, 70.0, 4.5))
        assertEquals(CreateResult.OUTSIDE_SELECTION, create())
    }

    @Test
    fun `rejects when the folder of a deleted world remains`() {
        folder.resolve(id.value).mkdir()
        assertEquals(CreateResult.FOLDER_EXISTS, create())
        assertTrue(worlds.configs.isEmpty())
    }

    @Test
    fun `rejects when the world cannot be created`() {
        assertEquals(CreateResult.NO_VOID_GENERATOR, create(FakeWorldManager(server, generators = emptySet())))
        assertEquals(CreateResult.CREATION_FAILED, create(FakeWorldManager(server, creatable = false)))
        assertEquals(CreateResult.STARTED, create())
        assertEquals(CreateResult.BUSY, create())
        copier.cancel()
        assertEquals(CreateResult.ALREADY_DEFINED, create())
    }
}
