package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

enum class UserRole(val wire: String, val label: String) {
  RENTER("renter", "Renter"),
  OWNER("owner", "Owner");

  companion object {
    fun fromWire(raw: String?): UserRole = entries.firstOrNull { it.wire == raw } ?: RENTER
  }
}

enum class KycStatus(val wire: String) {
  UNVERIFIED("unverified"),
  PENDING("pending"),
  VERIFIED("verified"),
  REJECTED("rejected");

  companion object {
    fun fromWire(raw: String?): KycStatus = entries.firstOrNull { it.wire == raw } ?: UNVERIFIED
  }
}

enum class AccountStatus(val wire: String) {
  ACTIVE("active"),
  SUSPENDED("suspended"),
  BANNED("banned");

  companion object {
    fun fromWire(raw: String?): AccountStatus = entries.firstOrNull { it.wire == raw } ?: ACTIVE
  }
}

enum class AppThemeMode(val label: String) {
  DARK("Obsidian Dark"),
  LIGHT("Crisp Light"),
  SYSTEM("System"),
}

data class NigerianCity(
  val name: String,
  val stateLabel: String,
  val latitude: Double,
  val longitude: Double,
)

object NigeriaLocale {
  const val COUNTRY_NAME = "Nigeria"
  const val COUNTRY_CODE = "NG"
  const val CURRENCY_CODE = "NGN"
  const val CURRENCY_SYMBOL = "₦"
  const val FLAG_EMOJI = "🇳🇬"

  val HUB_CITIES = listOf(
    NigerianCity("Lagos", "Lagos", 6.5244, 3.3792),
    NigerianCity("Abuja", "FCT Abuja", 9.0765, 7.3986),
    NigerianCity("Port Harcourt", "Rivers", 4.8156, 7.0498),
    NigerianCity("Ibadan", "Oyo", 7.3775, 3.9470),
    NigerianCity("Kano", "Kano", 12.0022, 8.5920),
    NigerianCity("Enugu", "Enugu", 6.4584, 7.5464),
  )

  val CITY_NAMES: List<String> = HUB_CITIES.map { it.name }

  fun formatNaira(amount: Double): String {
    val rounded = amount.roundToInt()
    return "$CURRENCY_SYMBOL${String.format(Locale.US, "%,d", rounded)}"
  }

  fun nearestCityFor(cityRaw: String?): NigerianCity {
    val clean = cityRaw?.trim().orEmpty()
    return HUB_CITIES.firstOrNull { clean.contains(it.name, ignoreCase = true) } ?: HUB_CITIES.first()
  }
}

enum class ProtectionPlan(
  val wire: String,
  val title: String,
  val dailyNgn: Double,
  val deductibleText: String,
  val summary: String,
) {
  MINIMUM(
    wire = "minimum",
    title = "Minimum",
    dailyNgn = 0.0,
    deductibleText = "₦1,500,000 max out-of-pocket",
    summary = "Statutory third-party liability cover included at no daily surcharge.",
  ),
  STANDARD(
    wire = "standard",
    title = "Standard",
    dailyNgn = 25000.0,
    deductibleText = "₦350,000 deductible",
    summary = "Physical damage protection, 24/7 Nigerian roadside support, and ₦350,000 excess cap.",
  ),
  PREMIUM(
    wire = "premium",
    title = "Premier",
    dailyNgn = 45000.0,
    deductibleText = "₦0 deductible",
    summary = "Zero-deductible comprehensive & theft cover across Nigeria plus priority concierge.",
  );

  companion object {
    fun fromWire(raw: String?): ProtectionPlan = entries.firstOrNull { it.wire == raw } ?: STANDARD
  }
}

data class PricingBreakdown(
  val days: Int,
  val rentalSubtotalNgn: Double,
  val protectionFeeNgn: Double,
  val platformFeeNgn: Double,
  val taxesNgn: Double,
  val securityDepositNgn: Double,
  val totalAmountNgn: Double,
)

object PricingCalculator {
  const val PLATFORM_FEE_RATE = 0.12
  const val VAT_RATE = 0.075
  const val REFUNDABLE_DEPOSIT_NGN = 150000.0

  fun calculate(dailyPriceNgn: Double, days: Int, plan: ProtectionPlan): PricingBreakdown {
    val safeDays = days.coerceIn(1, 90)
    val subtotal = (dailyPriceNgn * safeDays).roundToInt().toDouble()
    val protection = (plan.dailyNgn * safeDays).roundToInt().toDouble()
    val platformFee = (subtotal * PLATFORM_FEE_RATE).roundToInt().toDouble()
    val taxes = (subtotal * VAT_RATE).roundToInt().toDouble()
    val total = subtotal + protection + platformFee + taxes + REFUNDABLE_DEPOSIT_NGN
    return PricingBreakdown(
      days = safeDays,
      rentalSubtotalNgn = subtotal,
      protectionFeeNgn = protection,
      platformFeeNgn = platformFee,
      taxesNgn = taxes,
      securityDepositNgn = REFUNDABLE_DEPOSIT_NGN,
      totalAmountNgn = total,
    )
  }
}

