package com.swe401.readymy.domain

// Form checks for Signup, Login, the practice question form and the lesson form.
// Each function checks one field and returns the message to show under it, or null when the field is fine.

const val MIN_PASSWORD_LENGTH = 8

// Something@something.something, with no spaces and no empty part between the dots after @ ("a@school..my").
// android.util.Patterns is not used because plain JUnit tests cannot load Android classes.
private val EMAIL = Regex("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+")

/** Signup name: must not be blank. */
fun validateName(name: String): String? = if (name.isBlank()) "Enter your name" else null

/** Signup and login email: must not be blank and must look like an email address. */
fun validateEmail(email: String): String? = when {
    email.isBlank() -> "Enter your email"
    !EMAIL.matches(email.trim()) -> "Enter a valid email address"
    else -> null
}

// Passwords people pick first that still pass the length and letters-and-numbers checks. NIST SP 800-63B
// asks for a blocklist like this instead of special-character rules.
// ponytail: short fixed list; a real service would check a large breached-password list.
private val COMMON_PASSWORDS = setOf(
    "password1", "password12", "password123", "passw0rd", "qwerty123", "qwerty12", "abc12345", "abcd1234",
    "admin123", "welcome1", "iloveyou1", "1q2w3e4r", "qwe12345", "letmein1", "a1234567", "readymy1",
)

/**
 * Signup password, like the Apple Account rule: at least [MIN_PASSWORD_LENGTH] characters, at least one letter
 * and one number, and not a common password. Special characters are allowed but not required.
 */
fun validateNewPassword(password: String): String? = when {
    password.length < MIN_PASSWORD_LENGTH -> "Use at least $MIN_PASSWORD_LENGTH characters"
    password.none { it.isLetter() } || password.none { it.isDigit() } -> "Use both letters and numbers"
    password.lowercase() in COMMON_PASSWORDS -> "This password is too common"
    else -> null
}

/** Signup confirm field: must equal the password. */
fun validateConfirm(password: String, confirm: String): String? = if (password != confirm) "Passwords do not match" else null

/** Login password: must not be empty or spaces only (the other rules are only for new passwords). */
fun validatePasswordEntered(password: String): String? = if (password.isBlank()) "Enter your password" else null

/** Practice question text: must not be blank. */
fun validateQuestionText(text: String): String? = if (text.isBlank()) "Enter the question" else null

/** Practice question options: at least two, none blank, and none with a line break (options are stored one per line). */
fun validateOptions(options: List<String>): String? = when {
    options.size < 2 || options.any { it.isBlank() } -> "Fill in every option"
    options.any { '\n' in it } -> "Keep each option on one line"
    else -> null
}

/** Practice question answer: must point at one of the [optionCount] options. SQL cannot check this upper bound. */
fun validateAnswerIndex(answerIndex: Int, optionCount: Int): String? =
    if (answerIndex !in 0 until optionCount) "Pick the right answer" else null

/** Lesson heading: must not be blank. */
fun validateHeading(heading: String): String? = if (heading.isBlank()) "Enter a heading" else null

/** Lesson bullets: at least one point with text. */
fun validateBullets(bullets: List<String>): String? = if (bullets.none { it.isNotBlank() }) "Add at least one point" else null
