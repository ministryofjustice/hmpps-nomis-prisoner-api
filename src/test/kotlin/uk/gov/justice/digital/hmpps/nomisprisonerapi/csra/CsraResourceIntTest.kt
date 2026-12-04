package uk.gov.justice.digital.hmpps.nomisprisonerapi.csra

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import uk.gov.justice.digital.hmpps.nomisprisonerapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentCommittee
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentLevel
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentStatusType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderAssessmentId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Staff
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderAssessmentRepository
import java.time.LocalDate

val RESPONSE_CURRENT_OFFENCE_I = 9923L
val RESPONSE_PREVIOUS_CONVICTIONS_D = 9928L
val RESPONSE_DAMAGE_TO_PROPERTY_S = 9973L

class CsraResourceIntTest : IntegrationTestBase() {
  @Autowired
  private lateinit var offenderAssessmentRepository: OffenderAssessmentRepository

  private lateinit var booking1: OffenderBooking
  private lateinit var booking2: OffenderBooking
  private lateinit var staff: Staff

  @BeforeEach
  fun init() {
    nomisDataBuilder.build {
      staff = staff(firstName = "BILL", lastName = "STAFF") { account(username = "BILLSTAFF") }
      offender(nomsId = "A1111AA") {
        booking1 = booking()
      }
    }
  }

  @AfterEach
  internal fun deleteData() {
    repository.deleteAssessments()
    repository.deleteOffenders()
    repository.delete(staff)
  }

  @DisplayName("POST /prisoners/{offenderNo}/csra")
  @Nested
  inner class CreateCsra {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `no booking`() {
        webTestClient.post().uri("/prisoners/Z9999ZZ/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Not Found: Cannot find latest booking for offender Z9999ZZ")
      }

      @Test
      fun `no placement agency`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue("""{ ${requiredCreateFields()}, "placementAgencyId": "DUFF" }""")
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Bad request: Cannot find placement agency DUFF")
      }

