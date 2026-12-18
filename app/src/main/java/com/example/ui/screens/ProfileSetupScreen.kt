package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AuthStep
import com.example.core.model.UserRole
import com.example.ui.components.RoleBadge
import com.example.ui.state.ProfileOnboardingData
import com.example.ui.theme.CampusTeal600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstTimeProfileSetupScreen(
  step: AuthStep.ProfileOnboarding,
  isLoading: Boolean,
  error: String?,
  onComplete: (ProfileOnboardingData) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var fullName by remember(step.email) { mutableStateOf("") }
  var department by remember(step.email) { mutableStateOf("Computer Science & Engineering") }
  var institutionalId by remember(step.email) { mutableStateOf("") }
  var bio by remember(step.email) { mutableStateOf("") }

  // Role-specific fields
  var semester by remember(step.email) { mutableStateOf("6th Semester") }
  var batch by remember(step.email) { mutableStateOf("2023–2027") }
  var designation by remember(step.email) { mutableStateOf("") }
  var officeHours by remember(step.email) { mutableStateOf("Mon–Fri • 2:30 PM – 4:30 PM") }
  var graduationYear by remember(step.email) { mutableStateOf("Class of 2022") }
  var currentCompanyRole by remember(step.email) { mutableStateOf("") }
  var isOpenToMentorship by remember(step.email) { mutableStateOf(true) }

  val quickBranches = listOf("CSE", "IT", "ECE", "Mechanical", "Civil", "Electrical")

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(24.dp),
    tonalElevation = 2.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("first_time_profile_setup_card"),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("onboarding_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "First-Time Profile Setup",
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text = "Verified via AWS Cognito",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Verified email + server-assigned role summary
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Verified email",
            tint = CampusTeal600,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = step.email,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
          )
          RoleBadge(role = step.selectedRole)
        }
      }

      OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = { Text("Full Name") },
        placeholder = { Text("e.g. Aarav Sharma") },
        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_name_input"),
      )

      OutlinedTextField(
        value = department,
        onValueChange = { department = it },
        label = { Text("Department / Branch") },
        leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_dept_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        quickBranches.forEach { branch ->
          val fullDeptName = when (branch) {
            "CSE" -> "Computer Science & Engineering"
            "IT" -> "Information Technology"
            "ECE" -> "Electronics & Communication"
            "Mechanical" -> "Mechanical Engineering"
            "Civil" -> "Civil Engineering"
            else -> "Electrical Engineering"
          }
          FilterChip(
            selected = department.equals(fullDeptName, ignoreCase = true) ||
              department.equals(branch, ignoreCase = true),
            onClick = { department = fullDeptName },
            label = { Text(branch) },
          )
        }
      }

      OutlinedTextField(
        value = institutionalId,
        onValueChange = { institutionalId = it },
        label = {
          Text(
            when (step.selectedRole) {
              UserRole.STUDENT -> "MITS Enrollment Number"
              UserRole.FACULTY -> "Faculty Employee ID"
              UserRole.ALUMNI -> "Alumni Roll / Enrollment Number"
              UserRole.ADMIN -> "Administrative Staff ID"
            }
          )
        },
        placeholder = {
          Text(
            when (step.selectedRole) {
              UserRole.STUDENT -> "e.g. 0901CS231045"
              UserRole.FACULTY -> "e.g. FAC-CSE-0142"
              UserRole.ALUMNI -> "e.g. 0901IT171019"
              UserRole.ADMIN -> "e.g. ADM-MITS-001"
            }
          )
        },
        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_id_input"),
      )

      when (step.selectedRole) {
        UserRole.STUDENT -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = semester,
              onValueChange = { semester = it },
              label = { Text("Semester") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("onboarding_semester_input"),
            )
            OutlinedTextField(
              value = batch,
              onValueChange = { batch = it },
              label = { Text("Batch") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("onboarding_batch_input"),
            )
          }
        }
        UserRole.FACULTY -> {
          OutlinedTextField(
            value = designation,
            onValueChange = { designation = it },
            label = { Text("Designation") },
            placeholder = { Text("e.g. Associate Professor") },
            leadingIcon = { Icon(Icons.Rounded.WorkOutline, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_designation_input"),
          )
          OutlinedTextField(
            value = officeHours,
            onValueChange = { officeHours = it },
            label = { Text("Office Hours") },
            leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_office_hours_input"),
          )
        }
        UserRole.ALUMNI -> {
          OutlinedTextField(
            value = graduationYear,
            onValueChange = { graduationYear = it },
            label = { Text("Graduation Year") },
            placeholder = { Text("e.g. Class of 2021") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_grad_year_input"),
          )
          OutlinedTextField(
            value = currentCompanyRole,
            onValueChange = { currentCompanyRole = it },
            label = { Text("Current Company & Role") },
            placeholder = { Text("e.g. Senior SDE, Bengaluru") },
            leadingIcon = { Icon(Icons.Rounded.WorkOutline, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_company_input"),
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.VolunteerActivism,
                contentDescription = null,
                tint = CampusTeal600,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Open to Student Mentorship",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Let MITS students message you for career guidance",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = isOpenToMentorship,
                onCheckedChange = { isOpenToMentorship = it },
                modifier = Modifier.testTag("onboarding_mentorship_switch"),
              )
            }
          }
        }
        UserRole.ADMIN -> {
          OutlinedTextField(
            value = designation,
            onValueChange = { designation = it },
            label = { Text("Administrative Role") },
            placeholder = { Text("e.g. Central IT Coordinator") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_designation_input"),
          )
        }
      }

      OutlinedTextField(
        value = bio,
        onValueChange = { bio = it },
        label = { Text("Short Campus Bio (Optional)") },
        maxLines = 3,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_bio_input"),
      )

      error?.let {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = {
          val resolvedAcademicLabel = when (step.selectedRole) {
            UserRole.STUDENT -> "$semester ($batch)".trim()
            UserRole.FACULTY -> designation.ifBlank { "Faculty Member" }
            UserRole.ALUMNI -> "$graduationYear • ${currentCompanyRole.ifBlank { "MITS Alumni" }}"
            UserRole.ADMIN -> designation.ifBlank { "Institute Governance" }
          }
          onComplete(
            ProfileOnboardingData(
              fullName = fullName,
              department = department,
              academicLabel = resolvedAcademicLabel,
              institutionalId = institutionalId,
              bio = bio,
              semester = semester,
              batch = batch,
              designation = designation,
              officeHours = officeHours,
              graduationYear = graduationYear,
              currentCompanyRole = currentCompanyRole,
              isOpenToMentorship = isOpenToMentorship,
            )
          )
        },
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("onboarding_submit_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Saving Profile...")
        } else {
          Text(
            text = "Complete Setup",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      }

      TextButton(
        onClick = onBack,
        modifier = Modifier.align(Alignment.CenterHorizontally),
      ) {
        Text("Use a different college email")
      }
    }
  }
}
