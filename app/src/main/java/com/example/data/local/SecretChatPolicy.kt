package com.example.data.local

object SecretChatPolicy {

    const val MAX_SESSION_DURATION_MILLIS = 15L * 60L * 1000L // 15 minutes max active window before re-auth

    val AUTO_LOCK_OPTIONS: List<Pair<Long, String>> = listOf(
        0L to "Immediate (on leaving app)",
        30_000L to "30 seconds",
        60_000L to "1 minute",
        300_000L to "5 minutes"
    )

    val RECOVERY_QUESTIONS: List<String> = listOf(
        "What was the name of your favorite teacher or mentor?",
        "What city or town were you born in?",
        "What was the title of the first book you finished?",
        "What is your childhood nickname or pet's name?",
        "What was your favorite subject in school?"
    )

    private val OPERATOR_OR_FUNC_CHARS = setOf('+', '-', '*', '/', '^', '%', '(', '!')
    private val ALLOWED_NORMALIZED_REGEX = Regex("^[a-z0-9.+\\-*/^%!()]+$")

    fun normalizeSecretCalculation(raw: String): String {
        return raw.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace(Regex("\\s+"), "")
            .lowercase()
    }

    /**
     * Supports ordinary, memorable mathematical expressions using standard calculator digits & operators
     * (e.g. 12+34, 99*11, 2026+1) while preventing accidental triggers from tiny expressions like 1+1 or plain numbers.
     */
    fun validateSecretCalculation(raw: String): Result<String> {
        val norm = normalizeSecretCalculation(raw)
        if (norm.length < 5) {
            return Result.failure(
                IllegalArgumentException("Use at least 5 characters (e.g. 12+34 or 2026*2) so normal short sums don't trigger accidentally.")
            )
        }
        if (norm.length > 64) {
            return Result.failure(IllegalArgumentException("Secret calculation must be 64 characters or fewer."))
        }
        if (!ALLOWED_NORMALIZED_REGEX.matches(norm)) {
            return Result.failure(
                IllegalArgumentException("Use standard calculator digits and operators (+, -, *, /, ^, %, parentheses).")
            )
        }
        val hasDigit = norm.any { it.isDigit() }
        val hasOperatorOrFunc = norm.any { it in OPERATOR_OR_FUNC_CHARS }
        if (!hasDigit || !hasOperatorOrFunc) {
            return Result.failure(
                IllegalArgumentException("Include both numbers and a math operator (e.g. +, -, *, /) so plain numbers calculate normally.")
            )
        }
        if (norm.toSet().size < 3) {
            return Result.failure(
                IllegalArgumentException("Use at least 3 distinct keys (e.g. 12+34 or 2026+1).")
            )
        }
        return Result.success(norm)
    }

    fun validateSecretPin(pin: String): Result<String> {
        val trimmed = pin.trim()
        if (trimmed.length !in 4..6 || !trimmed.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Secret PIN must be 4 to 6 digits."))
        }
        return Result.success(trimmed)
    }

    /**
     * Non-blocking warning for easy-to-guess 4-6 digit PINs like 0000, 1111, or 1234.
     */
    fun evaluatePinWarning(pin: String): String? {
        val trimmed = pin.trim()
        if (trimmed.length !in 4..6 || !trimmed.all { it.isDigit() }) return null
        val commonWeak = setOf("0000", "1111", "1234", "4321", "1122", "1212", "000000", "123456", "654321", "12345")
        if (trimmed in commonWeak || trimmed.toSet().size == 1) {
            return "Weak PIN warning: \"$trimmed\" is easy to guess. Consider choosing a more personal 4–6 digit PIN."
        }
        val isAscending = trimmed.zipWithNext().all { (a, b) -> b - a == 1 }
        val isDescending = trimmed.zipWithNext().all { (a, b) -> a - b == 1 }
        if (isAscending || isDescending) {
            return "Weak PIN warning: Sequential digits like \"$trimmed\" are easy to guess."
        }
        return null
    }

    fun normalizeRecoveryAnswer(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
    }

    fun validateRecoverySetup(question: String, answer: String, confirmAnswer: String): Result<Pair<String, String>> {
        val cleanQuestion = question.trim()
        if (cleanQuestion.length < 6) {
            return Result.failure(IllegalArgumentException("Enter or select a valid recovery question."))
        }
        val normAnswer = normalizeRecoveryAnswer(answer)
        if (normAnswer.length < 4) {
            return Result.failure(IllegalArgumentException("Recovery answer must be at least 4 characters."))
        }
        if (normAnswer != normalizeRecoveryAnswer(confirmAnswer)) {
            return Result.failure(IllegalArgumentException("Recovery answers do not match."))
        }
        return Result.success(cleanQuestion to normAnswer)
    }

    fun computeLockoutDurationMillis(failedAttempts: Int): Long = when {
        failedAttempts >= 8 -> 120_000L
        failedAttempts >= 5 -> 30_000L
        else -> 0L
    }

    fun formatAutoLockLabel(timeoutMillis: Long): String =
        AUTO_LOCK_OPTIONS.firstOrNull { it.first == timeoutMillis }?.second
            ?: if (timeoutMillis <= 0L) "Immediate (on leaving app)" else "${timeoutMillis / 1000L}s"
}