      @Test
      fun `no review placement agency`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue("""{ ${requiredCreateFields()}, "reviewPlacementAgencyId": "DUFF" }""")
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Bad request: Cannot find review placement agency DUFF")
      }

      @Test
      fun `invalid assessment type`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            """{ 
                "assessmentDate": "2025-12-14",
                "status": "A",
                "createdBy": "BILLSTAFF",
                "type": "DUFF"
              }""",
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("Cannot deserialize value of type `uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentType`")
            assertThat(it).contains("String \"DUFF\": not one of the values accepted for Enum class")
          }
      }

      @Test
      fun `invalid committee`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            """{ 
                "assessmentDate": "2025-12-14",
                "calculatedLevel": "HI",
                "status": "A",
                "createdBy": "BILLSTAFF",
                "type": "CSR",
                "createdDateTime": "2025-12-04T12:34:56",
                "committeeCode": "DUFF"
              }""",
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("Cannot deserialize value of type `uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentCommittee`")
            assertThat(it).contains("String \"DUFF\": not one of the values accepted for Enum class")
          }
      }

      @Test
      fun `no created by user`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            """{ 
                "assessmentDate": "2025-12-14",
                "calculatedLevel": "HI",
                "type": "CSRF",
                "status": "A",
                "createdDateTime": "2025-12-04T12:34:56"
              }""",
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("missing (therefore NULL) value for creator parameter createdBy")
          }
      }

      @Test
      fun `invalid created by user`() {
        webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            """{
                "assessmentDate": "2025-12-14",
                "calculatedLevel": "HI",
                "type": "CSRF",
                "status": "A",
                "createdDateTime": "2025-12-04T12:34:56",
                "createdBy": "DUFF"
               }""",
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Bad request: Cannot find user DUFF")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `can create a CSRA with full data`() {
        val created = webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isOk
          .expectBody<CsraCreateResponse>()
          .returnResult()
          .responseBody!!

        nomisDataBuilder.runInTransaction {
          val data = offenderAssessmentRepository.findByIdOrNull(
            OffenderAssessmentId(booking1, created.sequence),
          )

          with(data!!) {
            assertThat(assessmentDate.toString()).isEqualTo("2025-12-14")
            assertThat(assessmentType).isEqualTo(AssessmentType.CSRF)
            assertThat(calculatedLevel).isEqualTo(AssessmentLevel.HI)
            assertThat(score.toString()).isEqualTo("1200")
            assertThat(assessmentStatus).isEqualTo(AssessmentStatusType.A)
            assertThat(assessmentStaff).isEqualTo(staff)
            assertThat(assessmentCommitteeCode).isEqualTo(AssessmentCommittee.GOV)
            assertThat(nextReviewDate).isEqualTo("2026-12-15")
            assertThat(assessmentComment).isEqualTo("comment")
            assertThat(placementAgency?.id).isEqualTo("LEI")
            assertThat(creationDateTime).isEqualTo("2025-12-04T12:34:56")
            assertThat(creationUser).isEqualTo("BILLSTAFF")
            assertThat(reviewLevel).isEqualTo(AssessmentLevel.MED)
            assertThat(approvedLevel).isEqualTo(AssessmentLevel.LOW)
            assertThat(evaluationDate).isEqualTo("2025-12-16")
            assertThat(evaluationResultCode).isEqualTo(EvaluationResultCode.APP)
            assertThat(reviewCommitteeCode).isEqualTo(AssessmentCommittee.SECUR)
            assertThat(reviewCommitteeComment).isEqualTo("reviewCommitteeComment")
            assertThat(reviewPlacementAgency?.id).isEqualTo("MDI")
            assertThat(reviewComment).isEqualTo("reviewComment")
          }
        }
      }

      @ParameterizedTest
      @EnumSource(value = AssessmentLevel::class, names = ["HI_GEN", "HI_SPFC"])
      fun `can create a CSRA with a High General or High Specific level`(level: AssessmentLevel) {
        val created = webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            """
            {
              "assessmentDate": "2025-12-14",
              "calculatedLevel": "$level",
              "reviewLevel": "$level",
              "approvedLevel": "$level",
              "type": "CSR",
              "status": "A",
              "createdBy": "BILLSTAFF",
              "createdDateTime": "2025-12-04T12:34:56"
            }
            """.trimIndent(),
          )
          .exchange()
          .expectStatus().isOk
          .expectBody<CsraCreateResponse>()
          .returnResult()
          .responseBody!!

        nomisDataBuilder.runInTransaction {
          val data = offenderAssessmentRepository.findByIdOrNull(
            OffenderAssessmentId(booking1, created.sequence),
          )

          with(data!!) {
            assertThat(calculatedLevel).isEqualTo(level)
            assertThat(reviewLevel).isEqualTo(level)
            assertThat(approvedLevel).isEqualTo(level)
          }
        }
      }

      @Test
      fun `can create a CSRA with minimal data`() {
        val created = webTestClient.post().uri("/prisoners/A1111AA/csra")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validMinimalCreateJsonRequest())
          .exchange()
          .expectStatus().isOk
          .expectBody<CsraCreateResponse>()
          .returnResult()
          .responseBody!!

        nomisDataBuilder.runInTransaction {
          val data = offenderAssessmentRepository.findByIdOrNull(
            OffenderAssessmentId(booking1, created.sequence),
          )

          with(data!!) {
            assertThat(assessmentDate).isEqualTo("2025-12-14")
            assertThat(assessmentType).isEqualTo(AssessmentType.CSRF)
            assertThat(assessmentStatus).isEqualTo(AssessmentStatusType.A)
            assertThat(assessmentStaff).isEqualTo(staff)
          }
        }
      }
    }
  }

  @DisplayName("PUT /prisoners/booking-id/{bookingId}/csra/{sequence}")
  @Nested
  inner class UpdateCsra {

    @BeforeEach
    fun init() {
      nomisDataBuilder.build {
        offender(nomsId = "A2222BB") {
          booking2 = booking {
            assessment(
              username = "BILLSTAFF",
              assessmentDate = LocalDate.parse("2025-12-29"),
              placementAgency = "BXI",
              assessmentType = AssessmentType.CSR1,
            )
          }
        }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking1.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking1.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking1.bookingId}/csra/1")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `invalid booking`() {
        webTestClient.put().uri("/prisoners/booking-id/999999/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Not Found: Booking with id 999999 not found")
      }

      @Test
      fun `invalid sequence`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking2.bookingId}/csra/99")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullCreateJsonRequest())
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage")
          .isEqualTo("Not Found: CSRA for booking ${booking2.bookingId} and sequence 99 not found")
      }

      @Test
      fun `no placement agency`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking2.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue("""{ ${requiredCreateFields()}, "placementAgencyId": "DUFF" }""")
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Bad request: Cannot find placement agency DUFF")
      }

      @Test
      fun `no review placement agency`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking2.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue("""{ ${requiredCreateFields()}, "reviewPlacementAgencyId": "DUFF" }""")
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("userMessage").isEqualTo("Bad request: Cannot find review placement agency DUFF")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `can update a CSRA with full data`() {
        webTestClient.put().uri("/prisoners/booking-id/${booking2.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(validFullUpdateJsonRequest())
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          val data = offenderAssessmentRepository.findByIdOrNull(
            OffenderAssessmentId(booking2, 1),
          )

          with(data!!) {
            assertThat(assessmentDate.toString()).isEqualTo("2025-12-29")
            assertThat(calculatedLevel).isEqualTo(AssessmentLevel.STANDARD)
            assertThat(assessmentStatus).isEqualTo(AssessmentStatusType.A)
            assertThat(assessmentCommitteeCode).isEqualTo(AssessmentCommittee.GOV)
            assertThat(nextReviewDate).isEqualTo("2026-12-26")
            assertThat(assessmentComment).isEqualTo("comment")
            assertThat(placementAgency?.id).isEqualTo("LEI")
            assertThat(reviewLevel).isEqualTo(AssessmentLevel.MED)
            assertThat(approvedLevel).isEqualTo(AssessmentLevel.LOW)
            assertThat(evaluationDate).isEqualTo("2025-12-16")
            assertThat(evaluationResultCode).isEqualTo(EvaluationResultCode.APP)
            assertThat(reviewCommitteeCode).isEqualTo(AssessmentCommittee.SECUR)
            assertThat(reviewCommitteeComment).isEqualTo("reviewCommitteeComment")
            assertThat(reviewPlacementAgency?.id).isEqualTo("MDI")
            assertThat(reviewComment).isEqualTo("reviewComment")
          }
        }
      }

      @ParameterizedTest
      @EnumSource(value = AssessmentLevel::class, names = ["HI_GEN", "HI_SPFC"])
      fun `can update a CSRA to a High General or High Specific level`(level: AssessmentLevel) {
        webTestClient.put().uri("/prisoners/booking-id/${booking2.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue("""{ "status": "A", "reviewLevel": "$level", "approvedLevel": "$level" }""")
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          val data = offenderAssessmentRepository.findByIdOrNull(
            OffenderAssessmentId(booking2, 1),
          )

          with(data!!) {
            assertThat(reviewLevel).isEqualTo(level)
            assertThat(approvedLevel).isEqualTo(level)
          }
        }
      }
    }
  }

  @DisplayName("GET /prisoners/booking-id/{bookingId}/csra/{sequence}")
  @Nested
  inner class GetCsra {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/booking-id/999999/csra/1")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/booking-id/999999/csra/1")
          .headers(setAuthorisation(roles = listOf("BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/booking-id/999999/csra/1")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `Invalid booking`() {
        webTestClient.get().uri("/prisoners/booking-id/999999/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("Booking with id 999999 not found")
          }
      }

      @Test
      fun `Invalid sequence`() {
        webTestClient.get().uri("/prisoners/booking-id/${booking1.bookingId}/csra/99")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("CSRA for booking ${booking1.bookingId} and sequence 99 not found")
          }
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `can get a CSRA with full data`() {
        nomisDataBuilder.build {
          offender(nomsId = "A2222BB") {
            booking2 = booking {
              assessment(
                username = "BILLSTAFF",
                assessmentDate = LocalDate.parse("2025-12-29"),
                placementAgency = "BXI",
                assessmentType = AssessmentType.CSR1,
                overrideReasonCode = "SECURITY",
              ) {
                assessmentItem(1, RESPONSE_CURRENT_OFFENCE_I)
                assessmentItem(2, RESPONSE_PREVIOUS_CONVICTIONS_D)
                assessmentItem(3, RESPONSE_DAMAGE_TO_PROPERTY_S)
              }
            }
          }
        }

        val data = webTestClient.get().uri("/prisoners/booking-id/${booking2.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody<CsraGetDto>()
          .returnResult()
          .responseBody!!

        with(data) {
          assertThat(assessmentDate).isEqualTo("2025-12-29")
          assertThat(assessmentCreationLocation).isEqualTo("BMI")
          assertThat(type).isEqualTo(AssessmentType.CSR1)
          assertThat(calculatedLevel).isEqualTo(AssessmentLevel.STANDARD)
          assertThat(overrideLevel).isEqualTo(AssessmentLevel.MED)
          assertThat(overrideReasonCode).isEqualTo("SECURITY")
          assertThat(score.toString()).isEqualTo("1000")
          assertThat(status).isEqualTo(AssessmentStatusType.I)
          assertThat(assessmentStaffId).isEqualTo(staff.id)
          assertThat(committeeCode).isEqualTo(AssessmentCommittee.SECSTATE)
          assertThat(nextReviewDate).isEqualTo("2026-12-15")
          assertThat(comment).isEqualTo("a-comment")
          assertThat(placementAgencyId).isEqualTo("BXI")
          assertThat(createdDateTime).isEqualTo("2025-12-27T12:34:56")
          assertThat(createdBy).isEqualTo("BILLSTAFF")
          assertThat(reviewLevel).isEqualTo(AssessmentLevel.PEND)
          assertThat(evaluationDate).isEqualTo("2025-12-28")
          assertThat(evaluationResultCode).isEqualTo(EvaluationResultCode.APP)
          assertThat(reviewCommitteeCode).isEqualTo(AssessmentCommittee.MED)
          assertThat(reviewCommitteeComment).isEqualTo("a-reviewCommitteeComment")
          assertThat(reviewPlacementAgencyId).isNull()
          assertThat(reviewComment).isEqualTo("a-reviewComment")
          assertThat(sections).hasSize(2)
          with(sections[0]) {
            assertThat(code).isEqualTo("2a")
            assertThat(description).isEqualTo("Section 2A : Questions")
            assertThat(questions).hasSize(2)
            with(questions[0]) {
              assertThat(code).isEqualTo("SRCCURR")
              assertThat(description).isEqualTo("Source for current offence?")
              assertThat(responses).hasSize(1)
              with(responses[0]) {
                assertThat(code).isEqualTo("I")
                assertThat(answer).isEqualTo("Inmate/Prisoner")
                assertThat(comment).isEqualTo("Item comment for sequence 1, item 1")
              }
            }
            with(questions[1]) {
              assertThat(code).isEqualTo("SRCPREV")
              assertThat(description).isEqualTo("Source for previous convictions?")
              assertThat(responses).hasSize(1)
              with(responses[0]) {
                assertThat(code).isEqualTo("D")
                assertThat(answer).isEqualTo("Document")
                assertThat(comment).isEqualTo("Item comment for sequence 1, item 2")
              }
            }
          }
          with(sections[1]) {
            assertThat(code).isEqualTo("2b")
            assertThat(description).isEqualTo("Section 2B: Indicators")
            assertThat(questions).hasSize(1)
            with(questions[0]) {
              assertThat(code).isEqualTo("SRCDAM")
              assertThat(description).isEqualTo("Source for damage to property")
              assertThat(responses).hasSize(1)
              with(responses[0]) {
                assertThat(code).isEqualTo("S")
                assertThat(answer).isEqualTo("Staff")
                assertThat(comment).isEqualTo("Item comment for sequence 1, item 3")
              }
            }
          }
        }
      }

      @Test
      fun `can get a CSRA with High General and High Specific levels`() {
        nomisDataBuilder.build {
          offender(nomsId = "A2222BB") {
            booking2 = booking {
              assessment(
                username = "BILLSTAFF",
                assessmentType = AssessmentType.CSRREV,
                calculatedLevel = AssessmentLevel.HI,
                overrideLevel = AssessmentLevel.HI_GEN,
                reviewLevel = AssessmentLevel.HI_SPFC,
              )
            }
          }
        }

        webTestClient.get().uri("/prisoners/booking-id/${booking2.bookingId}/csra/1")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody<CsraGetDto>()
          .returnResult()
          .responseBody!!
          .apply {
            assertThat(calculatedLevel).isEqualTo(AssessmentLevel.HI)
            assertThat(overrideLevel).isEqualTo(AssessmentLevel.HI_GEN)
            assertThat(reviewLevel).isEqualTo(AssessmentLevel.HI_SPFC)
          }
      }
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/csras")
  @Nested
  inner class GetCsrasForPrisoner {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/A1234AA/csras")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/A1234AA/csras")
          .headers(setAuthorisation(roles = listOf("BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/A1234AA/csras")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `Invalid prisoner`() {
        webTestClient.get().uri("/prisoners/DOESNOTEXIST/csras")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("Prisoner DOESNOTEXIST not found")
          }
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `can get multiple CSRAs for a prisoner, earliest to latest`() {
        nomisDataBuilder.build {
          offender(nomsId = "A2222BB") {
            booking(bookingSequence = 1) {
              assessment(username = "BILLSTAFF") {
                assessmentItem(1, RESPONSE_CURRENT_OFFENCE_I)
              }
            }
            booking(bookingSequence = 2) {
              assessment(sequence = 1, username = "BILLSTAFF") {
                assessmentItem(1, RESPONSE_PREVIOUS_CONVICTIONS_D)
              }
              assessment(sequence = 2, username = "BILLSTAFF") {
                assessmentItem(1, RESPONSE_DAMAGE_TO_PROPERTY_S)
              }
              assessment(sequence = 3, username = "BILLSTAFF", assessmentType = AssessmentType.CATEGORY)
              release()
            }
          }
          offender(nomsId = "OTHER") {
            booking {
              assessment(username = "BILLSTAFF") { assessmentItem(1, RESPONSE_CURRENT_OFFENCE_I) }
            }
          }
        }

        webTestClient.get().uri("/prisoners/A2222BB/csras")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody<PrisonerCsrasResponse>()
          .returnResult()
          .responseBody!!
          .apply {
            assertThat(csras).hasSize(3)
            with(csras[0]) {
              assertThat(assessmentStaffId).isEqualTo(staff.id)
              assertThat(comment).isEqualTo("a-comment")
              assertThat(sections[0].questions[0].responses[0].code).isEqualTo("D")
            }
            with(csras[1]) {
              assertThat(assessmentStaffId).isEqualTo(staff.id)
              assertThat(sections[0].questions[0].responses[0].code).isEqualTo("S")
            }
            with(csras[2]) {
              assertThat(assessmentStaffId).isEqualTo(staff.id)
              assertThat(sections[0].questions[0].responses[0].code).isEqualTo("I")
            }
          }
      }
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/csras/current")
  @Nested
  inner class GetCurrentCsra {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/A1234AA/csras/current")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/A1234AA/csras/current")
          .headers(setAuthorisation(roles = listOf("BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/A1234AA/csras/current")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `Invalid prisoner`() {
        webTestClient.get().uri("/prisoners/A1234ZZ/csras/current")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("Prisoner A1234ZZ not found")
          }
      }

      @Test
      fun `prisoner has no CSRAs`() {
        webTestClient.get().uri("/prisoners/A1111AA/csras/current")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage").value<String> {
            assertThat(it).contains("No CSRA found for prisoner A1111AA")
          }
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `can get correct current CSRA`() {
        nomisDataBuilder.build {
          offender(nomsId = "A2222BB") {
            booking(bookingSequence = 2) {
              assessment(
                sequence = 99,
                assessmentDate = LocalDate.parse("2025-12-29"),
                assessmentStatus = AssessmentStatusType.A,
                reviewLevel = AssessmentLevel.HI,
                username = "BILLSTAFF",
              )
            }
            booking(bookingSequence = 1) {
              assessment(
                sequence = 1,
                assessmentDate = LocalDate.parse("2025-12-20"),
                assessmentStatus = AssessmentStatusType.A,
                reviewLevel = AssessmentLevel.HI,
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 2,
                assessmentDate = LocalDate.parse("2025-12-25"),
                assessmentStatus = AssessmentStatusType.A,
                reviewLevel = AssessmentLevel.MED,
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 3,
                assessmentDate = LocalDate.parse("2025-12-25"),
                assessmentStatus = AssessmentStatusType.A,
                reviewLevel = AssessmentLevel.STANDARD,
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 4,
                assessmentDate = LocalDate.parse("2025-12-29"),
                assessmentStatus = AssessmentStatusType.I,
                reviewLevel = AssessmentLevel.MED,
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 5,
                assessmentDate = LocalDate.parse("2025-12-29"),
                assessmentStatus = AssessmentStatusType.I,
                reviewLevel = AssessmentLevel.LOW,
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 6,
                assessmentDate = LocalDate.parse("2025-12-30"),
                assessmentType = AssessmentType.CATEGORY, // ignored
                assessmentStatus = AssessmentStatusType.A,
                reviewLevel = AssessmentLevel.HI,
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 7,
                assessmentDate = LocalDate.parse("2025-12-31"),
                assessmentStatus = AssessmentStatusType.A,
                calculatedLevel = AssessmentLevel.PEND,
                overrideLevel = null,
                reviewLevel = null, // ignored
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 8,
                assessmentDate = LocalDate.parse("2025-12-31"),
                assessmentStatus = AssessmentStatusType.A,
                calculatedLevel = null,
                overrideLevel = AssessmentLevel.PEND,
                reviewLevel = null, // ignored
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 9,
                assessmentDate = LocalDate.parse("2025-12-31"),
                assessmentStatus = AssessmentStatusType.A,
                calculatedLevel = null,
                overrideLevel = null,
                reviewLevel = AssessmentLevel.PEND, // ignored
                username = "BILLSTAFF",
              )
              assessment(
                sequence = 10,
                assessmentDate = LocalDate.parse("2025-12-31"),
                assessmentStatus = AssessmentStatusType.A,
                reviewLevel = AssessmentLevel.HI,
                evaluationResultCode = EvaluationResultCode.REJ, // ignored
                username = "BILLSTAFF",
              )
            } // Defaults: calc STANDARD, override MED, review PEND, approved null
          }
        }

        webTestClient.get().uri("/prisoners/A2222BB/csras/current")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody<CsraGetDto>()
          .returnResult()
          .responseBody!!
          .apply {
            assertThat(status).isEqualTo(AssessmentStatusType.I)
            assertThat(assessmentDate).isEqualTo("2025-12-29")
            assertThat(reviewLevel).isEqualTo(AssessmentLevel.LOW)
          }
      }
    }
  }
}

fun validFullCreateJsonRequest(): String = """
  { ${requiredCreateFields()},
   "committeeCode": "GOV",
   "nextReviewDate": "2026-12-15",
   "comment": "comment",
   "placementAgencyId": "LEI",
   "reviewLevel": "MED",
   "approvedLevel": "LOW",
   "score": "1200",
   "evaluationDate": "2025-12-16",
   "evaluationResultCode": "APP",
   "reviewCommitteeCode": "SECUR",
   "reviewCommitteeComment": "reviewCommitteeComment",
   "reviewPlacementAgencyId": "MDI",
   "reviewComment": "reviewComment"
      }
""".trimIndent()

fun validMinimalCreateJsonRequest(): String = "{ ${requiredCreateFields()} }"

fun requiredCreateFields() = """
      "assessmentDate": "2025-12-14",
      "calculatedLevel": "HI",
      "type": "CSRF",
      "status": "A",
      "createdBy": "BILLSTAFF",
      "createdDateTime": "2025-12-04T12:34:56"
""".trimIndent()

fun validFullUpdateJsonRequest() = """{
   "status": "A",
   "committeeCode": "GOV",
   "nextReviewDate": "2026-12-26",
   "comment": "comment",
   "placementAgencyId": "LEI",
   "reviewLevel": "MED",
   "approvedLevel": "LOW",
   "evaluationDate": "2025-12-16",
   "evaluationResultCode": "APP",
   "reviewCommitteeCode": "SECUR",
   "reviewCommitteeComment": "reviewCommitteeComment",
   "reviewPlacementAgencyId": "MDI",
   "reviewComment": "reviewComment"
     }
""".trimIndent()
