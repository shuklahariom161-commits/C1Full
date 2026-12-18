package com.example.core.network

import com.example.BuildConfig
import java.net.URI

data class AwsBackendEnvironment(
  val apiBaseUrl: String,
  val cognitoRegion: String,
  val cognitoUserPoolId: String,
  val cognitoClientId: String,
  val socketIoUrl: String,
  val s3MediaBucket: String,
) {
  val isApiConfigured: Boolean
    get() = apiBaseUrl.isNotBlank() &&
      !apiBaseUrl.startsWith("YOUR_") &&
      (apiBaseUrl.startsWith("https://") || apiBaseUrl.startsWith("http://"))

  val isLocalDevApi: Boolean
    get() {
      if (!isApiConfigured) return false
      val host = runCatching { URI(apiBaseUrl).host?.lowercase().orEmpty() }.getOrDefault("")
      return host == "localhost" || host == "10.0.2.2" || host == "127.0.0.1"
    }

  val isCognitoConfigured: Boolean
    get() = cognitoUserPoolId.isNotBlank() &&
      !cognitoUserPoolId.startsWith("YOUR_") &&
      cognitoClientId.isNotBlank() &&
      !cognitoClientId.startsWith("YOUR_")

  val cognitoEndpointUrl: String
    get() = "https://cognito-idp.$cognitoRegion.amazonaws.com/"

  val isRealtimeConfigured: Boolean
    get() = socketIoUrl.isNotBlank() &&
      !socketIoUrl.startsWith("YOUR_") &&
      (socketIoUrl.startsWith("https://") || socketIoUrl.startsWith("http://") ||
        socketIoUrl.startsWith("wss://") || socketIoUrl.startsWith("ws://"))

  val isS3Configured: Boolean
    get() = configuredS3Bucket.isNotBlank()

  val isProductionReady: Boolean
    get() = isApiConfigured && !isLocalDevApi && isCognitoConfigured && isS3Configured

  val configuredS3Bucket: String
    get() = if (s3MediaBucket.isBlank() || s3MediaBucket.startsWith("YOUR_")) "" else s3MediaBucket
}

object AwsBackendConfig {
  fun current(): AwsBackendEnvironment = AwsBackendEnvironment(
    apiBaseUrl = BuildConfig.AWS_API_BASE_URL.trim(),
    cognitoRegion = BuildConfig.AWS_COGNITO_REGION.trim().ifEmpty { "ap-south-1" },
    cognitoUserPoolId = BuildConfig.AWS_COGNITO_USER_POOL_ID.trim(),
    cognitoClientId = BuildConfig.AWS_COGNITO_CLIENT_ID.trim(),
    socketIoUrl = BuildConfig.SOCKET_IO_URL.trim(),
    s3MediaBucket = BuildConfig.AWS_S3_MEDIA_BUCKET.trim(),
  )
}
