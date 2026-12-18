package com.example.core.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

enum class SocketConnectionState {
  DISCONNECTED,
  CONNECTING,
  CONNECTED,
  PREVIEW_OFFLINE,
}

sealed interface RealtimeEvent {
  data class IncomingMessage(val chatId: String, val senderName: String, val body: String) : RealtimeEvent
  data class TypingChanged(val chatId: String, val isTyping: Boolean) : RealtimeEvent
  data class PresenceChanged(val userId: String, val isOnline: Boolean) : RealtimeEvent
  data class OfficialAlert(val title: String, val message: String) : RealtimeEvent
  data class WebRtcSignal(val fromUserId: String, val signalType: String, val sdpOrCandidate: String) : RealtimeEvent
}

class AuthBearerInterceptor(
  private val tokenProvider: () -> String?,
  private val environment: AwsBackendEnvironment = AwsBackendConfig.current(),
) : Interceptor {
  override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
    val original = chain.request()
    val builder = original.newBuilder()
    val token = tokenProvider()
    if (!token.isNullOrBlank()) {
      builder.header("Authorization", "Bearer $token")
    }
    builder.header("X-Cognito-Region", environment.cognitoRegion)
    if (environment.isCognitoConfigured) {
      builder.header("X-Cognito-Pool-Id", environment.cognitoUserPoolId)
      builder.header("X-Cognito-Client-Id", environment.cognitoClientId)
    }
    if (environment.isS3Configured) {
      builder.header("X-S3-Media-Bucket", environment.configuredS3Bucket)
    }
    return chain.proceed(builder.build())
  }
}

class RealtimeSocketClient(
  private val okHttpClient: OkHttpClient,
) {
  private val _connectionState = MutableStateFlow(SocketConnectionState.PREVIEW_OFFLINE)
  val connectionState: StateFlow<SocketConnectionState> = _connectionState.asStateFlow()

  private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 32)
  val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

  private var webSocket: WebSocket? = null

  fun connectIfConfigured(socketUrl: String, accessToken: String) {
    if (socketUrl.isBlank() || socketUrl.startsWith("YOUR_") || accessToken.isBlank()) {
      _connectionState.value = SocketConnectionState.PREVIEW_OFFLINE
      return
    }
    _connectionState.value = SocketConnectionState.CONNECTING
    val wsUrl = socketUrl
      .replace("https://", "wss://")
      .replace("http://", "ws://")
      .trimEnd('/') + "/socket.io/?EIO=4&transport=websocket"

    val request = Request.Builder()
      .url(wsUrl)
      .header("Authorization", "Bearer $accessToken")
      .build()

    webSocket?.close(1000, "Reconnecting")
    webSocket = okHttpClient.newWebSocket(
      request,
      object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
          // Engine.IO v4 / Socket.IO namespace connect packet
          webSocket.send("40")
          _connectionState.value = SocketConnectionState.CONNECTED
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
          // Engine.IO ping -> respond with pong
          if (text == "2") {
            webSocket.send("3")
            return
          }
          if (text.startsWith("42")) {
            parseSocketIoEvent(text.removePrefix("42"))
          }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
          _connectionState.value = SocketConnectionState.DISCONNECTED
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
          _connectionState.value = SocketConnectionState.PREVIEW_OFFLINE
        }
      },
    )
  }

  fun emitTyping(chatId: String, isTyping: Boolean) {
    emitEvent(
      event = "typing:status",
      payload = JSONObject().apply {
        put("chatId", chatId)
        put("isTyping", isTyping)
      },
    )
  }

  fun emitMessageRead(chatId: String, messageId: String) {
    emitEvent(
      event = "message:read",
      payload = JSONObject().apply {
        put("chatId", chatId)
        put("messageId", messageId)
      },
    )
  }

  fun emitWebRtcSignal(targetUserId: String, signalType: String, payloadJson: String) {
    emitEvent(
      event = "webrtc:signal",
      payload = JSONObject().apply {
        put("targetUserId", targetUserId)
        put("signalType", signalType)
        put("payload", payloadJson)
      },
    )
  }

  private fun emitEvent(event: String, payload: JSONObject) {
    val ws = webSocket ?: return
    val frame = JSONArray().apply {
      put(event)
      put(payload)
    }
    ws.send("42$frame")
  }

  private fun parseSocketIoEvent(rawArray: String) {
    runCatching {
      val array = JSONArray(rawArray)
      if (array.length() < 2) return
      val eventName = array.getString(0)
      val payload = array.getJSONObject(1)
      when (eventName) {
        "message:new" -> _events.tryEmit(
          RealtimeEvent.IncomingMessage(
            chatId = payload.optString("chatId"),
            senderName = payload.optString("senderName"),
            body = payload.optString("body"),
          )
        )
        "typing:status" -> _events.tryEmit(
          RealtimeEvent.TypingChanged(
            chatId = payload.optString("chatId"),
            isTyping = payload.optBoolean("isTyping", false),
          )
        )
        "presence:update" -> _events.tryEmit(
          RealtimeEvent.PresenceChanged(
            userId = payload.optString("userId"),
            isOnline = payload.optBoolean("isOnline", false),
          )
        )
        "alert:official" -> _events.tryEmit(
          RealtimeEvent.OfficialAlert(
            title = payload.optString("title"),
            message = payload.optString("message"),
          )
        )
        "webrtc:signal" -> _events.tryEmit(
          RealtimeEvent.WebRtcSignal(
            fromUserId = payload.optString("fromUserId"),
            signalType = payload.optString("signalType"),
            sdpOrCandidate = payload.optString("payload"),
          )
        )
      }
    }
  }

  fun disconnect() {
    webSocket?.close(1000, "User signed out")
    webSocket = null
    _connectionState.value = SocketConnectionState.DISCONNECTED
  }
}

object NetworkModule {
  fun provideMoshi(): Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  fun provideOkHttpClient(
    environment: AwsBackendEnvironment = AwsBackendConfig.current(),
    tokenProvider: () -> String?,
  ): OkHttpClient {
    val logging = HttpLoggingInterceptor().apply {
      level = HttpLoggingInterceptor.Level.BASIC
    }
    val timeoutSeconds = if (environment.isLocalDevApi) 4L else 15L
    return OkHttpClient.Builder()
      .addInterceptor(AuthBearerInterceptor(tokenProvider, environment))
      .addInterceptor(logging)
      .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()
  }

  fun provideApiService(
    environment: AwsBackendEnvironment,
    okHttpClient: OkHttpClient,
    moshi: Moshi,
  ): CampusOneApiService? {
    if (!environment.isApiConfigured) return null
    val normalizedUrl = environment.apiBaseUrl.trimEnd('/') + "/"
    return Retrofit.Builder()
      .baseUrl(normalizedUrl)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(CampusOneApiService::class.java)
  }
}
