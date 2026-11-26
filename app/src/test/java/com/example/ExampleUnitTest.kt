package com.example

import com.example.data.local.AppPreferences
import com.example.data.remote.NetworkModule
import com.example.ui.VideoFilter
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedInputStream
import java.net.ServerSocket
import kotlin.concurrent.thread

class ExampleUnitTest {
  @Test
  fun normalizeUrl_addsTrailingSlashAndScheme() {
    assertEquals(
      "https://api.example.com/",
      AppPreferences.normalizeUrl("https://api.example.com")
    )
    assertEquals(
      "http://192.168.1.10:3000/",
      AppPreferences.normalizeUrl("192.168.1.10:3000")
    )
  }

  @Test
  fun videoFilter_containsExpectedStylesAndApiValues() {
    assertEquals("none", VideoFilter.NONE.apiValue)
    assertEquals("black_and_white", VideoFilter.BLACK_AND_WHITE.apiValue)
    assertEquals("Black & White", VideoFilter.BLACK_AND_WHITE.labelEn)
    assertEquals("vintage", VideoFilter.VINTAGE.apiValue)
    assertEquals("Vintage", VideoFilter.VINTAGE.labelEn)
    assertEquals("cyberpunk", VideoFilter.CYBERPUNK.apiValue)
    assertEquals("Cyberpunk", VideoFilter.CYBERPUNK.labelEn)
    assertEquals("warm_film", VideoFilter.WARM_FILM.apiValue)
  }

  @Test
  fun apiService_sendsFilterPartInMultipartGenerationRequest() = runBlocking {
    var capturedRequest = ""
    val server = ServerSocket(0)
    val port = server.localPort
    val serverThread = thread {
      server.accept().use { socket ->
        val input = BufferedInputStream(socket.getInputStream())
        val buffer = ByteArray(8192)
        val sb = StringBuilder()
        while (true) {
          val read = input.read(buffer)
          if (read <= 0) break
          sb.append(String(buffer, 0, read, Charsets.UTF_8))
          if (sb.contains("cyberpunk") && sb.endsWith("--\r\n")) break
          if (input.available() == 0 && sb.contains("Content-Length:")) {
            Thread.sleep(50)
            if (input.available() == 0) break
          }
        }
        capturedRequest = sb.toString()

        val json = """{"jobId":"job-123","status":"queued","progress":5,"stageMessage":"Queued"}"""
        val response = buildString {
          append("HTTP/1.1 202 Accepted\r\n")
          append("Content-Type: application/json\r\n")
          append("Content-Length: ${json.toByteArray().size}\r\n")
          append("Connection: close\r\n\r\n")
          append(json)
        }
        socket.getOutputStream().write(response.toByteArray())
        socket.getOutputStream().flush()
      }
    }

    try {
      val api = NetworkModule.createApiService("http://127.0.0.1:$port/")
      val textType = "text/plain".toMediaType()
      val res = api.startGeneration(
        prompt = "Neon street in rain".toRequestBody(textType),
        aspectRatio = "9:16".toRequestBody(textType),
        duration = "6".toRequestBody(textType),
        musicMode = "ai_music".toRequestBody(textType),
        musicStyle = "cinematic".toRequestBody(textType),
        musicPrompt = "".toRequestBody(textType),
        filter = VideoFilter.CYBERPUNK.apiValue.toRequestBody(textType),
        image = null
      )
      serverThread.join(3000)
      assertEquals("job-123", res.jobId)
      assertTrue(
        "Expected multipart body to contain filter=cyberpunk",
        capturedRequest.contains("name=\"filter\"") && capturedRequest.contains("cyberpunk")
      )
    } finally {
      server.close()
    }
  }
}
