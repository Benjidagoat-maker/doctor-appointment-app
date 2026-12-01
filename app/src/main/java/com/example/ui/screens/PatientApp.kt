package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.model.UserModel
import com.example.ui.components.DoctorCareBackdrop
import com.example.ui.components.GlassNavDestination
import com.example.ui.components.LiquidGlassBottomNavBar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.DoctorCareTheme
import com.example.ui.viewmodel.PatientUiEvent
import com.example.ui.viewmodel.PatientViewModel
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object AppointmentsRoute

@Serializable
data class DoctorDetailsRoute(val doctorId: String)

@Composable
fun PatientApp(
    user: UserModel,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: PatientViewModel = viewModel(
        key = "patient_${user.uid}",
        factory = PatientViewModel.factory(user.uid, context)
    )

    val palette = DoctorCareTheme.palette
    val hazeState = rememberHazeState()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isDoctorDetails = currentDestination?.hasRoute<DoctorDetailsRoute>() == true
    val isAppointments = currentDestination?.hasRoute<AppointmentsRoute>() == true

    var showProfileSheet by remember { mutableStateOf(false) }
    var lastMessageIsError by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is PatientUiEvent.ShowMessage) {
                lastMessageIsError = event.isError
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val navigateToHome = {
        navController.navigate(HomeRoute) {
            popUpTo<HomeRoute> { inclusive = false }
            launchSingleTop = true
        }
    }

    val navigateToAppointments = {
        navController.navigate(AppointmentsRoute) {
            popUpTo<HomeRoute> { inclusive = false }
            launchSingleTop = true
        }
    }

    DoctorCareBackdrop(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val showFloatingBottomBar = !useRail && !isDoctorDetails
            val bottomOverlayPadding = if (showFloatingBottomBar) 96.dp else 20.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && !isDoctorDetails) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassSurface(
                            hazeState = hazeState,
                            shape = RoundedCornerShape(28.dp),
                            cornerRadiusHint = 28.dp
                        ) {
                            NavigationRail(
                                containerColor = Color.Transparent,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    NavigationRailItem(
                                        selected = !isAppointments,
                                        onClick = navigateToHome,
                                        icon = {
                                            Icon(
                                                imageVector = if (!isAppointments) Icons.Rounded.Home else Icons.Outlined.Home,
                                                contentDescription = stringResource(R.string.nav_home)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_home)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.glassActiveContent,
                                            selectedTextColor = palette.glassActiveContent,
                                            indicatorColor = palette.glassActivePillBg,
                                            unselectedIconColor = palette.glassInactiveContent,
                                            unselectedTextColor = palette.glassInactiveContent
                                        ),
                                        modifier = Modifier.testTag("rail_nav_home")
                                    )
                                    NavigationRailItem(
                                        selected = isAppointments,
                                        onClick = navigateToAppointments,
                                        icon = {
                                            Icon(
                                                imageVector = if (isAppointments) Icons.AutoMirrored.Rounded.EventNote else Icons.AutoMirrored.Outlined.EventNote,
                                                contentDescription = stringResource(R.string.nav_appointments)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_appointments)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.glassActiveContent,
                                            selectedTextColor = palette.glassActiveContent,
                                            indicatorColor = palette.glassActivePillBg,
                                            unselectedIconColor = palette.glassInactiveContent,
                                            unselectedTextColor = palette.glassInactiveContent
                                        ),
                                        modifier = Modifier.testTag("rail_nav_appointments")
                                    )
                                    NavigationRailItem(
                                        selected = showProfileSheet,
                                        onClick = { showProfileSheet = true },
                                        icon = {
                                            Icon(
                                                imageVector = if (showProfileSheet) Icons.Rounded.Person else Icons.Outlined.Person,
                                                contentDescription = stringResource(R.string.nav_profile)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_profile)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.glassActiveContent,
                                            selectedTextColor = palette.glassActiveContent,
                                            indicatorColor = palette.glassActivePillBg,
                                            unselectedIconColor = palette.glassInactiveContent,
                                            unselectedTextColor = palette.glassInactiveContent
                                        ),
                                        modifier = Modifier.testTag("rail_nav_profile")
                                    )
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                user = user,
                                viewModel = viewModel,
                                hazeState = hazeState,
                                bottomOverlayPadding = bottomOverlayPadding,
                                onDoctorSelected = { doctor ->
                                    navController.navigate(DoctorDetailsRoute(doctor.id))
                                }
                            )
                        }
                        composable<AppointmentsRoute> {
                            AppointmentsScreen(
                                viewModel = viewModel,
                                hazeState = hazeState,
                                bottomOverlayPadding = bottomOverlayPadding
                            )
                        }
                        composable<DoctorDetailsRoute> { entry ->
                            val route = entry.toRoute<DoctorDetailsRoute>()
                            DoctorDetailsScreen(
                                doctorId = route.doctorId,
                                viewModel = viewModel,
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }

            if (showFloatingBottomBar) {
                val destinations = listOf(
                    GlassNavDestination(
                        label = stringResource(R.string.nav_home),
                        selectedIcon = Icons.Rounded.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        selected = !isAppointments && !showProfileSheet,
                        testTag = "bottom_nav_home",
                        onClick = navigateToHome
                    ),
                    GlassNavDestination(
                        label = stringResource(R.string.nav_appointments),
                        selectedIcon = Icons.AutoMirrored.Rounded.EventNote,
                        unselectedIcon = Icons.AutoMirrored.Outlined.EventNote,
                        selected = isAppointments && !showProfileSheet,
                        testTag = "bottom_nav_appointments",
                        onClick = navigateToAppointments
                    ),
                    GlassNavDestination(
                        label = stringResource(R.string.nav_profile),
                        selectedIcon = Icons.Rounded.Person,
                        unselectedIcon = Icons.Outlined.Person,
                        selected = showProfileSheet,
                        testTag = "bottom_nav_profile",
                        onClick = { showProfileSheet = true }
                    )
                )

                LiquidGlassBottomNavBar(
                    hazeState = hazeState,
                    destinations = destinations,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (showFloatingBottomBar) 92.dp else if (isDoctorDetails) 96.dp else 16.dp
                    )
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = if (lastMessageIsError) {
                        palette.danger
                    } else {
                        palette.primary
                    },
                    contentColor = Color.White
                )
            }
        }
    }

    if (showProfileSheet) {
        PatientProfileSheet(
            user = user,
            onDismiss = { showProfileSheet = false },
            onSignOutClick = {
                showProfileSheet = false
                onSignOutClick()
            }
        )
    }
}
