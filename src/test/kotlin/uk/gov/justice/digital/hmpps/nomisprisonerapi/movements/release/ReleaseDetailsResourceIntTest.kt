package uk.gov.justice.digital.hmpps.nomisprisonerapi.movements.release

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.reactive.server.WebTestClient
import uk.gov.justice.digital.hmpps.nomisprisonerapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.integration.expectBodyResponse
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.StaffUserAccount
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit.SECONDS

class ReleaseDetailsResourceIntTest : IntegrationTestBase() {

  @Autowired
  private lateinit var jdbcTemplate: JdbcTemplate

  private lateinit var booking: OffenderBooking
  private var staffAccount: StaffUserAccount? = null

  @AfterEach
  fun tearDown() {
    repository.deleteOffenders()
    staffAccount?.let { repository.deleteStaffByAccount(it) }
    staffAccount = null
  }

  @Nested
  @DisplayName("GET /movements/{bookingId}/release-details")
  inner class GetReleaseDetails {

    @Nested
    inner class HappyPath {
      @Test
      fun `should get all release details`() {
        nomisDataBuilder.build {
          offender {
            booking = booking {
              releaseDetails(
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

        webTestClient.getReleaseDetailsOk(booking.bookingId)
          .apply {
            assertThat(bookingId).isEqualTo(booking.bookingId)
            assertThat(releaseDate).isEqualTo(LocalDate.parse("2026-12-25"))
            assertThat(reasonCode).isEqualTo("CR")
            assertThat(statusCode).isEqualTo("COMP")
            assertThat(comments).isEqualTo("Released on licence")
            assertThat(verified).isTrue()
            assertThat(approvedReleaseDate).isEqualTo(LocalDate.parse("2026-12-20"))
            assertThat(autoReleaseDate).isEqualTo(LocalDate.parse("2026-12-24"))
            assertThat(dtoApprovedDate).isEqualTo(LocalDate.parse("2026-12-01"))
            assertThat(dtoMidTermDate).isEqualTo(LocalDate.parse("2026-11-01"))
            assertThat(audit.createUsername).isEqualTo("SA")
            assertThat(audit.createDatetime).isCloseTo(LocalDateTime.now(), within(10, SECONDS))
          }
      }

      @Test
      fun `should allow nullable fields to be missing`() {
        nomisDataBuilder.build {
          offender {
            booking = booking {
              releaseDetails(
                releaseDate = null,
                comment = null,
                movementReasonCode = null,
                eventStatus = "SCH",
              )
            }
          }
        }

        webTestClient.getReleaseDetailsOk(booking.bookingId)
          .apply {
            assertThat(bookingId).isEqualTo(booking.bookingId)
            assertThat(releaseDate).isNull()
            assertThat(reasonCode).isNull()
            assertThat(statusCode).isEqualTo("SCH")
            assertThat(comments).isNull()
            assertThat(approvedReleaseDate).isNull()
            assertThat(autoReleaseDate).isNull()
            assertThat(dtoApprovedDate).isNull()
            assertThat(dtoMidTermDate).isNull()
          }
      }

      @Test
      fun `should return verified false when not verified`() {
        nomisDataBuilder.build {
          offender {
            booking = booking {
              releaseDetails(verified = false)
            }
          }
        }

        webTestClient.getReleaseDetailsOk(booking.bookingId)
          .apply { assertThat(verified).isFalse() }
      }

      @Test
      fun `should use the active caseload of the modify user`() {
        nomisDataBuilder.build {
          staff {
            staffAccount = account(username = "RELMOD", activeCaseloadId = "LEI")
          }
          offender {
            booking = booking { releaseDetails() }
          }
        }
        setAuditUsers(booking, modifyUserId = "RELMOD")

        webTestClient.getReleaseDetailsOk(booking.bookingId)
          .apply { assertThat(userActiveCaseloadId).isEqualTo("LEI") }
      }

      @Test
      fun `should fall back to the active caseload of the create user`() {
        nomisDataBuilder.build {
          offender {
            booking = booking { releaseDetails() }
          }
        }

        webTestClient.getReleaseDetailsOk(booking.bookingId)
          .apply { assertThat(userActiveCaseloadId).isEqualTo("CADM_I") }
      }

      @Test
      fun `should return no caseload when the audit user has no account`() {
        nomisDataBuilder.build {
          offender {
            booking = booking { releaseDetails() }
          }
        }
        setAuditUsers(booking, createUsername = "NO_ACCOUNT")

        webTestClient.getReleaseDetailsOk(booking.bookingId)
          .apply { assertThat(userActiveCaseloadId).isNull() }
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `should return not found for unknown booking`() {
        webTestClient.getReleaseDetails(bookingId = 999999)
          .expectStatus().isNotFound
      }

      @Test
      fun `should return not found when booking has no release details`() {
        nomisDataBuilder.build {
          offender {
            booking = booking()
          }
        }

        webTestClient.getReleaseDetails(booking.bookingId)
          .expectStatus().isNotFound
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `should return unauthorised for missing token`() {
        webTestClient.get()
          .uri("/movements/1/release-details")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `should return forbidden for missing role`() {
        webTestClient.get()
          .uri("/movements/1/release-details")
          .headers(setAuthorisation())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `should return forbidden for wrong role`() {
        webTestClient.get()
          .uri("/movements/1/release-details")
          .headers(setAuthorisation(roles = listOf("ROLE_INVALID")))
          .exchange()
          .expectStatus().isForbidden
      }
    }

    private fun setAuditUsers(booking: OffenderBooking, createUsername: String? = null, modifyUserId: String? = null) {
      createUsername?.let {
        jdbcTemplate.update("update OFFENDER_RELEASE_DETAILS set CREATE_USER_ID = ? where OFFENDER_BOOK_ID = ?", it, booking.bookingId)
      }
      modifyUserId?.let {
        jdbcTemplate.update("update OFFENDER_RELEASE_DETAILS set MODIFY_USER_ID = ? where OFFENDER_BOOK_ID = ?", it, booking.bookingId)
      }
    }

    private fun WebTestClient.getReleaseDetails(bookingId: Long) = get()
      .uri("/movements/{bookingId}/release-details", bookingId)
      .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
      .exchange()

    private fun WebTestClient.getReleaseDetailsOk(bookingId: Long) = getReleaseDetails(bookingId)
      .expectStatus().isOk
      .expectBodyResponse<ReleaseDetailsResponse>()
  }
}
