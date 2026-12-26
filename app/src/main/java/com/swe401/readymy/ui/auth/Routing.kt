package com.swe401.readymy.ui.auth

import android.app.Activity
import android.content.Intent
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.widget.TextView
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.Role
import com.swe401.readymy.data.model.User
import com.swe401.readymy.ui.admin.AdminActivity
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.home.MainActivity

/**
 * After log in or sign up: remembers who is logged in, then opens the admin page or Home by role.
 * NEW_TASK | CLEAR_TASK closes every earlier screen, so Back cannot return to Log in.
 */
fun Activity.enterAs(user: User) {
    Store(this).currentUserId = user.id
    val target = if (user.role == Role.ADMIN) AdminActivity::class.java else MainActivity::class.java
    startActivity(Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
}

/** Log out from Profile or the admin page: forget the user and open Log in with every other screen closed. */
fun Activity.logOut() {
    Store(this).logOut()
    startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
}

/** "New here? Create account": grey question, bold blue underlined link. */
fun TextView.altLink(question: String, link: String) {
    text = SpannableStringBuilder("$question ").apply {
        val start = length
        append(link)
        setSpan(ForegroundColorSpan(context.color(R.color.link_blue)), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        setSpan(StyleSpan(android.graphics.Typeface.BOLD), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        setSpan(UnderlineSpan(), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    contentDescription = "$question $link"
}
