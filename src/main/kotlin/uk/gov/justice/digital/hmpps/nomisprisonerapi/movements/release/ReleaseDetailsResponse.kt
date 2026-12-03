package uk.gov.justice.digital.hmpps.nomisprisonerapi.movements.release

import io.swagger.v3.oas.annotations.media.Schema
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helpers.NomisAudit
import java.time.LocalDate

@Schema(description = "Release details for a booking")
data class ReleaseDetailsResponse(
  @Schema(description = "Booking ID")
  val bookingId: Long,

  @Schema(description = "Release date")
  val releaseDate: LocalDate?,

  @Schema(description = "Release movement reason code")
  val reasonCode: String?,

  @Schema(description = "Event status code")
  val statusCode: String,

  @Schema(description = "Comments")
  val comments: String?,

  @Schema(description = "Whether the release details have been verified")
  val verified: Boolean,

  @Schema(description = "Approved release date")
  val approvedReleaseDate: LocalDate?,

  @Schema(description = "Automatic release date")
  val autoReleaseDate: LocalDate?,

  @Schema(description = "DTO approved date")
  val dtoApprovedDate: LocalDate?,

  @Schema(description = "DTO mid term date")
  val dtoMidTermDate: LocalDate?,

  @Schema(description = "Audit data")
  val audit: NomisAudit,

  @Schema(description = "Audit user's active caseload ID (modified user else create user)")
  val userActiveCaseloadId: String?,
)
