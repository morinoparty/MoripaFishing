package party.morino.moripafishing.integrations.worldedit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockbukkit.mockbukkit.MockBukkit
import org.mockbukkit.mockbukkit.MockBukkitExtension
import org.mockbukkit.mockbukkit.MockBukkitInject
import org.mockbukkit.mockbukkit.ServerMock

@ExtendWith(MockBukkitExtension::class)
class RegionCopierTest {
    @MockBukkitInject
    lateinit var server: ServerMock

    private val bounds = RegionBounds(-5, 0, 0, 20, 40, 10)
    private val results = mutableListOf<Boolean>()
    private lateinit var source: AsyncChunkWorldMock
    private lateinit var target: AsyncChunkWorldMock
    private lateinit var copier: RegionCopier

    @BeforeEach
    fun setUp() {
        source = AsyncChunkWorldMock("source").also(server::addWorld)
        target = AsyncChunkWorldMock("target").also(server::addWorld)
        copier = RegionCopier(MockBukkit.createMockPlugin())
    }

    @Test
    fun `copies every section once and reports success`() {
        val selection = FakeSelection(source, bounds)
        copier.start(selection, target, results::add)
        assertTrue(copier.isRunning)
        server.scheduler.performTicks(TICKS)
        assertEquals(bounds.splitByChunk().flatMap { it.splitBySection() }, selection.copied)
        assertEquals(listOf(true), results)
        assertTrue(source.tickets.isEmpty() && target.tickets.isEmpty())
        assertFalse(copier.isRunning)
    }

    @Test
    fun `reports failure when a section cannot be copied`() {
        copier.start(FakeSelection(source, bounds, IllegalStateException("broken")), target, results::add)
        server.scheduler.performTicks(TICKS)
        assertEquals(listOf(false), results)
        assertTrue(source.tickets.isEmpty() && target.tickets.isEmpty())
        assertFalse(copier.isRunning)
    }

    @Test
    fun `reports failure when the target world is unloaded`() {
        val selection = FakeSelection(source, bounds)
        copier.start(selection, target, results::add)
        server.removeWorld(target)
        server.scheduler.performTicks(TICKS)
        assertEquals(listOf(false), results)
        assertTrue(selection.copied.isEmpty())
    }

    @Test
    fun `cancel stops without reporting`() {
        val selection = FakeSelection(source, bounds)
        copier.start(selection, target, results::add)
        copier.cancel()
        server.scheduler.performTicks(TICKS)
        assertTrue(results.isEmpty() && selection.copied.isEmpty())
    }

    private companion object {
        const val TICKS = 50L
    }
}
