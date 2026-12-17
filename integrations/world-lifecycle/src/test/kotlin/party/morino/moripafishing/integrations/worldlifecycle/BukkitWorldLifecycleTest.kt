package party.morino.moripafishing.integrations.worldlifecycle

import net.kyori.adventure.key.Key
import org.bukkit.NamespacedKey
import org.bukkit.WorldCreator
import org.bukkit.event.world.WorldInitEvent
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockbukkit.mockbukkit.MockBukkit
import org.mockbukkit.mockbukkit.ServerMock
import org.mockbukkit.mockbukkit.world.WorldMock
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.integrations.worldlifecycle.generator.GeneratorRepository
import party.morino.moripafishing.integrations.worldlifecycle.testing.PopulatorWorldMock
import party.morino.moripafishing.integrations.worldlifecycle.trim.TrimPopulator
import java.io.File
import java.util.logging.Logger

class BukkitWorldLifecycleTest {
    @TempDir
    lateinit var directory: File

    private lateinit var server: ServerMock
    private lateinit var lifecycle: BukkitWorldLifecycle
    private val worldKey = Key.key("moripafishing", "fishing")

    @BeforeEach
    fun setUp() {
        server = MockBukkit.mock()
        val logger = Logger.getLogger("BukkitWorldLifecycleTest")
        val repository = GeneratorRepository(directory, logger)
        File(directory, "broken.json").writeText("{ not json")
        repository.load()
        lifecycle = BukkitWorldLifecycle(repository, logger)
    }

    @AfterEach
    fun tearDown() {
        MockBukkit.unmock()
    }

    private fun addWorld() {
        server.addWorld(WorldMock(WorldCreator(NamespacedKey("moripafishing", "fishing"))))
    }

    @Test
    fun `bundled generators are available and broken files are skipped`() {
        assertEquals(setOf("terra", "void", "normal"), lifecycle.getGeneratorIds())
        assertTrue(File(directory, "void.json").exists())
    }

    @Test
    fun `an unknown generator is rejected`() {
        assertFalse(lifecycle.createWorld(worldKey, "nonexistent", null, null))
    }

    @Test
    fun `an existing world is not created again`() {
        addWorld()
        assertFalse(lifecycle.createWorld(worldKey, "void", null, null))
    }

    /**
     * Paper と同じく、作成中に `WorldInitEvent` を発火してワールドを返す [BukkitWorldLifecycle]。
     * MockBukkit の `createWorld` はこのイベントを発火しないため、作成処理を差し替える。
     */
    private fun lifecycleFiringWorldInit(): BukkitWorldLifecycle {
        val logger = Logger.getLogger("BukkitWorldLifecycleTest")
        val repository = GeneratorRepository(directory, logger).also { it.load() }
        val lifecycle =
            BukkitWorldLifecycle(repository, logger) { creator ->
                PopulatorWorldMock(creator).also {
                    server.addWorld(it)
                    server.pluginManager.callEvent(WorldInitEvent(it))
                }
            }
        server.pluginManager.registerEvents(lifecycle, MockBukkit.createMockPlugin())
        return lifecycle
    }

    @Test
    fun `a generation limit attaches the trim populator during creation`() {
        val lifecycle = lifecycleFiringWorldInit()

        assertTrue(lifecycle.createWorld(worldKey, "void", BorderConfig(0.0, 0.0, 16.0), GenerationLimit(0, 10, 0)))

        val populators = server.getWorld(worldKey)!!.populators
        assertEquals(1, populators.size)
        assertTrue(populators.single() is TrimPopulator)
    }

    @Test
    fun `no generation limit attaches no populator`() {
        val lifecycle = lifecycleFiringWorldInit()

        assertTrue(lifecycle.createWorld(worldKey, "void", BorderConfig(0.0, 0.0, 16.0), null))

        assertTrue(server.getWorld(worldKey)!!.populators.isEmpty())
    }

    @Test
    fun `the populator is attached only to the world being created`() {
        lifecycleFiringWorldInit().createWorld(worldKey, "void", BorderConfig(0.0, 0.0, 16.0), GenerationLimit(0, 10, 0))

        // 作成後に同じキーで WorldInitEvent が来ても、もう追加しない
        val other = PopulatorWorldMock(WorldCreator(NamespacedKey("moripafishing", "fishing")))
        server.pluginManager.callEvent(WorldInitEvent(other))

        assertTrue(other.populators.isEmpty())
    }

    @Test
    fun `unloadWorld unloads a loaded world`() {
        addWorld()
        assertTrue(lifecycle.unloadWorld(worldKey))
        assertNull(server.getWorld(worldKey))
    }

    @Test
    fun `unloadWorld returns false for a missing world`() {
        assertFalse(lifecycle.unloadWorld(Key.key("moripafishing", "missing")))
    }
}
