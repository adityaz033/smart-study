package com.example.ui.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BiometricAuthHelper
import com.example.data.local.BiometricStatus
import com.example.data.local.SecretChatPolicy
import com.example.domain.math.MathEngine
import com.example.domain.math.MathResult
import com.example.domain.math.UnitCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartErrorBanner
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius

@Composable
fun CalculatorScreen(
    onBack: () -> Unit,
    verifySecretCalculation: (String) -> Boolean = { false },
    onSecretCalculationTriggered: () -> Unit = {},
    isSecretConfigured: Boolean = true,
    showFirstTimeSetupPrompt: Boolean = false,
    biometricStatusOverride: BiometricStatus? = null,
    onSaveFirstTimeSecretSetup: (
        secretCalc: String,
        confirmCalc: String,
        pin: String,
        confirmPin: String,
        enableBiometric: Boolean,
        onComplete: (Result<String>) -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDismissFirstTimeSetup: () -> Unit = {}
) {
    val context = LocalContext.current
    val biometricStatus = remember(context, biometricStatusOverride) {
        biometricStatusOverride ?: BiometricAuthHelper.checkBiometricStatus(context)
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Scientific", "Percent", "Algebra", "Equations", "Units")
    var showSetupDialog by remember { mutableStateOf(false) }
    var setupSavedMessage by remember { mutableStateOf<String?>(null) }
    var dismissedInSession by remember { mutableStateOf(false) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "5-in-1 Math Suite",
                    subtitle = tabs[selectedTab],
                    onBack = onBack,
                    backTestTag = "calc_back_button"
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            if (setupSavedMessage != null) {
                                StatusPill(
                                    text = setupSavedMessage.orEmpty(),
                                    color = LocalSmartStudyColors.current.mintProgress,
                                    modifier = Modifier.testTag("calc_setup_saved_banner")
                                )
                            } else if (showFirstTimeSetupPrompt && !isSecretConfigured && !dismissedInSession) {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("calc_first_time_setup_banner"),
                                    accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        "First-Time Calculator Access Setup",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Set an optional private calculation sequence and PIN to access your separate space whenever you want. Ordinary math continues working normally.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SmartPrimaryButton(
                                            text = "Set Up",
                                            onClick = { showSetupDialog = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("open_calc_secret_setup_button")
                                        )
                                        SmartSecondaryButton(
                                            text = "Not Now",
                                            onClick = {
                                                dismissedInSession = true
                                                onDismissFirstTimeSetup()
                                            },
                                            modifier = Modifier
                                                .weight(0.75f)
                                                .testTag("calc_setup_dismiss_button")
                                        )
                                    }
                                }
                            }
                            ScientificCalcTab(
                                verifySecretCalculation = verifySecretCalculation,
                                onSecretCalculationTriggered = {
                                    setupSavedMessage = null
                                    onSecretCalculationTriggered()
                                }
                            )
                        }
                        1 -> PercentageCalcTab()
                        2 -> AlgebraEvalTab()
                        3 -> EquationSolverTab()
                        4 -> UnitConverterTab()
                    }
                }
            }
        }
    }

    if (showSetupDialog) {
        var calcInput by remember { mutableStateOf("") }
        var confirmCalcInput by remember { mutableStateOf("") }
        var showCalc by remember { mutableStateOf(false) }
        var pinInput by remember { mutableStateOf("") }
        var confirmPinInput by remember { mutableStateOf("") }
        var enableBiometric by remember { mutableStateOf(biometricStatus.isUsable) }
        var setupError by remember { mutableStateOf<String?>(null) }
        var saving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!saving) showSetupDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Create Secret Calculation", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .testTag("calc_setup_dialog")
                ) {
                    Text(
                        "Pick an easy-to-remember calculation using normal calculator keys (5+ characters with +, -, *, /, or ^, e.g. 12+34 or 2026+1) and a 4–6 digit PIN. Saving keeps you in the normal Calculator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SmartTextField(
                        value = calcInput,
                        onValueChange = { calcInput = it; setupError = null },
                        label = "Secret Calculation",
                        placeholder = "e.g. 12+34 or 2026+1",
                        trailingIcon = {
                            IconButton(onClick = { showCalc = !showCalc }) {
                                Icon(
                                    if (showCalc) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle sequence visibility"
                                )
                            }
                        },
                        visualTransformation = if (showCalc) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_setup_expr_input")
                    )
                    SmartTextField(
                        value = confirmCalcInput,
                        onValueChange = { confirmCalcInput = it; setupError = null },
                        label = "Confirm Secret Calculation",
                        placeholder = "Re-enter the same calculation",
                        visualTransformation = if (showCalc) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_setup_confirm_expr_input")
                    )
                    SmartTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; setupError = null } },
                        label = "Create Secret PIN (4–6 digits)",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_setup_pin_input")
                    )
                    val calcPinWarning = remember(pinInput) { SecretChatPolicy.evaluatePinWarning(pinInput) }
                    if (calcPinWarning != null) {
                        StatusPill(
                            text = calcPinWarning,
                            color = LocalSmartStudyColors.current.goldAccent,
                            modifier = Modifier.testTag("weak_pin_warning_banner")
                        )
                    }
                    SmartTextField(
                        value = confirmPinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPinInput = it; setupError = null } },
                        label = "Confirm Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_setup_confirm_pin_input")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Biometric Unlock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                biometricStatus.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = enableBiometric,
                            onCheckedChange = { enableBiometric = it },
                            modifier = Modifier.testTag("calc_setup_bio_switch")
                        )
                    }
                    SmartErrorBanner(setupError)
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    loading = saving,
                    onClick = {
                        val validExpr = SecretChatPolicy.validateSecretCalculation(calcInput)
                        if (validExpr.isFailure) {
                            setupError = validExpr.exceptionOrNull()?.message
                            return@SmartPrimaryButton
                        }
                        if (validExpr.getOrThrow() != SecretChatPolicy.normalizeSecretCalculation(confirmCalcInput)) {
                            setupError = "Secret calculation and confirmation do not match."
                            return@SmartPrimaryButton
                        }
                        val validPin = SecretChatPolicy.validateSecretPin(pinInput)
                        if (validPin.isFailure) {
                            setupError = validPin.exceptionOrNull()?.message
                            return@SmartPrimaryButton
                        }
                        if (validPin.getOrThrow() != confirmPinInput.trim()) {
                            setupError = "PIN and confirmation do not match."
                            return@SmartPrimaryButton
                        }
                        saving = true
                        onSaveFirstTimeSecretSetup(
                            calcInput,
                            confirmCalcInput,
                            pinInput,
                            confirmPinInput,
                            enableBiometric
                        ) { res ->
                            saving = false
                            res.fold(
                                onSuccess = {
                                    setupSavedMessage = "Access sequence saved. Returning to normal Calculator."
                                    showSetupDialog = false
                                },
                                onFailure = { err ->
                                    setupError = err.message ?: "Setup failed"
                                }
                            )
                        }
                    },
                    modifier = Modifier.testTag("calc_setup_save_button")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showSetupDialog = false },
                    enabled = !saving
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ResultBox(result: MathResult?) {
    if (result == null) return
    val ext = LocalSmartStudyColors.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("math_result_card"),
        accentBorder = if (result is MathResult.Success) ext.mintProgress.copy(alpha = 0.6f) else MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
    ) {
        when (result) {
            is MathResult.Success -> Text(
                result.formatted,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFont),
                color = ext.mintProgress,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("math_result_text")
            )
            is MathResult.Error -> Text(
                result.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("math_result_text")
            )
        }
    }
}