object AntiScamFilter {
  data class SanitizationResult(
    val sanitizedText: String,
    val redacted: Boolean,
    val warningReason: String?,
  )

  private val phoneRegex = Regex("""(\+?\d[\d\s\-().]{7,}\d)""")
  private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
  private val urlRegex = Regex("""(https?://\S+|www\.\S+)""", RegexOption.IGNORE_CASE)
  private val offPlatformPaymentRegex = Regex(
    """\b(opay|palmpay|kuda|moniepoint|paga|bank\s*transfer|whatsapp|telegram|signal|zelle|cashapp|cash\s*app|venmo|paypal|western\s*union|crypto|bitcoin|usdt|wire\s*transfer|off[\s-]*platform)\b""",
    RegexOption.IGNORE_CASE,
  )

  fun sanitizeMessage(input: String): SanitizationResult {
    var text = input.trim()
    var redacted = false
    var reason: String? = null

    if (phoneRegex.containsMatchIn(text)) {
      text = phoneRegex.replace(text, "[phone hidden]")
      redacted = true
      reason = "Phone numbers are masked to prevent off-platform scams."
    }
    if (emailRegex.containsMatchIn(text)) {
      text = emailRegex.replace(text, "[email hidden]")
      redacted = true
      reason = "Email addresses are masked to protect your privacy."
    }
    if (urlRegex.containsMatchIn(text)) {
      text = urlRegex.replace(text, "[external link blocked]")
      redacted = true
      reason = "External links are blocked for escrow safety."
    }
    if (offPlatformPaymentRegex.containsMatchIn(text)) {
      text = offPlatformPaymentRegex.replace(text, "[blocked off-platform term]")
      redacted = true
      reason = "Off-platform transfer apps or chat handles are blocked to prevent scamming."
    }
    return SanitizationResult(text, redacted, reason)
  }

