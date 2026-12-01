package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DoctorModel
import com.example.model.UiState
import com.example.model.UserModel
import com.example.ui.components.DoctorAvatar
import com.example.ui.components.LiquidGlassTopHeader
import com.example.ui.theme.DoctorCareTheme
import com.example.ui.viewmodel.PatientViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun HomeScreen(
    user: UserModel,
    viewModel: PatientViewModel,
    hazeState: HazeState,
    bottomOverlayPadding: Dp,
    onDoctorSelected: (DoctorModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DoctorCareTheme.palette
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedSpecialty by viewModel.selectedSpecialty.collectAsStateWithLifecycle()
    val doctorsState by viewModel.filteredDoctorsState.collectAsStateWithLifecycle()

    val firstName = user.name.trim()
        .split(Regex("\\s+"))
        .firstOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: user.email.substringBefore("@").ifBlank { "there" }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val activeCount = (doctorsState as? UiState.Success)?.data?.count { it.active } ?: 0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Scrollable content marks itself as hazeSource so cards glide behind both top & bottom liquid glass pills
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTopPadding + 92.dp,
                bottom = navBottomPadding + bottomOverlayPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_doctor_hint),
                            color = palette.muted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.muted
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { viewModel.updateSearchQuery("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = stringResource(R.string.clear_search),
                                    tint = palette.muted
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.cardSurface,
                        unfocusedContainerColor = palette.cardSurface,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doctor_search_input")
                )
            }

            item(key = "specialty_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(DoctorModel.SPECIALTIES, key = { it }) { specialty ->
                        val selected = selectedSpecialty == specialty
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectSpecialty(specialty) },
                            label = {
                                Text(
                                    text = specialty,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = palette.cardSurface,
                                labelColor = palette.ink,
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = palette.cardBorder,
                                selectedBorderColor = palette.primary
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("specialty_chip_${specialty.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            item(key = "section_header") {
                Text(
                    text = stringResource(R.string.doctors_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            when (val state = doctorsState) {
                is UiState.Loading -> {
                    item(key = "loading_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "error_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.message,
                                color = palette.danger,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        item(key = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.SearchOff,
                                        contentDescription = null,
                                        tint = palette.muted,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (searchQuery.isBlank() && selectedSpecialty == "All") {
                                            stringResource(R.string.no_doctors_yet)
                                        } else {
                                            stringResource(R.string.no_matching_doctors)
                                        },
                                        color = palette.muted,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.data, key = { it.id }) { doctor ->
                            DoctorCard(
                                doctor = doctor,
                                onBookClick = { onDoctorSelected(doctor) }
                            )
                        }
                    }
                }
            }
        }

        // Floating pill liquid-glass top header
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            LiquidGlassTopHeader(hazeState = hazeState) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hello, $firstName",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.find_your_doctor),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = palette.glassActivePillBg,
                        border = BorderStroke(1.dp, palette.glassActivePillBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.success)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$activeCount ready",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.glassActiveContent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoctorCard(
    doctor: DoctorModel,
    onBookClick: () -> Unit
) {
    val palette = DoctorCareTheme.palette
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doctor_card_${doctor.id}")
            .clickable(enabled = doctor.active, onClick = onBookClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DoctorAvatar(
                name = doctor.name,
                avatarUrl = doctor.avatarUrl,
                size = 56.dp,
                containerColor = palette.tint,
                contentColor = palette.glassActiveContent,
                showStatusDot = true,
                isOnline = doctor.active
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doctor.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = doctor.specialty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (doctor.clinicAddress.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = doctor.clinicAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onBookClick,
                enabled = doctor.active,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = Color.White,
                    disabledContainerColor = palette.disabled,
                    disabledContentColor = palette.muted
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                    .testTag("book_doctor_button_${doctor.id}")
            ) {
                Text(
                    text = stringResource(R.string.book),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