@Composable
private fun ScientificCalcTab(
    verifySecretCalculation: (String) -> Boolean,
    onSecretCalculationTriggered: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var expr by remember { mutableStateOf("") }
    var degMode by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<MathResult?>(null) }
    var history by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Scientific Expression", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FilterChip(
                selected = degMode,
                onClick = { degMode = !degMode },
                label = { Text(if (degMode) "DEG" else "RAD") },
                shape = RoundedCornerShape(999.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        SmartTextField(
            value = expr,
            onValueChange = { expr = it },
            label = "Expression",
            placeholder = "sin(30) + sqrt(144) - 2^3",
            singleLine = false,
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sci_expr_input")
        )
    }

    ResultBox(result)

    val rows = listOf(
        listOf("sin(", "cos(", "tan(", "sqrt("),
        listOf("log(", "ln(", "^", "!"),
        listOf("7", "8", "9", "/"),
        listOf("4", "5", "6", "*"),
        listOf("1", "2", "3", "-"),
        listOf("0", ".", "(", ")"),
        listOf("pi", "e", "%", "+")
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                r.forEach { key ->
                    val isOperator = key in setOf("/", "*", "-", "+", "^", "!")
                    val isFunction = key.endsWith("(") || key in setOf("pi", "e", "%")
                    Surface(
                        onClick = { expr += key },
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            isOperator -> ext.softPink
                            isFunction -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isOperator -> MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                                isFunction -> ext.peachAccent.copy(alpha = 0.70f)
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                key,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFont),
                                color = when {
                                    isOperator -> MaterialTheme.colorScheme.primary
                                    isFunction -> ext.goldAccent
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SmartSecondaryButton(
                text = "Clear",
                onClick = { expr = ""; result = null },
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { if (expr.isNotEmpty()) expr = expr.dropLast(1) },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
            }
            Button(
                onClick = {
                    if (verifySecretCalculation(expr)) {
                        expr = ""
                        result = null
                        onSecretCalculationTriggered()
                    } else {
                        val evaluated = MathEngine.evaluateScientific(expr, degMode)
                        result = evaluated
                        if (evaluated is MathResult.Success && expr.isNotBlank()) {
                            history = (listOf(expr.trim() to evaluated.formatted) + history).take(20)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .background(ext.primaryButtonGradient, RoundedCornerShape(16.dp))
                    .testTag("sci_eval_button")
            ) {
                Text("=", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (history.isNotEmpty()) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calc_history_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Calculation History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SmartSecondaryButton(
                    text = "Clear",
                    onClick = { history = emptyList() },
                    modifier = Modifier.testTag("clear_calc_history_button")
                )
            }
            Spacer(Modifier.height(8.dp))
            history.forEach { (itemExpr, itemRes) ->
                Surface(
                    onClick = { expr = itemExpr },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        "$itemExpr = $itemRes",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PercentageCalcTab() {
    var mode by remember { mutableIntStateOf(0) }
    var aText by remember { mutableStateOf("") }
    var bText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<MathResult?>(null) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("A% of B") }, shape = RoundedCornerShape(999.dp))
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("A is ?% of B") }, shape = RoundedCornerShape(999.dp))
            FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("% Change A → B") }, shape = RoundedCornerShape(999.dp))
        }
        Spacer(Modifier.height(10.dp))
        SmartTextField(
            value = aText,
            onValueChange = { aText = it },
            label = if (mode == 0) "Percent A (%)" else "Value A",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        SmartTextField(
            value = bText,
            onValueChange = { bText = it },
            label = "Value B",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        SmartPrimaryButton(
            text = "Calculate Percentage",
            onClick = {
                val a = aText.toDoubleOrNull()
                val b = bText.toDoubleOrNull()
                result = if (a == null || b == null) MathResult.Error("Enter valid numbers")
                else MathEngine.calculatePercentage(mode, a, b)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
    ResultBox(result)
}

@Composable
private fun AlgebraEvalTab() {
    var expr by remember { mutableStateOf("3*x^2 + 2*x - 5") }
    var xStr by remember { mutableStateOf("2") }
    var yStr by remember { mutableStateOf("0") }
    var result by remember { mutableStateOf<MathResult?>(null) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        SmartTextField(
            value = expr,
            onValueChange = { expr = it },
            label = "Expression in x, y",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmartTextField(
                value = xStr,
                onValueChange = { xStr = it },
                label = "x =",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            SmartTextField(
                value = yStr,
                onValueChange = { yStr = it },
                label = "y =",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))
        SmartPrimaryButton(
            text = "Evaluate Expression",
            onClick = {
                val x = xStr.toDoubleOrNull()
                val y = yStr.toDoubleOrNull() ?: 0.0
                result = if (x == null) MathResult.Error("Enter valid numeric x") else MathEngine.evaluateAlgebra(expr, x, y)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
    ResultBox(result)
}

@Composable
private fun EquationSolverTab() {
    var isQuadratic by remember { mutableStateOf(true) }
    var aStr by remember { mutableStateOf("1") }
    var bStr by remember { mutableStateOf("-5") }
    var cStr by remember { mutableStateOf("6") }
    var result by remember { mutableStateOf<MathResult?>(null) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(selected = !isQuadratic, onClick = { isQuadratic = false }, label = { Text("Linear: ax + b = c") }, shape = RoundedCornerShape(999.dp))
            FilterChip(selected = isQuadratic, onClick = { isQuadratic = true }, label = { Text("Quadratic: ax² + bx + c = 0") }, shape = RoundedCornerShape(999.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmartTextField(value = aStr, onValueChange = { aStr = it }, label = "a", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            SmartTextField(value = bStr, onValueChange = { bStr = it }, label = "b", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            SmartTextField(value = cStr, onValueChange = { cStr = it }, label = "c", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        SmartPrimaryButton(
            text = "Solve Equation",
            onClick = {
                val a = aStr.toDoubleOrNull()
                val b = bStr.toDoubleOrNull()
                val c = cStr.toDoubleOrNull()
                result = if (a == null || b == null || c == null) {
                    MathResult.Error("Enter valid coefficients a, b, c")
                } else if (isQuadratic) {
                    MathEngine.solveQuadraticEquation(a, b, c)
                } else {
                    MathEngine.solveLinearEquation(a, b, c)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("solve_equation_button")
        )
    }
    ResultBox(result)
}

@Composable
private fun UnitConverterTab() {
    var selectedCat by remember { mutableStateOf(UnitCategory.LENGTH) }
    var fromSym by remember(selectedCat) { mutableStateOf(selectedCat.units.first().symbol) }
    var toSym by remember(selectedCat) { mutableStateOf(selectedCat.units.getOrElse(1) { selectedCat.units.first() }.symbol) }
    var valStr by remember { mutableStateOf("100") }
    var result by remember { mutableStateOf<MathResult?>(null) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitCategory.entries.forEach { cat ->
                FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat.label) }, shape = RoundedCornerShape(999.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        SmartTextField(
            value = valStr,
            onValueChange = { valStr = it },
            label = "Value",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Text("From", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            selectedCat.units.forEach { u ->
                FilterChip(selected = fromSym == u.symbol, onClick = { fromSym = u.symbol }, label = { Text("${u.symbol} (${u.name})") }, shape = RoundedCornerShape(999.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("To", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            selectedCat.units.forEach { u ->
                FilterChip(selected = toSym == u.symbol, onClick = { toSym = u.symbol }, label = { Text("${u.symbol} (${u.name})") }, shape = RoundedCornerShape(999.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        SmartPrimaryButton(
            text = "Convert Units",
            onClick = {
                val v = valStr.toDoubleOrNull()
                result = if (v == null) MathResult.Error("Enter valid numeric value")
                else MathEngine.convertUnit(selectedCat, v, fromSym, toSym)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
    ResultBox(result)
}
