package party.morino.moripafishing.integrations.worldedit

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockbukkit.mockbukkit.MockBukkit
import java.io.File

class MoripaFishingWorldEditPluginTest {
    @BeforeEach
    fun setUp() {
        MockBukkit.mock()
        // paper-plugin.yml の必須依存を満たすため、代わりのプラグインを先に用意する
        MockBukkit.createMockPlugin("MoripaFishing")
        MockBukkit.createMockPlugin("WorldEdit")
    }

    @AfterEach
    fun tearDown() {
        MockBukkit.unmock()
    }

    @Test
    fun `writes the default config on enable`() {
        val plugin = MockBukkit.load(MoripaFishingWorldEditPlugin::class.java)
        assertTrue(File(plugin.dataFolder, "config.yml").readText().contains("maxBlocks"))
    }
}
