package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.model.AppRole
import com.example.ui.theme.AmberCash
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.TealAccent
import com.example.ui.theme.isAppInDarkTheme
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class RoleFacility(
    val title: String,
    val description: String
)

private data class RoleShowcaseSpec(
    val role: AppRole,
    val tileLabel: String,
    val cardTitle: String,
    val pillLabel: String,
    val pillColor: Color,
    val cardTagline: String,
    @DrawableRes val heroRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val buttonGradient: List<Color>,
    val ctaLabel: String,
    val facilities: List<RoleFacility>
)

private val ROLE_SHOWCASE_LIST = listOf(
    RoleShowcaseSpec(
        role = AppRole.EMPLOYEE,
        tileLabel = "Salaried",
        cardTitle = "Salaried Professional",
        pillLabel = "Popular",
        pillColor = Emerald500,
        cardTagline = "Focused workspace for employees on a fixed monthly budget.",
        heroRes = R.drawable.img_role_employee,
        icon = Icons.Default.Work,
        accent = CyanAccent,
        buttonGradient = listOf(CyanAccent, Emerald500),
        ctaLabel = "Choose Salaried Role",
        facilities = listOf(
            RoleFacility("Fixed Monthly Budget", "Locked cleanly to your monthly salary limit"),
            RoleFacility("Credit Queue Protection", "Mid-month credits wait for next month"),
            RoleFacility("Bills & Subscriptions", "Track EMIs, utilities & recurring renewals"),
            RoleFacility("Tax & Claim Tags", "Tag #Reimbursable & #TaxDeductible items"),
            RoleFacility("Financial Year Reports", "Export A4 PDF & CSV claim statements"),
            RoleFacility("Receipt & Tax Calculator", "Split bills plus +5% / +18% GST presets")
        )
    ),
    RoleShowcaseSpec(
        role = AppRole.BUSINESS_OWNER,
        tileLabel = "Business",
        cardTitle = "Business Owner",
        pillLabel = "Cashflow",
        pillColor = AmberCash,
        cardTagline = "Real-time inflow, outflow, invoices & tax-ready tracking.",
        heroRes = R.drawable.img_role_business,
        icon = Icons.Default.Storefront,
        accent = AmberCash,
        buttonGradient = listOf(AmberCash, Emerald600),
        ctaLabel = "Choose Business Role",
        facilities = listOf(
            RoleFacility("Live Net Cashflow", "Instant inflow vs outflow balance on Home"),
            RoleFacility("Invoices & Client Tags", "Organize #Invoice & #Client receipts"),
            RoleFacility("Tax-Deductible Tracking", "Flag eligible costs for year-end filing"),
            RoleFacility("Vendor Bills & Renewals", "Monitor recurring business obligations"),
            RoleFacility("Cashflow PDF Exports", "Generate A4 cashflow & tax statements"),
            RoleFacility("GST & Split Calculator", "Quick +5% tax & +18% GST presets")
        )
    ),
    RoleShowcaseSpec(
        role = AppRole.STUDENT,
        tileLabel = "Student",
        cardTitle = "Student",
        pillLabel = "Zero Tax",
        pillColor = Emerald500,
        cardTagline = "Simple allowance tracking built for sharing with friends.",
        heroRes = R.drawable.img_role_student,
        icon = Icons.Default.School,
        accent = Emerald500,
        buttonGradient = listOf(Emerald500, TealAccent),
        ctaLabel = "Choose Student Role",
        facilities = listOf(
            RoleFacility("Paybacks Restore Budget", "Returned money offsets spending live"),
            RoleFacility("Expense Recovery Link", "Link paybacks to exact group outings"),
            RoleFacility("Splits in Bottom Dock", "Quick access to shared group expenses"),
            RoleFacility("No Taxes or Bills Tab", "Hides GST, invoices, FY & Bills clutter"),
            RoleFacility("Clean Spending PDFs", "Gross, Recovered & Net summaries only"),
            RoleFacility("Friend Split Calculator", "Instant ÷2, ÷3, ÷4 equal bill splits")
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleOnboardingScreen(
    currencySymbol: String,
    initialRole: AppRole = AppRole.EMPLOYEE,
    onComplete: (AppRole, Double?) -> Unit
) {
    val isDark = isAppInDarkTheme()
    val coroutineScope = rememberCoroutineScope()

    val initialPage = remember(initialRole) {
        ROLE_SHOWCASE_LIST.indexOfFirst { it.role == initialRole }.coerceAtLeast(0)
    }

    var step by remember { mutableIntStateOf(0) } // 0 = role showcase carousel, 1 = monthly baseline
    var budgetText by remember { mutableStateOf("") }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { ROLE_SHOWCASE_LIST.size }
    )

    val activeSpec = ROLE_SHOWCASE_LIST[pagerState.currentPage]
    val selectedRole = activeSpec.role
    val accent by animateColorAsState(
        targetValue = activeSpec.accent,
        animationSpec = tween(260),
        label = "active_role_accent"
    )

    BackHandler(enabled = step == 1) {
        step = 0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            accent.copy(alpha = 0.06f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            accent.copy(alpha = 0.07f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(vertical = 12.dp)
        ) {
            // Top bar: Step pill & Skip action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step == 1) {
                    IconButton(
                        onClick = { step = 0 },
                        modifier = Modifier.testTag("role_onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to role selection",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = accent.copy(alpha = if (isDark) 0.18f else 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "STEP 1 OF 2",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (step == 1) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = accent.copy(alpha = if (isDark) 0.18f else 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "STEP 2 OF 2",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                TextButton(
                    onClick = { onComplete(selectedRole, null) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("role_skip_budget_button")
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                modifier = Modifier.weight(1f),
                label = "onboarding_step_content"
            ) { currentStep ->
                if (currentStep == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Title & Subtitle
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = "What's your primary role?",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap to switch or swipe cards to explore tailored features.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Top 3-Tile Segmented Role Switcher
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ROLE_SHOWCASE_LIST.forEachIndexed { index, spec ->
                                val isSelected = pagerState.currentPage == index
                                RoleTopSwitcherTile(
                                    spec = spec,
                                    isSelected = isSelected,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Swipeable Hero Showcase Carousel with Peeking Side Cards
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val pageOffset = (
                                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            ).absoluteValue
                            val scale = lerp(0.93f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                            val alpha = lerp(0.72f, 1f, 1f - pageOffset.coerceIn(0f, 1f))

                            RoleShowcaseCard(
                                spec = ROLE_SHOWCASE_LIST[page],
                                isSelected = pagerState.currentPage == page,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Pager Indicator Dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ROLE_SHOWCASE_LIST.forEachIndexed { index, spec ->
                                val active = index == pagerState.currentPage
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 22.dp else 7.dp,
                                    animationSpec = tween(220),
                                    label = "dot_width_$index"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) spec.accent
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Swipe left/right or tap roles above",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                } else {
                    // Step 2: Monthly Baseline Setup matching the same rich visual language
                    val presets = when (selectedRole) {
                        AppRole.STUDENT -> listOf(5000, 10000, 15000, 20000)
                        AppRole.EMPLOYEE -> listOf(30000, 50000, 75000, 100000)
                        AppRole.BUSINESS_OWNER -> listOf(50000, 100000, 250000, 500000)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        // Compact 3D Role Hero Preview Banner
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = activeSpec.heroRes),
                                    contentDescription = activeSpec.cardTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${activeSpec.tileLabel} Mode",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = activeSpec.cardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = selectedRole.creditSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Set your monthly baseline",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedRole.budgetHelperText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 10) {
                                    budgetText = filtered
                                }
                            },
                            label = { Text(selectedRole.budgetFieldLabel) },
                            prefix = {
                                Text(
                                    text = "$currencySymbol ",
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            },
                            placeholder = {
                                Text(
                                    when (selectedRole) {
                                        AppRole.STUDENT -> "10000"
                                        AppRole.EMPLOYEE -> "45000"
                                        AppRole.BUSINESS_OWNER -> "150000"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_budget_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { preset ->
                                val isChosen = budgetText == preset.toString()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isChosen) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isChosen) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .clickable { budgetText = preset.toString() }
                                        .testTag("role_budget_preset_$preset")
                                ) {
                                    Text(
                                        text = "$currencySymbol${String.format("%,d", preset)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isChosen) accent else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "TAILORED WORKSPACE SUMMARY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = accent
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val extraNote = when (selectedRole) {
                                    AppRole.STUDENT -> "Tax tools, GST calculator chips, invoice tags, Financial Year reports, and the Bills tab stay completely hidden so your app stays clean and focused on friends & allowance."
                                    AppRole.EMPLOYEE -> "Recurring Bills, work reimbursements, and tax-saving tags remain available while mid-month credits stay cleanly queued until next month begins."
                                    AppRole.BUSINESS_OWNER -> "Bills & Invoices, tax-deductible reports, GST calculator presets, and live Net Cashflow are unlocked from day one."
                                }
                                Text(
                                    text = extraNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            // Bottom Primary Gradient CTA & Helper Caption
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (step == 0) {
                    GradientActionButton(
                        text = activeSpec.ctaLabel,
                        gradientColors = activeSpec.buttonGradient,
                        onClick = { step = 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("role_continue_button")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "You can change or switch roles later in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                } else {
                    GradientActionButton(
                        text = "Start Using PaisaWise",
                        gradientColors = activeSpec.buttonGradient,
                        onClick = {
                            val parsed = budgetText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            onComplete(selectedRole, parsed)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("role_finish_button")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { step = 0 },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Change Role",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleTopSwitcherTile(
    spec: RoleShowcaseSpec,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) spec.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        animationSpec = tween(220),
        label = "tile_border_${spec.role.storageKey}"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            spec.accent.copy(alpha = if (isDark) 0.16f else 0.11f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(220),
        label = "tile_bg_${spec.role.storageKey}"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.8.dp else 1.dp, borderColor),
        shadowElevation = if (isSelected && !isDark) 6.dp else 0.dp,
        modifier = modifier
            .height(86.dp)
            .clickable(onClick = onClick)
            .testTag("role_card_${spec.role.storageKey.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle active glow dot in top-right corner
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(spec.accent)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        spec.accent.copy(alpha = if (isSelected) 0.30f else 0.18f),
                                        spec.accent.copy(alpha = if (isSelected) 0.12f else 0.08f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = spec.cardTitle,
                            tint = spec.accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .offset(x = 4.dp, y = 4.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(spec.accent)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = if (isDark) Color(0xFF062018) else Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = spec.tileLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RoleShowcaseCard(
    spec: RoleShowcaseSpec,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) spec.accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        shadowElevation = if (isDark) 4.dp else 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Hero 3D Illustration Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 0.8.dp,
                        color = spec.accent.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = spec.heroRes),
                    contentDescription = "${spec.cardTitle} illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Role Title + Status Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = spec.cardTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = spec.pillColor.copy(alpha = if (isDark) 0.22f else 0.16f)
                ) {
                    Text(
                        text = spec.pillLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) spec.pillColor else Emerald600.takeIf { spec.pillColor == Emerald500 } ?: spec.pillColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = spec.cardTagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.35f else 0.6f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "FACILITIES INCLUDED:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 2-Column Facilities Grid matching reference image
            val rows = remember(spec.facilities) { spec.facilities.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { facility ->
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(spec.accent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = facility.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = facility.description,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradientActionButton(
    text: String,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(buttonShape)
            .background(
                brush = Brush.horizontalGradient(colors = gradientColors),
                shape = buttonShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF042219),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFF042219),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

fun roleIcon(role: AppRole): ImageVector = when (role) {
    AppRole.STUDENT -> Icons.Default.School
    AppRole.EMPLOYEE -> Icons.Default.Work
    AppRole.BUSINESS_OWNER -> Icons.Default.Storefront
}

fun roleAccentColor(role: AppRole): Color = when (role) {
    AppRole.STUDENT -> Emerald500
    AppRole.EMPLOYEE -> CyanAccent
    AppRole.BUSINESS_OWNER -> AmberCash
}
