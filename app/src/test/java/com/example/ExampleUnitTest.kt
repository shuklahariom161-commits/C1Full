package com.example

import com.example.core.data.AuthInitiationResult
import com.example.core.data.CampusRepository
import com.example.core.data.PreviewCampusCatalog
import com.example.core.model.AttachmentType
import com.example.core.model.CallMode
import com.example.core.model.UpdateCategory
import com.example.core.model.UserRole
import com.example.core.network.AwsBackendEnvironment
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `college email domain rules map student faculty and alumni accurately`() {
    assertTrue(UserRole.isValidCollegeDomain("student@mitsgwl.ac.in"))
    assertTrue(UserRole.isValidCollegeDomain("prof@mitsgwalior.in"))
    assertTrue(UserRole.isValidCollegeDomain("alumnus@mitsgwl.in"))

    assertFalse(UserRole.isValidCollegeDomain("external@gmail.com"))
    assertFalse(UserRole.isValidCollegeDomain("@mitsgwl.ac.in"))
    assertFalse(UserRole.isValidCollegeDomain("invalid email@mitsgwl.ac.in"))

    assertEquals(UserRole.STUDENT, UserRole.inferRoleForEmail("aarav@mitsgwl.ac.in"))
    assertEquals(UserRole.FACULTY, UserRole.inferRoleForEmail("r.verma@mitsgwalior.in"))
    assertEquals(UserRole.ALUMNI, UserRole.inferRoleForEmail("ananya@mitsgwl.in"))
    assertNull(UserRole.inferRoleForEmail("someone@gmail.com"))
  }

  @Test
  fun `aws backend environment validates placeholders, localhost dev, and production readiness`() {
    val placeholderEnv = AwsBackendEnvironment(
      apiBaseUrl = "YOUR_AWS_API_BASE_URL",
      cognitoRegion = "ap-south-1",
      cognitoUserPoolId = "YOUR_COGNITO_USER_POOL_ID",
      cognitoClientId = "YOUR_COGNITO_CLIENT_ID",
      socketIoUrl = "YOUR_SOCKET_IO_URL",
      s3MediaBucket = "YOUR_S3_MEDIA_BUCKET",
    )
    assertFalse(placeholderEnv.isApiConfigured)
    assertFalse(placeholderEnv.isLocalDevApi)
    assertFalse(placeholderEnv.isCognitoConfigured)
    assertFalse(placeholderEnv.isRealtimeConfigured)
    assertFalse(placeholderEnv.isS3Configured)
    assertFalse(placeholderEnv.isProductionReady)
    assertEquals("", placeholderEnv.configuredS3Bucket)

    val localDevEnv = AwsBackendEnvironment(
      apiBaseUrl = "http://10.0.2.2:4000",
      cognitoRegion = "ap-south-1",
      cognitoUserPoolId = "ap-south-1_abc123",
      cognitoClientId = "client123",
      socketIoUrl = "http://10.0.2.2:4000",
      s3MediaBucket = "mits-dev-media",
    )
    assertTrue(localDevEnv.isApiConfigured)
    assertTrue(localDevEnv.isLocalDevApi)
    assertFalse(localDevEnv.isProductionReady)

    val prodEnv = localDevEnv.copy(
      apiBaseUrl = "https://api.campusone.mitsgwl.ac.in",
      socketIoUrl = "wss://rt.campusone.mitsgwl.ac.in",
      s3MediaBucket = "mits-campusone-media-prod",
    )
    assertFalse(prodEnv.isLocalDevApi)
    assertTrue(prodEnv.isS3Configured)
    assertTrue(prodEnv.isProductionReady)
    assertEquals("https://cognito-idp.ap-south-1.amazonaws.com/", prodEnv.cognitoEndpointUrl)
  }

  @Test
  fun `unreachable localhost api triggers graceful offline preview fallback`() = runTest {
    val repo = CampusRepository(
      environment = AwsBackendEnvironment(
        apiBaseUrl = "http://127.0.0.1:59999",
        cognitoRegion = "ap-south-1",
        cognitoUserPoolId = "YOUR_COGNITO_USER_POOL_ID",
        cognitoClientId = "YOUR_COGNITO_CLIENT_ID",
        socketIoUrl = "YOUR_SOCKET_IO_URL",
        s3MediaBucket = "YOUR_S3_MEDIA_BUCKET",
      )
    )
    val result = repo.initiateCollegeAuth("student@mitsgwl.ac.in")
    assertTrue(result is AuthInitiationResult.LocalOfflineFallback)
    val fallback = result as AuthInitiationResult.LocalOfflineFallback
    assertEquals(UserRole.STUDENT, fallback.inferredRole)
  }

  @Test
  fun `preview catalog provides complete datasets for all five sections`() {
    assertTrue(PreviewCampusCatalog.initialChats().isNotEmpty())
    assertTrue(PreviewCampusCatalog.initialStories().isNotEmpty())
    assertTrue(PreviewCampusCatalog.initialUpdates().any { it.category == UpdateCategory.CENTRAL })
    assertTrue(PreviewCampusCatalog.initialUpdates().any { it.category == UpdateCategory.FACULTY })
    assertTrue(PreviewCampusCatalog.initialUpdates().any { it.category == UpdateCategory.BRANCH })
    val communities = PreviewCampusCatalog.initialCommunities()
    assertTrue(communities.any { it.name.contains("CSE") })
    assertTrue(communities.any { it.name.contains("IT") })
    assertTrue(PreviewCampusCatalog.initialNotifications().isNotEmpty())
  }

  @Test
  fun `role-aware profiles and rich chat attachments contain expected metadata`() {
    val student = PreviewCampusCatalog.profileForRole(UserRole.STUDENT)
    assertTrue(student.isVerified)
    assertTrue(student.semester.isNotBlank())
    assertTrue(student.batch.isNotBlank())

    val faculty = PreviewCampusCatalog.profileForRole(UserRole.FACULTY)
    assertTrue(faculty.designation.isNotBlank())
    assertTrue(faculty.officeHours.isNotBlank())

    val alumni = PreviewCampusCatalog.profileForRole(UserRole.ALUMNI)
    assertTrue(alumni.graduationYear.isNotBlank())
    assertTrue(alumni.currentCompanyRole.isNotBlank())
    assertTrue(alumni.isOpenToMentorship)

    val allMessages = PreviewCampusCatalog.initialMessages().values.flatten()
    assertTrue(allMessages.any { it.attachmentType == AttachmentType.PDF })
    assertTrue(allMessages.any { it.attachmentType == AttachmentType.VOICE_NOTE && (it.voiceDurationSec ?: 0) > 0 })
    assertEquals(2, CallMode.entries.size)
  }
}
