package com.example

import com.example.data.model.AccountStatus
import com.example.data.model.AntiScamFilter
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.PricingCalculator
import com.example.data.model.ProtectionPlan
import com.example.data.model.PublicProfile
import com.example.data.model.UserReview
import com.example.data.model.computeReviewSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VeloDriveDomainTest {

  @Test
  fun antiScamFilter_redactsNigerianPhoneEmailLinksAndOffPlatformApps() {
    val intlPhoneMsg = AntiScamFilter.sanitizeMessage("Call me on +234 803 123 4567 today")
    assertTrue(intlPhoneMsg.redacted)
    assertFalse(intlPhoneMsg.sanitizedText.contains("803 123 4567"))

    val localPhoneMsg = AntiScamFilter.sanitizeMessage("Reach me at 08031234567")
    assertTrue(localPhoneMsg.redacted)
    assertFalse(localPhoneMsg.sanitizedText.contains("08031234567"))

    val emailMsg = AntiScamFilter.sanitizeMessage("Send deposit to scammer@mail.com")
    assertTrue(emailMsg.redacted)
    assertFalse(emailMsg.sanitizedText.contains("scammer@mail.com"))

    val ngAppsMsg = AntiScamFilter.sanitizeMessage("Transfer via OPay, PalmPay, Kuda or WhatsApp at https://evil.ng/pay")
    assertTrue(ngAppsMsg.redacted)
    assertFalse(ngAppsMsg.sanitizedText.lowercase().contains("opay"))
    assertFalse(ngAppsMsg.sanitizedText.lowercase().contains("palmpay"))
    assertFalse(ngAppsMsg.sanitizedText.lowercase().contains("kuda"))
    assertFalse(ngAppsMsg.sanitizedText.lowercase().contains("whatsapp"))
    assertFalse(ngAppsMsg.sanitizedText.contains("evil.ng"))

    val safeMsg = AntiScamFilter.sanitizeMessage("On my way to the Victoria Island pickup hub now.")
    assertFalse(safeMsg.redacted)
  }

  @Test
  fun antiScamFilter_validatesAdultDobExpiryAndNigeriaLicenseHash() {
    assertTrue(AntiScamFilter.isAdultDob("1992-05-14"))
    assertFalse(AntiScamFilter.isAdultDob("2018-01-01"))
    assertFalse(AntiScamFilter.isAdultDob("not-a-date"))

    assertTrue(AntiScamFilter.isFutureDateIso("2030-12-31"))
    assertFalse(AntiScamFilter.isFutureDateIso("2020-01-01"))

    val hash1 = AntiScamFilter.hashLicense("lnd-1234-aa99")
    val hash2 = AntiScamFilter.hashLicense("LND1234AA99")
    val hash3 = AntiScamFilter.hashLicense("ABJ9988ZZ11")
    assertEquals(hash1, hash2)
    assertNotEquals(hash1, hash3)
    assertEquals(64, hash1.length)
  }

  @Test
  fun pricingCalculator_computesNairaFeesVatDepositAndTotal() {
    val breakdown = PricingCalculator.calculate(
      dailyPriceNgn = 100000.0,
      days = 2,
      plan = ProtectionPlan.STANDARD,
    )
    assertEquals(200000.0, breakdown.rentalSubtotalNgn, 0.01)
    assertEquals(50000.0, breakdown.protectionFeeNgn, 0.01)
    assertEquals(24000.0, breakdown.platformFeeNgn, 0.01)
    assertEquals(15000.0, breakdown.taxesNgn, 0.01)
    assertEquals(150000.0, breakdown.securityDepositNgn, 0.01)
    assertEquals(439000.0, breakdown.totalAmountNgn, 0.01)
  }

  @Test
  fun nigeriaLocale_locksToNigeriaAndFormatsNaira() {
    assertEquals("Nigeria", NigeriaLocale.COUNTRY_NAME)
    assertEquals("NG", NigeriaLocale.COUNTRY_CODE)
    assertEquals("NGN", NigeriaLocale.CURRENCY_CODE)
    assertEquals("₦120,000", NigeriaLocale.formatNaira(120000.0))
    assertEquals("Lagos", NigeriaLocale.nearestCityFor("Unknown Foreign City").name)
    assertEquals("Abuja", NigeriaLocale.nearestCityFor("Wuse II, Abuja").name)
  }

  @Test
  fun computeReviewSummary_handlesEmptyMixedRoundingAndClamping() {
    val emptySummary = computeReviewSummary(emptyList())
    assertEquals(0.0, emptySummary.averageRating, 0.001)
    assertEquals(0, emptySummary.reviewCount)

    val reviews = listOf(
      UserReview(id = "r1", rating = 5, comment = "Smooth Lagos pickup."),
      UserReview(id = "r2", rating = 4, comment = "Clean interior and punctual."),
      UserReview(id = "r3", rating = 5, comment = "Great escrow handover."),
    )
    val mixedSummary = computeReviewSummary(reviews)
    // (5 + 4 + 5) / 3.0 = 4.666... -> 4.7
    assertEquals(4.7, mixedSummary.averageRating, 0.001)
    assertEquals(3, mixedSummary.reviewCount)

    val clampedSummary = computeReviewSummary(
      listOf(
        UserReview(id = "c1", rating = 99, comment = "Upper bound clamped."),
        UserReview(id = "c2", rating = -5, comment = "Lower bound clamped."),
      )
    )
    // Clamped to 5 and 1 -> avg 3.0
    assertEquals(3.0, clampedSummary.averageRating, 0.001)
    assertEquals(2, clampedSummary.reviewCount)
  }

  @Test
  fun reviewComment_sanitizesContactInfoAndOffPlatformPayments() {
    val result = AntiScamFilter.sanitizeMessage(
      "Host was polite, pay next time on WhatsApp +234 809 555 1234 or via OPay"
    )
    assertTrue(result.redacted)
    assertFalse(result.sanitizedText.contains("809 555 1234"))
    assertFalse(result.sanitizedText.lowercase().contains("whatsapp"))
    assertFalse(result.sanitizedText.lowercase().contains("opay"))
  }

  @Test
  fun antiScamFilter_validatesEmailFormat() {
    assertTrue(AntiScamFilter.isValidEmail("chidi.okafor@velodrive.ng"))
    assertTrue(AntiScamFilter.isValidEmail("amina+lagos@example.com"))
    assertFalse(AntiScamFilter.isValidEmail("not-an-email"))
    assertFalse(AntiScamFilter.isValidEmail("missing@domain"))
    assertFalse(AntiScamFilter.isValidEmail("has space@example.com"))
    assertFalse(AntiScamFilter.isValidEmail(""))
  }

  @Test
  fun publicProfile_enforcesManualKycAndActiveAccountStatus() {
    assertEquals(KycStatus.UNVERIFIED, KycStatus.fromWire("unknown"))
    assertEquals(KycStatus.PENDING, KycStatus.fromWire("pending"))
    assertEquals(KycStatus.VERIFIED, KycStatus.fromWire("verified"))
    assertEquals(KycStatus.REJECTED, KycStatus.fromWire("rejected"))

    assertEquals(AccountStatus.ACTIVE, AccountStatus.fromWire(null))
    assertEquals(AccountStatus.SUSPENDED, AccountStatus.fromWire("suspended"))
    assertEquals(AccountStatus.BANNED, AccountStatus.fromWire("banned"))

    val verifiedActive = PublicProfile(kycStatus = "verified", accountStatus = "active")
    assertTrue(verifiedActive.verified)
    assertFalse(verifiedActive.isBannedOrSuspended)

    val pendingActive = PublicProfile(kycStatus = "pending", accountStatus = "active")
    assertFalse(pendingActive.verified)

    val rejectedActive = PublicProfile(kycStatus = "rejected", accountStatus = "active")
    assertFalse(rejectedActive.verified)

    val verifiedSuspended = PublicProfile(kycStatus = "verified", accountStatus = "suspended")
    assertFalse(verifiedSuspended.verified)
    assertTrue(verifiedSuspended.isBannedOrSuspended)

    val verifiedBanned = PublicProfile(kycStatus = "verified", accountStatus = "banned")
    assertFalse(verifiedBanned.verified)
    assertTrue(verifiedBanned.isBannedOrSuspended)
  }
}
