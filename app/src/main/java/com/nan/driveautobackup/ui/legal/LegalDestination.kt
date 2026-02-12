package com.nan.driveautobackup.ui.legal

/**
 * Sealed class untuk navigasi antar halaman legal & support
 * Digunakan di AccountScreen untuk state-based navigation
 */
sealed class LegalDestination {
    object None : LegalDestination()
    object SecurityPrivacy : LegalDestination()
    object Notifications : LegalDestination()
    object HelpSupport : LegalDestination()
    object AboutApp : LegalDestination()
    object PrivacyPolicy : LegalDestination()
    object TermsOfService : LegalDestination()
}
