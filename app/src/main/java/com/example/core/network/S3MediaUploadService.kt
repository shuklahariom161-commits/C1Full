package com.example.core.network

import android.content.Context
import android.net.Uri
import com.example.core.model.AttachmentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class S3UploadResult(
  val objectKey: String,
  val bucket: String,
  val fileName: String,
)

/**
 * AWS S3 Media Upload Service wired from AWS_S3_MEDIA_BUCKET and CampusOneApiService.
 * Uses pre-signed S3 PUT URLs issued by the backend so no AWS IAM secrets ever ship in the APK.
 */
class S3MediaUploadService(
  private val environment: AwsBackendEnvironment,
  private val okHttpClient: OkHttpClient,
  private val apiService: CampusOneApiService?,
) {
  val isConfigured: Boolean
    get() = environment.isS3Configured && apiService != null

  suspend fun uploadAttachment(
    context: Context,
    uri: Uri,
    fileName: String,
    attachmentType: AttachmentType,
    scope: String = "chat-media",
  ): Result<S3UploadResult> = withContext(Dispatchers.IO) {
    val service = apiService
      ?: return@withContext Result.failure(IllegalStateException("AWS API Gateway is not configured."))
    val bucket = environment.configuredS3Bucket
    if (bucket.isBlank()) {
      return@withContext Result.failure(IllegalStateException("AWS_S3_MEDIA_BUCKET is not configured."))
    }

    runCatching {
      val contentType = context.contentResolver.getType(uri)
        ?: when (attachmentType) {
          AttachmentType.IMAGE -> "image/jpeg"
          AttachmentType.PDF -> "application/pdf"
          AttachmentType.VOICE_NOTE -> "audio/mp4"
        }

      val presigned = service.requestS3UploadUrl(
        PresignedUploadRequestDto(
          fileName = fileName,
          contentType = contentType,
          scope = scope,
          bucket = bucket,
        )
      )

      val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Unable to open selected attachment stream")

      val uploadRequest = Request.Builder()
        .url(presigned.uploadUrl)
        .header("Content-Type", contentType)
        .put(bytes.toRequestBody(contentType.toMediaTypeOrNull()))
        .build()

      okHttpClient.newCall(uploadRequest).execute().use { response ->
        if (!response.isSuccessful) {
          error("S3 upload failed with HTTP ${response.code}")
        }
      }

      S3UploadResult(
        objectKey = presigned.objectKey,
        bucket = bucket,
        fileName = fileName,
      )
    }
  }
}