  fun isValidEmail(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.length !in 5..160 || clean.contains(' ')) return false
    return Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""").matches(clean)
  }

  fun hashLicense(licenseNumber: String): String {
    val normalized = "${NigeriaLocale.COUNTRY_CODE}:${licenseNumber.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")}"
    val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun isAdultDob(dobIso: String): Boolean {
    val match = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(dobIso.trim()) ?: return false
    val year = match.groupValues[1].toIntOrNull() ?: return false
    val month = match.groupValues[2].toIntOrNull() ?: return false
    val day = match.groupValues[3].toIntOrNull() ?: return false
    if (month !in 1..12 || day !in 1..31) return false
    val cal = java.util.Calendar.getInstance()
    val currentYear = cal.get(java.util.Calendar.YEAR)
    val currentMonth = cal.get(java.util.Calendar.MONTH) + 1
    val currentDay = cal.get(java.util.Calendar.DAY_OF_MONTH)
    var age = currentYear - year
    if (currentMonth < month || (currentMonth == month && currentDay < day)) age--
    return age in 18..110
  }

  fun isFutureDateIso(dateIso: String): Boolean {
    val match = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(dateIso.trim()) ?: return false
    val year = match.groupValues[1].toIntOrNull() ?: return false
    val month = match.groupValues[2].toIntOrNull() ?: return false
    val day = match.groupValues[3].toIntOrNull() ?: return false
    if (month !in 1..12 || day !in 1..31) return false
    val target = java.util.Calendar.getInstance().apply {
      set(year, month - 1, day, 23, 59, 59)
    }
    return target.timeInMillis > System.currentTimeMillis()
  }
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val avatarUrl: String? = null,
  val bio: String? = null,
  val kycStatus: String = "unverified",
  val accountStatus: String = "active",
  val banReason: String? = null,
  @ServerTimestamp val bannedAt: Timestamp? = null,
  val kycRejectionReason: String? = null,
  val reviewedBy: String? = null,
  val licenseHash: String? = null,
  val hostRating: Double = 5.0,
  val totalTrips: Long = 0L,
  val superhost: Boolean = false,
  @ServerTimestamp val verifiedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val kycStatusEnum: KycStatus get() = KycStatus.fromWire(kycStatus)
  val accountStatusEnum: AccountStatus get() = AccountStatus.fromWire(accountStatus)
  val isBannedOrSuspended: Boolean get() = accountStatusEnum != AccountStatus.ACTIVE
  val verified: Boolean get() = kycStatusEnum == KycStatus.VERIFIED && !isBannedOrSuspended
}

@Keep
@IgnoreExtraProperties
data class PrivateProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String = "",
  val phone: String? = null,
  val legalName: String? = null,
  val dobIso: String? = null,
  val countryCode: String = NigeriaLocale.COUNTRY_CODE,
  val currencyCode: String = NigeriaLocale.CURRENCY_CODE,
  val preferredRole: String = "renter",
  val licenseLast4: String? = null,
  val licenseExpiryIso: String? = null,
  val licenseHash: String? = null,
  val frontIdUri: String? = null,
  val backIdUri: String? = null,
  val selfieUri: String? = null,
  val frontIdDataUrl: String? = null,
  val backIdDataUrl: String? = null,
  val selfieDataUrl: String? = null,
  val kycCompleted: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
  @DocumentId val id: String = "",
  val title: String = "",
  val body: String = "",
  val type: String = "system",
  val unread: Boolean = true,
  val actionRef: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VehicleListing(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val ownerName: String = "",
  val ownerRating: Double = 5.0,
  val superhost: Boolean = false,
  val ownerVerified: Boolean = true,
  val make: String = "",
  val model: String = "",
  val year: Long = 2024L,
  val category: String = "SUV",
  val transmission: String = "Automatic",
  val seats: Long = 5L,
  val fuelType: String = "Petrol",
  val dailyPriceNgn: Double = 120000.0,
  val city: String = "Lagos",
  val country: String = NigeriaLocale.COUNTRY_NAME,
  val latitude: Double = 6.5244,
  val longitude: Double = 3.3792,
  val description: String = "",
  val features: List<String> = emptyList(),
  val photoRefs: List<String> = listOf("car_range_rover"),
  val instantBook: Boolean = true,
  val listingStatus: String = "approved",
  val rating: Double = 5.0,
  val tripCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val fullTitle: String get() = "$year $make $model"
}

@Keep
@IgnoreExtraProperties
data class BookingRecord(
  @DocumentId val id: String = "",
  val renterId: String = "",
  val renterName: String = "",
  val ownerId: String = "",
  val ownerName: String = "",
  val participantUids: List<String> = emptyList(),
  val vehicleId: String = "",
  val vehicleTitle: String = "",
  val vehicleCategory: String = "SUV",
  val vehicleCity: String = "Lagos",
  val vehiclePhotoRef: String = "car_range_rover",
  val startDateIso: String = "",
  val endDateIso: String = "",
  val totalDays: Long = 1L,
  val dailyPriceNgn: Double = 120000.0,
  val protectionPlan: String = "standard",
  val protectionFeeNgn: Double = 25000.0,
  val platformFeeNgn: Double = 14400.0,
  val taxesNgn: Double = 9000.0,
  val securityDepositNgn: Double = PricingCalculator.REFUNDABLE_DEPOSIT_NGN,
  val totalAmountNgn: Double = 318400.0,
  val displayCurrency: String = NigeriaLocale.CURRENCY_CODE,
  val paymentLast4: String = "4242",
  val paymentStatus: String = "escrow_hold",
  val status: String = "confirmed",
  val unlockCode: String = "8492-VD",
  val releasePin: String = "482910",
  val renterVerified: Boolean = false,
  val ownerVerified: Boolean = false,
  val renterChecklistDone: Boolean = false,
  val ownerChecklistDone: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TripMessage(
  @DocumentId val id: String = "",
  val bookingId: String = "",
  val participantUids: List<String> = emptyList(),
  val senderId: String = "",
  val senderName: String = "",
  val body: String = "",
  val redactedPii: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IncidentReport(
  @DocumentId val id: String = "",
  val reporterId: String = "",
  val targetUserId: String = "",
  val bookingId: String? = null,
  val category: String = "Safety",
  val description: String = "",
  val status: String = "open",
  val resolutionNotes: String? = null,
  val reviewedBy: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserReview(
  @DocumentId val id: String = "",
  val bookingId: String = "",
  val vehicleId: String = "",
  val vehicleTitle: String = "",
  val reviewerId: String = "",
  val reviewerName: String = "",
  val reviewerRole: String = "renter",
  val targetUserId: String = "",
  val targetUserName: String = "",
  val rating: Int = 5,
  val comment: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class ReviewSummary(
  val averageRating: Double,
  val reviewCount: Int,
)

fun computeReviewSummary(reviews: List<UserReview>): ReviewSummary {
  if (reviews.isEmpty()) return ReviewSummary(averageRating = 0.0, reviewCount = 0)
  val avg = reviews.map { it.rating.coerceIn(1, 5) }.average()
  val rounded = (avg * 10.0).roundToInt() / 10.0
  return ReviewSummary(averageRating = rounded, reviewCount = reviews.size)
}

