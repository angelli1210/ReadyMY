package com.swe401.readymy.ui.profile
import androidx.core.widget.doAfterTextChanged
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.databinding.ViewProfileFieldsBinding
import com.swe401.readymy.domain.validateName

/**
 * The name field on the Profile screen: [fill] shows the saved name, [validate] returns the profile
 * or shows the error under the field.
 * Assignment brief, feature: User Profile. Checks the name with the same rule as Sign up before it is saved.
 */
class ProfileForm(private val b: ViewProfileFieldsBinding) {

    init {
        b.name.doAfterTextChanged { b.nameLayout.error = null }
    }

    fun fill(profile: Store.Profile) {
        b.name.setText(profile.name)
    }

    fun validate(): Store.Profile? {
        val name = b.name.text.toString()
        val error = validateName(name) ?: return Store.Profile(name.trim())
        b.nameLayout.error = error
        b.name.requestFocus()
        return null
    }
}
