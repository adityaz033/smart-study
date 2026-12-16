package com.example.data.model

data class FormulaItem(
    val id: String,
    val subject: String,
    val category: String,
    val title: String,
    val expression: String,
    val variablesExplanation: String,
    val example: String
)

object FormulaCatalog {
    val allFormulas: List<FormulaItem> = listOf(
        FormulaItem(
            id = "math_quad",
            subject = "Mathematics",
            category = "Algebra",
            title = "Quadratic Formula",
            expression = "x = (-b ± √(b² - 4ac)) / (2a)",
            variablesExplanation = "a, b, c are coefficients of ax² + bx + c = 0 (a ≠ 0). Δ = b² - 4ac is the discriminant.",
            example = "For x² - 5x + 6 = 0: x = (5 ± √(25 - 24))/2 → x = 3, 2"
        ),
        FormulaItem(
            id = "math_binom",
            subject = "Mathematics",
            category = "Algebra",
            title = "Binomial Expansion",
            expression = "(a + b)ⁿ = Σ C(n, k) · aⁿ⁻ᵏ · bᵏ",
            variablesExplanation = "C(n, k) = n! / (k!(n - k)!) for k = 0..n.",
            example = "(x + 2)³ = x³ + 6x² + 12x + 8"
        ),
        FormulaItem(
            id = "math_pythag",
            subject = "Mathematics",
            category = "Trigonometry",
            title = "Pythagorean Identity",
            expression = "sin²θ + cos²θ = 1",
            variablesExplanation = "Holds for all real angles θ. Also 1 + tan²θ = sec²θ.",
            example = "If sinθ = 3/5 (Quadrant I), cosθ = √(1 - 9/25) = 4/5"
        ),
        FormulaItem(
            id = "math_deriv_power",
            subject = "Mathematics",
            category = "Calculus",
            title = "Power Rule (Derivative)",
            expression = "d/dx (xⁿ) = n · xⁿ⁻¹",
            variablesExplanation = "Valid for any real constant n.",
            example = "d/dx (x⁴) = 4x³"
        ),
        FormulaItem(
            id = "math_integ_parts",
            subject = "Mathematics",
            category = "Calculus",
            title = "Integration by Parts",
            expression = "∫ u dv = u·v − ∫ v du",
            variablesExplanation = "Choose u using LIATE (Log, Inverse trig, Algebraic, Trig, Exponential).",
            example = "∫ x·eˣ dx = x·eˣ − eˣ + C"
        ),
        FormulaItem(
            id = "phys_kinematics",
            subject = "Physics",
            category = "Mechanics",
            title = "Second Equation of Motion",
            expression = "s = u·t + ½·a·t²",
            variablesExplanation = "s = displacement (m), u = initial velocity (m/s), a = acceleration (m/s²), t = time (s).",
            example = "u=0, a=9.8 m/s², t=2s → s = 19.6 m"
        ),
        FormulaItem(
            id = "phys_newton",
            subject = "Physics",
            category = "Mechanics",
            title = "Newton's Second Law",
            expression = "F = m · a",
            variablesExplanation = "F = net force (N), m = mass (kg), a = acceleration (m/s²).",
            example = "m = 5 kg, a = 3 m/s² → F = 15 N"
        ),
        FormulaItem(
            id = "phys_ke",
            subject = "Physics",
            category = "Energy",
            title = "Kinetic Energy",
            expression = "K = ½ · m · v²",
            variablesExplanation = "K = kinetic energy (J), m = mass (kg), v = speed (m/s).",
            example = "m = 2 kg, v = 4 m/s → K = 16 J"
        ),
        FormulaItem(
            id = "phys_ohm",
            subject = "Physics",
            category = "Electricity",
            title = "Ohm's Law",
            expression = "V = I · R",
            variablesExplanation = "V = potential difference (V), I = current (A), R = resistance (Ω).",
            example = "I = 2 A, R = 12 Ω → V = 24 V"
        ),
        FormulaItem(
            id = "chem_ideal_gas",
            subject = "Chemistry",
            category = "Thermodynamics",
            title = "Ideal Gas Law",
            expression = "P · V = n · R · T",
            variablesExplanation = "P = pressure (atm/Pa), V = volume, n = moles, R = 8.314 J/(mol·K), T = Kelvin temp.",
            example = "1 mol at 273.15 K, 1 atm occupies 22.4 L"
        ),
        FormulaItem(
            id = "chem_ph",
            subject = "Chemistry",
            category = "Equilibrium",
            title = "pH Definition",
            expression = "pH = −log₁₀[H⁺]",
            variablesExplanation = "[H⁺] is molar hydrogen ion concentration (mol/L). pH + pOH = 14 at 25°C.",
            example = "[H⁺] = 10⁻³ M → pH = 3"
        ),
        FormulaItem(
            id = "cs_bayes",
            subject = "Computer Science",
            category = "Probability",
            title = "Bayes' Theorem",
            expression = "P(A|B) = [P(B|A) · P(A)] / P(B)",
            variablesExplanation = "Posterior probability of hypothesis A given evidence B, with P(B) > 0.",
            example = "Used in spam filtering & diagnostic accuracy"
        ),
        FormulaItem(
            id = "cs_shannon",
            subject = "Computer Science",
            category = "Information Theory",
            title = "Shannon Entropy",
            expression = "H(X) = −Σ P(xᵢ) · log₂ P(xᵢ)",
            variablesExplanation = "Average bits of information per symbol for discrete distribution P(xᵢ).",
            example = "Fair coin: −(0.5·(-1) + 0.5·(-1)) = 1 bit"
        )
    )

    val subjects: List<String> = listOf("All") + allFormulas.map { it.subject }.distinct()
}
