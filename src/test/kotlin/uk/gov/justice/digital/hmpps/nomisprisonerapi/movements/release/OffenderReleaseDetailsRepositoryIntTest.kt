package uk.gov.justice.digital.hmpps.nomisprisonerapi.movements.release

import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.nomisprisonerapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReleaseDetails
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBookingRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderReleaseDetailsRepository
import java.time.LocalDate

/**
 * Temporary test to exercise the new OffenderReleaseDetails JPA entity/repository using the new test data
 * builder. This will be superseded by resource-level tests in later PRs.
 */
class OffenderReleaseDetailsRepositoryIntTest(
  @Autowired private val releaseDetailsRepository: OffenderReleaseDetailsRepository,
  @Autowired private val offenderBookingRepository: OffenderBookingRepository,
  @Autowired private val entityManager: EntityManager,
) : IntegrationTestBase() {

  private lateinit var booking: OffenderBooking
  private lateinit var releaseDetails: OffenderReleaseDetails

  @AfterEach
  fun `reset data`() {
    repository.deleteOffenders()
  }

  @Test
  @Transactional
  fun `should save and load release details for a booking`() {
    nomisDataBuilder.build {
      offender {
        booking = booking {
          releaseDetails = releaseDetails(
            releaseDate = LocalDate.parse("2026-12-25"),
            comment = "Released on licence",
            movementReasonCode = "CR",
            eventStatus = "COMP",
            approvedReleaseDate = LocalDate.parse("2026-12-20"),
            autoReleaseDate = LocalDate.parse("2026-12-24"),
            dtoApprovedDate = LocalDate.parse("2026-12-01"),
            dtoMidTermDate = LocalDate.parse("2026-11-01"),
            verified = true,
          )
        }
      }
    }
    entityManager.flush()
    entityManager.clear()

    with(releaseDetailsRepository.findByIdOrNull(booking.bookingId)!!) {
      assertThat(offenderBooking.bookingId).isEqualTo(booking.bookingId)
      assertThat(eventId).isEqualTo(releaseDetails.eventId)
      assertThat(releaseDate).isEqualTo(LocalDate.parse("2026-12-25"))
      assertThat(comment).isEqualTo("Released on licence")
      assertThat(movementType).isEqualTo("REL")
      assertThat(movementReasonCode).isEqualTo("CR")
      assertThat(eventStatus.code).isEqualTo("COMP")
      assertThat(approvedReleaseDate).isEqualTo(LocalDate.parse("2026-12-20"))
      assertThat(autoReleaseDate).isEqualTo(LocalDate.parse("2026-12-24"))
      assertThat(dtoApprovedDate).isEqualTo(LocalDate.parse("2026-12-01"))
      assertThat(dtoMidTermDate).isEqualTo(LocalDate.parse("2026-11-01"))
      assertThat(verified).isTrue()
      assertThat(createUsername).isNotBlank()
      assertThat(createDatetime).isNotNull()
    }
  }

  @Test
  @Transactional
  fun `should default optional values and give each booking its own event id`() {
    lateinit var otherBooking: OffenderBooking
    lateinit var otherReleaseDetails: OffenderReleaseDetails
    nomisDataBuilder.build {
      offender {
        booking = booking { releaseDetails = releaseDetails() }
      }
      offender {
        otherBooking = booking { otherReleaseDetails = releaseDetails() }
      }
    }
    entityManager.flush()
    entityManager.clear()

    with(releaseDetailsRepository.findByIdOrNull(booking.bookingId)!!) {
      assertThat(comment).isNull()
      assertThat(approvedReleaseDate).isNull()
      assertThat(verified).isFalse()
      assertThat(eventStatus.code).isEqualTo("SCH")
      assertThat(eventId).isNotEqualTo(otherReleaseDetails.eventId)
    }
    assertThat(releaseDetailsRepository.findByIdOrNull(otherBooking.bookingId)).isNotNull
  }

  @Test
  @Transactional
  fun `should find release details from the booking`() {
    nomisDataBuilder.build {
      offender {
        booking = booking { releaseDetails = releaseDetails() }
      }
    }
    entityManager.flush()
    entityManager.clear()

    assertThat(offenderBookingRepository.findByIdOrNull(booking.bookingId)!!.releaseDetails?.eventId)
      .isEqualTo(releaseDetails.eventId)
  }

  @Test
  fun `should delete release details when the offender is deleted`() {
    nomisDataBuilder.build {
      offender {
        booking = booking { releaseDetails = releaseDetails() }
      }
    }
    assertThat(releaseDetailsRepository.count()).isEqualTo(1)

    repository.deleteOffenders()

    assertThat(releaseDetailsRepository.count()).isEqualTo(0)
  }
}
