package io.github.akrishna87.mytorrents.engine

import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Runs the real libtorrent (its Linux build) without a network: nothing here needs a peer. */
class TorrentEngineTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val magnet = "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&dn=Test"

    private fun withEngine(state: File, use: suspend (TorrentEngine) -> Unit) {
        val engine = TorrentEngine(state)
        engine.start(EngineSettings(), networkAllowed = false)
        try {
            runBlocking { withTimeout(20_000) { use(engine) } }
        } finally {
            engine.stop()
        }
    }

    private suspend fun TorrentEngine.waitFor(what: (List<Torrent>) -> Boolean) = torrents.first(what)

    @Test
    fun `a paused torrent is remembered after a restart`() {
        val state = tmp.newFolder("state")
        var id = ""
        withEngine(state) {
            id = it.addMagnet(magnet, tmp.newFolder("downloads"))
            it.waitFor { list -> list.any { t -> t.id == id } }
            it.pause(id)
            it.waitFor { list -> list.single().status == Status.Paused }
        }
        withEngine(state) {
            val t = it.waitFor { list -> list.isNotEmpty() }.single()
            assertEquals(id, t.id)
            assertEquals(Status.Paused, t.status)
        }
    }

    @Test
    fun `a removed torrent stays removed, even while it is being saved`() {
        val state = tmp.newFolder("state")
        val downloads = tmp.newFolder("downloads")
        withEngine(state) {
            repeat(20) { i ->
                val id = it.addMagnet(magnet.replace("0123456789abcdef0123", "%020x".format(i)), downloads)
                it.waitFor { list -> list.any { t -> t.id == id } }
                it.pause(id) // starts a save
                it.remove(id, deleteFiles = false)
            }
        }
        assertEquals(emptyList<String>(), state.list()!!.filter { it.endsWith(".resume") })
    }

    @Test
    fun `bad links and files are refused`() = withEngine(tmp.newFolder("state")) {
        val dir = tmp.newFolder("downloads")
        assertTrue(runCatching { it.addMagnet("magnet:?dn=nothing", dir) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { it.addTorrentFile("not a torrent".toByteArray(), dir) }.exceptionOrNull() is IllegalArgumentException)
        assertFalse(it.torrents.value.isNotEmpty())
    }

    companion object {
        /** libtorrent4j loads its native library from a file, so unpack it from the test dependency. */
        @BeforeClass
        @JvmStatic
        fun unpackNativeLibrary() {
            val lib = File.createTempFile("libtorrent4j", ".so").apply { deleteOnExit() }
            TorrentEngineTest::class.java.getResourceAsStream("/lib/x86_64/libtorrent4j.so")!!.use { from ->
                lib.outputStream().use(from::copyTo)
            }
            System.setProperty("libtorrent4j.jni.path", lib.path)
        }
    }
}
