package party.morino.moripafishing.integrations.worldedit

import org.bukkit.Chunk
import org.bukkit.World
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.util.concurrent.CompletableFuture
import java.util.logging.Level

/**
 * 選択範囲を別のワールドへ、サーバーを止めないよう複数の tick に分けてコピーする。同時に実行できるのは 1 件。
 *
 * チャンクの列ごとにコピー元とコピー先を非同期でロードし、1 tick あたり [TICK_BUDGET_NANOS] を目安にセクション単位でコピーする。
 * メインスレッドから使う。
 *
 * @property plugin タスクとチャンクのチケットを持つプラグイン
 */
internal class RegionCopier(
    private val plugin: Plugin,
) {
    private var job: Job? = null

    /** コピー中かどうか。 */
    val isRunning: Boolean get() = job != null

    /** [selection] を [target] へコピーし始める。終わると、すべてコピーできたかどうかを [onFinish] に渡す。 */
    fun start(
        selection: Selection,
        target: World,
        onFinish: (Boolean) -> Unit,
    ) {
        check(job == null) { "a copy is already running" }
        job = Job(selection, target, onFinish)
    }

    /** コピー中なら中止する。完了は通知しない。 */
    fun cancel() {
        job?.stop()
        job = null
    }

    private inner class Job(
        private val selection: Selection,
        private val target: World,
        private val onFinish: (Boolean) -> Unit,
    ) {
        private val columns = ArrayDeque(selection.bounds.splitByChunk())
        private val sections = ArrayDeque<RegionBounds>()
        private var loading: CompletableFuture<List<Chunk>>? = null
        private var tickets = emptyList<Chunk>()
        private val task: BukkitTask = plugin.server.scheduler.runTaskTimer(plugin, Runnable { tick() }, 1L, 1L)

        fun stop() {
            task.cancel()
            release()
        }

        private fun tick() {
            runCatching { advance() }
                .onSuccess { done -> if (done) finish(true) }
                .onFailure { error ->
                    plugin.logger.log(Level.SEVERE, "Failed to copy the selection to ${target.key.asString()}", error)
                    finish(false)
                }
        }

        private fun finish(success: Boolean) {
            stop()
            job = null
            onFinish(success)
        }

        /** 時間の目安に達するかロード待ちになるまで進める。すべて終えたら `true`。 */
        private fun advance(): Boolean {
            listOf(selection.world, target).forEach {
                check(plugin.server.getWorld(it.uid) != null) { "world ${it.key.asString()} was unloaded" }
            }
            val deadline = System.nanoTime() + TICK_BUDGET_NANOS
            do {
                if (sections.isEmpty() && !nextColumn()) return columns.isEmpty() && loading == null
                selection.copy(sections.removeFirst(), target)
            } while (System.nanoTime() < deadline)
            return false
        }

        /** 次の列のロードを始めるか、ロードを終えた列をコピーの対象にする。コピーできる状態なら `true`。 */
        private fun nextColumn(): Boolean {
            release()
            val column = columns.firstOrNull()
            val chunks = column?.let { loading ?: load(it) }
            loading = chunks
            if (column == null || chunks?.isDone != true) return false
            tickets = chunks.join()
            tickets.forEach { it.world.addPluginChunkTicket(it.x, it.z, plugin) }
            loading = null
            columns.removeFirst()
            sections += column.splitBySection()
            return true
        }

        private fun load(column: RegionBounds): CompletableFuture<List<Chunk>> {
            val futures =
                listOf(selection.world, target).map { it.getChunkAtAsync(column.minX shr CHUNK_SHIFT, column.minZ shr CHUNK_SHIFT) }
            return CompletableFuture.allOf(*futures.toTypedArray()).thenApply { futures.map { it.join() } }
        }

        private fun release() {
            tickets.forEach { it.world.removePluginChunkTicket(it.x, it.z, plugin) }
            tickets = emptyList()
        }
    }

    private companion object {
        const val CHUNK_SHIFT = 4
        const val TICK_BUDGET_NANOS = 15_000_000L
    }
}
