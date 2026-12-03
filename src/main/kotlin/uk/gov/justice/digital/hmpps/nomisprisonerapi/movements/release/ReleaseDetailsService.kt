package uk.gov.justice.digital.hmpps.nomisprisonerapi.movements.release

import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.NotFoundException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helpers.toAudit
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReleaseDetails
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBookingRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderReleaseDetailsRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.movements.MovementHelpers

@Transactional(readOnly = true)
@Service
class ReleaseDetailsService(
  private val offenderBookingRepository: OffenderBookingRepository,
  private val releaseDetailsRepository: OffenderReleaseDetailsRepository,
  private val movementHelpers: MovementHelpers,
) {
  fun getReleaseDetails(bookingId: Long): ReleaseDetailsResponse {
    if (!offenderBookingRepository.existsById(bookingId)) {
      throw NotFoundException("Booking with id=$bookingId not found")
    }
    return releaseDetailsRepository.findByIdOrNull(bookingId)
      ?.toResponse()
      ?: throw NotFoundException("Release details not found for booking with id=$bookingId")
  }

  private fun OffenderReleaseDetails.toResponse() = ReleaseDetailsResponse(
    bookingId = offenderBooking.bookingId,
    releaseDate = releaseDate,
    reasonCode = movementReasonCode,
    statusCode = eventStatus.code,
    comments = comment,
    verified = verified,
    approvedReleaseDate = approvedReleaseDate,
    autoReleaseDate = autoReleaseDate,
    dtoApprovedDate = dtoApprovedDate,
    dtoMidTermDate = dtoMidTermDate,
    audit = toAudit(),
    userActiveCaseloadId = movementHelpers.activeCaseloadId(modifyUserId ?: createUsername),
  )
}
