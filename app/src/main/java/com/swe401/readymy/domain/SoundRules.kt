package com.swe401.readymy.domain

/** Sound effects play only when the student left sounds on and the phone is not on silent or vibrate. */
fun effectsAllowed(switchOn: Boolean, phoneSilent: Boolean): Boolean = switchOn && !phoneSilent

/** The quiz music also stays off while TalkBack is reading and while other music is already playing. */
fun musicAllowed(switchOn: Boolean, phoneSilent: Boolean, talkBack: Boolean, otherMusic: Boolean): Boolean =
    effectsAllowed(switchOn, phoneSilent) && !talkBack && !otherMusic
