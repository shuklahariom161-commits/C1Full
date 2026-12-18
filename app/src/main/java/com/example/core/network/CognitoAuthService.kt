package com.example.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class CognitoChallengeResponse(
  val challengeName: String,
  val session: String,
)

data class CognitoTokenBundle(
  val accessToken: String,
  val idToken: String,
  val refreshToken: String,
  val expiresInSeconds: Int,
)

/**
 * Direct AWS Cognito Identity Provider client wired from BuildConfig environment variables:
 * AWS_COGNITO_REGION, AWS_COGNITO_USER_POOL_ID, and AWS_COGNITO_CLIENT_ID.
 * Used alongside the API Gateway RBAC endpoints so OTP verification and token refresh
 * seamlessly integrate with AWS Cognito User Pools.
 */
class CognitoAuthService(
  private val environment: AwsBackendEnvironment,
  private val okHttpClient: OkHttpClient,
) {
  val isConfigured: Boolean
    get() = environment.isCognitoConfigured

  val endpointUrl: String
    get() = environment.cognitoEndpointUrl

  suspend fun initiateEmailOtpChallenge(email: String): Result<CognitoChallengeResponse> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(
          IllegalStateException("AWS Cognito Pool ID / Client ID not configured.")
        )
      }
      runCatching {
        val payload = JSONObject().apply {
          put("AuthFlow", "USER_AUTH")
          put("ClientId", environment.cognitoClientId)
          put(
            "AuthParameters",
            JSONObject().apply {
              put("USERNAME", email.trim().lowercase())
              put("PREFERRED_CHALLENGE", "EMAIL_OTP")
            },
          )
        }
        val request = Request.Builder()
          .url(endpointUrl)
          .header("Content-Type", "application/x-amz-json-1.1")
          .header("X-Amz-Target", "AWSCognitoIdentityProviderService.InitiateAuth")
          .post(payload.toString().toRequestBody(AMZ_JSON_MEDIA_TYPE))
          .build()

        okHttpClient.newCall(request).execute().use { response ->
          val bodyString = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            error(parseCognitoError(bodyString, "Cognito InitiateAuth failed (${response.code})"))
          }
          val json = JSONObject(bodyString)
          CognitoChallengeResponse(
            challengeName = json.optString("ChallengeName", "EMAIL_OTP"),
            session = json.optString("Session", ""),
          )
        }
      }
    }

  suspend fun verifyEmailOtpChallenge(
    email: String,
    otpCode: String,
    session: String,
  ): Result<CognitoTokenBundle> = withContext(Dispatchers.IO) {
    if (!isConfigured) {
      return@withContext Result.failure(
        IllegalStateException("AWS Cognito Pool ID / Client ID not configured.")
      )
    }
    runCatching {
      val payload = JSONObject().apply {
        put("ChallengeName", "EMAIL_OTP")
        put("ClientId", environment.cognitoClientId)
        put("Session", session)
        put(
          "ChallengeResponses",
          JSONObject().apply {
            put("USERNAME", email.trim().lowercase())
            put("EMAIL_OTP_CODE", otpCode.trim())
          },
        )
      }
      val request = Request.Builder()
        .url(endpointUrl)
        .header("Content-Type", "application/x-amz-json-1.1")
        .header("X-Amz-Target", "AWSCognitoIdentityProviderService.RespondToAuthChallenge")
        .post(payload.toString().toRequestBody(AMZ_JSON_MEDIA_TYPE))
        .build()

      okHttpClient.newCall(request).execute().use { response ->
        val bodyString = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          error(parseCognitoError(bodyString, "Cognito OTP verification failed (${response.code})"))
        }
        val authResult = JSONObject(bodyString).getJSONObject("AuthenticationResult")
        CognitoTokenBundle(
          accessToken = authResult.getString("AccessToken"),
          idToken = authResult.optString("IdToken", ""),
          refreshToken = authResult.optString("RefreshToken", ""),
          expiresInSeconds = authResult.optInt("ExpiresIn", 3600),
        )
      }
    }
  }

  private fun parseCognitoError(rawBody: String, fallback: String): String {
    return runCatching {
      val json = JSONObject(rawBody)
      json.optString("message").ifBlank { json.optString("__type", fallback) }
    }.getOrDefault(fallback)
  }

  companion object {
    private val AMZ_JSON_MEDIA_TYPE = "application/x-amz-json-1.1; charset=utf-8".toMediaType()
  }
}
