package com.pibardoslabs.circlerush.ui.components

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google User Messaging Platform helper. Consent information is refreshed on
 * every app launch and the banner is only loaded when ads are allowed.
 */
object AdsConsentManager {
    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()
    private val adsInitialized = AtomicBoolean(false)

    fun gatherConsent(activity: Activity) {
        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()

        if (consentInformation.canRequestAds()) {
            allowAds(activity)
        }

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (consentInformation.canRequestAds()) {
                        allowAds(activity)
                    } else {
                        _canRequestAds.value = false
                    }
                }
            },
            {
                if (consentInformation.canRequestAds()) {
                    allowAds(activity)
                } else {
                    _canRequestAds.value = false
                }
            }
        )
    }

    /** Debug builds use Google test ads and skip the consent gate. */
    fun enableTestAds(context: Context) {
        allowAds(context)
    }

    private fun allowAds(context: Context) {
        if (adsInitialized.compareAndSet(false, true)) {
            MobileAds.initialize(context) {}
        }
        _canRequestAds.value = true
    }

    fun isPrivacyOptionsRequired(context: Context): Boolean {
        return runCatching {
            UserMessagingPlatform.getConsentInformation(context)
                .privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        }.getOrDefault(false)
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: (FormError?) -> Unit = {}) {
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
                onDismissed(error)
            }
        }
    }
}
