package uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders

import jakarta.persistence.EntityManager
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.EventStatus
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReleaseDetails
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderReleaseDetailsRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.ReferenceCodeRepository
import java.time.LocalDate

@DslMarker
annotation class OffenderReleaseDetailsDslMarker

@OffenderReleaseDetailsDslMarker
interface OffenderReleaseDetailsDsl

@Component
class OffenderReleaseDetailsBuilderRepository(
  private val offenderReleaseDetailsRepository: OffenderReleaseDetailsRepository,
  private val eventStatusRepository: ReferenceCodeRepository<EventStatus>,
  private val entityManager: EntityManager,
) {
  fun save(releaseDetails: OffenderReleaseDetails): OffenderReleaseDetails = offenderReleaseDetailsRepository.saveAndFlush(releaseDetails)

  fun lookupEventStatus(code: String): EventStatus = eventStatusRepository.findByIdOrNull(EventStatus.pk(code))!!

  // NOMIS assigns the event id with a trigger, which the test schema does not have
  fun nextEventId(): Long = (entityManager.createNativeQuery("select EVENT_ID.nextval from dual").singleResult as Number).toLong()
}

@Component
class OffenderReleaseDetailsBuilderFactory(private val repository: OffenderReleaseDetailsBuilderRepository) {
  fun builder() = OffenderReleaseDetailsBuilder(repository)
}

class OffenderReleaseDetailsBuilder(private val repository: OffenderReleaseDetailsBuilderRepository) : OffenderReleaseDetailsDsl {
  fun build(
    booking: OffenderBooking,
    releaseDate: LocalDate?,
    comment: String?,
    movementReasonCode: String?,
    eventStatus: String,
    approvedReleaseDate: LocalDate?,
    autoReleaseDate: LocalDate?,
    dtoApprovedDate: LocalDate?,
    dtoMidTermDate: LocalDate?,
    verified: Boolean,
  ): OffenderReleaseDetails = OffenderReleaseDetails(
    offenderBooking = booking,
    eventId = repository.nextEventId(),
    releaseDate = releaseDate,
    comment = comment,
    movementReasonCode = movementReasonCode,
    eventStatus = repository.lookupEventStatus(eventStatus),
    approvedReleaseDate = approvedReleaseDate,
    autoReleaseDate = autoReleaseDate,
    dtoApprovedDate = dtoApprovedDate,
    dtoMidTermDate = dtoMidTermDate,
    verified = verified,
  )
    .let { repository.save(it) }
}
