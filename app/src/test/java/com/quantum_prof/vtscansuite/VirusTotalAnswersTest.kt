package com.quantum_prof.vtscansuite

import android.app.Application
import com.quantum_prof.vtscansuite.data.remote.NoConnectionException
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import com.quantum_prof.vtscansuite.data.repository.VirusTotalRepositoryImpl
import com.quantum_prof.vtscansuite.di.NetworkModule
import com.quantum_prof.vtscansuite.scan.UploadGate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch

/** Was aus kaputten, leeren und ausbleibenden Antworten wird. Kein Test geht ins Netz. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class VirusTotalAnswersTest {
    private val requests = mutableListOf<Request>()
    private var answer: (Request) -> Pair<Int, String> = { 404 to "{}" }

    private val repository = VirusTotalRepositoryImpl(
        NetworkModule.provideVTScanApiService(
            OkHttpClient.Builder().addInterceptor { chain ->
                requests += chain.request()
                val (code, body) = answer(chain.request())
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("demo")
                    .body(body.toResponseBody("application/json".toMediaType())).build()
            }.build(),
            NetworkModule.provideJson()
        )
    )

    private fun errorOf(code: Int, body: String): Throwable = runBlocking {
        answer = { code to body }
        repository.getFileReport("demo", "hash").exceptionOrNull()!!
    }

    @Test
    fun brokenAnswers_becomeAPlainSentence_andNeverAnUpload() {
        for (body in listOf("", "<html>", """{"data":""", """{"error":{}}""", """{"data":[]}""", """{"data":{"attributes":{"names":3}}}""")) {
            val error = errorOf(200, body)
            assertEquals(body, "VirusTotal sent an answer Veto couldn't read.", error.message)
            assertFalse(UploadGate.isVerifiedUnknown(error))
        }
    }

    @Test
    fun missingParts_stillMakeAReport() = runBlocking {
        for (body in listOf("""{"data":{}}""", """{"data":{"id":"a","type":"file","attributes":null}}""")) {
            answer = { 200 to body }
            assertEquals(0, repository.getFileReport("demo", "hash").getOrThrow().data.attributes.lastAnalysisStats.total)
        }
    }

    @Test
    fun noConnection_saysSo() = runBlocking {
        for (cause in listOf(UnknownHostException("x"), SocketTimeoutException("x"))) {
            answer = { throw cause }
            val error = repository.getFileReport("demo", "hash").exceptionOrNull()
            assertTrue(error is NoConnectionException)
            assertEquals("No connection to VirusTotal.", error!!.message)
            assertFalse(UploadGate.isVerifiedUnknown(error))
        }
    }

    @Test
    fun httpErrors_keepTheirCode() {
        assertTrue(errorOf(429, "{}") is RateLimitException)
        assertEquals(500, (errorOf(500, "") as VtHttpException).code)
        assertTrue(UploadGate.isVerifiedUnknown(errorOf(404, "")))
    }

    @Test
    fun link_isNotSubmitted_whenTheLimitIsReached() = runBlocking {
        answer = { 429 to "{}" }
        assertTrue(repository.scanUrl("demo", "example.com").exceptionOrNull() is RateLimitException)
        assertEquals(listOf("GET"), requests.map { it.method })
    }

    @Test
    fun link_keepsItsScheme_howeverItIsWritten() = runBlocking {
        answer = { if (it.method == "GET") 404 to "{}" else 400 to "{}" }
        val sent = listOf("HTTPS://example.com", " example.com ", "http://example.com").map { url ->
            repository.scanUrl("demo", url)
            Buffer().also { requests.last().body!!.writeTo(it) }.readUtf8()
        }
        assertEquals(listOf("HTTPS%3A%2F%2F", "http%3A%2F%2F", "http%3A%2F%2F").map { "url=${it}example.com" }, sent)
    }

    @Test
    fun cancelling_isNotAFailure() = runBlocking {
        val asked = CompletableDeferred<Unit>()
        val hold = CountDownLatch(1)
        answer = { asked.complete(Unit); hold.await(); 200 to "{}" }
        var returned = false
        val call = async(Dispatchers.IO) { repository.getFileReport("demo", "hash").also { returned = true } }
        asked.await()
        call.cancelAndJoin()
        hold.countDown()
        assertFalse(returned)
    }
}
