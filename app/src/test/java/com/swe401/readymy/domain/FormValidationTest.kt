package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormValidationTest {
    @Test fun signup_errors() {
        assertEquals("Enter your name", validateName("  "))
        assertEquals("Enter your email", validateEmail(""))
        assertEquals("Enter a valid email address", validateEmail("aisyah@school"))
        assertEquals("Enter a valid email address", validateEmail("aisyah tan@school.edu.my"))
        assertEquals("Use at least 8 characters", validateNewPassword("1234567"))
        assertEquals("Passwords do not match", validateConfirm("safety123", "safety124"))
    }

    @Test fun new_password_needs_letters_and_numbers_and_must_not_be_common() {
        assertEquals("Use both letters and numbers", validateNewPassword("12345678"))
        assertEquals("Use both letters and numbers", validateNewPassword("safetyfirst"))
        assertEquals("This password is too common", validateNewPassword("password1"))
        assertEquals("This password is too common", validateNewPassword("Qwerty123")) // case does not matter
        assertNull(validateNewPassword("aisyah123"))
        assertNull(validateNewPassword("Banjir#2026"))   // special characters are allowed, not required
    }

    @Test fun valid_signup() {
        assertNull(validateName("Aisyah"))
        assertNull(validateEmail(" Aisyah@School.edu.my "))
        assertNull(validateNewPassword("safety123"))
        assertNull(validateConfirm("safety123", "safety123"))
    }

    @Test fun email_domain_has_no_empty_parts() {
        assertEquals("Enter a valid email address", validateEmail("aisyah@school..my"))
        assertEquals("Enter a valid email address", validateEmail("aisyah@.school.my"))
        assertEquals("Enter a valid email address", validateEmail("aisyah@school.my."))
        assertNull(validateEmail("aisyah@school.edu.my"))
    }

    @Test fun login_needs_a_password() {
        assertEquals("Enter your password", validatePasswordEntered(""))
        assertEquals("Enter your password", validatePasswordEntered("   "))
        assertNull(validatePasswordEntered("x"))
    }

    @Test fun practice_question() {
        assertEquals("Enter the question", validateQuestionText(" "))
        assertEquals("Fill in every option", validateOptions(listOf("Stay inside", " ")))
        assertNull(validateOptions(listOf("True", "False")))
        assertEquals("Pick the right answer", validateAnswerIndex(2, 2))
        assertNull(validateAnswerIndex(1, 2))
        assertNull(validateQuestionText("Is 300 API hazardous?"))
        assertEquals("Fill in every option", validateOptions(listOf("True")))
        assertEquals("Pick the right answer", validateAnswerIndex(-1, 2))
        assertNull(validateAnswerIndex(0, 2))
    }

    // Options are stored one per line, so a line break inside an option would split it into two.
    @Test fun option_with_a_line_break_is_rejected() {
        assertEquals("Keep each option on one line", validateOptions(listOf("Go\nupstairs", "Wait")))
    }

    @Test fun lesson() {
        assertEquals("Enter a heading", validateHeading(""))
        assertNull(validateHeading("Before"))
        assertEquals("Add at least one point", validateBullets(listOf(" ", "")))
        assertNull(validateBullets(listOf("", "Leave straight away")))
    }
}
