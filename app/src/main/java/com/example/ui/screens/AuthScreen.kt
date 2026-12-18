package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AuthStep
import com.example.core.model.ThemeMode
import com.example.core.model.UserRole
import com.example.ui.state.CampusOneUiState
import com.example.ui.state.ProfileOnboardingData
import com.example.ui.theme.CampusTeal600
import com.example.ui.theme.MitsNavy900

@Composable
fun AuthScreen(
  state: CampusOneUiState,
  onEmailChange: (String) -> Unit,
  onSubmitEmail: () -> Unit,
  onOtpChange: (String) -> Unit,
  onSubmitOtp: () -> Unit,
  onCompleteOnboarding: (ProfileOnboardingData) -> Unit,
  onBackToEmail: () -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onEnterPreviewMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = when (state.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    val isWideLayout = maxWidth >= 820.dp

    if (isWideLayout) {
      Row(modifier = Modifier.fillMaxSize()) {
        // Left Campus Hero Panel on Tablet / Wide Layouts
        Box(
          modifier = Modifier
            .weight(0.46f)
            .fillMaxHeight(),
        ) {
          CampusHeroBackdrop(
            isDark = isDark,
            onToggleTheme = {
              onThemeModeChange(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
            },
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Right Centered Login Card
        Box(
          modifier = Modifier
            .weight(0.54f)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 32.dp, vertical = 28.dp),
          contentAlignment = Alignment.Center,
        ) {
          AuthStepContainer(
            state = state,
            onEmailChange = onEmailChange,
            onSubmitEmail = onSubmitEmail,
            onOtpChange = onOtpChange,
            onSubmitOtp = onSubmitOtp,
            onCompleteOnboarding = onCompleteOnboarding,
            onBackToEmail = onBackToEmail,
            onEnterPreviewMode = onEnterPreviewMode,
            modifier = Modifier.widthIn(max = 460.dp),
          )
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(236.dp),
        ) {
          CampusHeroBackdrop(
            isDark = isDark,
            onToggleTheme = {
              onThemeModeChange(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
            },
            modifier = Modifier.fillMaxSize(),
          )
        }

        AuthStepContainer(
          state = state,
          onEmailChange = onEmailChange,
          onSubmitEmail = onSubmitEmail,
          onOtpChange = onOtpChange,
          onSubmitOtp = onSubmitOtp,
          onCompleteOnboarding = onCompleteOnboarding,
          onBackToEmail = onBackToEmail,
          onEnterPreviewMode = onEnterPreviewMode,
          modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        )
      }
    }
  }
}

@Composable
private fun CampusHeroBackdrop(
  isDark: Boolean,
  onToggleTheme: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier) {
    Image(
      painter = painterResource(id = R.drawable.img_mits_campus_hero),
      contentDescription = stringResource(id = R.string.cd_campus_hero),
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              MitsNavy900.copy(alpha = 0.58f),
              MitsNavy900.copy(alpha = 0.92f),
            )
          )
        ),
    )

    // Subtle Light/Dark Theme Switcher
    Surface(
      color = Color.White.copy(alpha = 0.14f),
      shape = CircleShape,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .statusBarsPadding()
        .padding(16.dp),
    ) {
      IconButton(
        onClick = onToggleTheme,
        modifier = Modifier.testTag("auth_theme_toggle"),
      ) {
        Icon(
          imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
          contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
          tint = Color.White,
        )
      }
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .padding(horizontal = 24.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.Bottom,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          painter = painterResource(id = R.drawable.ic_campus_one_logo),
          contentDescription = stringResource(id = R.string.cd_app_logo),
          modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp)),
          contentScale = ContentScale.Crop,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column {
          Text(
            text = "Campus One – MITS Gwalior",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Welcome to Campus One",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
          )
        }
      }
    }
  }
}

@Composable
private fun AuthStepContainer(
  state: CampusOneUiState,
  onEmailChange: (String) -> Unit,
  onSubmitEmail: () -> Unit,
  onOtpChange: (String) -> Unit,
  onSubmitOtp: () -> Unit,
  onCompleteOnboarding: (ProfileOnboardingData) -> Unit,
  onBackToEmail: () -> Unit,
  onEnterPreviewMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    AnimatedContent(
      targetState = state.authStep,
      label = "auth_step_transition",
    ) { step ->
      when (step) {
        is AuthStep.EmailEntry -> {
          SingleEmailLoginCard(
            state = state,
            onEmailChange = onEmailChange,
            onSubmitEmail = onSubmitEmail,
            onEnterPreviewMode = onEnterPreviewMode,
          )
        }
        is AuthStep.EmailVerification -> {
          BackHandler { onBackToEmail() }
          EmailVerificationCard(
            step = step,
            otpInput = state.authOtpInput,
            isLoading = state.isAuthLoading,
            error = state.authError,
            onOtpChange = onOtpChange,
            onSubmitOtp = onSubmitOtp,
            onBack = onBackToEmail,
          )
        }
        is AuthStep.ProfileOnboarding -> {
          BackHandler { onBackToEmail() }
          FirstTimeProfileSetupScreen(
            step = step,
            isLoading = state.isAuthLoading,
            error = state.authError,
            onComplete = onCompleteOnboarding,
            onBack = onBackToEmail,
          )
        }
      }
    }
  }
}

@Composable
private fun SingleEmailLoginCard(
  state: CampusOneUiState,
  onEmailChange: (String) -> Unit,
  onSubmitEmail: () -> Unit,
  onEnterPreviewMode: () -> Unit,
) {
  val isDomainValid = UserRole.isValidCollegeDomain(state.authEmailInput)

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(24.dp),
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Enter Your College Email",
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = "Use your official MITS college email to continue.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedTextField(
        value = state.authEmailInput,
        onValueChange = onEmailChange,
        placeholder = { Text("yourname@mitsgwl.ac.in") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Email,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        trailingIcon = {
          if (isDomainValid) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = "Valid MITS college email",
              tint = CampusTeal600,
            )
          }
        },
        isError = state.authError != null,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Email,
          imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
          onDone = { if (!state.isAuthLoading) onSubmitEmail() }
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("auth_email_input"),
      )

      state.authError?.let { err ->
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = onSubmitEmail,
        enabled = !state.isAuthLoading,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("auth_continue_button"),
      ) {
        if (state.isAuthLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text("Verifying...")
        } else {
          Text(
            text = "Continue",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      }

      state.authNotice?.let { notice ->
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = notice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            TextButton(
              onClick = onEnterPreviewMode,
              modifier = Modifier
                .align(Alignment.End)
                .testTag("open_ui_preview_button"),
            ) {
              Text("Open UI Preview")
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.VerifiedUser,
          contentDescription = null,
          tint = CampusTeal600,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Secured by AWS Cognito • Role verified on backend",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun EmailVerificationCard(
  step: AuthStep.EmailVerification,
  otpInput: String,
  isLoading: Boolean,
  error: String?,
  onOtpChange: (String) -> Unit,
  onSubmitOtp: () -> Unit,
  onBack: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(24.dp),
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("otp_back_button")) {
          Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column {
          Text(
            text = if (step.isReturningUser) "Verify Login" else "Verify Your Email",
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text = step.email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = "Enter the 8-digit AWS Cognito verification code sent to your MITS email.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = otpInput,
        onValueChange = onOtpChange,
        placeholder = { Text("8-digit code") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("auth_otp_input"),
      )

      error?.let {
        Text(
          text = it,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = onSubmitOtp,
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("auth_verify_otp_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text("Verify & Continue")
        }
      }
    }
  }
}
