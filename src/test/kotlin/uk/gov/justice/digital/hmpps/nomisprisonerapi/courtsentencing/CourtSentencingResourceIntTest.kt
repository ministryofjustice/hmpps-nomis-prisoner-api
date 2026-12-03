package uk.gov.justice.digital.hmpps.nomisprisonerapi.courtsentencing

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.check
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.web.reactive.function.BodyInserters
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.Offences.GENOCIDE
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.Offences.HOUSE_DRAWN_VEHICLE_NOT_STOP
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.ADJOURNMENT
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.BORSTAL_TRAINING
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.BOUND_OVER_TO_LEAVE_THE_ISLAND
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.COMMITTED_CROWN_COURT_SENTENCING
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.COMMIT_CROWN_COURT_FOR_SENTENCE_LA_ACCOMMODATION
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.DISMISSED
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.OffenderChargeDsl.ResultCode.IMPRISONMENT
import uk.gov.justice.digital.hmpps.nomisprisonerapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.integration.expectBodyResponse
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtCase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEvent
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEventCharge
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEventChargeId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtOrder
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.LinkCaseTxn
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.MovementReason.Companion.RECALL_BREACH_HEARING
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenceResultCode.Companion.RECALL_TO_PRISON
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Offender
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCaseNote
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCharge
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderKeyDateAdjustment
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReorderSentenceId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentence
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceAdjustment
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceTerm
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Staff
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.CourtCaseRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.CourtEventRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.LinkCaseTxnRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.MergeTransactionRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBookingRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderCaseNoteRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderFixedTermRecallRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderKeyDateAdjustmentRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderReorderSentenceRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderSentenceAdjustmentRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderSentenceRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderSentenceStatusRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.repository.StoredProcedureRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class CourtSentencingResourceIntTest : IntegrationTestBase() {
  private val aDateString = "2023-01-01"
  private val aDateTimeString = "2023-01-01T10:30:00"
  private val aLaterDateString = "2023-01-05"
  private val aLaterDateTimeString = "2023-01-05T10:30:00"

  @Autowired
  lateinit var offenderSentenceRepository: OffenderSentenceRepository

  @Autowired
  lateinit var offenderSentenceStatusRepository: OffenderSentenceStatusRepository

  @Autowired
  lateinit var courtCaseRepository: CourtCaseRepository

  @Autowired
  lateinit var courtEventRepository: CourtEventRepository

  @Autowired
  lateinit var offenderFixedTermRecallRepository: OffenderFixedTermRecallRepository

  @Autowired
  lateinit var offenderSentenceAdjustmentRepository: OffenderSentenceAdjustmentRepository

  @Autowired
  lateinit var offenderKeyDateAdjustmentRepository: OffenderKeyDateAdjustmentRepository

  @Autowired
  lateinit var linkCaseTxnRepository: LinkCaseTxnRepository

  @Autowired
  lateinit var offenderBookingRepository: OffenderBookingRepository

  @Autowired
  lateinit var offenderCaseNoteRepository: OffenderCaseNoteRepository

  @Autowired
  lateinit var mergeTransactionRepository: MergeTransactionRepository

  @Autowired
  lateinit var offenderReorderSentenceRepository: OffenderReorderSentenceRepository

  private var aLocationInMoorland = 0L
  private lateinit var staff: Staff
  private lateinit var prisonerAtMoorland: Offender

  @MockitoSpyBean
  private lateinit var spRepository: StoredProcedureRepository

  private fun <T> transaction(block: () -> T): T = nomisDataBuilder.runInTransaction(block)

  @BeforeEach
  fun setUp() {
    aLocationInMoorland = repository.getInternalLocationByDescription("MDI-1-1-001", "MDI").locationId
  }

  @AfterEach
  internal fun tearDown() {
    repository.deleteAllOffenderLinkedTransactions()
    repository.deleteOffenders()
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/court-cases/{id}")
  @Nested
  inner class GetCourtCase {
    private lateinit var courtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var courtCaseTwo: CourtCase
    private lateinit var offenderCharge1: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                audit(
                  createUserId = "SYS",
                  modifyUserId = "MOD",
                )
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G")
                val offenderCharge2 = offenderCharge()
                courtEvent {
// overrides from the parent offender charge fields
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    offenderCharge = offenderCharge2,
                  )
                  courtOrder = courtOrder {
                    sentencePurpose(purposeCode = "REPAIR")
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                }
                sentence(
                  courtOrder = courtOrder,
                  calculationType = "AGG_IND_ORA",
                  category = "2020",
                ) {
                  term(startDate = LocalDate.parse("2022-01-01"), years = 2)
                  offenderSentenceCharge(offenderCharge1)
                }
              }
              courtCaseTwo = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aLaterDateString),
                statusUpdateDate = null,
                statusUpdateComment = null,
                statusUpdateReason = null,
                statusUpdateStaff = null,
                lidsCaseId = null,
                lidsCombinedCaseId = null,
                caseSequence = 2,
              ) {
                courtEvent(
                  commentText = null,
                  outcomeReasonCode = null,
                  judgeName = null,
                  nextEventDateTime = null,
                  orderRequestedFlag = null,
                )
              }
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if court case not found`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/1144")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 1144 not found")
      }

      @Test
      fun `will return 404 if offender not found`() {
        webTestClient.get().uri("/prisoners/XXXX/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner XXXX not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the court case and events`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("caseStatus.code").isEqualTo("A")
          .jsonPath("caseStatus.description").isEqualTo("Active")
          .jsonPath("legalCaseType.code").isEqualTo("A")
          .jsonPath("legalCaseType.description").isEqualTo("Adult")
          .jsonPath("beginDate").isEqualTo(aDateString)
          .jsonPath("primaryCaseInfoNumber").isEqualTo("AB1")
          .jsonPath("statusUpdateComment").isEqualTo("a comment")
          .jsonPath("statusUpdateReason").isEqualTo("a reason")
          .jsonPath("statusUpdateDate").isEqualTo(aDateString)
          .jsonPath("statusUpdateStaffId").isEqualTo(staff.id)
          .jsonPath("lidsCaseId").isEqualTo(2)
          .jsonPath("lidsCombinedCaseId").isEqualTo(3)
          .jsonPath("createdByUsername").isEqualTo("SYS")
          .jsonPath("modifiedByUsername").isEqualTo("MOD")
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].id").value<Int> { assertThat(it).isGreaterThan(0) }
          .jsonPath("courtEvents[0].offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("courtEvents[0].eventDateTime").isEqualTo(aDateTimeString)
          .jsonPath("courtEvents[0].courtEventType.description").isEqualTo("Trial")
          .jsonPath("courtEvents[0].eventStatus.description").isEqualTo("Scheduled (Approved)")
          .jsonPath("courtEvents[0].directionCode.code").isEqualTo("OUT")
          .jsonPath("courtEvents[0].judgeName").isEqualTo("Mike")
          .jsonPath("courtEvents[0].courtId").isEqualTo("COURT1")
          .jsonPath("courtEvents[0].outcomeReasonCode.code").isEqualTo("3514")
          .jsonPath("courtEvents[0].commentText").isEqualTo("Court event comment")
          .jsonPath("courtEvents[0].orderRequestedFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].holdFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].nextEventRequestFlag").isEqualTo(true)
          .jsonPath("courtEvents[0].nextEventDateTime").isEqualTo(aLaterDateTimeString)
          .jsonPath("courtEvents[0].createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].createdByUsername").isNotEmpty
          .jsonPath("courtEvents[0].courtEventCharges[0].eventId").exists()
          .jsonPath("courtEvents[0].courtEventCharges[0].offenderCharge.id").isEqualTo(offenderCharge1.id)
          .jsonPath("courtEvents[0].courtEventCharges[0].offencesCount").doesNotExist()
          .jsonPath("courtEvents[0].courtEventCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("courtEvents[0].courtEventCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("courtEvents[0].courtEventCharges[0].plea.description").isEqualTo("Not Guilty")
          .jsonPath("courtEvents[0].courtEventCharges[0].propertyValue").doesNotExist()
          .jsonPath("courtEvents[0].courtEventCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("courtEvents[0].courtEventCharges[0].cjitCode1").isEqualTo("cj1")
          .jsonPath("courtEvents[0].courtEventCharges[0].cjitCode2").isEqualTo("cj2")
          .jsonPath("courtEvents[0].courtEventCharges[0].cjitCode3").isEqualTo("cj3")
          .jsonPath("courtEvents[0].courtEventCharges[0].resultCode1.description").isEqualTo("Imprisonment")
          .jsonPath("courtEvents[0].courtEventCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEvents[0].courtEventCharges[0].mostSeriousFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].courtEventCharges[0].createdByUsername").isNotEmpty
          .jsonPath("courtEvents[0].courtOrders[0].id").exists()
          .jsonPath("courtEvents[0].courtOrders[0].orderType").isEqualTo("AUTO")
          .jsonPath("courtEvents[0].courtOrders[0].orderStatus").isEqualTo("A")
          .jsonPath("courtEvents[0].courtOrders[0].courtInfoId").isEqualTo("A12345")
          .jsonPath("courtEvents[0].courtOrders[0].issuingCourt").isEqualTo("MDI")
          .jsonPath("courtEvents[0].courtOrders[0].seriousnessLevel.description")
          .isEqualTo("High")
          .jsonPath("courtEvents[0].courtOrders[0].courtDate").isEqualTo(aDateString)
          .jsonPath("courtEvents[0].courtOrders[0].requestDate").isEqualTo(aDateString)
          .jsonPath("courtEvents[0].courtOrders[0].dueDate").isEqualTo(aLaterDateString)
          .jsonPath("courtEvents[0].courtOrders[0].commentText").isEqualTo("a court order comment")
          .jsonPath("courtEvents[0].courtOrders[0].nonReportFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].purposeCode").isEqualTo("REPAIR")
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].orderPartyCode").isEqualTo("CRT")
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].orderId").exists()
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].purposeCode").isEqualTo("REPAIR")
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[1].purposeCode").isEqualTo("PUNISH")
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge1.id)
          .jsonPath("offenderCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("offenderCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("offenderCharges[0].offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("offenderCharges[0].offencesCount").doesNotExist()
          .jsonPath("offenderCharges[0].plea.description").isEqualTo("Guilty")
          .jsonPath("offenderCharges[0].propertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].cjitCode1").isEqualTo("cj6")
          .jsonPath("offenderCharges[0].cjitCode2").isEqualTo("cj7")
          .jsonPath("offenderCharges[0].cjitCode3").isEqualTo("cj8")
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].mostSeriousFlag").isEqualTo(true)
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("offenderCharges[0].lidsOffenceNumber").isEqualTo(11)
          .jsonPath("offenderCharges[0].createdByUsername").isNotEmpty
          .jsonPath("sentences[0].calculationType.code").isEqualTo("AGG_IND_ORA")
          .jsonPath("sentences[0].category.code").isEqualTo("2020")
          .jsonPath("sentences[0].createdByUsername").isNotEmpty
          .jsonPath("sentences[0].sentenceTerms[0].createdByUsername").isNotEmpty
      }

      @Test
      fun `will return the court case and events with minimal data`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCaseTwo.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("caseSequence").isEqualTo(2)
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("caseStatus.code").isEqualTo("A")
          .jsonPath("caseStatus.description").isEqualTo("Active")
          .jsonPath("legalCaseType.code").isEqualTo("A")
          .jsonPath("legalCaseType.description").isEqualTo("Adult")
          .jsonPath("beginDate").isEqualTo(aLaterDateString)
          .jsonPath("primaryCaseInfoNumber").isEqualTo("AB1")
          .jsonPath("statusUpdateComment").doesNotExist()
          .jsonPath("statusUpdateReason").doesNotExist()
          .jsonPath("statusUpdateDate").doesNotExist()
          .jsonPath("statusUpdateStaffId").doesNotExist()
          .jsonPath("lidsCaseId").doesNotExist()
          .jsonPath("lidsCombinedCaseId").doesNotExist()
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].id").exists()
          .jsonPath("courtEvents[0].offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("courtEvents[0].eventDateTime").isEqualTo(aDateTimeString)
          .jsonPath("courtEvents[0].courtEventType.description").isEqualTo("Trial")
          .jsonPath("courtEvents[0].eventStatus.description").isEqualTo("Scheduled (Approved)")
          .jsonPath("courtEvents[0].directionCode.code").isEqualTo("OUT")
          .jsonPath("courtEvents[0].judgeName").doesNotExist()
          .jsonPath("courtEvents[0].courtId").isEqualTo("COURT1")
          .jsonPath("courtEvents[0].outcomeReasonCode").doesNotExist()
          .jsonPath("courtEvents[0].commentText").doesNotExist()
          .jsonPath("courtEvents[0].orderRequestedFlag").doesNotExist()
          .jsonPath("courtEvents[0].holdFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].nextEventRequestFlag").isEqualTo("false")
          .jsonPath("courtEvents[0].nextEventDateTime").doesNotExist()
          .jsonPath("courtEvents[0].createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].createdByUsername").isNotEmpty
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /court-cases/{id}")
  @Nested
  inner class GetCourtCaseForMigration {
    private lateinit var courtCase: CourtCase
    private lateinit var sourceCourtCase1: CourtCase
    private lateinit var sourceCourtCase2: CourtCase
    private lateinit var sourceOfSourceCourtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var courtCaseTwo: CourtCase
    private lateinit var offenderCharge1: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(
                caseSequence = 1,
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                offenderCaseIdentifier(reference = "caseRef1")
                offenderCaseIdentifier(reference = "caseRef2")
                offenderCaseIdentifier(reference = "caseRef3", type = "notOne")
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G")
                val offenderCharge2 = offenderCharge()
                courtEvent {
// overrides from the parent offender charge fields
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    offenderCharge = offenderCharge2,
                  )
                  courtOrder = courtOrder {
                    sentencePurpose(purposeCode = "REPAIR")
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                }
                sentence(courtOrder = courtOrder)
              }
              courtCaseTwo = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aLaterDateString),
                statusUpdateDate = null,
                statusUpdateComment = null,
                statusUpdateReason = null,
                statusUpdateStaff = null,
                lidsCaseId = null,
                lidsCombinedCaseId = null,
                caseSequence = 2,
              ) {
                courtEvent(
                  commentText = null,
                  outcomeReasonCode = null,
                  judgeName = null,
                  nextEventDateTime = null,
                  orderRequestedFlag = null,
                )
              }
              sourceCourtCase1 = courtCase(
                caseSequence = 3,
                reportingStaff = staff,
                combinedCase = courtCase,
              ) {
                val offenderCharge = offenderCharge(offenceCode = "RT88074", plea = "G")
                courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge,
                    plea = "NG",
                  )
                }
              }
              sourceCourtCase2 = courtCase(
                caseSequence = 4,
                reportingStaff = staff,
                combinedCase = courtCase,
              ) {
                val offenderCharge = offenderCharge(offenceCode = "RT88074", plea = "G")
                courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge,
                    plea = "NG",
                  )
                }
              }
              sourceOfSourceCourtCase = courtCase(
                caseSequence = 5,
                reportingStaff = staff,
                combinedCase = sourceCourtCase2,
              ) {
                val offenderCharge = offenderCharge(offenceCode = "RT88074", plea = "G")
                courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge,
                    plea = "NG",
                  )
                }
              }
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/court-cases/${courtCase.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if court case not found`() {
        webTestClient.get().uri("/court-cases/11111")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 11111 not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `target case will contain all source case ids`() {
        val case: CourtCaseResponse = webTestClient.get().uri("/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(case.sourceCombinedCaseIds).containsExactlyInAnyOrder(sourceCourtCase1.id, sourceCourtCase2.id)
      }

      @Test
      fun `each source case will contain target case ids`() {
        val case1: CourtCaseResponse = webTestClient.get().uri("/court-cases/${sourceCourtCase1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()
        assertThat(case1.combinedCaseId).isEqualTo(courtCase.id)

        val case2: CourtCaseResponse = webTestClient.get().uri("/court-cases/${sourceCourtCase2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()
        assertThat(case2.combinedCaseId).isEqualTo(courtCase.id)
      }

      @Test
      fun `a case can be source and target so will contains both ids`() {
        val case2: CourtCaseResponse = webTestClient.get().uri("/court-cases/${sourceCourtCase2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()
        assertThat(case2.combinedCaseId).isEqualTo(courtCase.id)
        assertThat(case2.sourceCombinedCaseIds).containsExactly(sourceOfSourceCourtCase.id)
      }

      @Test
      fun `will return the court case and events`() {
        webTestClient.get().uri("/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("caseStatus.code").isEqualTo("A")
          .jsonPath("caseStatus.description").isEqualTo("Active")
          .jsonPath("legalCaseType.code").isEqualTo("A")
          .jsonPath("legalCaseType.description").isEqualTo("Adult")
          .jsonPath("beginDate").isEqualTo(aDateString)
          .jsonPath("primaryCaseInfoNumber").isEqualTo("AB1")
          .jsonPath("statusUpdateComment").isEqualTo("a comment")
          .jsonPath("statusUpdateReason").isEqualTo("a reason")
          .jsonPath("statusUpdateDate").isEqualTo(aDateString)
          .jsonPath("statusUpdateStaffId").isEqualTo(staff.id)
          .jsonPath("lidsCaseId").isEqualTo(2)
          .jsonPath("lidsCombinedCaseId").isEqualTo(3)
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].id").value<Int> { assertThat(it).isGreaterThan(0) }
          .jsonPath("courtEvents[0].offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("courtEvents[0].eventDateTime").isEqualTo(aDateTimeString)
          .jsonPath("courtEvents[0].courtEventType.description").isEqualTo("Trial")
          .jsonPath("courtEvents[0].eventStatus.description").isEqualTo("Scheduled (Approved)")
          .jsonPath("courtEvents[0].directionCode.code").isEqualTo("OUT")
          .jsonPath("courtEvents[0].judgeName").isEqualTo("Mike")
          .jsonPath("courtEvents[0].courtId").isEqualTo("COURT1")
          .jsonPath("courtEvents[0].outcomeReasonCode.code").isEqualTo("3514")
          .jsonPath("courtEvents[0].outcomeReasonCode.dispositionCode").isEqualTo("P")
          .jsonPath("courtEvents[0].outcomeReasonCode.conviction").isEqualTo("false")
          .jsonPath("courtEvents[0].commentText").isEqualTo("Court event comment")
          .jsonPath("courtEvents[0].orderRequestedFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].holdFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].nextEventRequestFlag").isEqualTo(true)
          .jsonPath("courtEvents[0].nextEventDateTime").isEqualTo(aLaterDateTimeString)
          .jsonPath("courtEvents[0].createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].createdByUsername").isNotEmpty
          .jsonPath("courtEvents[0].courtEventCharges[0].eventId").exists()
          .jsonPath("courtEvents[0].courtEventCharges[0].offenderCharge.id").isEqualTo(offenderCharge1.id)
          .jsonPath("courtEvents[0].courtEventCharges[0].offencesCount").doesNotExist()
          .jsonPath("courtEvents[0].courtEventCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("courtEvents[0].courtEventCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("courtEvents[0].courtEventCharges[0].plea.description").isEqualTo("Not Guilty")
          .jsonPath("courtEvents[0].courtEventCharges[0].propertyValue").doesNotExist()
          .jsonPath("courtEvents[0].courtEventCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("courtEvents[0].courtEventCharges[0].cjitCode1").isEqualTo("cj1")
          .jsonPath("courtEvents[0].courtEventCharges[0].cjitCode2").isEqualTo("cj2")
          .jsonPath("courtEvents[0].courtEventCharges[0].cjitCode3").isEqualTo("cj3")
          .jsonPath("courtEvents[0].courtEventCharges[0].resultCode1.description").isEqualTo("Imprisonment")
          .jsonPath("courtEvents[0].courtEventCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEvents[0].courtEventCharges[0].mostSeriousFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].courtOrders[0].id").exists()
          .jsonPath("courtEvents[0].courtOrders[0].orderType").isEqualTo("AUTO")
          .jsonPath("courtEvents[0].courtOrders[0].orderStatus").isEqualTo("A")
          .jsonPath("courtEvents[0].courtOrders[0].courtInfoId").isEqualTo("A12345")
          .jsonPath("courtEvents[0].courtOrders[0].issuingCourt").isEqualTo("MDI")
          .jsonPath("courtEvents[0].courtOrders[0].seriousnessLevel.description")
          .isEqualTo("High")
          .jsonPath("courtEvents[0].courtOrders[0].courtDate").isEqualTo(aDateString)
          .jsonPath("courtEvents[0].courtOrders[0].requestDate").isEqualTo(aDateString)
          .jsonPath("courtEvents[0].courtOrders[0].dueDate").isEqualTo(aLaterDateString)
          .jsonPath("courtEvents[0].courtOrders[0].commentText").isEqualTo("a court order comment")
          .jsonPath("courtEvents[0].courtOrders[0].nonReportFlag").isEqualTo(false)
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].purposeCode").isEqualTo("REPAIR")
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].orderPartyCode").isEqualTo("CRT")
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].orderId").exists()
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[0].purposeCode").isEqualTo("REPAIR")
          .jsonPath("courtEvents[0].courtOrders[0].sentencePurposes[1].purposeCode").isEqualTo("PUNISH")
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge1.id)
          .jsonPath("offenderCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("offenderCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("offenderCharges[0].offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("offenderCharges[0].offencesCount").doesNotExist()
          .jsonPath("offenderCharges[0].plea.description").isEqualTo("Guilty")
          .jsonPath("offenderCharges[0].propertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].cjitCode1").isEqualTo("cj6")
          .jsonPath("offenderCharges[0].cjitCode2").isEqualTo("cj7")
          .jsonPath("offenderCharges[0].cjitCode3").isEqualTo("cj8")
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].mostSeriousFlag").isEqualTo(true)
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("offenderCharges[0].lidsOffenceNumber").isEqualTo(11)
          .jsonPath("caseInfoNumbers[0].reference").isEqualTo("caseRef1")
          .jsonPath("caseInfoNumbers[1].reference").isEqualTo("caseRef2")
          .jsonPath("caseInfoNumbers[2]").doesNotExist()
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /court-cases/ids")
  @Nested
  inner class GetCourtCaseIdsForMigration {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/court-cases/ids")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/court-cases/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/court-cases/ids")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/court-cases/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class HappyPath {
      private lateinit var prisoner1: Offender
      private lateinit var prisoner1Booking: OffenderBooking
      private lateinit var prisoner1Booking2: OffenderBooking
      private lateinit var prisoner2: Offender
      private lateinit var prisoner1CourtCase: CourtCase
      private lateinit var prisoner1CourtCase2: CourtCase
      private lateinit var prisoner1CourtCase3: CourtCase
      private val leedsCourtCasesNumberRange = 1..100
      private val casesAtLeeds: MutableList<CourtCase> = mutableListOf()

      @BeforeEach
      internal fun createPrisonerAndCourtCase() {
        nomisDataBuilder.build {
          staff = staff {
            account {}
          }
          prisoner1 =
            offender(nomsId = "A1234AB") {
              prisoner1Booking = booking(agencyLocationId = "MDI") {
                prisoner1CourtCase = courtCase(
                  reportingStaff = staff,
                ) {
                  audit(createDatetime = LocalDateTime.parse("2020-01-01T10:00"))
                }
                prisoner1CourtCase2 = courtCase(
                  reportingStaff = staff,
                  caseSequence = 2,
                ) {
                  audit(createDatetime = LocalDateTime.parse("2020-03-01T10:00"))
                }
              }
              alias {
                prisoner1Booking2 = booking(agencyLocationId = "MDI") {
                  prisoner1CourtCase3 = courtCase(
                    reportingStaff = staff,
                  ) {
                    audit(createDatetime = LocalDateTime.parse("2020-05-01T00:00"))
                  }
                }
              }
            }
          prisoner2 =
            offender(nomsId = "A1234AC") {
              booking(agencyLocationId = "LEI") {
                leedsCourtCasesNumberRange.forEachIndexed { index, _ ->
                  casesAtLeeds.add(
                    courtCase(
                      reportingStaff = staff,
                      caseSequence = index,
                    ) {
                      audit(createDatetime = LocalDateTime.parse("2015-01-01T10:00").plusSeconds(index.toLong()))
                    },
                  )
                }
              }
            }
        }
      }

      @Test
      fun `will return total count when size is 1`() {
        webTestClient.get().uri {
          it.path("/court-cases/ids")
            .queryParam("size", "1")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(103)
          .jsonPath("numberOfElements").isEqualTo(1)
          .jsonPath("number").isEqualTo(0)
          .jsonPath("totalPages").isEqualTo(103)
          .jsonPath("size").isEqualTo(1)
      }

      @Test
      fun `by default there will be a page size of 20`() {
        webTestClient.get().uri {
          it.path("/court-cases/ids")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(103)
          .jsonPath("numberOfElements").isEqualTo(20)
          .jsonPath("number").isEqualTo(0)
          .jsonPath("totalPages").isEqualTo(6)
          .jsonPath("size").isEqualTo(20)
      }

      @Test
      fun `will order by case id ascending`() {
        webTestClient.get().uri {
          it.path("/court-cases/ids")
            .queryParam("size", "300")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("content[0].caseId").isEqualTo(prisoner1CourtCase.id)
          .jsonPath("content[102].caseId").isEqualTo(casesAtLeeds[99].id)
      }

      @Test
      fun `supplying fromDate means only court cases created on or after that date are returned`() {
        webTestClient.get().uri {
          it.path("/court-cases/ids")
            .queryParam("size", "200")
            .queryParam("fromDate", "2020-05-01")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(1)
      }

      @Test
      fun `supplying toDate means only court cases created on or before that date are returned`() {
        webTestClient.get().uri {
          it.path("/court-cases/ids")
            .queryParam("size", "200")
            .queryParam("toDate", "2033-01-01")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(103)
      }

      @Test
      fun `can filter using both from and to dates`() {
        webTestClient.get().uri {
          it.path("/court-cases/ids")
            .queryParam("size", "200")
            .queryParam("fromDate", "2020-01-01")
            .queryParam("toDate", "2020-04-01")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(2)
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.deleteOffenders()
        repository.delete(staff)
      }
    }
  }

  @DisplayName("GET /court-event-charges/ids")
  @Nested
  inner class GetCourtEventChargeIdsWithPropertyValue {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/court-event-charges/ids")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/court-event-charges/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/court-event-charges/ids")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/court-event-charges/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class HappyPath {
      private lateinit var prisoner: Offender
      private lateinit var chargeWithPropertyValue: OffenderCharge
      private lateinit var chargeWithoutPropertyValue: OffenderCharge
      private val extraChargesNumberRange = 1..24
      private val extraChargesWithPropertyValue: MutableList<OffenderCharge> = mutableListOf()

      @BeforeEach
      internal fun createPrisonerAndCourtEventCharges() {
        nomisDataBuilder.build {
          staff = staff {
            account {}
          }
          prisoner = offender(nomsId = "A1234AD") {
            booking(agencyLocationId = "MDI") {
              courtCase(reportingStaff = staff) {
                chargeWithPropertyValue = offenderCharge(offenceCode = "RT88074", resultCode1 = IMPRISONMENT.code)
                chargeWithoutPropertyValue = offenderCharge(offenceCode = "LG72004", resultCode1 = DISMISSED.code)
                courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "2006") {
                  courtEventCharge(
                    resultCode1 = "2006",
                    offenderCharge = chargeWithPropertyValue,
                    propertyValue = BigDecimal.TEN,
                  )
                  courtEventCharge(
                    resultCode1 = "2006",
                    offenderCharge = chargeWithoutPropertyValue,
                  )
                }
              }
              // additional charges so there are enough court event charges with a property value to exercise paging
              extraChargesNumberRange.forEach {
                courtCase(reportingStaff = staff, caseSequence = it + 1) {
                  val extraCharge = offenderCharge(offenceCode = "RT88074", resultCode1 = IMPRISONMENT.code)
                  extraChargesWithPropertyValue.add(extraCharge)
                  courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "2006") {
                    courtEventCharge(
                      resultCode1 = "2006",
                      offenderCharge = extraCharge,
                      propertyValue = BigDecimal.ONE,
                    )
                  }
                }
              }
            }
          }
        }
      }

      @Test
      fun `will only return ids for court event charges with a property value`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids")
            .queryParam("size", "200")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(25)
      }

      @Test
      fun `will return total count when size is 1`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids")
            .queryParam("size", "1")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(25)
          .jsonPath("numberOfElements").isEqualTo(1)
          .jsonPath("number").isEqualTo(0)
          .jsonPath("totalPages").isEqualTo(25)
          .jsonPath("size").isEqualTo(1)
      }

      @Test
      fun `by default there will be a page size of 20`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(25)
          .jsonPath("numberOfElements").isEqualTo(20)
          .jsonPath("number").isEqualTo(0)
          .jsonPath("totalPages").isEqualTo(2)
          .jsonPath("size").isEqualTo(20)
      }

      @Test
      fun `can retrieve the second page`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids")
            .queryParam("size", "20")
            .queryParam("page", "1")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("totalElements").isEqualTo(25)
          .jsonPath("numberOfElements").isEqualTo(5)
          .jsonPath("number").isEqualTo(1)
          .jsonPath("totalPages").isEqualTo(2)
      }

      @Test
      fun `will order by offender charge id ascending`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids")
            .queryParam("size", "200")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("content[0].offenderChargeId").isEqualTo(chargeWithPropertyValue.id)
          .jsonPath("content[24].offenderChargeId").isEqualTo(extraChargesWithPropertyValue.last().id)
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.deleteOffenders()
        repository.delete(staff)
      }
    }
  }

  @DisplayName("GET /court-event-charges/ids/all-from-id")
  @Nested
  inner class GetCourtEventChargeIdsWithPropertyValueFromId {
    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/court-event-charges/ids/all-from-id")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/court-event-charges/ids/all-from-id")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/court-event-charges/ids/all-from-id")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/court-event-charges/ids/all-from-id")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class HappyPath {
      private lateinit var prisoner: Offender
      private lateinit var chargeWithPropertyValue: OffenderCharge
      private lateinit var chargeWithoutPropertyValue: OffenderCharge
      private val extraChargesNumberRange = 1..24
      private val extraChargesWithPropertyValue: MutableList<OffenderCharge> = mutableListOf()

      @BeforeEach
      internal fun createPrisonerAndCourtEventCharges() {
        nomisDataBuilder.build {
          staff = staff {
            account {}
          }
          prisoner = offender(nomsId = "A1234AD") {
            booking(agencyLocationId = "MDI") {
              courtCase(reportingStaff = staff) {
                chargeWithPropertyValue = offenderCharge(offenceCode = "RT88074", resultCode1 = IMPRISONMENT.code)
                chargeWithoutPropertyValue = offenderCharge(offenceCode = "LG72004", resultCode1 = DISMISSED.code)
                courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "2006") {
                  courtEventCharge(
                    resultCode1 = "2006",
                    offenderCharge = chargeWithPropertyValue,
                    propertyValue = BigDecimal.TEN,
                  )
                  courtEventCharge(
                    resultCode1 = "2006",
                    offenderCharge = chargeWithoutPropertyValue,
                  )
                }
              }
              // additional charges so there are enough court event charges with a property value to exercise paging
              extraChargesNumberRange.forEach {
                courtCase(reportingStaff = staff, caseSequence = it + 1) {
                  val extraCharge = offenderCharge(offenceCode = "RT88074", resultCode1 = IMPRISONMENT.code)
                  extraChargesWithPropertyValue.add(extraCharge)
                  courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "2006") {
                    courtEventCharge(
                      resultCode1 = "2006",
                      offenderCharge = extraCharge,
                      propertyValue = BigDecimal.ONE,
                    )
                  }
                }
              }
            }
          }
        }
      }

      @Test
      fun `will only return ids for court event charges with a property value`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids/all-from-id")
            .queryParam("pageSize", "200")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEventChargeIds.length()").isEqualTo(25)
      }

      @Test
      fun `by default there will be a page size of 20`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids/all-from-id")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEventChargeIds.length()").isEqualTo(20)
      }

      @Test
      fun `will order by offender charge id ascending`() {
        webTestClient.get().uri {
          it.path("/court-event-charges/ids/all-from-id")
            .queryParam("pageSize", "200")
            .build()
        }
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEventChargeIds[0].offenderChargeId").isEqualTo(chargeWithPropertyValue.id)
          .jsonPath("courtEventChargeIds[24].offenderChargeId").isEqualTo(extraChargesWithPropertyValue.last().id)
          .jsonPath("lastOffenderChargeId").isEqualTo(extraChargesWithPropertyValue.last().id)
      }

      @Test
      fun `can page through all the ids using the last ids returned`() {
        val allIds = mutableListOf<Long>()
        var lastOffenderChargeId = 0L
        var lastEventId = 0L
        do {
          val response: CourtEventChargeIdsWithLast = webTestClient.get().uri {
            it.path("/court-event-charges/ids/all-from-id")
              .queryParam("offenderChargeId", lastOffenderChargeId)
              .queryParam("eventId", lastEventId)
              .queryParam("pageSize", "10")
              .build()
          }
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse()

          allIds.addAll(response.courtEventChargeIds.map { it.offenderChargeId })
          lastOffenderChargeId = response.lastOffenderChargeId
          lastEventId = response.lastEventId
        } while (response.courtEventChargeIds.size == 10)

        assertThat(allIds).hasSize(25)
        assertThat(allIds).containsExactlyInAnyOrder(
          *(listOf(chargeWithPropertyValue.id) + extraChargesWithPropertyValue.map { it.id }).toTypedArray(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.deleteOffenders()
        repository.delete(staff)
      }
    }
  }

  @Nested
  inner class GetCourtCaseIdsForByOffenderForReconciliation {

    private lateinit var prisoner1: Offender
    private lateinit var prisoner1Booking: OffenderBooking
    private lateinit var prisoner1Booking2: OffenderBooking
    private lateinit var prisoner2: Offender
    private lateinit var prisoner1CourtCase: CourtCase
    private lateinit var prisoner1CourtCase2: CourtCase
    private lateinit var prisoner1CourtCase3: CourtCase

    @BeforeEach
    internal fun createPrisonerAndCourtCases() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisoner1 =
          offender(nomsId = "A1234AB") {
            prisoner1Booking = booking(agencyLocationId = "MDI") {
              prisoner1CourtCase = courtCase(
                reportingStaff = staff,
              ) {
                audit(createDatetime = LocalDateTime.parse("2020-01-01T10:00"))
              }
              prisoner1CourtCase2 = courtCase(
                reportingStaff = staff,
                caseSequence = 2,
              ) {
                audit(createDatetime = LocalDateTime.parse("2020-03-01T10:00"))
              }
            }
            alias {
              prisoner1Booking2 = booking(agencyLocationId = "MDI") {
                prisoner1CourtCase3 = courtCase(
                  reportingStaff = staff,
                )
              }
            }
          }
        prisoner2 =
          offender(nomsId = "A1234AC") {
            booking(agencyLocationId = "LEI")
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/ids")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/ids")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class HappyPath {

      @Test
      fun `will return all ids across bookings for offender`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("$.size()").isEqualTo(3)
      }

      @Test
      fun `will return empty list if no court cases for offender`() {
        webTestClient.get().uri("/prisoners/${prisoner2.nomsId}/sentencing/court-cases/ids")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("$.size()").isEqualTo(0)
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.deleteOffenders()
        repository.delete(staff)
      }
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/court-cases")
  @Nested
  inner class GetCourtCasesByOffender {
    private lateinit var prisoner1: Offender
    private lateinit var prisoner1Booking: OffenderBooking
    private lateinit var prisoner1Booking2: OffenderBooking
    private lateinit var prisoner2: Offender
    private lateinit var prisoner1CourtCase: CourtCase
    private lateinit var prisoner1CourtCase2: CourtCase
    private lateinit var prisoner2CourtCase: CourtCase

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisoner1 =
          offender(nomsId = "A1234AB") {
            prisoner1Booking = booking(agencyLocationId = "MDI") {
              prisoner1CourtCase = courtCase(
                reportingStaff = staff,
              ) {}
            }
            alias {
              prisoner1Booking2 = booking(agencyLocationId = "MDI") {
                prisoner1CourtCase2 = courtCase(
                  reportingStaff = staff,
                ) {}
              }
            }
          }
        prisoner2 =
          offender(nomsId = "A1234AC") {
            booking(agencyLocationId = "MDI") {
              prisoner2CourtCase = courtCase(
                reportingStaff = staff,
              ) {}
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the court cases for the offender`() {
        webTestClient.get().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("$.size()").isEqualTo(2)
          .jsonPath("$[0].offenderNo").isEqualTo(prisoner1.nomsId)
          .jsonPath("$[0].bookingId").isEqualTo(prisoner1Booking2.bookingId)
          .jsonPath("$[1].offenderNo").isEqualTo(prisoner1.nomsId)
          .jsonPath("$[1].bookingId").isEqualTo(prisoner1Booking.bookingId)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteOffenders()
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/court-cases/get-list")
  @Nested
  inner class GetCourtCasesByOffenderAndCaseIds {
    private lateinit var prisoner1: Offender
    private lateinit var prisoner1Booking: OffenderBooking
    private lateinit var prisoner1Booking2: OffenderBooking
    private lateinit var prisoner2: Offender
    private lateinit var prisoner1CourtCase: CourtCase
    private lateinit var prisoner1CourtCase2: CourtCase
    private lateinit var prisoner2CourtCase: CourtCase

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisoner1 =
          offender(nomsId = "A1234AB") {
            prisoner1Booking = booking(agencyLocationId = "MDI") {
              prisoner1CourtCase = courtCase(
                reportingStaff = staff,
              ) {}
            }
            alias {
              prisoner1Booking2 = booking(agencyLocationId = "MDI") {
                prisoner1CourtCase2 = courtCase(
                  reportingStaff = staff,
                ) {}
              }
            }
          }
        prisoner2 =
          offender(nomsId = "A1234AC") {
            booking(agencyLocationId = "MDI") {
              prisoner2CourtCase = courtCase(
                reportingStaff = staff,
              ) {}
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/get-list")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              listOf(prisoner1CourtCase.id),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/get-list")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              listOf(prisoner1CourtCase.id),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/get-list")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              listOf(prisoner1CourtCase.id),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.post().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/get-list")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              listOf(prisoner1CourtCase.id),
            ),
          )
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the specified court cases for the offender`() {
        webTestClient.post().uri("/prisoners/${prisoner1.nomsId}/sentencing/court-cases/get-list")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              listOf(prisoner1CourtCase2.id),
            ),
          )
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("$.size()").isEqualTo(1)
          .jsonPath("$[0].offenderNo").isEqualTo(prisoner1.nomsId)
          .jsonPath("$[0].id").isEqualTo(prisoner1CourtCase2.id)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteOffenders()
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/court-cases/post-merge")
  @Nested
  inner class GetCourtCasesChangedByMergePrisoners {
    private lateinit var prisonerWithRecentMerge: Offender
    private lateinit var prisonerWithRecentMergeWithInactiveCase: Offender
    private lateinit var prisonerWithRecentMergeWithLinkedCase: Offender
    private lateinit var prisonerWithRecentMergeCasesNotAffected: Offender
    private lateinit var prisonerWithOldMerge: Offender
    private lateinit var prisonerWithNoMerge: Offender
    private var previousLatestBookingIdForA1234AG = 0L
    private var sequenceOfDeactivatedSentence = 0L

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      val mergeDate = LocalDateTime.parse("2002-01-01T12:00:00")
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerWithRecentMerge =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "C",
                caseSequence = 3,
              ) {
// case added after a merge (very rare but would happen if the merge event was delayed for some reason)
                audit(createDatetime = mergeDate.plusMinutes(2), auditModule = "OCDCCASE")
              }
              courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "C",
                caseSequence = 2,
              ) {
// case added by merge and then amened in NOMIS (very rare assuming event is process immediately)
                audit(
                  createDatetime = mergeDate.plusMinutes(1),
                  modifyDatetime = mergeDate.plusMinutes(2),
                  auditModule = "OCDCCASE",
                  createUserId = "SYS",
                )
              }
              courtCase(
                caseInfoNumber = "A/123",
                reportingStaff = staff,
                caseStatus = "A",
                caseSequence = 1,
              ) {
// case added by merge but never amended
                audit(createDatetime = mergeDate.plusMinutes(1), auditModule = "MERGE", createUserId = "SYS")
              }
            }
            booking(agencyLocationId = "MDI") {
              release()
              courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "I",
                caseSequence = 2,
              ) {
// original case cloned by MERGE and made inactive
                audit(
                  createDatetime = mergeDate.minusDays(10),
                  modifyDatetime = mergeDate.plusMinutes(1),
                  auditModule = "MERGE",
                )
              }
              courtCase(
                caseInfoNumber = "A/123",
                reportingStaff = staff,
                caseStatus = "I",
                caseSequence = 1,
              ) {
// original case cloned by MERGE and made inactive
                audit(
                  createDatetime = mergeDate.minusDays(10),
                  modifyDatetime = mergeDate.plusMinutes(1),
                  auditModule = "MERGE",
                )
              }
            }
            booking(agencyLocationId = "MDI") {
              release()
              courtCase(
                caseInfoNumber = "A/321",
                reportingStaff = staff,
                caseSequence = 1,
              ) {
// some other old case
                audit(createDatetime = mergeDate.minusYears(1), modifyDatetime = mergeDate.minusYears(1))
              }
            }
          }
        prisonerWithRecentMergeCasesNotAffected =
          offender(nomsId = "A1234AC") {
            booking(agencyLocationId = "MDI") {
              courtCase(
                caseInfoNumber = "B/123",
                reportingStaff = staff,
                caseSequence = 2,
              ) {
// court case created after merge
                audit(createDatetime = mergeDate.plusMinutes(1))
              }
              courtCase(
                caseInfoNumber = "B/321",
                reportingStaff = staff,
                caseSequence = 1,
              ) {
// court case created before merge
                audit(createDatetime = mergeDate.minusDays(1))
              }
            }
            booking(agencyLocationId = "MDI") {
              release()
              courtCase(
                caseInfoNumber = "B/456",
                reportingStaff = staff,
                caseSequence = 1,
              ) {
                audit(createDatetime = mergeDate.minusDays(10), modifyDatetime = mergeDate.minusDays(2))
              }
            }
          }
        prisonerWithOldMerge =
          offender(nomsId = "A1234AD") {
            booking(agencyLocationId = "MDI") {
              courtCase(
                caseInfoNumber = "C/123",
                reportingStaff = staff,
                caseSequence = 1,
              ) {
// court case created after first merge but before recent merge
                audit(createDatetime = mergeDate.minusDays(10), auditModule = "MERGE", createUserId = "SYS")
              }
            }
            booking(agencyLocationId = "MDI") {
              release()
              courtCase(
                caseInfoNumber = "C/123",
                reportingStaff = staff,
                caseSequence = 1,
              ) {
// original case that was clone from previous merge
                audit(
                  createDatetime = mergeDate.minusDays(11),
                  modifyDatetime = mergeDate.minusDays(10),
                  auditModule = "MERGE",
                )
              }
            }
          }
        prisonerWithNoMerge =
          offender(nomsId = "A1234AE") {
            booking(agencyLocationId = "MDI") {
              courtCase(
                reportingStaff = staff,
                caseSequence = 1,
              ) {}
            }
          }
        prisonerWithRecentMergeWithLinkedCase =
          offender(nomsId = "A1234AF") {
            booking(agencyLocationId = "MDI") {
              val sourceCase = courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "A",
                caseSequence = 2,
              ) {
                audit(
                  createDatetime = mergeDate.plusMinutes(1),
                  auditModule = "MERGE",
                  createUserId = "SYS",
                )
              }
              courtCase(
                caseInfoNumber = "A/123",
                reportingStaff = staff,
                caseStatus = "I",
                statusUpdateReason = "LINKED",
                caseSequence = 1,
                combinedCase = sourceCase,
              ) {
                audit(
                  // created and modified by merge
                  createDatetime = mergeDate.plusMinutes(1),
                  modifyDatetime = mergeDate.plusMinutes(1),
                  auditModule = "MERGE",
                  createUserId = "SYS",
                  modifyUserId = "SYS",
                )
              }
            }
            booking(agencyLocationId = "MDI") {
              release()
              val sourceCase = courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "I",
                caseSequence = 2,
              ) {
// original case cloned by MERGE and made inactive
                audit(
                  createDatetime = mergeDate.minusDays(10),
                  modifyDatetime = mergeDate.plusMinutes(1),
                  auditModule = "MERGE",
                )
              }
              courtCase(
                caseInfoNumber = "A/123",
                reportingStaff = staff,
                caseStatus = "I",
                statusUpdateReason = "LINKED",
                caseSequence = 1,
                combinedCase = sourceCase,
              ) {
// original case cloned by MERGE but already inactive since it is a combines case
                audit(
                  createDatetime = mergeDate.minusDays(10),
                  modifyDatetime = mergeDate.minusDays(10),
                  auditModule = "OCULCASE",
                )
              }
            }
          }
        prisonerWithRecentMergeWithInactiveCase =
          offender(nomsId = "A1234AG") {
            booking(agencyLocationId = "MDI") {
// case added by merge but was already inactive - very rare since we would need an active licence on an inactive case which should not be possible but is via a loophole
              courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "I",
                caseSequence = 1,
              ) {
                audit(
                  createDatetime = mergeDate.plusMinutes(1),
                  auditModule = "MERGE",
                  createUserId = "SYS",
                )
              }
            }
            previousLatestBookingIdForA1234AG = booking(agencyLocationId = "MDI") {
              release()
              courtCase(
                caseInfoNumber = "A/100",
                reportingStaff = staff,
                caseStatus = "I",
                caseSequence = 1,
              ) {
// original case cloned by MERGE but already inactive
                audit(
                  createDatetime = mergeDate.minusDays(10),
                )
                val charge = offenderCharge(offenceCode = "AN81016", plea = "NG", resultCode1 = "2006")
                lateinit var courtOrder: CourtOrder
                courtEvent {
                  courtOrder = courtOrder {
                    sentencePurpose()
                  }
                  courtEventCharge(offenderCharge = charge)
                }
                // updated by merge
                sequenceOfDeactivatedSentence = sentence(
                  courtOrder = courtOrder,
                  status = "I",
                ) {
                  offenderSentenceCharge(charge)
                  term()
                  audit(
                    createDatetime = mergeDate.minusDays(10),
                    modifyDatetime = mergeDate.plusMinutes(1),
                    auditModule = "MERGE",
                    createUserId = "SYS",
                  )
                }.id.sequence
                // still active - so ignored
                sentence(
                  courtOrder = courtOrder,
                  status = "A",
                ) {
                  offenderSentenceCharge(charge)
                  term()
                  audit(
                    createDatetime = mergeDate.minusDays(10),
                    modifyDatetime = mergeDate.plusMinutes(1),
                    auditModule = "MERGE",
                    createUserId = "SYS",
                  )
                }
                // inactive but not by merge so ignored
                sentence(
                  courtOrder = courtOrder,
                  status = "I",
                ) {
                  offenderSentenceCharge(charge)
                  term()
                  audit(
                    createDatetime = mergeDate.plusMinutes(1),
                  )
                }
              }
            }.bookingId
          }

        mergeTransaction(
          requestDate = mergeDate,
          nomsId1 = "A9999AK",
          nomsId2 = "A1234AB",
        )
        mergeTransaction(
          requestDate = mergeDate,
          nomsId1 = "A9999AK",
          nomsId2 = "A1234AC",
        )
        mergeTransaction(
          requestDate = mergeDate,
          nomsId1 = "A1234AD",
          nomsId2 = "A9999AK",
        )
        mergeTransaction(
          requestDate = mergeDate.minusDays(10),
          nomsId1 = "A1234AD",
          nomsId2 = "A9999AK",
        )
        mergeTransaction(
          requestDate = mergeDate,
          nomsId1 = "A9999AK",
          nomsId2 = "A1234AF",
        )
        mergeTransaction(
          requestDate = mergeDate,
          nomsId1 = "A9999AK",
          nomsId2 = "A1234AG",
          offenderBookId1 = previousLatestBookingIdForA1234AG,
        )
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get().uri("/prisoners/${prisonerWithRecentMerge.nomsId}/sentencing/court-cases/post-merge")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get().uri("/prisoners/${prisonerWithRecentMerge.nomsId}/sentencing/court-cases/post-merge")
          .headers(setAuthorisation(roles = listOf("BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get().uri("/prisoners/${prisonerWithRecentMerge.nomsId}/sentencing/court-cases/post-merge")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get().uri("/prisoners/${prisonerWithRecentMerge.nomsId}/sentencing/court-cases/post-merge")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will fail if there has never been a merge for this prisoner`() {
        webTestClient.get().uri("/prisoners/${prisonerWithNoMerge.nomsId}/sentencing/court-cases/post-merge")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isBadRequest
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the created and amended court cases for the offender`() {
        val response: PostPrisonerMergeCaseChanges =
          webTestClient.get().uri("/prisoners/${prisonerWithRecentMerge.nomsId}/sentencing/court-cases/post-merge")
            .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

        assertThat(response.courtCasesDeactivated).hasSize(2)
        with(response.courtCasesDeactivated.find { it.caseSequence == 1 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("I")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/123")
        }
        with(response.courtCasesDeactivated.find { it.caseSequence == 2 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("I")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/100")
        }
        assertThat(response.courtCasesCreated).hasSize(2)
        with(response.courtCasesCreated.find { it.caseSequence == 1 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("A")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/123")
        }
        with(response.courtCasesCreated.find { it.caseSequence == 2 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("C")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/100")
        }
      }

      @Test
      fun `will return only the created court cases along with sentence made inactive when already inactive solo case for the offender`() {
        val response: PostPrisonerMergeCaseChanges =
          webTestClient.get().uri("/prisoners/${prisonerWithRecentMergeWithInactiveCase.nomsId}/sentencing/court-cases/post-merge")
            .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

        assertThat(response.courtCasesDeactivated).hasSize(0)
        assertThat(response.courtCasesCreated).hasSize(1)
        with(response.courtCasesCreated.find { it.caseSequence == 1 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("I")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/100")
        }
        assertThat(response.sentencesDeactivated).hasSize(1)
        with(response.sentencesDeactivated.find { it.sentenceSeq == sequenceOfDeactivatedSentence }!!) {
          assertThat(this.status).isEqualTo("I")
        }
      }

      @Test
      fun `will not return anything if merge didn't copy any cases`() {
        val response: PostPrisonerMergeCaseChanges = webTestClient.get()
          .uri("/prisoners/${prisonerWithRecentMergeCasesNotAffected.nomsId}/sentencing/court-cases/post-merge")
          .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk.expectBodyResponse()

        assertThat(response.courtCasesDeactivated).hasSize(0)
        assertThat(response.courtCasesCreated).hasSize(0)
      }

      @Test
      fun `will not return anything when the merge happened before cases where added`() {
        val response: PostPrisonerMergeCaseChanges =
          webTestClient.get().uri("/prisoners/${prisonerWithOldMerge.nomsId}/sentencing/court-cases/post-merge")
            .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

        assertThat(response.courtCasesDeactivated).hasSize(0)
        assertThat(response.courtCasesCreated).hasSize(0)
      }

      @Test
      fun `will return the created linked case but not non-amended source court cases for the offender`() {
        val response: PostPrisonerMergeCaseChanges =
          webTestClient.get().uri("/prisoners/${prisonerWithRecentMergeWithLinkedCase.nomsId}/sentencing/court-cases/post-merge")
            .headers(setAuthorisation(roles = listOf("NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

        assertThat(response.courtCasesCreated).hasSize(2)
        with(response.courtCasesCreated.find { it.caseSequence == 2 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("A")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/100")
        }
        with(response.courtCasesCreated.find { it.caseSequence == 1 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("I")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/123")
        }
        // only one case deactivate since the other was already inactive
        assertThat(response.courtCasesDeactivated).hasSize(1)
        with(response.courtCasesDeactivated.find { it.caseSequence == 2 }!!) {
          assertThat(this.caseStatus.code).isEqualTo("I")
          assertThat(this.primaryCaseInfoNumber).isEqualTo("A/100")
        }
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteOffenders()
      repository.delete(staff)
      mergeTransactionRepository.deleteAll()
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/court-cases/{caseId}/sentences/{seq}")
  @Nested
  inner class GetOffenderSentence {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var sentenceWithBadConsecutiveData: OffenderSentence
    private lateinit var recallSentence: OffenderSentence
    private lateinit var inactiveRecallSentence: OffenderSentence
    private lateinit var courtCase: CourtCase
    private lateinit var appearance: CourtEvent
    private lateinit var courtOrder: CourtOrder
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private val aDateString = "2023-01-01"
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 = offenderCharge(offenceDate = LocalDate.parse(aLaterDateString))
                appearance = courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge)
                  courtEventCharge(offenderCharge = offenderCharge2)
                  courtOrder = courtOrder()
                }
                sentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder, status = "A") {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term {}
                  term(days = 35)
                }

                sentenceWithBadConsecutiveData =
                  sentence(statusUpdateStaff = staff, courtOrder = courtOrder, status = "A", consecSequence = 999) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term {}
                    term(days = 35)
                  }
                recallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  calculationType = "FTR_ORA",
                  category = "2003",
                  status = "A",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
                inactiveRecallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  calculationType = "FTR_ORA",
                  category = "2003",
                  status = "I",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
              }
              fixedTermRecall(
                returnToCustodyDate = LocalDate.parse("2024-01-01"),
                staff = staff,
                comments = "Fixed term recall",
                recallLength = 14,
              )
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if sentence not found`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/11")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Offender sentence for case id ${courtCase.id}, booking $latestBookingId and sentence sequence 11 not found")
      }

      @Test
      fun `will return 404 if case not found`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/54321/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 54321 for A1234AB not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the offender sentence`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(sentence.id.sequence)
          .jsonPath("status").isEqualTo("A")
          .jsonPath("calculationType.code").isEqualTo("ADIMP_ORA")
          .jsonPath("calculationType.description").isEqualTo("ORA CJA03 Standard Determinate Sentence")
          .jsonPath("category.code").isEqualTo("2003")
          .jsonPath("startDate").isEqualTo(aDateString)
          .jsonPath("courtOrder.eventId").isEqualTo(appearance.id)
          .jsonPath("courtOrder.courtDate").isEqualTo(appearance.eventDate.toString())
          .jsonPath("consecSequence").doesNotExist()
          .jsonPath("endDate").isEqualTo(aLaterDateString)
          .jsonPath("commentText").isEqualTo("a sentence comment")
          .jsonPath("absenceCount").isEqualTo(2)
          .jsonPath("etdCalculatedDate").isEqualTo("2023-01-02")
          .jsonPath("mtdCalculatedDate").isEqualTo("2023-01-03")
          .jsonPath("ltdCalculatedDate").isEqualTo("2023-01-04")
          .jsonPath("ardCalculatedDate").isEqualTo("2023-01-05")
          .jsonPath("crdCalculatedDate").isEqualTo("2023-01-06")
          .jsonPath("pedCalculatedDate").isEqualTo("2023-01-07")
          .jsonPath("npdCalculatedDate").isEqualTo("2023-01-08")
          .jsonPath("ledCalculatedDate").isEqualTo("2023-01-09")
          .jsonPath("sedCalculatedDate").isEqualTo("2023-01-10")
          .jsonPath("prrdCalculatedDate").isEqualTo("2023-01-11")
          .jsonPath("tariffCalculatedDate").isEqualTo("2023-01-12")
          .jsonPath("dprrdCalculatedDate").isEqualTo("2023-01-13")
          .jsonPath("tusedCalculatedDate").isEqualTo("2023-01-14")
          .jsonPath("aggSentenceSequence").isEqualTo(3)
          .jsonPath("aggAdjustDays").isEqualTo(6)
          .jsonPath("sentenceLevel").isEqualTo("AGG")
          .jsonPath("extendedDays").isEqualTo(4)
          .jsonPath("counts").isEqualTo(5)
          .jsonPath("statusUpdateReason").isEqualTo("update rsn")
          .jsonPath("statusUpdateComment").isEqualTo("update comment")
          .jsonPath("statusUpdateDate").isEqualTo("2023-01-05")
          .jsonPath("statusUpdateStaffId").isEqualTo(staff.id)
          .jsonPath("fineAmount").isEqualTo(12.5)
          .jsonPath("dischargeDate").isEqualTo("2023-01-05")
          .jsonPath("nomSentDetailRef").isEqualTo(11)
          .jsonPath("nomConsToSentDetailRef").isEqualTo(12)
          .jsonPath("nomConsFromSentDetailRef").isEqualTo(13)
          .jsonPath("nomConsWithSentDetailRef").isEqualTo(14)
          .jsonPath("lineSequence").isEqualTo(1)
          .jsonPath("hdcExclusionFlag").isEqualTo(true)
          .jsonPath("hdcExclusionReason").isEqualTo("hdc reason")
          .jsonPath("cjaAct").isEqualTo("A")
          .jsonPath("sled2Calc").isEqualTo("2023-01-20")
          .jsonPath("startDate2Calc").isEqualTo("2023-01-21")
          .jsonPath("prisonId").isEqualTo(prisonerAtMoorland.latestBooking().location.id)
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("sentenceTerms.size()").isEqualTo(2)
          .jsonPath("sentenceTerms[0].startDate").isEqualTo(courtOrder.courtDate.toString())
          .jsonPath("sentenceTerms[0].endDate").doesNotExist()
          .jsonPath("sentenceTerms[0].years").isEqualTo(2)
          .jsonPath("sentenceTerms[0].months").isEqualTo(3)
          .jsonPath("sentenceTerms[0].weeks").isEqualTo(4)
          .jsonPath("sentenceTerms[0].days").isEqualTo(5)
          .jsonPath("sentenceTerms[0].hours").isEqualTo(6)
          .jsonPath("sentenceTerms[0].sentenceTermType.description").isEqualTo("Section 86 of 2000 Act")
          .jsonPath("sentenceTerms[0].lifeSentenceFlag").isEqualTo(true)
          .jsonPath("sentenceTerms[1].startDate").isEqualTo(courtOrder.courtDate.toString())
          .jsonPath("offenderCharges.size()").isEqualTo(2)
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge.id)
          .jsonPath("offenderCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("offenderCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("offenderCharges[0].offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("offenderCharges[0].offencesCount").doesNotExist()
          .jsonPath("offenderCharges[0].plea.description").isEqualTo("Guilty")
          .jsonPath("offenderCharges[0].propertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].cjitCode1").isEqualTo("cj6")
          .jsonPath("offenderCharges[0].cjitCode2").isEqualTo("cj7")
          .jsonPath("offenderCharges[0].cjitCode3").isEqualTo("cj8")
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].mostSeriousFlag").isEqualTo(true)
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("offenderCharges[1].offenceDate").isEqualTo(aLaterDateString)
          .jsonPath("missingCourtOffenderChargeIds.size()").isEqualTo(0)
      }

      @Test
      fun `will return the offender sentence without the consecutive sequence if the target consecutive sentence does not exist `() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentenceWithBadConsecutiveData.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("consecSequence").doesNotExist()
      }

      @Test
      fun `will return the fixed term recall data offender sentence`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${recallSentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(recallSentence.id.sequence)
          .jsonPath("status").isEqualTo("A")
          .jsonPath("calculationType.code").isEqualTo("FTR_ORA")
          .jsonPath("calculationType.description").isEqualTo("ORA 28 Day Fixed Term Recall")
          .jsonPath("recallCustodyDate.returnToCustodyDate").isEqualTo("2024-01-01")
          .jsonPath("recallCustodyDate.recallLength").isEqualTo(14)
          .jsonPath("recallCustodyDate.comments").isEqualTo("Fixed term recall")
      }

      @Test
      fun `will not return the fixed term recall data if the recall sentence is not active`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${inactiveRecallSentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(inactiveRecallSentence.id.sequence)
          .jsonPath("status").isEqualTo("I")
          .jsonPath("calculationType.code").isEqualTo("FTR_ORA")
          .jsonPath("calculationType.description").isEqualTo("ORA 28 Day Fixed Term Recall")
          .jsonPath("recallCustodyDate").doesNotExist()
      }

      @Test
      fun `will not return the fixed term recall data if the sentence is not a recall`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(sentence.id.sequence)
          .jsonPath("status").isEqualTo("A")
          .jsonPath("calculationType.code").isEqualTo("ADIMP_ORA")
          .jsonPath("calculationType.description").isEqualTo("ORA CJA03 Standard Determinate Sentence")
          .jsonPath("recallCustodyDate").doesNotExist()
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/booking-id/{bookingId}/sentences/{seq}")
  @Nested
  inner class GetOffenderSentenceWithoutCase {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var sentenceWithBadConsecutiveData: OffenderSentence
    private lateinit var recallSentence: OffenderSentence
    private lateinit var inactiveRecallSentence: OffenderSentence
    private lateinit var courtCase: CourtCase
    private lateinit var appearance: CourtEvent
    private lateinit var courtOrder: CourtOrder
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private val aDateString = "2023-01-01"
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 = offenderCharge(offenceDate = LocalDate.parse(aLaterDateString))
                appearance = courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge)
                  courtEventCharge(offenderCharge = offenderCharge2)
                  courtOrder = courtOrder()
                }
                sentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder, status = "A") {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term {}
                  term(days = 35)
                }

                sentenceWithBadConsecutiveData =
                  sentence(statusUpdateStaff = staff, courtOrder = courtOrder, status = "A", consecSequence = 999) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term {}
                    term(days = 35)
                  }
                recallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  calculationType = "FTR_ORA",
                  category = "2003",
                  status = "A",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
                inactiveRecallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  calculationType = "FTR_ORA",
                  category = "2003",
                  status = "I",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
              }
              fixedTermRecall(
                returnToCustodyDate = LocalDate.parse("2024-01-01"),
                staff = staff,
                comments = "Fixed term recall",
                recallLength = 14,
              )
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/${sentence.id.sequence}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if sentence not found`() {
        webTestClient.get().uri("/prisoners/booking-id/$latestBookingId/sentences/11")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Offender sentence for booking $latestBookingId and sentence sequence 11 not found")
      }

      @Test
      fun `will return 404 if booking not found`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/77/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Offender booking 77 not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the offender sentence`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(sentence.id.sequence)
          .jsonPath("status").isEqualTo("A")
          .jsonPath("calculationType.code").isEqualTo("ADIMP_ORA")
          .jsonPath("calculationType.description").isEqualTo("ORA CJA03 Standard Determinate Sentence")
          .jsonPath("category.code").isEqualTo("2003")
          .jsonPath("startDate").isEqualTo(aDateString)
          .jsonPath("courtOrder.eventId").isEqualTo(appearance.id)
          .jsonPath("courtOrder.courtDate").isEqualTo(appearance.eventDate.toString())
          .jsonPath("consecSequence").doesNotExist()
          .jsonPath("endDate").isEqualTo(aLaterDateString)
          .jsonPath("commentText").isEqualTo("a sentence comment")
          .jsonPath("absenceCount").isEqualTo(2)
          .jsonPath("etdCalculatedDate").isEqualTo("2023-01-02")
          .jsonPath("mtdCalculatedDate").isEqualTo("2023-01-03")
          .jsonPath("ltdCalculatedDate").isEqualTo("2023-01-04")
          .jsonPath("ardCalculatedDate").isEqualTo("2023-01-05")
          .jsonPath("crdCalculatedDate").isEqualTo("2023-01-06")
          .jsonPath("pedCalculatedDate").isEqualTo("2023-01-07")
          .jsonPath("npdCalculatedDate").isEqualTo("2023-01-08")
          .jsonPath("ledCalculatedDate").isEqualTo("2023-01-09")
          .jsonPath("sedCalculatedDate").isEqualTo("2023-01-10")
          .jsonPath("prrdCalculatedDate").isEqualTo("2023-01-11")
          .jsonPath("tariffCalculatedDate").isEqualTo("2023-01-12")
          .jsonPath("dprrdCalculatedDate").isEqualTo("2023-01-13")
          .jsonPath("tusedCalculatedDate").isEqualTo("2023-01-14")
          .jsonPath("aggSentenceSequence").isEqualTo(3)
          .jsonPath("aggAdjustDays").isEqualTo(6)
          .jsonPath("sentenceLevel").isEqualTo("AGG")
          .jsonPath("extendedDays").isEqualTo(4)
          .jsonPath("counts").isEqualTo(5)
          .jsonPath("statusUpdateReason").isEqualTo("update rsn")
          .jsonPath("statusUpdateComment").isEqualTo("update comment")
          .jsonPath("statusUpdateDate").isEqualTo("2023-01-05")
          .jsonPath("statusUpdateStaffId").isEqualTo(staff.id)
          .jsonPath("fineAmount").isEqualTo(12.5)
          .jsonPath("dischargeDate").isEqualTo("2023-01-05")
          .jsonPath("nomSentDetailRef").isEqualTo(11)
          .jsonPath("nomConsToSentDetailRef").isEqualTo(12)
          .jsonPath("nomConsFromSentDetailRef").isEqualTo(13)
          .jsonPath("nomConsWithSentDetailRef").isEqualTo(14)
          .jsonPath("lineSequence").isEqualTo(1)
          .jsonPath("hdcExclusionFlag").isEqualTo(true)
          .jsonPath("hdcExclusionReason").isEqualTo("hdc reason")
          .jsonPath("cjaAct").isEqualTo("A")
          .jsonPath("sled2Calc").isEqualTo("2023-01-20")
          .jsonPath("startDate2Calc").isEqualTo("2023-01-21")
          .jsonPath("prisonId").isEqualTo(prisonerAtMoorland.latestBooking().location.id)
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("sentenceTerms.size()").isEqualTo(2)
          .jsonPath("sentenceTerms[0].startDate").isEqualTo(courtOrder.courtDate.toString())
          .jsonPath("sentenceTerms[0].endDate").doesNotExist()
          .jsonPath("sentenceTerms[0].years").isEqualTo(2)
          .jsonPath("sentenceTerms[0].months").isEqualTo(3)
          .jsonPath("sentenceTerms[0].weeks").isEqualTo(4)
          .jsonPath("sentenceTerms[0].days").isEqualTo(5)
          .jsonPath("sentenceTerms[0].hours").isEqualTo(6)
          .jsonPath("sentenceTerms[0].sentenceTermType.description").isEqualTo("Section 86 of 2000 Act")
          .jsonPath("sentenceTerms[0].lifeSentenceFlag").isEqualTo(true)
          .jsonPath("sentenceTerms[1].startDate").isEqualTo(courtOrder.courtDate.toString())
          .jsonPath("offenderCharges.size()").isEqualTo(2)
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge.id)
          .jsonPath("offenderCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("offenderCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("offenderCharges[0].offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("offenderCharges[0].offencesCount").doesNotExist()
          .jsonPath("offenderCharges[0].plea.description").isEqualTo("Guilty")
          .jsonPath("offenderCharges[0].propertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].cjitCode1").isEqualTo("cj6")
          .jsonPath("offenderCharges[0].cjitCode2").isEqualTo("cj7")
          .jsonPath("offenderCharges[0].cjitCode3").isEqualTo("cj8")
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].mostSeriousFlag").isEqualTo(true)
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("offenderCharges[1].offenceDate").isEqualTo(aLaterDateString)
          .jsonPath("missingCourtOffenderChargeIds.size()").isEqualTo(0)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/sentencing/court-cases")
  inner class CreateCourtCase {
    private val offenderNo: String = "A1234AB"
    private val offenderLeedsNo: String = "A1234AC"
    private var latestBookingId: Long = 0
    private lateinit var prisonerAtMoorland: Offender
    private lateinit var prisonerAtLeeds: Offender

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 1, 15, 30))
        }
        prisonerAtLeeds = offender(nomsId = offenderLeedsNo) {
          booking(agencyLocationId = "LEI", bookingBeginDate = LocalDateTime.of(2022, 1, 1, 15, 30)) {
            prisonTransfer(date = LocalDateTime.of(2023, 1, 2, 15, 30))
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @AfterEach
    fun deletePrisoners() = repository.deleteOffenders()

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.post().uri("/prisoners/AB765/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found or has no bookings")
      }

      @Test
      internal fun `400 when legalCaseType not present in request`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              """
{
"startDate": "2023-01-01",
"court": "COURT1",
"status": "A"
}
""",
            ),
          )
          .exchange()
          .expectStatus().isBadRequest
      }

      @Test
      internal fun `400 when legalCaseType not valid`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(legalCaseType = "AXXX"),
            ),
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Legal Case Type AXXX not found")
      }
    }

    @Nested
    inner class CreateCourtCaseSuccess {
      @Test
      fun `can create a court case without a court appearance`() {
        val courtCaseId = webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isCreated.expectBody(CreateCourtCaseResponse::class.java)
          .returnResult().responseBody!!.id

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/$courtCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("caseStatus.code").isEqualTo("A")
          .jsonPath("caseStatus.description").isEqualTo("Active")
          .jsonPath("legalCaseType.code").isEqualTo("A")
          .jsonPath("legalCaseType.description").isEqualTo("Adult")
          .jsonPath("primaryCaseInfoNumber").isEqualTo("caseRef1")
          .jsonPath("beginDate").isEqualTo("2023-01-01")
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("createdDateTime").isNotEmpty
      }

      @Test
      fun `can create multiple cases for the same prisoner`() {
        val firstCourtCaseId = webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isCreated.expectBody(CreateCourtCaseResponse::class.java)
          .returnResult().responseBody!!.id

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/$firstCourtCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)

        val secondCourtCaseId = webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isCreated.expectBody(CreateCourtCaseResponse::class.java)
          .returnResult().responseBody!!.id

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/$secondCourtCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(2)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentencing/court-cases/{id}")
  inner class UpdateCourtCase {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private var latestBookingId: Long = 0

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            )
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.put()
          .uri("/prisoners/AB765/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found")
      }

      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/99999")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 99999 for $offenderNo not found")
      }
    }

    @Nested
    inner class UpdateCourtCaseSuccess {

      @Test
      fun `can update the case`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(
                status = "I",
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("caseStatus.code").isEqualTo("I")
          .jsonPath("caseStatus.description").isEqualTo("Inactive")
          .jsonPath("legalCaseType.code").isEqualTo("A")
          .jsonPath("legalCaseType.description").isEqualTo("Adult")
          .jsonPath("primaryCaseInfoNumber").isEqualTo("AB1")
      }

      @Test
      fun `will track telemetry for the update`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createUpdateCourtCaseRequest(status = "I"),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-case-updated"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("status", "I")
          },
          isNull(),
        )
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/sentencing/court-cases/clone/{caseId}")
  inner class CloneCourtCase {

    @Nested
    inner class Security {
      private var caseId: Long = 0
      private val offenderNo = "A1234KT"

      @BeforeEach
      internal fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account {}
          }
          offender(nomsId = offenderNo) {
            booking {
            }.bookingId
            booking {
              caseId = courtCase(reportingStaff = staff) {
                val charge = offenderCharge()
                courtEvent {
                  courtEventCharge(
                    offenderCharge = charge,
                  )
                }
              }.id
              release()
            }.bookingId
          }
        }
      }

      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$caseId")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$caseId")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$caseId")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      private var caseId: Long = 0
      private var bookingId: Long = 0
      private val offenderNo = "A1234KT"

      @BeforeEach
      internal fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account {}
          }
          offender(nomsId = offenderNo) {
            bookingId = booking {
              caseId = courtCase(reportingStaff = staff) {
                val charge = offenderCharge()
                courtEvent {
                  courtEventCharge(
                    offenderCharge = charge,
                  )
                }
              }.id
            }.bookingId
          }
          offender(nomsId = "A4321KT") {
            booking {
              courtCase(reportingStaff = staff) {
                val charge = offenderCharge()
                courtEvent {
                  courtEventCharge(
                    offenderCharge = charge,
                  )
                }
              }
            }
          }
        }
      }

      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.post().uri("/prisoners/A9999KT/sentencing/court-cases/clone/$caseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner A9999KT not found or has no bookings")
      }

      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/999")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 999 not found")
      }

      @Test
      internal fun `400 when supplied case is already on the latest booking`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$caseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Cannot clone court cased from the latest booking $bookingId on to itself")
      }

      @Test
      internal fun `400 when supplied case is on a different prisoner`() {
        webTestClient.post().uri("/prisoners/A4321KT/sentencing/court-cases/clone/$caseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Cannot clone court case $caseId for offender A4321KT since case belongs to offender $offenderNo")
      }
    }

    @Nested
    inner class WithCourtCasesInBooking {
      private var previousBookingId: Long = 0
      private var latestBookingId: Long = 0
      private var bookingIdWithLinkedCases: Long = 0
      private var remandCaseId: Long = 0
      private var sentencedCaseId: Long = 0
      private var consecutiveCase1Id: Long = 0
      private var consecutiveCase2Id: Long = 0
      private val offenderNo = "A1234KT"
      private var sourceLinkedCase1Id: Long = 0
      private var targetLinkedCase1Id: Long = 0

      @BeforeEach
      internal fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T_SMITH")
          }
          offender(nomsId = offenderNo) {
            latestBookingId = booking {
              courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse("2025-01-01"),
                statusUpdateDate = LocalDate.parse("2025-01-01"),
                statusUpdateStaff = staff,
                caseInfoNumber = "A0001",
                caseSequence = 1,
              ) {
                val charge = offenderCharge(offenceCode = "AN81016", plea = "NG", resultCode1 = DISMISSED.code)
                lateinit var courtOrder: CourtOrder
                courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = ADJOURNMENT.code) {
                  courtOrder = courtOrder(
                    courtDate = LocalDate.parse("2022-01-01"),
                    issuingCourt = "LEEDYC",
                    orderType = "AUTO",
                    orderStatus = "A",
                    requestDate = LocalDate.parse("2022-02-02"),
                    dueDate = LocalDate.parse("2022-02-03"),
                    courtInfoId = null,
                    seriousnessLevel = "HIGH",
                    nonReportFlag = true,
                  ) {
                    sentencePurpose(purposeCode = "PUNISH", orderPartyCode = "CRT")
                  }
                  courtEventCharge(
                    resultCode1 = ADJOURNMENT.code,
                    offenderCharge = charge,
                  )
                }
                sentence(
                  courtOrder = courtOrder,
                  calculationType = "ADIMP_ORA",
                  category = "2003",
                  startDate = LocalDate.parse("2022-02-01"),
                  lineSequence = 20,
                ) {
                  offenderSentenceCharge(charge)
                  term(startDate = LocalDate.parse("2022-01-01"), years = 2)
                  adjustment(
                    adjustmentTypeCode = "RSR",
                    adjustmentDate = LocalDate.parse("2022-01-01"),
                    adjustmentNumberOfDays = 30,
                  )
                }
              }
            }.bookingId
            previousBookingId = booking {
              remandCaseId = courtCase(
                agencyId = "LEICYC",
                legalCaseType = "Y",
                caseStatus = "I",
                reportingStaff = staff,
                beginDate = LocalDate.parse("2021-01-02"),
                statusUpdateDate = LocalDate.parse("2021-01-02"),
                statusUpdateStaff = staff,
                statusUpdateComment = "nice",
                statusUpdateReason = "Update",
                caseInfoNumber = "X0001",
                caseSequence = 2,
              ) {
                val charge = offenderCharge(offenceCode = "HP09006", plea = "NG", resultCode1 = DISMISSED.code)
                courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "2006") {
                  courtEventCharge(
                    resultCode1 = "2006",
                    offenderCharge = charge,
                  )
                }
              }.id

              sentencedCaseId = courtCase(
                agencyId = "LEEDYC",
                legalCaseType = "A",
                caseStatus = "A",
                reportingStaff = staff,
                beginDate = LocalDate.parse("2021-01-01"),
                statusUpdateDate = LocalDate.parse("2022-01-01"),
                statusUpdateStaff = staff,
                caseInfoNumber = "X0002",
                caseSequence = 1,
              ) {
                lateinit var courtOrder: CourtOrder
                offenderCaseIdentifier(reference = "X0002", type = "CASE/INFO#")
                offenderCaseIdentifier(reference = "X0022", type = "CASE/INFO#")
                offenderCaseIdentifier(reference = "X0021", type = "CASE/INFO")
                offenderCaseIdentifier(reference = "CCC0003", type = "CCC")
                val horseDrawnVehicleCharge = offenderCharge(
                  offenceCode = "RT88074",
                  plea = "G",
                  resultCode1 = IMPRISONMENT.code,
                  propertyValue = BigDecimal.valueOf(1),
                  totalPropertyValue = BigDecimal.valueOf(2),
                  resultCode2 = "1003",
                  offencesCount = 3,
                  offenceDate = LocalDate.parse("2020-01-02"),
                  offenceEndDate = LocalDate.parse("2020-12-02"),
                  mostSeriousFlag = true,

                )
                val drunkCharge = offenderCharge(offenceCode = "LG72004", plea = "NG", resultCode1 = DISMISSED.code)
                courtEvent(
                  eventDateTime = LocalDateTime.parse("2022-01-01T10:00"),
                  outcomeReasonCode = "4506",
                  commentText = "Good date",
                  court = "LEEDYC",
                  courtEventType = "CRT",
                  eventStatusCode = "EXP",
                  nextEventDateTime = LocalDateTime.parse("2022-02-01T10:00"),
                ) {
                  courtEventCharge(
                    resultCode1 = ADJOURNMENT.code,
                    resultCode2 = "4507",
                    offenderCharge = horseDrawnVehicleCharge,
                    offencesCount = 99,
                    offenceDate = LocalDate.parse("2001-01-01"),
                    offenceEndDate = LocalDate.parse("2002-01-01"),
                    plea = "NG",
                    propertyValue = BigDecimal.TEN,
                    totalPropertyValue = BigDecimal.TWO,
                  )
                  courtEventCharge(
                    resultCode1 = ADJOURNMENT.code,
                    resultCode2 = null,
                    offenderCharge = drunkCharge,
                  )
                }
                courtEvent(
                  eventDateTime = LocalDateTime.parse("2022-02-01T10:00"),
                  nextEventDateTime = null,
                  outcomeReasonCode = "1002",
                ) {
                  courtEventCharge(
                    resultCode1 = IMPRISONMENT.code,
                    offenderCharge = horseDrawnVehicleCharge,
                  )
                  courtEventCharge(
                    resultCode1 = DISMISSED.code,
                    offenderCharge = drunkCharge,
                  )
                  courtOrder = courtOrder(
                    courtDate = LocalDate.parse("2022-01-01"),
                    issuingCourt = "LEEDYC",
                    orderType = "AUTO",
                    orderStatus = "A",
                    requestDate = LocalDate.parse("2022-02-02"),
                    dueDate = LocalDate.parse("2022-02-03"),
                    courtInfoId = null,
                    seriousnessLevel = "HIGH",
                    nonReportFlag = true,
                  ) {
                    sentencePurpose(purposeCode = "PUNISH", orderPartyCode = "CRT")
                  }
                }
                sentence(
                  courtOrder = courtOrder,
                  calculationType = "ADIMP_ORA",
                  category = "2003",
                  startDate = LocalDate.parse("2022-02-01"),
                  status = "I",
                  sentenceLevel = "IND",
                  consecSequence = null,
                  endDate = LocalDate.parse("2024-02-01"),
                  etdCalculatedDate = LocalDate.parse("2024-02-02"),
                  mtdCalculatedDate = LocalDate.parse("2024-02-03"),
                  ltdCalculatedDate = LocalDate.parse("2024-02-04"),
                  ardCalculatedDate = LocalDate.parse("2024-02-05"),
                  crdCalculatedDate = LocalDate.parse("2024-02-06"),
                  pedCalculatedDate = LocalDate.parse("2024-02-07"),
                  npdCalculatedDate = LocalDate.parse("2024-02-08"),
                  ledCalculatedDate = LocalDate.parse("2024-02-09"),
                  sedCalculatedDate = LocalDate.parse("2024-02-10"),
                  prrdCalculatedDate = LocalDate.parse("2024-02-11"),
                  tariffCalculatedDate = LocalDate.parse("2024-02-12"),
                  dprrdCalculatedDate = LocalDate.parse("2024-02-13"),
                  tusedCalculatedDate = LocalDate.parse("2024-02-14"),
                  aggAdjustDays = 267,
                  aggSentenceSequence = 99,
                  extendedDays = 822,
                  counts = 2,
                  statusUpdateReason = "A",
                  statusUpdateComment = "Reopened",
                  statusUpdateDate = LocalDate.parse("2024-02-15"),
                  statusUpdateStaff = staff,
                  fineAmount = BigDecimal.TWO,
                  dischargeDate = LocalDate.parse("2024-02-16"),
                  nomSentDetailRef = 1,
                  nomConsToSentDetailRef = 2,
                  nomConsFromSentDetailRef = 3,
                  nomConsWithSentDetailRef = 4,
                  lineSequence = 99,
                  hdcExclusionFlag = true,
                  hdcExclusionReason = "ABDR",
                  sled2Calc = LocalDate.parse("2024-02-17"),
                  startDate2Calc = LocalDate.parse("2024-02-18"),
                ) {
                  offenderSentenceCharge(horseDrawnVehicleCharge)
                  // obviously, the term durations make no sense - but fine for testing
                  term(
                    endDate = LocalDate.parse("2024-01-01"),
                    years = 2,
                    months = 24,
                    weeks = 104,
                    days = 10111,
                    hours = 3,
                    sentenceTermType = "SEC86",
                    lifeSentenceFlag = true,
                  )
                  term(
                    endDate = LocalDate.parse("2026-01-01"),
                    years = 4,
                    sentenceTermType = "LIC",
                    lifeSentenceFlag = false,
                  )
                  adjustment(
                    adjustmentTypeCode = "RX",
                    adjustmentDate = LocalDate.parse("2022-01-01"),
                    adjustmentNumberOfDays = 30,
                  )
                  adjustment(adjustmentTypeCode = "S240A")
                }
              }.id
              release()
            }.bookingId
            booking {
              courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse("2020-01-01"),
                statusUpdateDate = LocalDate.parse("2020-01-01"),
                statusUpdateStaff = staff,
              ) {
                val charge = offenderCharge(offenceCode = "HP09006", plea = "NG", resultCode1 = DISMISSED.code)
                courtEvent(eventDateTime = LocalDateTime.parse("2020-01-01T10:00"), outcomeReasonCode = "2006") {
                  courtEventCharge(
                    resultCode1 = "2006",
                    offenderCharge = charge,
                  )
                }
              }
              release()
            }
            booking {
              lateinit var consecutiveSentence: OffenderSentence
              consecutiveCase1Id = courtCase(
                reportingStaff = staff,
                caseInfoNumber = "CON0001",
                caseSequence = 1,
                statusUpdateReason = null,
                statusUpdateDate = null,
                statusUpdateStaff = null,
              ) {
                val charge = offenderCharge(offenceCode = "AN81016", resultCode1 = IMPRISONMENT.code)
                lateinit var courtOrder: CourtOrder
                courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = "1002") {
                  courtOrder = courtOrder {
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                  courtEventCharge(
                    resultCode1 = "1002",
                    offenderCharge = charge,
                  )
                }
                consecutiveSentence = sentence(
                  courtOrder = courtOrder,
                  calculationType = "ADIMP_ORA",
                  category = "2003",
                  lineSequence = 1,
                ) {
                  offenderSentenceCharge(charge)
                  term(startDate = LocalDate.parse("2022-01-01"), years = 2)
                }
              }.id
              consecutiveCase2Id = courtCase(
                reportingStaff = staff,
                statusUpdateStaff = staff,
                statusUpdateReason = "UNLINKED",
                statusUpdateDate = LocalDate.parse("2020-01-01"),
                caseInfoNumber = "CON0002",
                caseSequence = 2,
              ) {
                val charge = offenderCharge(offenceCode = "AN81016", plea = "NG", resultCode1 = IMPRISONMENT.code)
                lateinit var courtOrder: CourtOrder
                courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = "1002") {
                  courtOrder = courtOrder {
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                  courtEventCharge(
                    resultCode1 = "1002",
                    offenderCharge = charge,
                  )
                }
                sentence(
                  courtOrder = courtOrder,
                  calculationType = "ADIMP_ORA",
                  category = "2003",
                  lineSequence = 2,
                  consecSequence = consecutiveSentence.id.sequence.toInt(),
                ) {
                  offenderSentenceCharge(charge)
                  term(startDate = LocalDate.parse("2022-01-01"), years = 2)
                }
              }.id
            }
            bookingIdWithLinkedCases = booking {
              lateinit var sourceCase: CourtCase
              lateinit var targetCase: CourtCase
              lateinit var targetCaseEvent: CourtEvent
              sourceCase = courtCase(
                reportingStaff = staff,
                statusUpdateStaff = staff,
                caseInfoNumber = "SOURCE",
                caseSequence = 1,
                caseStatus = "I",
                statusUpdateReason = null,
              ) {
                offenderCaseIdentifier(reference = "SOURCE", type = "CASE/INFO#")
                lateinit var courtOrder: CourtOrder
                val sentencedCharge = offenderCharge(offenceCode = "AN81016", resultCode1 = IMPRISONMENT.code)
                val chargedThatWillBeLinked = offenderCharge(offenceCode = "HP09006", plea = "NG", resultCode1 = ADJOURNMENT.code)
                courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "4506") {
                  courtOrder = courtOrder {
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                  courtEventCharge(
                    resultCode1 = ADJOURNMENT.code,
                    offenderCharge = chargedThatWillBeLinked,
                  )
                  courtEventCharge(
                    resultCode1 = IMPRISONMENT.code,
                    offenderCharge = sentencedCharge,
                  )
                }
                sentence(
                  courtOrder = courtOrder,
                  calculationType = "ADIMP_ORA",
                  category = "2003",
                  lineSequence = 1,
                ) {
                  offenderSentenceCharge(sentencedCharge)
                  term(startDate = LocalDate.parse("2022-01-01"), years = 2)
                }
              }
              targetCase = courtCase(
                reportingStaff = staff,
                statusUpdateStaff = staff,
                caseInfoNumber = "TARGET",
                caseSequence = 2,
                caseStatus = "I",
                statusUpdateReason = "D",
              ) {
                offenderCaseIdentifier(reference = "TARGET", type = "CASE/INFO#")
                val charge = offenderCharge(offenceCode = "LG72004", plea = "NG", resultCode1 = ADJOURNMENT.code)
                targetCaseEvent =
                  courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = "2006") {
                    courtEventCharge(
                      resultCode1 = ADJOURNMENT.code,
                      offenderCharge = charge,
                    )
                  }
              }
              linkCases(sourceCourtCase = sourceCase, targetCourtCase = targetCase, targetCourtEvent = targetCaseEvent).also {
                sourceLinkedCase1Id = sourceCase.id
                targetLinkedCase1Id = targetCase.id
              }
            }.bookingId
          }
        }
      }

      @Test
      fun `will update the imprisonment status`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$remandCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Case Withdrawn Or Not Tried")
            assertThat(latestStatus).isTrue
          }
        }
      }

      @Test
      internal fun `cases copied are returned along with source`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$remandCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(response.courtCases).hasSize(1)
      }

      @Test
      internal fun `cases are merged into the booking along with existing cases`() {
        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(1)
        }

        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$remandCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(2)
        }
      }

      @Test
      internal fun `core cases details copied are copied`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$remandCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          with(offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0001")) {
            assertThat(primaryCaseInfoNumber).isEqualTo("X0001")
            assertThat(caseSequence).isGreaterThan(1)
            assertThat(beginDate).isEqualTo(LocalDate.parse("2021-01-02"))
            assertThat(court.id).isEqualTo("LEICYC")
            assertThat(legalCaseType.code).isEqualTo("Y")
            // made active
            assertThat(caseStatus.code).isEqualTo("A")
            assertThat(targetCombinedCase).isNull()
            assertThat(sourceCombinedCases).isEmpty()
          }
        }
      }

      @Test
      internal fun `cases for both source and clones ones are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(response.courtCases).hasSize(1)
        assertThat(response.findByCaseInfoNumberOrNull("X0002")).isNotNull
        assertThat(response.findSourceByCaseInfoNumberOrNull("X0002")).isNotNull
      }

      @Test
      internal fun `case identifiers, except primary case number, are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case = offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.caseInfoNumbers).hasSize(3)
          // "CASE/INFO#" type that match primary case number are not copied since that is done by NOMIS trigger
          assertThat(case.caseInfoNumbers.find { it.id.reference == "X0002#" }).isNull()
          with(case.caseInfoNumbers.find { it.id.reference == "X0022" }!!) {
            assertThat(id.reference).isEqualTo("X0022")
            assertThat(id.identifierType).isEqualTo("CASE/INFO#")
          }
          with(case.caseInfoNumbers.find { it.id.reference == "X0021" }!!) {
            assertThat(id.reference).isEqualTo("X0021")
            assertThat(id.identifierType).isEqualTo("CASE/INFO")
          }
          with(case.caseInfoNumbers.find { it.id.reference == "CCC0003" }!!) {
            assertThat(id.reference).isEqualTo("CCC0003")
            assertThat(id.identifierType).isEqualTo("CCC")
          }
        }
      }

      @Test
      internal fun `DPS case identifiers are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(response.courtCases).hasSize(1)

        val case = response.getByCaseInfoNumber("X0002")
        assertThat(case.caseInfoNumbers).hasSize(1)
        with(case.caseInfoNumbers[0]) {
          assertThat(reference).isEqualTo("X0022")
          assertThat(type).isEqualTo("CASE/INFO#")
        }
      }

      @Test
      internal fun `offender charges are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val sourceCase = offenderBookingRepository.findByIdOrNull(previousBookingId).getByCaseInfoNumber("X0002")

          val case = offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.offenderCharges).hasSize(2)
          with(case.offenderCharges.find { it.offence.id.offenceCode == "RT88074" }!!) {
            val sourceCharge = sourceCase.offenderCharges.find { it.offence.id.offenceCode == "RT88074" }!!

            assertThat(offence.id.offenceCode).isEqualTo("RT88074")
            assertThat(resultCode1?.code).isEqualTo("1002")
            assertThat(resultCode2?.code).isEqualTo("1003")
            assertThat(offencesCount).isEqualTo(3)
            assertThat(propertyValue).isEqualTo(BigDecimal.valueOf(1))
            assertThat(totalPropertyValue).isEqualTo(BigDecimal.valueOf(2))
            assertThat(offenceDate).isEqualTo(LocalDate.parse("2020-01-02"))
            assertThat(offenceEndDate).isEqualTo(LocalDate.parse("2020-12-02"))
            assertThat(plea?.code).isEqualTo("G")

            assertThat(mostSeriousFlag).isTrue

            // derived fields
            assertThat(chargeStatus).isEqualTo(sourceCharge.chargeStatus)
            assertThat(resultCode1Indicator).isEqualTo(sourceCharge.resultCode1Indicator)
            assertThat(resultCode2Indicator).isEqualTo(sourceCharge.resultCode2Indicator)
          }
          with(case.offenderCharges.find { it.offence.id.offenceCode == "LG72004" }!!) {
            assertThat(offence.id.offenceCode).isEqualTo("LG72004")
          }
        }
      }

      @Test
      internal fun `Offender charges are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        assertThat(case.offenderCharges).hasSize(2)
        assertThat(case.offenderCharges[0].id).isGreaterThan(0)
        assertThat(case.offenderCharges[1].id).isGreaterThan(0)
      }

      @Test
      internal fun `court appearances are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val sourceCase = offenderBookingRepository.findByIdOrNull(previousBookingId).getByCaseInfoNumber("X0002")

          val case = offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.courtEvents).hasSize(2)
          with(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-01-01") }!!) {
            val sourceEvent = sourceCase.courtEvents.find { it.eventDate == LocalDate.parse("2022-01-01") }!!

            assertThat(eventDate).isEqualTo(LocalDate.parse("2022-01-01"))
            assertThat(getEventDateAndTime()).isEqualTo(LocalDateTime.parse("2022-01-01T10:00"))
            assertThat(courtEventType.code).isEqualTo("CRT")
            assertThat(eventStatus.code).isEqualTo("EXP")
            assertThat(court.id).isEqualTo("LEEDYC")
            assertThat(outcomeReasonCode?.code).isEqualTo("4506")
            assertThat(commentText).isEqualTo("Good date")

            assertThat(nextEventDate).isEqualTo(LocalDate.parse("2022-02-01"))
            assertThat(nextEventStartTime).isEqualTo(LocalDateTime.parse("2022-02-01T10:00"))

            // derived fields
            assertThat(nextEventRequestFlag).isTrue
            assertThat(directionCode).isEqualTo(sourceEvent.directionCode)
          }
          with(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-02-01") }!!) {
            assertThat(nextEventRequestFlag).isFalse
            assertThat(outcomeReasonCode?.code).isEqualTo("1002")
          }
        }
      }

      @Test
      internal fun `next event request flag is copied from source appearance`() {
        transaction {
          offenderBookingRepository.findByIdOrNull(previousBookingId).getByCaseInfoNumber("X0002")
            .courtEvents.find { it.eventDate == LocalDate.parse("2022-01-01") }!!
            .nextEventRequestFlag = false
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case = offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-01-01") }!!.nextEventRequestFlag).isFalse
        }
      }

      @Test
      internal fun `Court appearances are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        assertThat(case.courtEvents).hasSize(2)
        assertThat(case.courtEvents[0].id).isGreaterThan(0)
        assertThat(case.courtEvents[1].id).isGreaterThan(0)
      }

      @Test
      internal fun `court appearance charges are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case = offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.courtEvents).hasSize(2)
          with(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-01-01") }!!) {
            assertThat(courtEventCharges).hasSize(2)
            val horseDrawnVehicleCharge =
              courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "RT88074" }!!

            assertThat(horseDrawnVehicleCharge.resultCode1?.code).isEqualTo("4506")
            assertThat(horseDrawnVehicleCharge.resultCode2?.code).isEqualTo("4507")
            assertThat(horseDrawnVehicleCharge.offencesCount).isEqualTo(99)
            assertThat(horseDrawnVehicleCharge.offenceDate).isEqualTo(LocalDate.parse("2001-01-01"))
            assertThat(horseDrawnVehicleCharge.offenceEndDate).isEqualTo(LocalDate.parse("2002-01-01"))
            assertThat(horseDrawnVehicleCharge.plea?.code).isEqualTo("NG")
            assertThat(horseDrawnVehicleCharge.propertyValue).isEqualTo(BigDecimal.TEN)
            assertThat(horseDrawnVehicleCharge.totalPropertyValue).isEqualTo(BigDecimal.TWO)

            val drunkCharge = courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "LG72004" }!!
            assertThat(drunkCharge.resultCode1?.code).isEqualTo("4506")
            assertThat(drunkCharge.resultCode2).isNull()
          }
          with(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-02-01") }!!) {
            assertThat(courtEventCharges).hasSize(2)

            val horseDrawnVehicleCharge =
              courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "RT88074" }!!
            assertThat(horseDrawnVehicleCharge.resultCode1?.code).isEqualTo("1002")
            val drunkCharge = courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "LG72004" }!!
            assertThat(drunkCharge.resultCode1?.code).isEqualTo("2006")
          }
        }
      }

      @Test
      internal fun `Court appearances charges are returned with IDs`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        assertThat(case.courtEvents).hasSize(2)
        assertThat(case.courtEvents[0].courtEventCharges).hasSize(2)
        assertThat(case.courtEvents[0].courtEventCharges[0].offenderCharge.id).isGreaterThan(0)
        assertThat(case.courtEvents[0].courtEventCharges[1].offenderCharge.id).isGreaterThan(0)
        assertThat(case.courtEvents[1].courtEventCharges).hasSize(2)
        assertThat(case.courtEvents[1].courtEventCharges[0].offenderCharge.id).isGreaterThan(0)
        assertThat(case.courtEvents[1].courtEventCharges[1].offenderCharge.id).isGreaterThan(0)
      }

      @Test
      internal fun `court appearances orders are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case = offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.courtEvents).hasSize(2)
          with(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-01-01") }!!) {
            assertThat(courtOrders).hasSize(0)
          }
          with(case.courtEvents.find { it.eventDate == LocalDate.parse("2022-02-01") }!!) {
            assertThat(courtOrders).hasSize(1)
            assertThat(courtOrders[0].courtDate).isEqualTo(LocalDate.parse("2022-01-01"))
            assertThat(courtOrders[0].issuingCourt.id).isEqualTo("LEEDYC")
            assertThat(courtOrders[0].orderType).isEqualTo("AUTO")
            assertThat(courtOrders[0].orderStatus).isEqualTo("A")
            assertThat(courtOrders[0].requestDate).isEqualTo(LocalDate.parse("2022-02-02"))
            assertThat(courtOrders[0].dueDate).isEqualTo(LocalDate.parse("2022-02-03"))
            assertThat(courtOrders[0].seriousnessLevel?.code).isEqualTo("HIGH")
            assertThat(courtOrders[0].nonReportFlag).isTrue
            assertThat(courtOrders[0].sentencePurposes).hasSize(1)
            assertThat(courtOrders[0].sentencePurposes[0].id.purposeCode).isEqualTo("PUNISH")
            assertThat(courtOrders[0].sentencePurposes[0].id.orderPartyCode).isEqualTo("CRT")
          }
        }
      }

      @Test
      internal fun `Court appearances orders are returned with IDs`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        assertThat(case.courtEvents).hasSize(2)
        assertThat(case.courtEvents[0].courtOrders).hasSize(0)
        assertThat(case.courtEvents[1].courtOrders).hasSize(1)
        assertThat(case.courtEvents[1].courtOrders[0].id).isGreaterThan(0)
      }

      @Test
      internal fun `sentences are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.sentences).hasSize(1)
          val courtAppearanceSentencedAt = case.courtEvents.find { it.eventDate == LocalDate.parse("2022-02-01") }!!
          with(case.sentences[0]) {
            assertThat(courtOrder?.id).isEqualTo(courtAppearanceSentencedAt.courtOrders.first().id)
            assertThat(calculationType.id.calculationType).isEqualTo("ADIMP_ORA")
            assertThat(calculationType.id.category).isEqualTo("2003")
            assertThat(startDate).isEqualTo(LocalDate.parse("2022-02-01"))
            assertThat(endDate).isEqualTo(LocalDate.parse("2024-02-01"))
            // inactive sentence remains inactive
            assertThat(status).isEqualTo("I")
            assertThat(sentenceLevel).isEqualTo("IND")
            // will be tested separately
            assertThat(consecSequence).isNull()
            assertThat(etdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-02"))
            assertThat(mtdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-03"))
            assertThat(ltdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-04"))
            assertThat(ardCalculatedDate).isEqualTo(LocalDate.parse("2024-02-05"))
            assertThat(crdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-06"))
            assertThat(pedCalculatedDate).isEqualTo(LocalDate.parse("2024-02-07"))
            assertThat(npdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-08"))
            assertThat(ledCalculatedDate).isEqualTo(LocalDate.parse("2024-02-09"))
            assertThat(sedCalculatedDate).isEqualTo(LocalDate.parse("2024-02-10"))
            assertThat(prrdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-11"))
            assertThat(tariffCalculatedDate).isEqualTo(LocalDate.parse("2024-02-12"))
            assertThat(dprrdCalculatedDate).isEqualTo(LocalDate.parse("2024-02-13"))
            assertThat(tusedCalculatedDate).isEqualTo(LocalDate.parse("2024-02-14"))
            assertThat(sled2Calc).isEqualTo(LocalDate.parse("2024-02-17"))
            assertThat(startDate2Calc).isEqualTo(LocalDate.parse("2024-02-18"))
            assertThat(aggAdjustDays).isEqualTo(267)
            assertThat(aggSentenceSequence).isEqualTo(99)
            assertThat(extendedDays).isEqualTo(822)
            assertThat(counts).isEqualTo(2)
            assertThat(statusUpdateReason).isEqualTo("A")
            assertThat(fineAmount).isEqualTo(BigDecimal.TWO)
            assertThat(nomSentDetailRef).isEqualTo(1)
            assertThat(nomConsToSentDetailRef).isEqualTo(2)
            assertThat(nomConsFromSentDetailRef).isEqualTo(3)
            assertThat(nomConsWithSentDetailRef).isEqualTo(4)
            assertThat(hdcExclusionFlag).isTrue
            assertThat(hdcExclusionReason).isEqualTo("ABDR")

            //  booking already has a single sentenc with line 20
            assertThat(lineSequence).isEqualTo(21)
            // booking already has a single sentence
            assertThat(id.sequence).isEqualTo(2)
          }
        }
      }

      @Test
      internal fun `consecutive sentences are linked correctly and cloned`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$consecutiveCase1Id")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val caseForConsecutiveSentence =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("CON0001")
          assertThat(caseForConsecutiveSentence.sentences).hasSize(1)

          val consecutiveSentence = caseForConsecutiveSentence.sentences[0]
          assertThat(consecutiveSentence.id.sequence).isEqualTo(2)
          assertThat(consecutiveSentence.id.offenderBooking.bookingId).isEqualTo(latestBookingId)
          assertThat(consecutiveSentence.consecutiveSentence).isNull()

          val case =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("CON0002")
          assertThat(case.sentences).hasSize(1)

          val nextSentence = case.sentences[0]
          assertThat(nextSentence.id.sequence).isEqualTo(3)
          assertThat(nextSentence.id.offenderBooking.bookingId).isEqualTo(latestBookingId)
          assertThat(nextSentence.consecutiveSentence).isEqualTo(consecutiveSentence)
        }
      }

      @Test
      internal fun `consecutive sentence ids are returned correctly for parent sentence`() {
        val response: BookingCourtCaseCloneResponse = webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$consecutiveCase1Id")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectBodyResponse()

        val caseForConsecutiveSentence = response.getByCaseInfoNumber("CON0001")
        val case = response.getByCaseInfoNumber("CON0002")
        val consecutiveSentence = caseForConsecutiveSentence.sentences[0]
        val nextSentence = case.sentences[0]
        assertThat(nextSentence.consecSequence).isNotNull.isEqualTo(consecutiveSentence.sentenceSeq)
      }

      @Test
      internal fun `consecutive sentence ids are returned correctly for child sentence`() {
        val response: BookingCourtCaseCloneResponse = webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$consecutiveCase2Id")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectBodyResponse()

        val caseForConsecutiveSentence = response.getByCaseInfoNumber("CON0001")
        val case = response.getByCaseInfoNumber("CON0002")
        val consecutiveSentence = caseForConsecutiveSentence.sentences[0]
        val nextSentence = case.sentences[0]
        assertThat(nextSentence.consecSequence).isNotNull.isEqualTo(consecutiveSentence.sentenceSeq)
      }

      @Test
      internal fun `sentences are returned with IDs`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        assertThat(case.sentences).hasSize(1)
        assertThat(case.sentences[0].sentenceSeq).isEqualTo(2)
        assertThat(case.sentences[0].lineSequence).isEqualTo(21)
      }

      @Test
      internal fun `sentences charges are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.sentences).hasSize(1)
          val charge = case.offenderCharges.find { it.offence.id.offenceCode == "RT88074" }
          with(case.sentences[0]) {
            assertThat(offenderSentenceCharges).hasSize(1)
            assertThat(offenderSentenceCharges[0].offenderCharge).isEqualTo(charge)
          }
        }
      }

      @Test
      internal fun `sentences charges are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        val sentence = case.sentences[0]
        assertThat(sentence.offenderCharges).hasSize(1)
        assertThat(sentence.offenderCharges[0].id).isGreaterThan(0)
      }

      @Test
      internal fun `sentences terms are copied`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val case =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("X0002")
          assertThat(case.sentences).hasSize(1)
          with(case.sentences[0]) {
            assertThat(offenderSentenceTerms).hasSize(2)
            with(offenderSentenceTerms[0]) {
              assertThat(id.termSequence).isEqualTo(1)
              assertThat(startDate).isEqualTo(LocalDate.parse("2022-01-01"))
              assertThat(endDate).isEqualTo(LocalDate.parse("2024-01-01"))
              assertThat(years).isEqualTo(2)
              assertThat(months).isEqualTo(24)
              assertThat(weeks).isEqualTo(104)
              assertThat(days).isEqualTo(10111)
              assertThat(hours).isEqualTo(3)
              assertThat(sentenceTermType.code).isEqualTo("SEC86")
              assertThat(lifeSentenceFlag).isTrue
            }
            with(offenderSentenceTerms[1]) {
              assertThat(id.termSequence).isEqualTo(2)
              assertThat(endDate).isEqualTo(LocalDate.parse("2026-01-01"))
              assertThat(years).isEqualTo(4)
              assertThat(sentenceTermType.code).isEqualTo("LIC")
              assertThat(lifeSentenceFlag).isFalse
            }
          }
        }
      }

      @Test
      internal fun `sentences terms are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        val case = response.getByCaseInfoNumber("X0002")
        val sentence = case.sentences[0]
        assertThat(sentence.sentenceTerms).hasSize(2)
        assertThat(sentence.sentenceTerms[0].termSequence).isEqualTo(1)
        assertThat(sentence.sentenceTerms[1].termSequence).isEqualTo(2)
      }

      @Test
      internal fun `sentence adjustments copied and their IDs are returned`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(response.sentenceAdjustments).hasSize(1)
        assertThat(response.sentenceAdjustments[0].sentenceId.offenderBookingId).isEqualTo(latestBookingId)
        assertThat(response.sentenceAdjustments[0].sentenceId.sentenceSequence).isGreaterThan(0)
        assertThat(response.sentenceAdjustments[0].adjustmentIds).hasSize(2)
        assertThat(response.sentenceAdjustments[0].adjustmentIds[0]).isGreaterThan(0)
        assertThat(response.sentenceAdjustments[0].adjustmentIds[1]).isGreaterThan(0)
      }

      @Test
      internal fun `sentence adjustments associated with sentences are copied`() {
        transaction {
          assertThat(
            offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
              offenderBookingRepository.findByIdOrNull(latestBookingId)!!,
            ),
          ).hasSize(1)
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sentencedCaseId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          val createdAdjustments =
            offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
              offenderBookingRepository.findByIdOrNull(latestBookingId)!!,
            )
          assertThat(createdAdjustments).hasSize(3)
          with(createdAdjustments.find { it.sentenceAdjustment.id == "RX" }!!) {
            assertThat(adjustmentDate).isEqualTo(LocalDate.parse("2022-01-01"))
            assertThat(active).isTrue
            assertThat(adjustmentNumberOfDays).isEqualTo(30)
          }
        }
      }

      @Test
      internal fun `linked cases are should be linked correctly along with charge linking`() {
        transaction {
          // this describes the state before the clone on  the sourtce booking
          val sourceCase =
            offenderBookingRepository.findByIdOrNull(bookingIdWithLinkedCases).getByCaseInfoNumber("SOURCE")
          val targetCase =
            offenderBookingRepository.findByIdOrNull(bookingIdWithLinkedCases).getByCaseInfoNumber("TARGET")

          assertThat(sourceCase.targetCombinedCase).isEqualTo(targetCase)
          // only the uninked sentence charge remains at case level since link moves charge the other case even though it remains linked to the appearance
          assertThat(sourceCase.offenderCharges).hasSize(1)
          assertThat(sourceCase.offenderCharges.find { it.offence.id.offenceCode == "AN81016" }).isNotNull
          assertThat(sourceCase.offenderCharges.find { it.offence.id.offenceCode == "HP09006" }).isNull()

          // court appearance has both charges even though adjourned HP09006 charge has been copied to target case
          assertThat(sourceCase.courtEvents).hasSize(1)
          assertThat(sourceCase.courtEvents[0].courtEventCharges).hasSize(2)
          assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "AN81016" }).isNotNull
          assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }).isNotNull
          // court appearance points to a offender charge that points to the target case
          assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }!!.id.offenderCharge.courtCase).isEqualTo(
            targetCase,
          )

          // target case has link back to source case and two charge, one copied from the source case
          assertThat(targetCase.sourceCombinedCases).containsExactly(sourceCase)
          assertThat(targetCase.offenderCharges).hasSize(2)
          assertThat(targetCase.offenderCharges.find { it.offence.id.offenceCode == "LG72004" }).isNotNull
          assertThat(targetCase.offenderCharges.find { it.offence.id.offenceCode == "HP09006" }).isNotNull

          // single appearance where the case was combioned
          assertThat(targetCase.courtEvents).hasSize(1)

          // appearance has also now has charge from from the source case
          assertThat(targetCase.courtEvents[0].courtEventCharges).hasSize(2)

          // charge that was always on this case has no links
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "LG72004" }).isNotNull
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "LG72004" }?.linkedCaseTransaction).isNull()

          // charge copied from source case is linked
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }).isNotNull
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction).isNotNull()
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction?.sourceCase).isEqualTo(
            sourceCase,
          )
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction?.targetCase).isEqualTo(
            targetCase,
          )
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction?.offenderCharge)
            .isEqualTo(targetCase.offenderCharges.find { it.offence.id.offenceCode == "HP09006" })
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sourceLinkedCase1Id")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          // state of cases cloned should mirror the source booking
          val sourceCase =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("SOURCE")
          val targetCase =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("TARGET")

          // only the uninked sentence charge remains since link moves charge the other case even though it remains linked to the appearance
          assertThat(sourceCase.targetCombinedCase).isEqualTo(targetCase)
          assertThat(sourceCase.offenderCharges).hasSize(1)
          assertThat(sourceCase.offenderCharges.find { it.offence.id.offenceCode == "AN81016" }).isNotNull
          assertThat(sourceCase.offenderCharges.find { it.offence.id.offenceCode == "HP09006" }).isNull()

          assertThat(sourceCase.courtEvents).hasSize(1)
          assertThat(sourceCase.courtEvents[0].courtEventCharges).hasSize(2)
          assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "AN81016" }).isNotNull
          assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }).isNotNull
          assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }!!.id.offenderCharge.courtCase).isEqualTo(
            targetCase,
          )

          assertThat(targetCase.sourceCombinedCases).containsExactly(sourceCase)
          assertThat(targetCase.statusUpdateReason).isEqualTo("D")

          assertThat(targetCase.offenderCharges).hasSize(2)
          assertThat(targetCase.offenderCharges.find { it.offence.id.offenceCode == "LG72004" }).isNotNull
          assertThat(targetCase.offenderCharges.find { it.offence.id.offenceCode == "HP09006" }).isNotNull

          assertThat(targetCase.courtEvents).hasSize(1)
          assertThat(targetCase.courtEvents[0].courtEventCharges).hasSize(2)
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "LG72004" }).isNotNull
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "LG72004" }?.linkedCaseTransaction).isNull()
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }).isNotNull
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction).isNotNull()
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction?.sourceCase).isEqualTo(
            sourceCase,
          )
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction?.targetCase).isEqualTo(
            targetCase,
          )
          assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.id.offenderCharge.offence.id.offenceCode == "HP09006" }?.linkedCaseTransaction?.offenderCharge)
            .isEqualTo(targetCase.offenderCharges.find { it.offence.id.offenceCode == "HP09006" })
        }
      }

      @Test
      internal fun `linked cases should be returned for source case`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$sourceLinkedCase1Id")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange().expectBodyResponse()

        // state of cases cloned should mirror the source booking
        val sourceCase =
          response.getByCaseInfoNumber("SOURCE")
        val targetCase =
          response.getByCaseInfoNumber("TARGET")

        // only the uninked sentence charge remains since link moves charge the other case even though it remains linked to the appearance
        assertThat(sourceCase.combinedCaseId).isEqualTo(targetCase.id)
        assertThat(sourceCase.offenderCharges).hasSize(1)
        assertThat(sourceCase.offenderCharges.find { it.offence.offenceCode == "AN81016" }).isNotNull
        assertThat(sourceCase.offenderCharges.find { it.offence.offenceCode == "HP09006" }).isNull()

        assertThat(sourceCase.courtEvents).hasSize(1)
        assertThat(sourceCase.courtEvents[0].courtEventCharges).hasSize(2)
        assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "AN81016" }).isNotNull
        assertThat(sourceCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "HP09006" }).isNotNull

        assertThat(targetCase.sourceCombinedCaseIds).containsExactly(sourceCase.id)
        assertThat(targetCase.offenderCharges).hasSize(2)
        assertThat(targetCase.offenderCharges.find { it.offence.offenceCode == "LG72004" }).isNotNull
        assertThat(targetCase.offenderCharges.find { it.offence.offenceCode == "HP09006" }).isNotNull

        assertThat(targetCase.courtEvents).hasSize(1)
        assertThat(targetCase.courtEvents[0].courtEventCharges).hasSize(2)
        assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "LG72004" }).isNotNull
        assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "LG72004" }?.linkedCaseDetails).isNull()
        assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "HP09006" }).isNotNull
        assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "HP09006" }?.linkedCaseDetails).isNotNull()
        assertThat(targetCase.courtEvents[0].courtEventCharges.find { it.offenderCharge.offence.offenceCode == "HP09006" }?.linkedCaseDetails?.caseId).isEqualTo(
          sourceCase.id,
        )
      }

      @Test
      internal fun `linked cases should be returned for target case`() {
        val response: BookingCourtCaseCloneResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$targetLinkedCase1Id")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange().expectBodyResponse()

        // state of cases cloned should mirror the source booking
        val sourceCase =
          response.getByCaseInfoNumber("SOURCE")
        val targetCase =
          response.getByCaseInfoNumber("TARGET")

        // only the uninked sentence charge remains since link moves charge the other case even though it remains linked to the appearance
        assertThat(sourceCase.combinedCaseId).isEqualTo(targetCase.id)
        assertThat(targetCase.sourceCombinedCaseIds).containsExactly(sourceCase.id)
      }

      @Test
      internal fun `inactive cases are activated except if it is a linked case source`() {
        transaction {
          // this describes the state before the clone on  the sourtce booking
          val sourceCase =
            offenderBookingRepository.findByIdOrNull(bookingIdWithLinkedCases).getByCaseInfoNumber("SOURCE")
          val targetCase =
            offenderBookingRepository.findByIdOrNull(bookingIdWithLinkedCases).getByCaseInfoNumber("TARGET")

          assertThat(sourceCase.caseStatus.code).isEqualTo("I")
          assertThat(targetCase.caseStatus.code).isEqualTo("I")
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/clone/$targetLinkedCase1Id")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        transaction {
          // state of cases cloned should mirror the source booking
          val sourceCase =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("SOURCE")
          val targetCase =
            offenderBookingRepository.findByIdOrNull(latestBookingId).getByCaseInfoNumber("TARGET")

          assertThat(sourceCase.caseStatus.code).isEqualTo("I")
          assertThat(targetCase.caseStatus.code).isEqualTo("A")
        }
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.deleteAllOffenderLinkedTransactions()
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteOffenders()
    }
  }

  @DisplayName("POST /prisoners/{offenderNo}/sentencing/court-cases/{caseId}/repair")
  @Nested
  inner class RepairCourtCase {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var offenderCharge1: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                offenderCaseIdentifier(reference = "AA4444444", type = "CASE/INFO#")
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G")
                val offenderCharge2 = offenderCharge()
                courtEvent {
                  // overrides from the parent offender charge fields
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    offenderCharge = offenderCharge2,
                  )
                  courtOrder = courtOrder {
                    sentencePurpose(purposeCode = "REPAIR")
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                }
                sentence(
                  courtOrder = courtOrder,
                  calculationType = "AGG_IND_ORA",
                  category = "2020",
                )
              }
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/repair")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRepairRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRepairRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/repair")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRepairRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.post().uri("/prisoners/AB765/sentencing/court-cases/${courtCase.id}/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found or has no bookings")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will delete the original court case and create new one`() {
        val repairResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/repair")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtCaseRepairRequest(),
              ),
            )
            .exchange()
            .expectStatus().isOk.expectBody(CourtCaseRepairResponse::class.java)
            .returnResult().responseBody

        // check original case is gone
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${repairResponse!!.caseId}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("caseStatus.code").isEqualTo("A")
          .jsonPath("caseStatus.description").isEqualTo("Active")
          .jsonPath("legalCaseType.code").isEqualTo("A")
          .jsonPath("legalCaseType.description").isEqualTo("Adult")
          .jsonPath("primaryCaseInfoNumber").isEqualTo("caseRef1")
          .jsonPath("beginDate").isEqualTo("2023-01-01")
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("courtEvents[0].courtEventCharges[0].resultCode1.code").isEqualTo("1067")
          .jsonPath("courtEvents[0].courtEventCharges[0].offenceDate").isEqualTo("2023-01-01")
          .jsonPath("courtEvents[0].courtEventCharges[0].offenceEndDate").isEqualTo("2023-01-02")
          .jsonPath("courtEvents[0].nextEventRequestFlag").isEqualTo(true)
          .jsonPath("offenderCharges[0].resultCode1.code").isEqualTo("1012")
          .jsonPath("offenderCharges[0].offenceDate").isEqualTo("2023-02-01")
          .jsonPath("offenderCharges[0].offenceEndDate").isEqualTo("2023-02-02")
          // the trigger will add the primary reference later
          .jsonPath("caseInfoNumbers.size()").isEqualTo(1)
          .jsonPath("caseInfoNumbers[0].reference").isEqualTo("caseRef2")
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisonerAtMoorland)
        repository.delete(staff)
      }
    }
  }

  @DisplayName("POST /prisoners/{offenderNo}/sentencing/reorder-sentences/repair")
  @Nested
  inner class RepairReorderSentences {
    private val offenderNo: String = "A1234AB"
    private lateinit var sentence: OffenderSentence
    private lateinit var courtOrder: CourtOrder
    private lateinit var reorderSentenceId: OffenderReorderSentenceId
    private lateinit var orphanReorderSentenceId: OffenderReorderSentenceId
    private lateinit var otherPrisoner: Offender
    private lateinit var otherPrisonerOrphanReorderSentenceId: OffenderReorderSentenceId
    private lateinit var reusedSequenceReorderSentenceId: OffenderReorderSentenceId

    @BeforeEach
    internal fun createPrisonerAndSentences() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI") {
            val originalCase = courtCase(reportingStaff = staff) {
              courtEvent {
                courtOrder = courtOrder { }
              }
              sentence = sentence(courtOrder = courtOrder, statusUpdateStaff = staff) {
                reorderSentenceId = reorderSentence()
                orphanReorderSentenceId = reorderSentence(sentenceSequence = 999)
              }
            }
            courtCase(reportingStaff = staff, caseSequence = 2) {
              // reorder record left from a sentence on another case that has the same sentence sequence
              sentence(statusUpdateStaff = staff) {
                reusedSequenceReorderSentenceId = reorderSentence(caseId = originalCase.id)
              }
            }
          }
        }
        otherPrisoner = offender(nomsId = "A9999ZZ") {
          booking(agencyLocationId = "MDI") {
            courtCase(reportingStaff = staff) {
              sentence(statusUpdateStaff = staff) {
                otherPrisonerOrphanReorderSentenceId = reorderSentence(sentenceSequence = 999)
              }
            }
          }
        }
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      offenderReorderSentenceRepository.deleteById(orphanReorderSentenceId)
      offenderReorderSentenceRepository.deleteById(otherPrisonerOrphanReorderSentenceId)
      offenderReorderSentenceRepository.deleteById(reusedSequenceReorderSentenceId)
      repository.delete(prisonerAtMoorland)
      repository.delete(otherPrisoner)
      repository.delete(staff)
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/reorder-sentences/repair")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/reorder-sentences/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/reorder-sentences/repair")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Test
    fun `404 when offender does not exist`() {
      webTestClient.post().uri("/prisoners/Z9999ZZ/sentencing/reorder-sentences/repair")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNotFound
    }

    @Test
    fun `will delete reorder sentences without a sentence for the prisoner only`() {
      webTestClient.post().uri("/prisoners/$offenderNo/sentencing/reorder-sentences/repair")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isOk
        .expectBody()
        .jsonPath("deletedReorderSentences.length()").isEqualTo(2)
        .jsonPath("deletedReorderSentences[*].bookingId").value<List<Int>> { assertThat(it).containsOnly(orphanReorderSentenceId.offenderBookId.toInt()) }
        .jsonPath("deletedReorderSentences[*].sentenceSequence").value<List<Int>> {
          assertThat(it).containsExactlyInAnyOrder(999, reusedSequenceReorderSentenceId.sentenceSeq.toInt())
        }

      assertThat(offenderReorderSentenceRepository.existsById(orphanReorderSentenceId)).isFalse
      assertThat(offenderReorderSentenceRepository.existsById(reusedSequenceReorderSentenceId)).isFalse
      assertThat(offenderReorderSentenceRepository.existsById(reorderSentenceId)).isTrue
      assertThat(offenderReorderSentenceRepository.existsById(otherPrisonerOrphanReorderSentenceId)).isTrue
    }

    @Test
    fun `will allow the court case and order to be deleted once orphaned reorder sentences are removed`() {
      webTestClient.post().uri("/prisoners/$offenderNo/sentencing/reorder-sentences/repair")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isOk

      webTestClient.delete()
        .uri("/prisoners/$offenderNo/sentencing/court-cases/${sentence.courtCase!!.id}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isOk

      assertThat(offenderReorderSentenceRepository.existsById(reorderSentenceId)).isFalse
      assertThat(offenderReorderSentenceRepository.existsById(orphanReorderSentenceId)).isFalse
    }

    @Test
    fun `will track telemetry for each deleted reorder sentence`() {
      webTestClient.post().uri("/prisoners/$offenderNo/sentencing/reorder-sentences/repair")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isOk

      verify(telemetryClient).trackEvent(
        eq("reorder-sentence-deleted-repair"),
        eq(
          mapOf(
            "offenderNo" to offenderNo,
            "bookingId" to orphanReorderSentenceId.offenderBookId.toString(),
            "sentenceSequence" to "999",
          ),
        ),
        isNull(),
      )
      verify(telemetryClient).trackEvent(
        eq("reorder-sentence-deleted-repair"),
        eq(
          mapOf(
            "offenderNo" to offenderNo,
            "bookingId" to reusedSequenceReorderSentenceId.offenderBookId.toString(),
            "sentenceSequence" to reusedSequenceReorderSentenceId.sentenceSeq.toString(),
          ),
        ),
        isNull(),
      )
    }
  }

  @DisplayName("POST /prisoners/{offenderNo}/sentencing/imprisonment-status/repair")
  @Nested
  inner class RepairOffenderNullCharge {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtCaseWithoutFutureApppearance: CourtCase
    private lateinit var courtCaseWithNoNonNullCourtEventOutcomes: CourtCase
    private lateinit var latestAppearanceWithOutcome: CourtEvent
    private lateinit var lastAppearance: CourtEvent
    private lateinit var earlierAppearance: CourtEvent
    private lateinit var appearance4: CourtEvent
    private lateinit var appearance5: CourtEvent
    private lateinit var appearance6: CourtEvent
    private lateinit var appearance7: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge
    private var latestBookingId: Long = 0

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            latestBookingId = booking(agencyLocationId = "MDI") {
              courtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                offenderCaseIdentifier(reference = "AA4444444", type = "CASE/INFO#")
                // charge has incorrectly ended up without a result code. This could be achieved in nomis or by a DPS bug which used a future appearance null outcome
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", resultCode1 = null)
                lastAppearance = courtEvent(eventDateTime = LocalDateTime.now().minusDays(2)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                    resultCode1 = null,
                  )
                }
                latestAppearanceWithOutcome = courtEvent(eventDateTime = LocalDateTime.now().minusDays(4)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                    resultCode1 = "4020",
                  )
                }
                earlierAppearance = courtEvent(eventDateTime = LocalDateTime.now().minusDays(5)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                    resultCode1 = "4506",
                  )
                }
              }
              courtCaseWithoutFutureApppearance = courtCase(
                reportingStaff = staff,
                caseSequence = 2,
                beginDate = LocalDate.now().minusYears(2),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                // charge has incorrectly ended up without a result code. This could be achieved in nomis or by a DPS bug which used a future appearance null outcome
                offenderCharge2 = offenderCharge(offenceCode = "RR84700", resultCode1 = null)
                appearance4 = courtEvent(eventDateTime = LocalDateTime.now().minusDays(1)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge2,
                    plea = "NG",
                    resultCode1 = "4020",
                  )
                }
              }
              courtCaseWithNoNonNullCourtEventOutcomes = courtCase(
                reportingStaff = staff,
                caseSequence = 3,
                beginDate = LocalDate.now().minusYears(1),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                offenderCharge3 = offenderCharge(offenceCode = "RT88600", resultCode1 = null)
                appearance5 = courtEvent(eventDateTime = LocalDateTime.now().minusDays(10)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge3,
                    plea = "NG",
                    resultCode1 = "4020",
                  )
                }
                appearance6 = courtEvent(eventDateTime = LocalDateTime.now().minusDays(20)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge3,
                    plea = "NG",
                    resultCode1 = "1005",
                  )
                }
                // the only appearance in the past
                appearance7 = courtEvent(eventDateTime = LocalDateTime.now().minusDays(20)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge3,
                    plea = "NG",
                    resultCode1 = "1004",
                  )
                }
              }
            }.bookingId
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRepairRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRepairRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRepairRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.post().uri("/prisoners/5656/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtCaseRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner 5656 not found or has no bookings")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will use the latest appearance court event charge that has outcome for the offender charge`() {
        // check outcome on offender charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RT88074")
          .jsonPath("resultCode1").doesNotExist()

        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .exchange()
          .expectStatus().isOk

        // check outcome on offender charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RT88074")
          .jsonPath("resultCode1.code").isEqualTo("4020")
      }

      @Test
      fun `will repair any cases even without a future appearance`() {
        // check outcome on offender charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RR84700")
          .jsonPath("resultCode1").doesNotExist()

        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .exchange()
          .expectStatus().isOk

        // check outcome on offender charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RR84700")
          .jsonPath("resultCode1.code").isEqualTo("4020")
      }

      @Test
      fun `will handle repair even when court event had previously been deleted`() {
        // check outcome on offender charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge3.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RT88600")
          .jsonPath("resultCode1").doesNotExist()

        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .exchange()
          .expectStatus().isOk

        // there is 1 historical appearance with a result code of 1004
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge3.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RT88600")
          .jsonPath("resultCode1.code").isEqualTo(COMMIT_CROWN_COURT_FOR_SENTENCE_LA_ACCOMMODATION.code)
      }

      @Test
      fun `will recalculate imprisonment status`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/imprisonment-status/repair")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Convicted_Committed to Crown Court")
            assertThat(latestStatus).isTrue
          }
        }
      }
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/sentencing/court-cases/{id}/court-appearances")
  inner class CreateCourtAppearance {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var previousBookingCourtCase: CourtCase
    private lateinit var previousBookingSourceCourtCase: CourtCase
    private lateinit var previousBookingSourceConsecutiveCourtCase: CourtCase
    private lateinit var previousBookingNotLinkedCourtCase: CourtCase
    private var previousBookingId: Long = 0
    private lateinit var previousBookingOffenderCharge1: OffenderCharge
    private lateinit var previousBookingOffenderCharge2: OffenderCharge
    private lateinit var previousBookingSourceCourtCaseOffenderCharge: OffenderCharge
    private lateinit var previousBookingSourceConsecutiveCourtCaseOffenderCharge: OffenderCharge
    private lateinit var previousBookingNotLinkedCourtCaseOffenderCharge: OffenderCharge
    private var anotherPreviousCaseId: Long = 0
    private var anotherPreviousCaseChargeId: Long = 0

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          latestBookingId = booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(resultCode1 = BORSTAL_TRAINING.code, offenceCode = HOUSE_DRAWN_VEHICLE_NOT_STOP.code, plea = "G", mostSeriousFlag = true)
              offenderCharge2 = offenderCharge(resultCode1 = BOUND_OVER_TO_LEAVE_THE_ISLAND.code, mostSeriousFlag = false)
              courtEvent {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                )
                courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
            }
          }.bookingId
          previousBookingId = booking {
            lateinit var targetCaseEvent: CourtEvent
            lateinit var consecutiveSentence: OffenderSentence
            previousBookingSourceConsecutiveCourtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
              caseInfoNumber = "CON0001",
              caseSequence = 1,
            ) {
              previousBookingSourceConsecutiveCourtCaseOffenderCharge =
                offenderCharge(offenceCode = "AN81016", resultCode1 = "1002")
              lateinit var courtOrder: CourtOrder
              courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = "1002") {
                courtOrder = courtOrder {
                  sentencePurpose(purposeCode = "PUNISH")
                }
                courtEventCharge(
                  resultCode1 = "1002",
                  offenderCharge = previousBookingSourceConsecutiveCourtCaseOffenderCharge,
                )
              }
              consecutiveSentence = sentence(
                courtOrder = courtOrder,
                calculationType = "ADIMP_ORA",
                category = "2003",
                lineSequence = 1,
              ) {
                offenderSentenceCharge(previousBookingSourceConsecutiveCourtCaseOffenderCharge)
                term(startDate = LocalDate.parse("2022-01-01"), years = 2)
              }
            }

            previousBookingSourceCourtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
              caseInfoNumber = "SOURCE",
              caseSequence = 2,
              caseStatus = "I",
            ) {
              offenderCaseIdentifier(reference = "SOURCE", type = "CASE/INFO#")
              lateinit var courtOrder: CourtOrder
              previousBookingSourceCourtCaseOffenderCharge =
                offenderCharge(offenceCode = "AN81016", resultCode1 = "1002")
              val chargedThatWillBeLinked = offenderCharge(offenceCode = "HP09006", plea = "NG", resultCode1 = "4506")
              courtEvent(eventDateTime = LocalDateTime.parse("2021-01-02T10:00"), outcomeReasonCode = "4506") {
                courtOrder = courtOrder {
                  sentencePurpose(purposeCode = "PUNISH")
                }
                courtEventCharge(
                  resultCode1 = "4506",
                  offenderCharge = chargedThatWillBeLinked,
                )
                courtEventCharge(
                  resultCode1 = "1002",
                  offenderCharge = previousBookingSourceCourtCaseOffenderCharge,
                )
              }
              sentence(
                courtOrder = courtOrder,
                calculationType = "ADIMP_ORA",
                category = "2003",
                lineSequence = 1,
                consecSequence = consecutiveSentence.id.sequence.toInt(),
              ) {
                offenderSentenceCharge(previousBookingSourceCourtCaseOffenderCharge)
                term(startDate = LocalDate.parse("2022-01-01"), years = 2)
              }
            }
            previousBookingCourtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
              caseInfoNumber = "TARGET",
              caseSequence = 3,
              caseStatus = "I",
            ) {
              offenderCaseIdentifier(reference = "TARGET", type = "CASE/INFO#")
              previousBookingOffenderCharge1 =
                offenderCharge(offenceCode = "LG72004", plea = "NG", resultCode1 = "4506")
              previousBookingOffenderCharge2 =
                offenderCharge(offenceCode = "LG72004", plea = "NG", resultCode1 = "4506")
              targetCaseEvent =
                courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = "2006") {
                  courtEventCharge(
                    resultCode1 = "4506",
                    offenderCharge = previousBookingOffenderCharge1,
                  )
                  courtEventCharge(
                    resultCode1 = "4506",
                    offenderCharge = previousBookingOffenderCharge2,
                  )
                }
            }
            linkCases(
              sourceCourtCase = previousBookingSourceCourtCase,
              targetCourtCase = previousBookingCourtCase,
              targetCourtEvent = targetCaseEvent,
            )
            previousBookingNotLinkedCourtCase = courtCase(
              caseInfoNumber = "NOT_INVOLVED",
              caseSequence = 4,
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              previousBookingNotLinkedCourtCaseOffenderCharge = offenderCharge(resultCode1 = "1067")
              courtEvent {
                courtEventCharge(
                  offenderCharge = previousBookingNotLinkedCourtCaseOffenderCharge,
                )
                courtOrder {
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
            }
          }.bookingId
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2022, 1, 5, 9, 0)) {
            anotherPreviousCaseId = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              val offenderCharge = offenderCharge(resultCode1 = ADJOURNMENT.code, offenceCode = GENOCIDE.code, mostSeriousFlag = true)
              anotherPreviousCaseChargeId = offenderCharge.id
              courtEvent {
                courtEventCharge(
                  offenderCharge = offenderCharge,
                  plea = "NG",
                )
              }
            }.id
          }.bookingId
        }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.post().uri("/prisoners/AB765/sentencing/court-cases/${courtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found")
      }

      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/1234/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 1234 for $offenderNo not found")
      }
    }

    @Nested
    inner class CreateCourtAppearanceOnLatestBooking {

      @Test
      fun `can add a new court appearance to a case`() {
        val courtAppearanceResponse: CreateCourtAppearanceResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtAppearanceRequest(
                  courtEventCharges = [
                    CourtEventChargeRequest(offenderCharge1.id, offenderCharge1.resultCode1?.code),
                    CourtEventChargeRequest(offenderCharge2.id, offenderCharge2.resultCode1?.code),
                  ],
                ),
              ),
            )
            .exchange().expectStatus().isCreated.expectBodyResponse()

        assertThat(courtAppearanceResponse.id).isGreaterThan(0)
        assertThat(courtAppearanceResponse.clonedCourtCases).isNull()

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Non Custodial Punishment")
            assertThat(latestStatus).isTrue
          }
        }
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtEvents[1].eventDateTime").isEqualTo("2023-01-05T09:00:00")
          .jsonPath("courtEvents[1].courtEventType.description").isEqualTo("Court Appearance")
          .jsonPath("courtEvents[1].eventStatus.description").isEqualTo("Completed")
          .jsonPath("courtEvents[1].directionCode.code").isEqualTo("OUT")
          .jsonPath("courtEvents[1].judgeName").doesNotExist()
          .jsonPath("courtEvents[1].courtId").isEqualTo("ABDRCT")
          .jsonPath("courtEvents[1].outcomeReasonCode.code").isEqualTo("1004")
          .jsonPath("courtEvents[1].commentText").isEqualTo("a comment")
          .jsonPath("courtEvents[1].orderRequestedFlag").isEqualTo(false)
          .jsonPath("courtEvents[1].holdFlag").isEqualTo(false)
          .jsonPath("courtEvents[1].nextEventRequestFlag").isEqualTo(false)
          .jsonPath("courtEvents[1].nextEventDateTime").isEqualTo("2023-02-20T09:00:00")
          .jsonPath("courtEvents[1].createdDateTime").isNotEmpty
          .jsonPath("courtEvents[1].createdByUsername").isNotEmpty
// TODO should a charge request with an order producing ResultCode not be used ?  (currently using value from underlying offender charge)
          .jsonPath("courtEvents[1].courtOrders[0].id").doesNotExist()
          .jsonPath("courtEvents[1].courtEventCharges[0].offenceDate").isEqualTo("2023-01-01")
          .jsonPath("courtEvents[1].courtEventCharges[0].offenceEndDate").isEqualTo("2023-01-05")
          .jsonPath("courtEvents[1].courtEventCharges[0].offenderCharge.offence.offenceCode").isEqualTo("RT88074")
          .jsonPath("courtEvents[1].courtEventCharges[0].offencesCount").doesNotExist()
          .jsonPath("courtEvents[1].courtEventCharges[1].offenceDate").isEqualTo("2023-01-01")
          .jsonPath("courtEvents[1].courtEventCharges[1].offenceEndDate").isEqualTo("2023-01-05")
          .jsonPath("courtEvents[1].courtEventCharges[1].offenderCharge.offence.offenceCode").isEqualTo("RR84700")
          .jsonPath("courtEvents[1].courtEventCharges[1].offencesCount").doesNotExist()
// confirm a second appearance has NOT been created from the next event details
          .jsonPath("courtEvents[2]").doesNotExist()
// offender charges not updated for adding a new appearance using existing Offender charges
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("offenderCharges[1].resultCode1.description")
          .isEqualTo("Bound Over to Leave the Island within 3 days")
          .jsonPath("offenderCharges[1].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[1].chargeStatus.description").isEqualTo("Inactive")
      }

      @Test
      fun `can set the next event request flag when adding a court appearance`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, offenderCharge1.resultCode1?.code),
                ),
                nextEventRequestFlag = true,
              ),
            ),
          )
          .exchange().expectStatus().isCreated

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents[1].nextEventRequestFlag").isEqualTo(true)
      }

      @Test
      fun `adding an later appearance will update the case court`() {
        val courtAppearanceResponse: CreateCourtAppearanceResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtAppearanceRequest(
                  eventDateTime = LocalDateTime.of(2025, 1, 1, 10, 30),
                  courtEventCharges = mutableListOf(
                    CourtEventChargeRequest(offenderCharge1.id, resultCode1 = offenderCharge1.resultCode1?.code),
                    CourtEventChargeRequest(offenderCharge2.id, resultCode1 = offenderCharge2.resultCode1?.code),
                  ),
                  courtId = "LEI",
                ),
              ),
            )
            .exchange().expectStatus().isCreated.expectBodyResponse()

        assertThat(courtAppearanceResponse.id).isGreaterThan(0)

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtEvents[1].eventDateTime").isEqualTo("2025-01-01T10:30:00")
          .jsonPath("courtId").isEqualTo("LEI")

        verify(telemetryClient).trackEvent(
          eq("court-appearance-created"),
          check {
            assertThat(it).containsEntry("eventStatus", "SCH")
          },
          isNull(),
        )
      }

      @Test
      fun `will track telemetry for the create for a standard appearance`() {
        val createResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtAppearanceRequest(),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateCourtAppearanceResponse::class.java)
            .returnResult().responseBody!!

        verify(telemetryClient).trackEvent(
          eq("court-appearance-created"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "ABDRCT")
            assertThat(it).containsEntry("courtEventId", createResponse.id.toString())
            assertThat(it).containsEntry("eventStatus", "COMP")
          },
          isNull(),
        )
      }

      @Test
      fun `will track telemetry for the create for a video link appearance`() {
        val createResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtAppearanceRequest().copy(courtEventType = "VLAP", eventDateTime = LocalDateTime.now().plusDays(2)),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateCourtAppearanceResponse::class.java)
            .returnResult().responseBody!!

        verify(telemetryClient).trackEvent(
          eq("court-appearance-created"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("clonedCourtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("courtCaseCloned", "false")
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "ABDRCT")
            assertThat(it).containsEntry("courtEventId", createResponse.id.toString())
            assertThat(it).containsEntry("eventStatus", "SCH")
          },
          isNull(),
        )
      }
    }

    @Nested
    inner class CreateCourtAppearanceOnPreviousBooking {

      @Test
      fun `can add a new court appearance to the cloned case`() {
        val courtAppearanceResponse: CreateCourtAppearanceResponse =
          webTestClient.post()
            .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtAppearanceRequest(
                  courtEventCharges = mutableListOf(
                    CourtEventChargeRequest(previousBookingOffenderCharge1.id, previousBookingOffenderCharge1.resultCode1?.code),
                    CourtEventChargeRequest(previousBookingOffenderCharge2.id, previousBookingOffenderCharge2.resultCode1?.code),
                  ),
                ),
              ),
            )
            .exchange().expectStatus().isCreated.expectBodyResponse()

        assertThat(courtAppearanceResponse.id).isGreaterThan(0)
        assertThat(courtAppearanceResponse.clonedCourtCases).isNotNull()

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Unknown Sentenced")
            assertThat(latestStatus).isTrue
          }
        }
        val sourceCourtCaseResponse: CourtCaseResponse =
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse<CourtCaseResponse>()

        // we requested it be added to this case but was added to a cloned case below
        assertThat(sourceCourtCaseResponse.offenderNo).isEqualTo(offenderNo)
        assertThat(sourceCourtCaseResponse.courtEvents).hasSize(1)

        val clonedCourtCaseResponse: CourtCaseResponse = webTestClient.get().uri(
          "/prisoners/$offenderNo/sentencing/court-cases/${
            courtAppearanceResponse.clonedCourtCases!!.findByCaseInfoNumberOrNull("TARGET")!!.id
          }",
        )
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectBodyResponse<CourtCaseResponse>()

        assertThat(clonedCourtCaseResponse.offenderNo).isEqualTo(offenderNo)
        assertThat(clonedCourtCaseResponse.courtEvents).hasSize(2)
        assertThat(clonedCourtCaseResponse.courtEvents[1].eventDateTime).isEqualTo(LocalDateTime.parse("2023-01-05T09:00:00"))
        assertThat(clonedCourtCaseResponse.courtEvents[1].courtEventCharges).hasSize(2)
      }

      @Test
      fun `will recalculate main offence`() {
        nomisDataBuilder.runInTransaction {
          val offenderCharges = offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases.flatMap { it.offenderCharges }

          assertThat(offenderCharges.filter { it.mostSeriousFlag }).hasSize(1)
          assertThat(offenderCharges.filter { it.mostSeriousFlag }.all { it.offence.id.offenceCode == HOUSE_DRAWN_VEHICLE_NOT_STOP.code }).isTrue()
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/$anotherPreviousCaseId/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(anotherPreviousCaseChargeId, ADJOURNMENT.code),
                ),
              ),
            ),
          )
          .exchange().expectStatus().isCreated

        nomisDataBuilder.runInTransaction {
          val offenderCharges = offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases.flatMap { it.offenderCharges }
          val courtEventCharges = offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases.flatMap { it.courtEvents }.flatMap { it.courtEventCharges }

          assertThat(offenderCharges.filter { it.mostSeriousFlag }).hasSize(1)
          assertThat(offenderCharges.first { it.mostSeriousFlag }.offence.id.offenceCode).isEqualTo(GENOCIDE.code)

          assertThat(courtEventCharges.filter { it.mostSeriousFlag }).hasSize(2)
          assertThat(courtEventCharges.filter { it.mostSeriousFlag }.all { it.id.offenderCharge.offence.id.offenceCode == GENOCIDE.code }).isTrue()
        }
      }

      @Test
      fun `will reject adding future court appearance until case is cloned`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(previousBookingOffenderCharge1.id, previousBookingOffenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(previousBookingOffenderCharge2.id, previousBookingOffenderCharge2.resultCode1?.code),
                ),
              ).copy(futureAppearance = true),
            ),
          )
          .exchange().expectStatus().isEqualTo(HttpStatus.FAILED_DEPENDENCY.value())
      }

      @Test
      fun `will not reject adding future court appearance until case is cloned if forces to clone true`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(previousBookingOffenderCharge1.id, previousBookingOffenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(previousBookingOffenderCharge2.id, previousBookingOffenderCharge2.resultCode1?.code),
                ),
              ).copy(futureAppearance = true, forceClone = true),
            ),
          )
          .exchange().expectStatus().isCreated

        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(4)
          assertThat(
            offenderBookingRepository.findByIdOrNull(latestBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNull()
        }
      }

      @Test
      fun `will not clone case even when court appearance is on old booking when forcePreventClone is true`() {
        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(previousBookingOffenderCharge1.id, previousBookingOffenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(previousBookingOffenderCharge2.id, previousBookingOffenderCharge2.resultCode1?.code),
                ),
              ).copy(forcePreventClone = true),
            ),
          )
          .exchange().expectStatus().isCreated

        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(1)
        }
      }

      @Test
      fun `will move all related cases to the latest booking for a target combined case`() {
        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(1)
          assertThat(offenderBookingRepository.findByIdOrNull(previousBookingId)!!.courtCases).hasSize(4)
          assertThat(
            offenderBookingRepository.findByIdOrNull(previousBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNotNull()
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(previousBookingOffenderCharge1.id, previousBookingOffenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(previousBookingOffenderCharge2.id, previousBookingOffenderCharge2.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange().expectStatus().isCreated

        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(4)
          assertThat(
            offenderBookingRepository.findByIdOrNull(latestBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNull()
        }
      }

      @Test
      fun `will move all related cases to the latest booking for a source combined case`() {
        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(1)
          assertThat(offenderBookingRepository.findByIdOrNull(previousBookingId)!!.courtCases).hasSize(4)
          assertThat(
            offenderBookingRepository.findByIdOrNull(previousBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNotNull()
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingSourceCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(previousBookingSourceCourtCaseOffenderCharge.id, previousBookingSourceCourtCaseOffenderCharge.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange().expectStatus().isCreated

        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(4)
          assertThat(
            offenderBookingRepository.findByIdOrNull(latestBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNull()
        }
      }

      @Test
      fun `will move just case to the latest booking when it has no relationships`() {
        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(1)
          assertThat(offenderBookingRepository.findByIdOrNull(previousBookingId)!!.courtCases).hasSize(4)
          assertThat(
            offenderBookingRepository.findByIdOrNull(previousBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNotNull()
        }

        webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingNotLinkedCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(previousBookingNotLinkedCourtCaseOffenderCharge.id, previousBookingNotLinkedCourtCaseOffenderCharge.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange().expectStatus().isCreated

        transaction {
          assertThat(offenderBookingRepository.findByIdOrNull(latestBookingId)!!.courtCases).hasSize(2)
          assertThat(
            offenderBookingRepository.findByIdOrNull(latestBookingId)!!.findByCaseInfoNumber("NOT_INVOLVED"),
          ).isNotNull()
        }
      }

      @Test
      fun `will track telemetry for the create`() {
        val courtAppearanceResponse: CreateCourtAppearanceResponse = webTestClient.post()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange().expectStatus().isCreated.expectBodyResponse()

        verify(telemetryClient).trackEvent(
          eq("court-appearance-created"),
          check {
            assertThat(it).containsEntry("courtCaseId", previousBookingCourtCase.id.toString())
            assertThat(it).containsEntry(
              "clonedCourtCaseId",
              courtAppearanceResponse.clonedCourtCases!!.findByCaseInfoNumberOrNull("TARGET")!!.id.toString(),
            )
            assertThat(it).containsEntry("courtCaseCloned", "true")
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "ABDRCT")
            assertThat(it).containsEntry("courtEventId", courtAppearanceResponse.id.toString())
          },
          isNull(),
        )
      }
    }

    @Nested
    inner class CreateCourtAppearanceOnLatestBookingSetChargeOutcomes {

      @Test
      fun `will use provided charge outcomes`() {
        val courtAppearanceResponse: CreateCourtAppearanceResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createCourtAppearanceRequest(
                  eventDateTime = LocalDateTime.of(2025, 1, 1, 10, 30),
                  courtEventCharges = mutableListOf(
                    CourtEventChargeRequest(offenderCharge1.id, resultCode1 = IMPRISONMENT.code),
                    CourtEventChargeRequest(offenderCharge2.id),
                  ),
                  courtId = "LEI",
                ),
              ),
            )
            .exchange().expectStatus().isCreated.expectBodyResponse()

        assertThat(courtAppearanceResponse.id).isGreaterThan(0)

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Non Custodial Punishment")
            assertThat(latestStatus).isTrue
          }
        }
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtEvents[1].eventDateTime").isEqualTo("2025-01-01T10:30:00")
          .jsonPath("courtEvents[1].courtEventCharges[0].resultCode1.code").isEqualTo(IMPRISONMENT.code)
          .jsonPath("courtEvents[1].courtEventCharges[1].resultCode1").doesNotExist()
          .jsonPath("courtId").isEqualTo("LEI")
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteAllOffenderLinkedTransactions()
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
      repository.deleteOffenderChargeByBooking(previousBookingId)
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/sentencing/court-cases/{caseId}/breach-court-appearances")
  inner class CreateBreachCourtAppearance {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var previousBookingCourtCase: CourtCase
    private var previousBookingId: Long = 0
    private lateinit var previousBookingOffenderCharge1: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          latestBookingId = booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(resultCode1 = BORSTAL_TRAINING.code, offenceCode = HOUSE_DRAWN_VEHICLE_NOT_STOP.code, plea = "G", mostSeriousFlag = true)
              courtEvent {
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtOrder {
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
            }
          }.bookingId
          previousBookingId = booking {
            previousBookingCourtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
              caseInfoNumber = "ORIGINAL1",
              caseSequence = 3,
              caseStatus = "I",
            ) {
              offenderCaseIdentifier(reference = "ORIGINAL1", type = "CASE/INFO#")
              previousBookingOffenderCharge1 =
                offenderCharge(offenceCode = "LG72004", plea = "NG", resultCode1 = "4506")
              courtEvent(eventDateTime = LocalDateTime.parse("2025-01-01T10:00"), outcomeReasonCode = "2006") {
                courtEventCharge(
                  resultCode1 = "4506",
                  offenderCharge = previousBookingOffenderCharge1,
                )
              }
            }
          }.bookingId
        }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/breach-court-appearances")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createBreachAppearanceRequest())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/breach-court-appearances")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createBreachAppearanceRequest())
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/breach-court-appearances")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createBreachAppearanceRequest())
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class CreateBreachCourtAppearanceOnLatestBooking {
      lateinit var courtAppearanceResponse: CreateCourtAppearanceResponse

      @BeforeEach
      fun setUp() {
        courtAppearanceResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/breach-court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
              createBreachAppearanceRequest().copy(
                courtAppearance = createCourtAppearanceRequest(
                  courtEventCharges = [CourtEventChargeRequest(offenderCharge1.id, offenderCharge1.resultCode1?.code)],
                ),
                caseIdentifiers = CaseIdentifierRequest(
                  [
                    CaseIdentifier(reference = "ORIGINAL1", createdDate = LocalDateTime.now()),
                    CaseIdentifier(reference = "BREACH1", createdDate = LocalDateTime.now()),
                  ],
                ),
              ),
            )
            .exchange().expectStatus().isCreated.expectBodyResponse()
      }

      @Test
      fun `can add a new court appearance to a case`() {
        assertThat(courtAppearanceResponse.id).isGreaterThan(0)
        assertThat(courtAppearanceResponse.clonedCourtCases).isNull()

        val courtAppearance: CourtEventResponse = webTestClient.get().uri("/prisoners/{offenderNo}/sentencing/court-appearances/{id}", offenderNo, courtAppearanceResponse.id)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(courtAppearance.caseId).isEqualTo(courtCase.id)
      }

      @Test
      fun `will update case identifiers`() {
        val courtCase: CourtCaseResponse = webTestClient.get().uri("/prisoners/{offenderNo}/sentencing/court-cases/{caseId}", offenderNo, courtCase.id)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(courtCase.caseInfoNumbers.map { it.reference }).containsExactlyInAnyOrder("ORIGINAL1", "BREACH1")
      }
    }

    @Nested
    inner class CreateBreachCourtAppearanceOnPreviousBooking {
      lateinit var courtAppearanceResponse: CreateCourtAppearanceResponse

      @BeforeEach
      fun setUp() {
        courtAppearanceResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/breach-court-appearances")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
              createBreachAppearanceRequest().copy(
                courtAppearance = createCourtAppearanceRequest(
                  courtEventCharges = [CourtEventChargeRequest(previousBookingOffenderCharge1.id, previousBookingOffenderCharge1.resultCode1?.code)],
                ),
                caseIdentifiers = CaseIdentifierRequest(
                  [
                    CaseIdentifier(reference = "ORIGINAL1", createdDate = LocalDateTime.now()),
                    CaseIdentifier(reference = "BREACH1", createdDate = LocalDateTime.now()),
                  ],
                ),
              ),
            )
            .exchange().expectStatus().isCreated.expectBodyResponse()
      }

      @Test
      fun `can add a new court appearance to a case`() {
        assertThat(courtAppearanceResponse.id).isGreaterThan(0)
        assertThat(courtAppearanceResponse.clonedCourtCases).isNotNull()

        val courtAppearance: CourtEventResponse = webTestClient.get().uri("/prisoners/{offenderNo}/sentencing/court-appearances/{id}", offenderNo, courtAppearanceResponse.id)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        // not added to original case
        assertThat(courtAppearance.caseId).isNotEqualTo(courtCase.id)
      }

      @Test
      fun `will update case identifiers on cloned case`() {
        val courtAppearance: CourtEventResponse = webTestClient.get().uri("/prisoners/{offenderNo}/sentencing/court-appearances/{id}", offenderNo, courtAppearanceResponse.id)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        val clonedCourtCase: CourtCaseResponse = webTestClient.get().uri("/prisoners/{offenderNo}/sentencing/court-cases/{caseId}", offenderNo, courtAppearance.caseId)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(clonedCourtCase.caseInfoNumbers.map { it.reference }).containsExactlyInAnyOrder("ORIGINAL1", "BREACH1")

        // source case is left untouched
        val sourceCourtCase: CourtCaseResponse = webTestClient.get().uri("/prisoners/{offenderNo}/sentencing/court-cases/{caseId}", offenderNo, previousBookingCourtCase.id)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(sourceCourtCase.caseInfoNumbers.map { it.reference }).containsExactlyInAnyOrder("ORIGINAL1")
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
      repository.deleteOffenderChargeByBooking(previousBookingId)
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/sentencing/court-cases/{id}/charges")
  inner class CreateOffenderCharge {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private var latestBookingId: Long = 0
    private var previousBookingId: Long = 0
    private lateinit var previousBookingCourtCase: CourtCase

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          latestBookingId = booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.parse("2023-01-05T09:00")) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            )
          }.bookingId
          previousBookingId = booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.parse("2022-01-01T09:00")) {
            previousBookingCourtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
              caseInfoNumber = "TARGET",
            )
          }.bookingId
        }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/charges")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/charges")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/charges")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.post().uri("/prisoners/AB765/sentencing/court-cases/${courtCase.id}/charges")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found")
      }

      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/1234/charges")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 1234 for $offenderNo not found")
      }
    }

    @Nested
    inner class CreateChargeSuccess {

      @Test
      fun `can add a new offender charge to a case`() {
        val chargeResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/charges")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createOffenderChargeRequest(resultCode1 = "1081"),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(OffenderChargeIdResponse::class.java)
            .returnResult().responseBody!!

        assertThat(chargeResponse.offenderChargeId).isGreaterThan(0)
        assertThat(chargeResponse.clonedCourtCases).isNull()

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
// the new offender charges
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Detention and Training Order")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Active")

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Detention Training Order")
            assertThat(latestStatus).isTrue
          }
        }
      }

      @Test
      fun `will track telemetry for the create`() {
        val createResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/charges")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createOffenderChargeRequest(),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(OffenderChargeIdResponse::class.java)
            .returnResult().responseBody!!

        verify(telemetryClient).trackEvent(
          eq("offender-charge-created"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("offenderChargeId", createResponse.offenderChargeId.toString())
          },
          isNull(),
        )
      }

      @Test
      fun `will clone case to latest booking when adding charge to previous booking with breach set true`() {
        val chargeResponse: OffenderChargeIdResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/charges")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createOffenderChargeRequest(isBreach = true))
            .exchange()
            .expectStatus().isCreated.expectBodyResponse()

        assertThat(chargeResponse.offenderChargeId).isGreaterThan(0)
        assertThat(chargeResponse.clonedCourtCases).isNotNull()

        val sourceCourtCaseResponse: CourtCaseResponse =
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(sourceCourtCaseResponse.offenderCharges).isEmpty()

        val clonedCaseId = chargeResponse.clonedCourtCases!!.findByCaseInfoNumberOrNull("TARGET")!!.id
        val clonedCourtCaseResponse: CourtCaseResponse =
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/$clonedCaseId")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(clonedCourtCaseResponse.offenderCharges).hasSize(1)
      }

      @Test
      fun `will not clone case when adding charge to previous booking with breach set false`() {
        val chargeResponse =
          webTestClient.post().uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}/charges")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createOffenderChargeRequest(isBreach = false))
            .exchange()
            .expectStatus().isCreated.expectBody(OffenderChargeIdResponse::class.java)
            .returnResult().responseBody!!

        assertThat(chargeResponse.clonedCourtCases).isNull()

        val sourceCourtCaseResponse: CourtCaseResponse =
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${previousBookingCourtCase.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectBodyResponse()

        assertThat(sourceCourtCaseResponse.offenderCharges).hasSize(1)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
      repository.deleteOffenderChargeByBooking(previousBookingId)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentencing/court-cases/{id}/court-appearances/charges/{id}")
  inner class UpdateCourtCharge {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtEvent: CourtEvent
    private lateinit var earlierCourtEvent: CourtEvent
    private lateinit var futureCourtEvent: CourtEvent
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge
    private lateinit var offenderCharge4: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(resultCode1 = "1004", offenceCode = "RR84005B", plea = "G")
              offenderCharge2 = offenderCharge(resultCode1 = "1067", offenceCode = "RR84700")
              offenderCharge3 = offenderCharge(resultCode1 = "1067", offenceCode = "RR84009")
              offenderCharge4 = offenderCharge(resultCode1 = "1004", offenceCode = "RR84009")
              courtEvent = courtEvent(eventDateTime = LocalDateTime.of(2023, 1, 1, 10, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  resultCode1 = "1002",
                  offenceDate = offenderCharge1.offenceDate,
                  plea = "NG",
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                  resultCode1 = "1067",
                )
                courtEventCharge(
                  offenderCharge = offenderCharge3,
                  resultCode1 = "1067",
                )
              }
              earlierCourtEvent = courtEvent(eventDateTime = LocalDateTime.of(2022, 1, 1, 10, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                )
                courtEventCharge(
                  offenderCharge = offenderCharge4,
                )
              }
              futureCourtEvent = courtEvent(eventDateTime = LocalDateTime.now().plusDays(7)) {
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  resultCode1 = null,
                )
              }
            }
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.put()
          .uri("/prisoners/AB765/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found")
      }

      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/1234/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 1234 for $offenderNo not found")
      }
    }

    @Nested
    inner class UpdateCourtChargeSuccess {

      @Test
      fun `can update the court event charge and offender charge outcome for the latest court event charge with an outcome`() {
// confirming that an initial court order does not exist
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtOrders[0].id").doesNotExist()

        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(resultCode1 = "2060", propertyValue = BigDecimal("123.45")),
            ),
          )
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
// offence is not updated
          .jsonPath("offence.offenceCode").isEqualTo("RR84005B")
          .jsonPath("resultCode1.description").isEqualTo("Replaced With Another Offence")
          .jsonPath("resultCode1.code").isEqualTo("2060")
          .jsonPath("offenceDate").isEqualTo("2023-01-01")
          .jsonPath("offenceEndDate").isEqualTo("2023-01-02")
          .jsonPath("propertyValue").isEqualTo(123.45)

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEventCharges[0].resultCode1.code").isEqualTo("2060")
          .jsonPath("courtEventCharges[0].resultCode1.description").isEqualTo("Replaced With Another Offence")
          .jsonPath("courtEventCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEventCharges[0].offenceDate").isEqualTo("2023-01-01")
          .jsonPath("courtEventCharges[0].offenceEndDate").isEqualTo("2023-01-02")
          .jsonPath("courtEventCharges[0].propertyValue").isEqualTo(123.45)
          // confirm other CEC is not updated
          .jsonPath("courtEventCharges[1].resultCode1.code").isEqualTo("1067")
          .jsonPath("courtEventCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEventCharges[0].offenceDate").isEqualTo("2023-01-01")
          .jsonPath("courtEventCharges[0].offenceEndDate").isEqualTo("2023-01-02")
          .jsonPath("courtOrders[0].id").doesNotExist()

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Non Custodial Punishment")
            assertThat(latestStatus).isTrue
          }
        }
      }

      @Test
      fun `can update the court event charge and offender charge, excluding an outcome update on an earlier appearance`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${earlierCourtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(
                resultCode1 = "1101",
                offenceDate = LocalDate.parse("2024-03-01"),
                offenceEndDate = LocalDate.parse("2024-03-02"),
                propertyValue = BigDecimal("123.45"),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

// the result code for an earlier appearance should not be updated on the offender charge. Only the latest CEC result code is updated on the underlying charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RR84005B")
          // shouldn't be updated as not the latest court event charge
          .jsonPath("resultCode1.code").isEqualTo("1004")
          .jsonPath("resultCode1.description").isEqualTo("Restriction Order")
          // dates on the offender charge are updated
          .jsonPath("offenceDate").isEqualTo("2024-03-01")
          .jsonPath("offenceEndDate").isEqualTo("2024-03-02")
          .jsonPath("propertyValue").isEqualTo(123.45)

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${earlierCourtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEventCharges[0].resultCode1.code").isEqualTo("1101")
          .jsonPath("courtEventCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEventCharges[0].offenceDate").isEqualTo("2024-03-01")
          .jsonPath("courtEventCharges[0].offenceEndDate").isEqualTo("2024-03-02")
          .jsonPath("courtEventCharges[0].propertyValue").isEqualTo(123.45)
          .jsonPath("courtOrders[0].id").exists()
      }

      @Test
      fun `can update the court event charge and offender charge for a court event charge on a future appearance, a null outcome is not updated on the offender charge`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${futureCourtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(
                resultCode1 = null,
                offenceDate = LocalDate.parse("2024-03-01"),
                offenceEndDate = LocalDate.parse("2024-03-05"),
                futureAppearance = true,
                propertyValue = BigDecimal("123.45"),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

// the result code for a future appearance should not be updated on the offender charge. Only the latest CEC result code (or future appearance with a charge outcome) is updated on the underlying charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offence.offenceCode").isEqualTo("RR84005B")
          // not updated
          .jsonPath("resultCode1.code").isEqualTo("1004")
          .jsonPath("resultCode1.description").isEqualTo("Restriction Order")
          // updated
          .jsonPath("offenceDate").isEqualTo("2024-03-01")
          .jsonPath("offenceEndDate").isEqualTo("2024-03-05")
          .jsonPath("propertyValue").isEqualTo(123.45)

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${futureCourtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEventCharges[0].resultCode1.code").doesNotExist()
          .jsonPath("courtEventCharges[0].offenceDate").isEqualTo("2024-03-01")
          .jsonPath("courtEventCharges[0].offenceEndDate").isEqualTo("2024-03-05")
          .jsonPath("courtEventCharges[0].propertyValue").isEqualTo(123.45)
          .jsonPath("courtOrders[0].id").doesNotExist()
      }

      @Test
      fun `can update the court event charge and offender charge, when later court appearances exist but do not include the same charge`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${earlierCourtEvent.id}/charges/${offenderCharge4.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(
                resultCode1 = "1019",
                offenceDate = LocalDate.parse("2024-03-01"),
                offenceEndDate = LocalDate.parse("2024-03-02"),
                propertyValue = BigDecimal("123.45"),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        // This is the latest CEC even though later appearances exist so result code is updated on the underlying charge
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/offender-charges/${offenderCharge4.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("resultCode1.code").isEqualTo("1019")
          .jsonPath("offenceDate").isEqualTo("2024-03-01")
          .jsonPath("offenceEndDate").isEqualTo("2024-03-02")
          .jsonPath("propertyValue").isEqualTo(123.45)
      }

      @Test
      fun `will track telemetry for the update`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-charge-updated"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("futureAppearance", "false")
            assertThat(it).containsEntry("offenderChargeId", offenderCharge1.id.toString())
          },
          isNull(),
        )
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentencing/court-cases/{id}/court-appearances/{id}")
  inner class UpdateCourtAppearance {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var sourceLinkedCourtCase: CourtCase
    private lateinit var targetLinkedCourtCase: CourtCase
    private lateinit var courtCaseBeingUpdatedWithChargeUpdate: CourtCase
    private lateinit var courtEvent: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private lateinit var targetCaseEvent: CourtEvent
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge
    private lateinit var offenderCharge4: OffenderCharge
    private lateinit var offenderChargeAdjourned: OffenderCharge
    private lateinit var offenderChargeInLinkedCase: OffenderCharge
    private lateinit var linkedOffenderCharge: OffenderCharge
    private lateinit var order: CourtOrder
    private lateinit var courtEventAdjourned: CourtEvent

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(resultCode1 = "1002", offenceCode = "RT88074", plea = "G")
              offenderCharge2 = offenderCharge(resultCode1 = "1067", offenceCode = "RR84700")
              offenderCharge3 = offenderCharge(resultCode1 = "1067", offenceCode = "RR84009")
              offenderCharge4 = offenderCharge(resultCode1 = "1067", offenceCode = "LO72002", propertyValue = BigDecimal("123.45"))
              courtEvent = courtEvent(eventDateTime = LocalDateTime.of(2023, 1, 1, 10, 30), court = "COURT1") {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                )
                courtEventCharge(
                  offenderCharge = offenderCharge3,
                )
                courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
              courtEvent2 = courtEvent(eventDateTime = LocalDateTime.of(2023, 2, 1, 14, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                )
                order = courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
            }

            courtCaseBeingUpdatedWithChargeUpdate = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
              caseSequence = 10,
            ) {
              // charge is still adjourned at point data is read
              offenderChargeAdjourned = offenderCharge(resultCode1 = COMMITTED_CROWN_COURT_SENTENCING.code, offenceCode = "RT88074")
              courtEventAdjourned = courtEvent(outcomeReasonCode = COMMITTED_CROWN_COURT_SENTENCING.code) {
                courtEventCharge(
                  offenderCharge = offenderChargeAdjourned,
                  resultCode1 = COMMITTED_CROWN_COURT_SENTENCING.code,
                )
                // in this scenario court order just been created by charge update on another thread
                courtOrder {
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
            }

            sourceLinkedCourtCase =
              courtCase(
                reportingStaff = staff,
                caseSequence = 3,
                caseStatus = "I",
                statusUpdateReason = "LINKED",
                caseInfoNumber = "LINKED-SOURCE",
              ) {
                linkedOffenderCharge = offenderCharge(offenceCode = "RT88074", resultCode1 = COMMITTED_CROWN_COURT_SENTENCING.code)
                courtEvent {
                  courtEventCharge(
                    offenderCharge = linkedOffenderCharge,
                    plea = "NG",
                  )
                }
              }

            targetLinkedCourtCase = courtCase(
              reportingStaff = staff,
              caseSequence = 2,
              caseInfoNumber = "LINKED-TARGET",
            ) {
              offenderChargeInLinkedCase = offenderCharge(offenceCode = "RR84700")
              targetCaseEvent = courtEvent {
                courtEventCharge(
                  offenderCharge = offenderChargeInLinkedCase,
                  plea = "NG",
                )
              }
            }
            linkCases(sourceCourtCase = sourceLinkedCourtCase, targetCourtCase = targetLinkedCourtCase, targetCourtEvent = targetCaseEvent)
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when offender does not exist`() {
        webTestClient.put()
          .uri("/prisoners/AB765/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner AB765 not found")
      }

      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.put().uri("/prisoners/$offenderNo/sentencing/court-cases/1234/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 1234 for $offenderNo not found")
      }

      @Test
      internal fun `404 when court appearance does not exist`() {
        webTestClient.put().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/1234")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court appearance 1234 for $offenderNo not found")
      }
    }

    @Nested
    inner class UpdateCourtAppearanceSuccess {

      @Test
      fun `can update a court appearance`() {
        val courtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                eventDateTime = LocalDateTime.of(2023, 1, 20, 14, 0),
                courtId = "LEEDYC",
                courtEventType = "19",
                outcomeReasonCode = "4506",
                nextEventDateTime = LocalDateTime.of(2023, 2, 20, 9, 0),
                nextCourtId = "LEICYC",
                comment = "A".repeat(230),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBody(UpdateCourtAppearanceResponse::class.java)
          .returnResult().responseBody!!

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("caseSequence").isEqualTo(1)
          .jsonPath("courtEvents[0].eventDateTime").isEqualTo("2023-01-20T14:00:00")
          .jsonPath("courtEvents[0].courtEventType.description").isEqualTo("Court Appearance - Police Product Order")
          .jsonPath("courtEvents[0].eventStatus.description").isEqualTo("Scheduled (Approved)")
          .jsonPath("courtEvents[0].directionCode.code").isEqualTo("OUT")
          .jsonPath("courtEvents[0].courtId").isEqualTo("LEEDYC")
          .jsonPath("courtEvents[0].commentText").isEqualTo("${"A".repeat(200)}... see DPS for full text")
          .jsonPath("courtEvents[0].outcomeReasonCode.code").isEqualTo("4506")

// no new offender charges created
        assertThat(courtAppearanceResponse.createdCourtEventChargesIds.size).isEqualTo(0)

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Unknown Sentenced")
            assertThat(latestStatus).isTrue
          }
        }
      }

      @Test
      fun `can update the next event request flag on a court appearance`() {
        fun updateWithFlag(flag: Boolean?) = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(createCourtAppearanceRequest(nextEventRequestFlag = flag)))
          .exchange()
          .expectStatus().isOk

        fun flag() = nomisDataBuilder.runInTransaction {
          courtEventRepository.findByIdOrNull(courtEvent.id)!!.nextEventRequestFlag
        }

        updateWithFlag(false)
        assertThat(flag()).isFalse

        updateWithFlag(true)
        assertThat(flag()).isTrue

        // not supplied - left unchanged
        updateWithFlag(null)
        assertThat(flag()).isTrue
      }

      @Test
      fun `can delete existing court event charges and offender charges`() {
// updating 1 out of 3 court event charges. Two are removed as court event charges, 1 offender charge is also removed as it is no longer referenced
// by any court appearance in this case

        val courtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, resultCode1 = offenderCharge1.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBody(UpdateCourtAppearanceResponse::class.java)
          .returnResult().responseBody!!

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents[0].courtEventCharges.size()").isEqualTo(1)
          .jsonPath("courtEvents[1].courtEventCharges.size()").isEqualTo(2)

        assertThat(courtAppearanceResponse.deletedOffenderChargesIds.size).isEqualTo(1)
// no longer referenced by any court appearance in this case
        assertThat(courtAppearanceResponse.deletedOffenderChargesIds[0].offenderChargeId).isEqualTo(offenderCharge3.id)
      }

      @Test
      fun `can add new court event charges for existing offender charges`() {
// request object includes 3 offender charges that are already associated with the court case and 1 to be associated

        val courtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, resultCode1 = offenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge2.id, resultCode1 = offenderCharge2.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge3.id, resultCode1 = offenderCharge3.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge4.id, resultCode1 = offenderCharge4.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBody(UpdateCourtAppearanceResponse::class.java)
          .returnResult().responseBody!!

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents[0].courtEventCharges.size()").isEqualTo(4)
          .jsonPath("courtEvents[0].courtOrders[0].courtDate").isEqualTo("2023-01-05")
          // the new court event charge copies the dates and property value from the offender charge
          .jsonPath("courtEvents[0].courtEventCharges[?(@.offenderCharge.id == ${offenderCharge4.id})].offenceDate").isEqualTo("2023-01-01")
          .jsonPath("courtEvents[0].courtEventCharges[?(@.offenderCharge.id == ${offenderCharge4.id})].offenceEndDate").isEqualTo("2023-01-05")
          .jsonPath("courtEvents[0].courtEventCharges[?(@.offenderCharge.id == ${offenderCharge4.id})].propertyValue").isEqualTo(123.45)

        assertThat(courtAppearanceResponse.deletedOffenderChargesIds.size).isEqualTo(0)
      }

      @Test
      fun `will track telemetry for the update`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, resultCode1 = offenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge2.id, resultCode1 = offenderCharge2.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge3.id, resultCode1 = offenderCharge3.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge4.id, resultCode1 = offenderCharge4.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-appearance-updated"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "ABDRCT")
            assertThat(it).containsEntry("courtEventId", courtEvent.id.toString())
          },
          isNull(),
        )
// this is an update on an appearance with an existing order, it should update the order date if different
        verify(telemetryClient).trackEvent(
          eq("court-order-updated"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "ABDRCT")
// assertThat(it).containsEntry("orderId", order.id.toString())
            assertThat(it).containsEntry("orderDate", "2023-01-05")
          },
          isNull(),
        )
      }

      @Test
      fun `updating the latest appearance court will update the court associated with the case`() {
        // update the latest appearance which should change the court on the case

        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtId = "LEEDYC",
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBody(UpdateCourtAppearanceResponse::class.java)
          .returnResult().responseBody!!

        // check the case again
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("courtId").isEqualTo("LEEDYC")
          // should nott have updated the statusUpdateReason as not a status change
          .jsonPath("statusUpdateReason").isEqualTo("a reason")
      }

      @Test
      fun `the provided court event charge outcomes for any new or existing associations will be persisted`() {
// request object includes 3 offender charges that are already associated with the court case and 1 to be associated

        val courtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, "4560"),
                  CourtEventChargeRequest(offenderCharge2.id, "1002"),
                  CourtEventChargeRequest(offenderCharge3.id, "4560"),
                  CourtEventChargeRequest(offenderCharge4.id, "4560"),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBody(UpdateCourtAppearanceResponse::class.java)
          .returnResult().responseBody!!

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents[0].courtEventCharges.size()").isEqualTo(4)
          .jsonPath("courtEvents[0].courtEventCharges[0].resultCode1.code").isEqualTo("4560")
          .jsonPath("courtEvents[0].courtEventCharges[1].resultCode1.code").isEqualTo("1002")
          .jsonPath("courtEvents[0].courtEventCharges[2].resultCode1.code").isEqualTo("4560")
          .jsonPath("courtEvents[0].courtEventCharges[3].resultCode1.code").isEqualTo("4560")
          .jsonPath("courtEvents[0].courtOrders[0].courtDate").isEqualTo("2023-01-05")

        assertThat(courtAppearanceResponse.deletedOffenderChargesIds.size).isEqualTo(0)
      }

      @Test
      fun `will delete court order when no longer required`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCaseBeingUpdatedWithChargeUpdate.id}/court-appearances/${courtEventAdjourned.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                outcomeReasonCode = "1004",
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderChargeAdjourned.id, resultCode1 = offenderChargeAdjourned.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-order-deleted"),
          any(),
          isNull(),
        )
      }

      @Test
      fun `will not update delete court order when updated charges require it`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCaseBeingUpdatedWithChargeUpdate.id}/court-appearances/${courtEventAdjourned.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                outcomeReasonCode = "1004",
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderChargeAdjourned.id, resultCode1 = "1004"),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-order-updated"),
          any(),
          isNull(),
        )
      }

      @Test
      fun `can remove charge that was sourced from linked case`() {
        with(
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-appearances/${targetCaseEvent.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse<CourtEventResponse>(),
        ) {
          assertThat(this.courtEventCharges).hasSize(2)
        }

        val courtAppearanceUpdateResponse: UpdateCourtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${targetLinkedCourtCase.id}/court-appearances/${targetCaseEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            createCourtAppearanceRequest(
              outcomeReasonCode = "1004",
              courtEventCharges = mutableListOf(
                CourtEventChargeRequest(offenderChargeInLinkedCase.id, resultCode1 = "1004"),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBodyResponse()

        // no offender charges deleted since they will still be linked by other cases
        assertThat(courtAppearanceUpdateResponse.deletedOffenderChargesIds).isEmpty()

        with(
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-appearances/${targetCaseEvent.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse<CourtEventResponse>(),
        ) {
          assertThat(this.courtEventCharges).hasSize(1)
        }
      }

      @Test
      fun `can remove charge that was sourced from linked case that is no longer linked`() {
        // unlink case - but charge is still on both cases
        nomisDataBuilder.runInTransaction {
          courtCaseRepository.findByIdOrNull(sourceLinkedCourtCase.id)!!.run {
            targetCombinedCase = null
          }
        }

        with(
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-appearances/${targetCaseEvent.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse<CourtEventResponse>(),
        ) {
          assertThat(this.courtEventCharges).hasSize(2)
        }

        val courtAppearanceUpdateResponse: UpdateCourtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${targetLinkedCourtCase.id}/court-appearances/${targetCaseEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            createCourtAppearanceRequest(
              outcomeReasonCode = "1004",
              courtEventCharges = mutableListOf(
                CourtEventChargeRequest(offenderChargeInLinkedCase.id, resultCode1 = "1004"),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBodyResponse()

        // no offender charges deleted since they will still be linked by other cases
        assertThat(courtAppearanceUpdateResponse.deletedOffenderChargesIds).isEmpty()

        with(
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-appearances/${targetCaseEvent.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse<CourtEventResponse>(),
        ) {
          assertThat(this.courtEventCharges).hasSize(1)
        }
      }

      @Test
      fun `can remove charge that was not source from linked case`() {
        with(
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-appearances/${targetCaseEvent.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse<CourtEventResponse>(),
        ) {
          assertThat(this.courtEventCharges).hasSize(2)
        }

        val courtAppearanceUpdateResponse: UpdateCourtAppearanceResponse = webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${targetLinkedCourtCase.id}/court-appearances/${targetCaseEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            createCourtAppearanceRequest(
              outcomeReasonCode = "1004",
              courtEventCharges = mutableListOf(
                CourtEventChargeRequest(linkedOffenderCharge.id, resultCode1 = "1004"),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk.expectBodyResponse()

        assertThat(courtAppearanceUpdateResponse.deletedOffenderChargesIds).hasSize(1)

        with(
          webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-appearances/${targetCaseEvent.id}")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .exchange()
            .expectStatus().isOk
            .expectBodyResponse<CourtEventResponse>(),
        ) {
          assertThat(this.courtEventCharges).hasSize(1)
        }
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteAllOffenderLinkedTransactions()
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @Nested
  @DisplayName("DELETE /prisoners/{offenderNo}/sentencing/court-cases/{id}/court-appearances/{id}")
  inner class DeleteCourtAppearance {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtEvent: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(resultCode1 = "1002", offenceCode = "RT88074", plea = "G")
              offenderCharge2 = offenderCharge(resultCode1 = "4560", offenceCode = "RT88074", plea = "G")
              courtEvent = courtEvent(eventDateTime = LocalDateTime.of(2023, 1, 1, 10, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                  plea = "NG",
                )
                courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
              courtEvent2 = courtEvent(eventDateTime = LocalDateTime.of(2023, 2, 1, 10, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
            }
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {

      @Test
      internal fun `will log event when court appearance does not exist`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/1234")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-appearance-delete-not-found"),
          check {
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("eventId", "1234")
          },
          isNull(),
        )
      }
    }

    @Nested
    inner class DeleteCourtAppearanceSuccess {

      @Test
      fun `can delete a court appearance`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents.size()").isEqualTo(1)
          .jsonPath("courtEvents[0].id").isEqualTo(courtEvent2.id)

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Unknown Sentenced")
            assertThat(latestStatus).isTrue
          }
        }
      }

      @Test
      fun `offender charges are refreshed from the latest remaining court event charge`() {
        // the earlier appearance differs from the offender charge (which reflects the latest appearance being deleted)
        nomisDataBuilder.runInTransaction {
          val earlierCharge = courtEventRepository.findByIdOrNull(courtEvent.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
          earlierCharge.resultCode1 = earlierCharge.id.courtEvent.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge2.id }
            .id.offenderCharge.resultCode1
          earlierCharge.offenceDate = LocalDate.of(2022, 12, 1)
          earlierCharge.offenceEndDate = LocalDate.of(2022, 12, 5)
          earlierCharge.propertyValue = BigDecimal("500.00")
          with(earlierCharge.id.offenderCharge) {
            offenceDate = LocalDate.of(2023, 1, 10)
            offenceEndDate = LocalDate.of(2023, 1, 15)
            propertyValue = BigDecimal("100.00")
            chargeStatus = null
          }
        }

        deleteAppearance(courtEvent2.id)

        nomisDataBuilder.runInTransaction {
          val earlierCharge = courtEventRepository.findByIdOrNull(courtEvent.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
          val updatedCharge = courtCaseRepository.findByIdOrNull(courtCase.id)!!
            .offenderCharges.first { it.id == offenderCharge1.id }
          assertThat(earlierCharge.resultCode1?.code).isEqualTo("4560")
          with(updatedCharge) {
            assertThat(resultCode1?.code).isEqualTo("4560")
            assertThat(resultCode1Indicator).isEqualTo(earlierCharge.resultCode1?.dispositionCode)
            assertThat(chargeStatus?.code).isEqualTo(earlierCharge.resultCode1?.chargeStatus)
            assertThat(offenceDate).isEqualTo(LocalDate.of(2022, 12, 1))
            assertThat(offenceEndDate).isEqualTo(LocalDate.of(2022, 12, 5))
            assertThat(propertyValue).isEqualByComparingTo(BigDecimal("500.00"))
          }
        }
      }

      @Test
      fun `offender charge fields are refreshed and outcome removed when the remaining court event charge has no outcome`() {
        nomisDataBuilder.runInTransaction {
          val earlierCharge = courtEventRepository.findByIdOrNull(courtEvent.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
          earlierCharge.resultCode1 = null
          earlierCharge.offenceDate = LocalDate.of(2022, 12, 1)
          earlierCharge.offenceEndDate = LocalDate.of(2022, 12, 5)
          earlierCharge.propertyValue = BigDecimal("500.00")
        }

        deleteAppearance(courtEvent2.id)

        nomisDataBuilder.runInTransaction {
          val updatedCharge = courtCaseRepository.findByIdOrNull(courtCase.id)!!
            .offenderCharges.first { it.id == offenderCharge1.id }
          with(updatedCharge) {
            assertThat(resultCode1).isNull()
            assertThat(resultCode1Indicator).isNull()
            assertThat(chargeStatus).isNull()
            assertThat(offenceDate).isEqualTo(LocalDate.of(2022, 12, 1))
            assertThat(offenceEndDate).isEqualTo(LocalDate.of(2022, 12, 5))
            assertThat(propertyValue).isEqualByComparingTo(BigDecimal("500.00"))
          }
        }
      }

      @Test
      fun `offender charge uses the latest court event charge with an outcome in preference to a later one without`() {
        val latestEventId = createLatestAppearanceWithoutOutcome()
        nomisDataBuilder.runInTransaction {
          val withOutcome = courtEventRepository.findByIdOrNull(courtEvent.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
          withOutcome.offenceDate = LocalDate.of(2022, 12, 1)
          withOutcome.resultCode1 = withOutcome.id.courtEvent.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge2.id }
            .id.offenderCharge.resultCode1
          val laterWithoutOutcome = courtEventRepository.findByIdOrNull(courtEvent2.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
          laterWithoutOutcome.resultCode1 = null
          laterWithoutOutcome.offenceDate = LocalDate.of(2022, 12, 9)
        }

        deleteAppearance(latestEventId)

        nomisDataBuilder.runInTransaction {
          with(courtCaseRepository.findByIdOrNull(courtCase.id)!!.offenderCharges.first { it.id == offenderCharge1.id }) {
            assertThat(resultCode1?.code).isEqualTo("4560")
            assertThat(offenceDate).isEqualTo(LocalDate.of(2022, 12, 1))
          }
        }
      }

      @Test
      fun `offender charge uses the latest court event charge when none of the remaining ones have an outcome`() {
        val latestEventId = createLatestAppearanceWithoutOutcome()
        nomisDataBuilder.runInTransaction {
          courtEventRepository.findByIdOrNull(courtEvent.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
            .apply {
              resultCode1 = null
              offenceDate = LocalDate.of(2022, 12, 1)
            }
          courtEventRepository.findByIdOrNull(courtEvent2.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge1.id }
            .apply {
              resultCode1 = null
              offenceDate = LocalDate.of(2022, 12, 9)
            }
        }

        deleteAppearance(latestEventId)

        nomisDataBuilder.runInTransaction {
          with(courtCaseRepository.findByIdOrNull(courtCase.id)!!.offenderCharges.first { it.id == offenderCharge1.id }) {
            assertThat(resultCode1).isNull()
            assertThat(chargeStatus).isNull()
            assertThat(offenceDate).isEqualTo(LocalDate.of(2022, 12, 9))
          }
        }
      }

      private fun createLatestAppearanceWithoutOutcome(): Long = nomisDataBuilder.runInTransaction {
        val existing = courtEventRepository.findByIdOrNull(courtEvent2.id)!!
        val latest = courtEventRepository.saveAndFlush(
          CourtEvent(
            offenderBooking = existing.offenderBooking,
            courtCase = existing.courtCase,
            eventDate = LocalDate.of(2023, 3, 1),
            startTime = LocalDateTime.of(2023, 3, 1, 10, 30),
            courtEventType = existing.courtEventType,
            eventStatus = existing.eventStatus,
            court = existing.court,
            directionCode = existing.directionCode,
          ),
        )
        latest.courtEventCharges.add(
          CourtEventCharge(
            id = CourtEventChargeId(courtEvent = latest, offenderCharge = existing.courtEventCharges.first().id.offenderCharge),
            offenceDate = LocalDate.of(2022, 12, 20),
          ),
        )
        courtEventRepository.saveAndFlush(latest).id
      }

      private fun deleteAppearance(eventId: Long) {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/$eventId")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }

      @Test
      fun `will track telemetry for the delete`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-appearance-deleted"),
          check {
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("eventId", courtEvent.id.toString())
            assertThat(it).containsEntry("caseId", courtEvent.courtCase?.id.toString())
            assertThat(it).containsEntry("deletedOffenderCharges", "[${offenderCharge2.id}]")
          },
          isNull(),
        )
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @Nested
  @DisplayName("DELETE /prisoners/{offenderNo}/sentencing/court-cases/{id}")
  inner class DeleteCourtCase {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtEvent: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private lateinit var sentence: OffenderSentence
    private lateinit var order: CourtOrder
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var reorderSentenceId: OffenderReorderSentenceId

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(resultCode1 = "1002", offenceCode = "RT88074", plea = "G")
              courtEvent = courtEvent(eventDateTime = LocalDateTime.of(2023, 1, 1, 10, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
              courtEvent2 = courtEvent(eventDateTime = LocalDateTime.of(2023, 2, 1, 10, 30)) {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                  plea = "NG",
                )
                order = courtOrder {
                  sentencePurpose(purposeCode = "REPAIR")
                  sentencePurpose(purposeCode = "PUNISH")
                }
              }
              sentence = sentence(courtOrder = order, statusUpdateStaff = staff) {
                offenderSentenceCharge(offenderCharge = offenderCharge1)
                term {}
                term(days = 35)
                offenderSentenceStatus(statusUpdateStaff = staff) {}
                reorderSentenceId = reorderSentence()
              }
              offenderCaseStatus(statusUpdateStaff = staff)
            }
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {

      @Test
      internal fun `will log event when court case does not exist`() {
        webTestClient.delete().uri("/prisoners/$offenderNo/sentencing/court-cases/333")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-case-delete-not-found"),
          check {
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("caseId", "333")
          },
          isNull(),
        )
      }
    }

    @Nested
    inner class DeleteCourtCaseSuccess {

      @Test
      fun `can delete a court case`() {
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound

        assertThat(offenderReorderSentenceRepository.existsById(reorderSentenceId)).isFalse

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Disposal Not Known")
            assertThat(latestStatus).isTrue
          }
        }
      }

      @Test
      fun `will track telemetry for the delete`() {
        webTestClient.delete()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-case-deleted"),
          check {
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("caseId", courtEvent.courtCase?.id.toString())
          },
          isNull(),
        )
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/court-appearances/{id}")
  @Nested
  inner class GetCourtAppearance {
    private lateinit var courtAppearance: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private val aDateString = "2023-01-01"
    private val aDateTimeString = "2023-01-01T10:30:00"
    private val aLaterDateString = "2023-01-05"
    private val aLaterDateTimeString = "2023-01-05T10:30:00"

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase(reportingStaff = staff) {
                offenderCharge1 = offenderCharge(
                  offenceCode = "RT88074",
                  plea = "G",
                  propertyValue = BigDecimal.valueOf(8.3),
                  totalPropertyValue = BigDecimal.valueOf(11),
                )
                val offenderCharge2 =
                  offenderCharge()
                courtAppearance = courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                    propertyValue = BigDecimal.valueOf(3.2),
                    totalPropertyValue = BigDecimal.valueOf(10),
                  )
                  courtEventCharge(
                    offenderCharge = offenderCharge2,
                  )
                }
              }
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtAppearance.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtAppearance.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtAppearance.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtAppearance.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if court case not found`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/1155")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court appearance 1155 for ${prisonerAtMoorland.nomsId} not found")
      }

      @Test
      fun `will return 404 if offender not found`() {
        webTestClient.get().uri("/prisoners/XXXX/sentencing/court-appearances/${courtAppearance.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner XXXX not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the court appearance`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${courtAppearance.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("id").value<Int> { assertThat(it).isGreaterThan(0) }
          .jsonPath("caseId").value<Int> { assertThat(it).isGreaterThan(0) }
          .jsonPath("offenderNo").isEqualTo(prisonerAtMoorland.nomsId)
          .jsonPath("eventDateTime").isEqualTo(aDateTimeString)
          .jsonPath("courtEventType.description").isEqualTo("Trial")
          .jsonPath("eventStatus.description").isEqualTo("Scheduled (Approved)")
          .jsonPath("directionCode.code").isEqualTo("OUT")
          .jsonPath("judgeName").isEqualTo("Mike")
          .jsonPath("courtId").isEqualTo("COURT1")
          .jsonPath("outcomeReasonCode.code").isEqualTo("3514")
          .jsonPath("commentText").isEqualTo("Court event comment")
          .jsonPath("orderRequestedFlag").isEqualTo(false)
          .jsonPath("holdFlag").isEqualTo(false)
          .jsonPath("isClone").isEqualTo(false)
          .jsonPath("nextEventRequestFlag").isEqualTo(true)
          .jsonPath("nextEventDateTime").isEqualTo(aLaterDateTimeString)
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("createdByUsername").isNotEmpty
          .jsonPath("courtEventCharges[0].eventId").exists()
          .jsonPath("courtEventCharges[0].offenderCharge.id").isEqualTo(offenderCharge1.id)
          .jsonPath("courtEventCharges[0].offencesCount").doesNotExist()
          .jsonPath("courtEventCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("courtEventCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("courtEventCharges[0].plea.description").isEqualTo("Not Guilty")
          .jsonPath("courtEventCharges[0].propertyValue").isEqualTo(3.2)
          .jsonPath("courtEventCharges[0].totalPropertyValue").isEqualTo(10)
          .jsonPath("courtEventCharges[0].cjitCode1").isEqualTo("cj1")
          .jsonPath("courtEventCharges[0].cjitCode2").isEqualTo("cj2")
          .jsonPath("courtEventCharges[0].cjitCode3").isEqualTo("cj3")
          .jsonPath("courtEventCharges[0].resultCode1.description").isEqualTo("Imprisonment")
          .jsonPath("courtEventCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEventCharges[0].mostSeriousFlag").isEqualTo(false)
          .jsonPath("courtEventCharges[0].offenderCharge.id").isEqualTo(offenderCharge1.id)
          .jsonPath("courtEventCharges[0].offenderCharge.offenceDate").isEqualTo(aDateString)
          .jsonPath("courtEventCharges[0].offenderCharge.offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("courtEventCharges[0].offenderCharge.offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("courtEventCharges[0].offenderCharge.offencesCount").doesNotExist()
          .jsonPath("courtEventCharges[0].offenderCharge.plea.description").isEqualTo("Guilty")
          .jsonPath("courtEventCharges[0].offenderCharge.propertyValue").isEqualTo(8.3)
          .jsonPath("courtEventCharges[0].offenderCharge.totalPropertyValue").isEqualTo(11)
          .jsonPath("courtEventCharges[0].offenderCharge.cjitCode1").isEqualTo("cj6")
          .jsonPath("courtEventCharges[0].offenderCharge.cjitCode2").isEqualTo("cj7")
          .jsonPath("courtEventCharges[0].offenderCharge.cjitCode3").isEqualTo("cj8")
          .jsonPath("courtEventCharges[0].offenderCharge.resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("courtEventCharges[0].offenderCharge.resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("courtEventCharges[0].offenderCharge.mostSeriousFlag").isEqualTo(true)
          .jsonPath("courtEventCharges[0].offenderCharge.chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("courtEventCharges[0].offenderCharge.lidsOffenceNumber").isEqualTo(11)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(courtAppearance)
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/offender-charges/{id}")
  @Nested
  inner class GetOffenderCharge {
    private lateinit var courtAppearance: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private val aDateString = "2023-01-01"
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase(reportingStaff = staff) {
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G")
                val offenderCharge2 = offenderCharge()
                courtAppearance = courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    offenderCharge = offenderCharge2,
                  )
                }
              }
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/offender-charges/${offenderCharge1.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if offender charge not found`() {
        webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/offender-charges/11")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Offender Charge 11 for ${prisonerAtMoorland.nomsId} not found")
      }

      @Test
      fun `will return 404 if offender not found`() {
        webTestClient.get().uri("/prisoners/XXXX/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Prisoner XXXX not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the court charge`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/offender-charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("id").isEqualTo(offenderCharge1.id)
          .jsonPath("offenceDate").isEqualTo(aDateString)
          .jsonPath("offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("offencesCount").doesNotExist() // what is this?
          .jsonPath("plea.description").isEqualTo("Guilty")
          .jsonPath("propertyValue").doesNotExist()
          .jsonPath("totalPropertyValue").doesNotExist()
          .jsonPath("cjitCode1").isEqualTo("cj6")
          .jsonPath("cjitCode2").isEqualTo("cj7")
          .jsonPath("cjitCode3").isEqualTo("cj8")
          .jsonPath("resultCode1.description").isEqualTo("Borstal Training")
          .jsonPath("resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("mostSeriousFlag").isEqualTo(true)
          .jsonPath("chargeStatus.description").isEqualTo("Inactive")
          .jsonPath("lidsOffenceNumber").isEqualTo(11)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(courtAppearance)
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentencing/court-appearances/{eventId}/charges/{id}")
  @Nested
  inner class GetCourtEventCharge {
    private lateinit var courtCase: CourtCase
    private lateinit var sourceCourtCase: CourtCase
    private lateinit var firstCourtAppearance: CourtEvent
    private lateinit var secondCourtAppearance: CourtEvent
    private lateinit var thirdCourtAppearance: CourtEvent
    private lateinit var sourceCourtAppearance: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge
    private lateinit var linkedCaseTransaction1: LinkCaseTxn
    private lateinit var linkedCaseTransaction2: LinkCaseTxn

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G")
                offenderCharge2 = offenderCharge(offenceCode = "RI64007")
                offenderCharge3 = offenderCharge(offenceCode = "RI64009")
                firstCourtAppearance = courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    whenModified = LocalDateTime.now().minusDays(2),
                    offenderCharge = offenderCharge2,
                  )
                }
                secondCourtAppearance = courtEvent(eventDateTime = LocalDateTime.now().plusDays(1)) {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    whenModified = LocalDateTime.now(),
                    resultCode1 = "4508",
                    offenderCharge = offenderCharge2,
                  )
                }
                thirdCourtAppearance = courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtEventCharge(
                    whenModified = LocalDateTime.now().minusDays(1),
                    offenderCharge = offenderCharge2,
                  )
                }
              }

              sourceCourtCase = courtCase(reportingStaff = staff, caseSequence = 2, combinedCase = courtCase) {
                sourceCourtAppearance = courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                }
              }
            }
          }
        linkedCaseTransaction1 = linkedCaseTransaction(
          sourceCase = sourceCourtCase,
          targetCase = courtCase,
          courtEvent = secondCourtAppearance,
          offenderCharge = offenderCharge1,
          whenCreated = LocalDateTime.parse("2024-02-11T10:00"),
        )
        linkedCaseTransaction2 = linkedCaseTransaction(
          sourceCase = sourceCourtCase,
          targetCase = courtCase,
          courtEvent = secondCourtAppearance,
          offenderCharge = offenderCharge2,
          whenCreated = LocalDateTime.parse("2024-02-11T10:00"),
        )
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/${offenderCharge1.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if no court event charge is found - offender charge and appearance do exist seperately`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/${offenderCharge3.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Court event charge with offenderChargeId ${offenderCharge3.id} for ${prisonerAtMoorland.nomsId} not found")
      }

      @Test
      fun `will return 404 if charge not found`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/111")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Offender Charge 111 not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the court event charge`() {
        val response: CourtEventChargeResponse = webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${firstCourtAppearance.id}/charges/${offenderCharge2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(response.offenderCharge.id).isEqualTo(offenderCharge2.id)
        assertThat(response.resultCode1?.code).isEqualTo("1002")
        assertThat(response.resultCode1?.description).isEqualTo("Imprisonment")
        assertThat(response.linkedCaseDetails).isNull()
      }

      @Test
      fun `will return the linked charge data for court event charge`() {
        val chargeResponse1: CourtEventChargeResponse = webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${secondCourtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        with(chargeResponse1) {
          assertThat(offenderCharge.id).isEqualTo(offenderCharge1.id)
          assertThat(linkedCaseDetails).isNotNull
          with(linkedCaseDetails) {
            assertThat(this!!.eventId).isEqualTo(secondCourtAppearance.id)
            assertThat(caseId).isEqualTo(sourceCourtCase.id)
            assertThat(dateLinked).isEqualTo(LocalDate.parse("2024-02-11"))
          }
        }
        val chargeResponse2: CourtEventChargeResponse = webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-appearances/${secondCourtAppearance.id}/charges/${offenderCharge2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        with(chargeResponse2) {
          assertThat(offenderCharge.id).isEqualTo(offenderCharge2.id)
          assertThat(linkedCaseDetails).isNotNull
          with(linkedCaseDetails) {
            assertThat(this!!.eventId).isEqualTo(secondCourtAppearance.id)
            assertThat(caseId).isEqualTo(sourceCourtCase.id)
            assertThat(dateLinked).isEqualTo(LocalDate.parse("2024-02-11"))
          }
        }
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      linkCaseTxnRepository.deleteAll()
      repository.delete(sourceCourtAppearance)
      repository.delete(firstCourtAppearance)
      repository.delete(secondCourtAppearance)
      repository.delete(thirdCourtAppearance)
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /court-event-charges/{eventId}/charges/{chargeId}")
  @Nested
  inner class GetCourtEventChargeForMigration {
    private lateinit var courtCase: CourtCase
    private lateinit var courtAppearance: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G")
                offenderCharge2 = offenderCharge(offenceCode = "RI64007")
                offenderCharge3 = offenderCharge(offenceCode = "RI64009")
                courtAppearance = courtEvent {
                  courtEventCharge(
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                }
              }
            }
          }
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/${offenderCharge1.id}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if no court event charge is found - offender charge and appearance do exist seperately`() {
        webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/${offenderCharge3.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Court event charge with offenderChargeId ${offenderCharge3.id} not found")
      }

      @Test
      fun `will return 404 if charge not found`() {
        webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/111")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Offender Charge 111 not found")
      }

      @Test
      fun `will return 404 if court appearance not found`() {
        webTestClient.get()
          .uri("/court-event-charges/111/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court appearance 111 not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the court event charge without requiring an offenderNo`() {
        val response: CourtEventChargeResponse = webTestClient.get()
          .uri("/court-event-charges/${courtAppearance.id}/charges/${offenderCharge1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBodyResponse()

        assertThat(response.offenderCharge.id).isEqualTo(offenderCharge1.id)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(courtAppearance)
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentencing/court-cases/{id}/court-appearances/{id}")
  inner class UpdateCourtAppearanceDeleteCourtEventCharges {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtEvent1: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 =
                offenderCharge(resultCode1 = IMPRISONMENT.code, offenceCode = "RT88074", plea = "G") // "Final" "Inactive"
              offenderCharge2 = offenderCharge(resultCode1 = BOUND_OVER_TO_LEAVE_THE_ISLAND.code) // "Final" "Inactive"
              courtEvent1 = courtEvent {
// overrides from the parent offender charge fields
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                )
              }
              courtEvent2 = courtEvent {
                courtEventCharge(
                  offenderCharge = offenderCharge1,
                )
                courtEventCharge(
                  offenderCharge = offenderCharge2,
                )
              }
            }
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class UpdateCourtAppearanceCourtEventChargeDeletionsSuccess {

      @Test
      fun `can remove all court event charges for an appearance`() {
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
// empty list - remove all Court event charges for this appearance
                courtEventCharges = mutableListOf(),
              ),
            ),

          )
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Unknown Sentenced")
            assertThat(latestStatus).isTrue
          }
        }

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("courtEvents[1].id").isEqualTo(courtEvent2.id)
          .jsonPath("courtEvents[1].courtEventCharges.size()").isEqualTo(0)
// court events charges remain for the first appearance
          .jsonPath("courtEvents[0].id").isEqualTo(courtEvent1.id)
          .jsonPath("courtEvents[0].courtEventCharges.size()").isEqualTo(2)
// underlying offender charges are present
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge1.id)
          .jsonPath("offenderCharges[1].id").isEqualTo(offenderCharge2.id)
      }

      @Test
      fun `will remove underlying offender charge if not referenced by any appearance in the case`() {
// remove references to 1 of the 2 offender charges for all appearances in the court case
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
// keep one of the court event charges
                courtEventCharges = mutableListOf(CourtEventChargeRequest(offenderCharge1.id, offenderCharge1.resultCode1?.code)),
              ),
            ),

          )
          .exchange()
          .expectStatus().isOk

        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
// keep one of the court event charges
                courtEventCharges = mutableListOf(CourtEventChargeRequest(offenderCharge1.id, offenderCharge1.resultCode1?.code)),
              ),
            ),

          )
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("courtEvents[0].id").isEqualTo(courtEvent1.id)
          .jsonPath("courtEvents[0].courtEventCharges.size()").isEqualTo(1)
          .jsonPath("courtEvents[0].courtEventCharges[0].offenderCharge.id").isEqualTo(offenderCharge1.id)
          .jsonPath("courtEvents[1].id").isEqualTo(courtEvent2.id)
          .jsonPath("courtEvents[1].courtEventCharges.size()").isEqualTo(1)
          .jsonPath("courtEvents[1].courtEventCharges[0].offenderCharge.id").isEqualTo(offenderCharge1.id)
// 1 remaining offender charge
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge1.id)
          .jsonPath("offenderCharges[1]").doesNotExist()
      }

      @Test
      fun `will refresh underlying offender charge from the remaining court event charge when removed from an appearance`() {
        nomisDataBuilder.runInTransaction {
          courtEventRepository.findByIdOrNull(courtEvent1.id)!!.courtEventCharges
            .first { it.id.offenderCharge.id == offenderCharge2.id }
            .apply {
              offenceDate = LocalDate.of(2022, 12, 1)
              resultCode1 = null
            }
        }

        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent2.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(CourtEventChargeRequest(offenderCharge1.id, offenderCharge1.resultCode1?.code)),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          with(courtCaseRepository.findByIdOrNull(courtCase.id)!!.offenderCharges.first { it.id == offenderCharge2.id }) {
            assertThat(offenceDate).isEqualTo(LocalDate.of(2022, 12, 1))
            assertThat(resultCode1).isNull()
            assertThat(chargeStatus).isNull()
          }
        }
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentencing/court-cases/{id}/court-appearances/{id}")
  inner class CourtOrderCreation {
    private val offenderNo: String = "A1234AB"
    private lateinit var courtCase: CourtCase
    private lateinit var courtEvent1: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private var latestBookingId: Long = 0
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland = offender(nomsId = offenderNo) {
          booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.of(2023, 1, 5, 9, 0)) {
            courtCase = courtCase(
              reportingStaff = staff,
              statusUpdateStaff = staff,
            ) {
              offenderCharge1 = offenderCharge(
                resultCode1 = "1005",
                offenceCode = "RT88074",
                plea = "G",
              ) // no court order as Result code is Final and Inactive
              offenderCharge2 =
                offenderCharge(resultCode1 = "1067") // no court order as Result code is Final and Inactive

              offenderCharge3 =
                offenderCharge(resultCode1 = "1012") // court order as Result code is Final and Active
              courtEvent1 = courtEvent {
// overrides from the parent offender charge fields
// court order creation deletion uses the result code from the court event charge
                courtEventCharge(
                  resultCode1 = offenderCharge1.resultCode1?.code,
                  offenderCharge = offenderCharge1,
                )
                courtEventCharge(
                  resultCode1 = offenderCharge2.resultCode1?.code,
                  offenderCharge = offenderCharge2,
                )
              }
              courtEvent2 = courtEvent {
                courtEventCharge(
                  resultCode1 = offenderCharge1.resultCode1?.code,
                  offenderCharge = offenderCharge1,
                )
                courtEventCharge(
                  resultCode1 = offenderCharge2.resultCode1?.code,
                  offenderCharge = offenderCharge2,
                )
                courtEventCharge(
                  offenderCharge = offenderCharge3,
                  resultCode1 = offenderCharge3.resultCode1?.code,
                )
                courtOrder()
              }
            }
          }
        }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.deleteOffenderChargeByBooking(latestBookingId)
    }

    @Nested
    inner class CourtOrderCreationAndDeletionSuccess {

      @Test
      fun `changing a result to Final and Active will create a Court Order when none exists for the court appearance`() {
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents[0].courtOrders[0]").doesNotExist()

        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent1.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, resultCode1 = offenderCharge1.resultCode1?.code),
                  CourtEventChargeRequest(offenderCharge3.id, resultCode1 = offenderCharge3.resultCode1?.code),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("courtEvents[0].courtOrders[0].id").exists()
          .jsonPath("courtEvents[0].courtOrders[0].orderType").isEqualTo("AUTO")
          .jsonPath("courtEvents[0].courtOrders[0].orderStatus").isEqualTo("A")
          .jsonPath("courtEvents[0].courtOrders[0].issuingCourt").isEqualTo("ABDRCT")
          .jsonPath("courtEvents[0].courtOrders[0].courtDate").isEqualTo("2023-01-05")

        verify(telemetryClient).trackEvent(
          eq("court-order-created"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "ABDRCT")
            assertThat(it).containsEntry("courtEventId", courtEvent1.id.toString())
          },
          isNull(),
        )
        verify(telemetryClient, never()).trackEvent(eq("court-order-updated"), any(), isNull())
      }

      @Test
      fun `removing any Final and Active results will delete a Court Order for the court appearance`() {
        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("courtEvents[1].courtOrders[0]").exists()

// there is 1 charge with Final disposition code and Active Charge status - update to inactive
        webTestClient.put()
          .uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}/court-appearances/${courtEvent2.id}/charges/${offenderCharge3.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOffenderChargeRequest(
                offenceDate = LocalDate.of(2022, 11, 5),
                offenceEndDate = LocalDate.of(2022, 11, 5),
                offenceCode = "RI64003",
// result code with Final disposition code and Inactive Charge status
                resultCode1 = "3502",
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        webTestClient.get().uri("/prisoners/$offenderNo/sentencing/court-cases/${courtCase.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("offenderNo").isEqualTo(offenderNo)
          .jsonPath("courtEvents[0].courtOrders[0].id").doesNotExist()

        verify(telemetryClient).trackEvent(
          eq("court-order-deleted"),
          check {
            assertThat(it).containsEntry("courtCaseId", courtCase.id.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", offenderNo)
            assertThat(it).containsEntry("court", "COURT1")
            assertThat(it).containsEntry("courtEventId", courtEvent2.id.toString())
            assertThat(it).containsEntry("courtOrderId", courtEvent2.courtOrders[0].id.toString())
          },
          isNull(),
        )
        verify(telemetryClient, never()).trackEvent(eq("court-order-updated"), any(), isNull())
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisonerAtMoorland)
        repository.deleteOffenderChargeByBooking(latestBookingId)
      }
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/court-cases/{caseId}/sentences")
  inner class CreateSentence {
    private lateinit var courtCase: CourtCase
    private lateinit var courtAppearance: CourtEvent
    private lateinit var courtAppearanceWithOrderToday: CourtEvent
    private lateinit var courtAppearanceNoCourtOrder: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private var latestBookingId: Long = 0

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                offenderCharge1 = offenderCharge(offenceCode = "RT88074", plea = "G", resultCode1 = "1004")
                offenderCharge2 = offenderCharge(offenceDate = LocalDate.parse(aLaterDateString))
                courtAppearance = courtEvent {
// overrides from the parent offender charge fields
                  courtEventCharge(
                    resultCode1 = offenderCharge1.resultCode1?.code,
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtOrder(courtDate = LocalDate.of(2023, 1, 10), whenCreated = LocalDateTime.now().minusDays(1)) {
                    sentencePurpose(purposeCode = "REPAIR")
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                  // NOMIS allows multiple orders for an appearance - but it is rare
                  courtOrder(courtDate = LocalDate.of(2023, 1, 10))
                }
                courtAppearanceWithOrderToday = courtEvent {
// overrides from the parent offender charge fields
                  courtEventCharge(
                    resultCode1 = offenderCharge1.resultCode1?.code,
                    offenderCharge = offenderCharge1,
                    plea = "NG",
                  )
                  courtOrder(courtDate = LocalDate.of(2023, 1, 10), whenCreated = LocalDateTime.now()) {
                    sentencePurpose(purposeCode = "PUNISH")
                  }
                }
                courtAppearanceNoCourtOrder = courtEvent {
                  courtEventCharge(
                    resultCode1 = offenderCharge2.resultCode1?.code,
                    offenderCharge = offenderCharge2,
                    plea = "NG",
                  )
                }
              }
            }
          }
        latestBookingId = prisonerAtMoorland.latestBooking().bookingId
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/12345678/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 12345678 for ${prisonerAtMoorland.nomsId} not found")
      }

      @Test
      internal fun `400 when category not valid`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(category = "TREE", eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Sentence category TREE not found")
      }

      @Test
      internal fun `400 when calc type not valid`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(calcType = "TREE", eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Sentence calculation with category 2020 and calculation type TREE not found")
      }

      @Test
      internal fun `400 when category code and calc type are individually valid but not a valid combination`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(category = "1991", calcType = "ADIMP_ORA", eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Sentence calculation with category 1991 and calculation type ADIMP_ORA not found")
      }

      @Test
      internal fun `404 when offender charge id does not exist`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(offenderChargeIds = mutableListOf(123), eventId = courtAppearance.id),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Offender Charge 123 for ${prisonerAtMoorland.nomsId} not found")
      }

      @Test
      internal fun `404 when consecutive sequence doesn't exist`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(
                offenderChargeIds = mutableListOf(123),
                consecSentenceSeq = 234,
                eventId = courtAppearance.id,
              ),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Consecutive sentence with sequence 234 and booking ${courtCase.offenderBooking.bookingId} not found")
      }
    }

    @Test
    fun `400 if associated appearance Id does not relate to a court order`() {
      webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            createOrUpdateSentence(
              offenderChargeIds = mutableListOf(offenderCharge2.id),
              eventId = courtAppearanceNoCourtOrder.id,
            ),
          ),
        )
        .exchange()
        .expectStatus().isBadRequest.expectBody()
        .jsonPath("developerMessage")
        .isEqualTo("Court order not found for booking ${prisonerAtMoorland.latestBooking().bookingId} and court event ${courtAppearanceNoCourtOrder.id}")
    }

    @Nested
    inner class CreateSentenceSuccess {
      @Test
      fun `can create a sentence with data`() {
        val sentenceSeq =
          webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createOrUpdateSentence(
                  offenderChargeIds = mutableListOf(offenderCharge1.id, offenderCharge2.id),
                  eventId = courtAppearance.id,
                ),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateSentenceResponse::class.java)
            .returnResult().responseBody!!.sentenceSeq

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("Adult Imprisonment Without Option CJA03")
            assertThat(latestStatus).isTrue
          }
        }

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/$sentenceSeq")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(sentenceSeq)
          .jsonPath("status").isEqualTo("A")
          .jsonPath("calculationType.code").isEqualTo("ADIMP")
          .jsonPath("sentenceLevel").isEqualTo("IND")
          .jsonPath("category.code").isEqualTo("2020")
          .jsonPath("startDate").isEqualTo(aDateString)
          .jsonPath("endDate").isEqualTo(aLaterDateString)
          .jsonPath("fineAmount").isEqualTo("8.5")
          .jsonPath("courtOrder.id").isEqualTo(courtCase.courtEvents[0].courtOrders[0].id)
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("sentenceTerms.size()").isEqualTo(0)
          .jsonPath("offenderCharges.size()").isEqualTo(2)
          .jsonPath("offenderCharges[0].id").isEqualTo(offenderCharge1.id)
          .jsonPath("offenderCharges[0].offenceDate").isEqualTo(aDateString)
          .jsonPath("offenderCharges[0].offenceEndDate").isEqualTo(aLaterDateString)
          .jsonPath("offenderCharges[0].offence.description")
          .isEqualTo("Driver of horsedrawn vehicle failing to stop on signal of traffic constable (other than traffic survey)")
          .jsonPath("offenderCharges[0].offencesCount").doesNotExist()
          .jsonPath("offenderCharges[0].plea.description").isEqualTo("Guilty")
          .jsonPath("offenderCharges[0].propertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].totalPropertyValue").doesNotExist()
          .jsonPath("offenderCharges[0].cjitCode1").isEqualTo("cj6")
          .jsonPath("offenderCharges[0].cjitCode2").isEqualTo("cj7")
          .jsonPath("offenderCharges[0].cjitCode3").isEqualTo("cj8")
          .jsonPath("offenderCharges[0].resultCode1.description").isEqualTo("Restriction Order")
          .jsonPath("offenderCharges[0].resultCode1.dispositionCode").isEqualTo("F")
          .jsonPath("offenderCharges[0].mostSeriousFlag").isEqualTo(true)
          .jsonPath("offenderCharges[0].chargeStatus.description").isEqualTo("Active")
          .jsonPath("offenderCharges[1].offenceDate").isEqualTo(aLaterDateString)
      }

      @Test
      fun `will track telemetry for the create`() {
        val sentenceSeq =
          webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createOrUpdateSentence(eventId = courtAppearance.id),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateSentenceResponse::class.java)
            .returnResult().responseBody!!.sentenceSeq

        verify(telemetryClient).trackEvent(
          eq("sentence-created"),
          check {
            assertThat(it).containsEntry("sentenceSeq", sentenceSeq.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", prisonerAtMoorland.nomsId)
          },
          isNull(),
        )
      }

      @Test
      fun `court order date not updated when sentence exists`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(
                offenderChargeIds = mutableListOf(offenderCharge1.id, offenderCharge2.id),
                eventId = courtAppearance.id,
              ),
            ),
          )
          .exchange()
          .expectStatus().isCreated.expectBody(CreateSentenceResponse::class.java)
          .returnResult().responseBody!!.sentenceSeq

        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}/court-appearances/${courtAppearance.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
// a different date to the court order
                eventDateTime = LocalDateTime.of(2023, 6, 6, 9, 0),
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, "1004"),
                  CourtEventChargeRequest(offenderCharge2.id, "1005"),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

// don't update if sentence exists
        verify(telemetryClient, never()).trackEvent(eq("court-order-updated"), any(), isNull())
      }

      @Test
      fun `court order date updated when sentence exists but only just been created`() {
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(
                offenderChargeIds = mutableListOf(offenderCharge1.id, offenderCharge2.id),
                eventId = courtAppearanceWithOrderToday.id,
              ),
            ),
          )
          .exchange()
          .expectStatus().isCreated.expectBody(CreateSentenceResponse::class.java)
          .returnResult().responseBody!!.sentenceSeq

        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentencing/court-cases/${courtCase.id}/court-appearances/${courtAppearanceWithOrderToday.id}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createCourtAppearanceRequest(
// a different date to the court order
                eventDateTime = LocalDateTime.parse("2023-06-06T00:00"),
                courtEventCharges = mutableListOf(
                  CourtEventChargeRequest(offenderCharge1.id, "1004"),
                  CourtEventChargeRequest(offenderCharge2.id, "1005"),
                ),
              ),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("court-order-updated"),
          check {
            assertThat(it).containsEntry("orderDate", "2023-06-06")
          },
          isNull(),
        )
      }

      @Test
      fun `can create consecutive sentences`() {
// create first sentence
        val sentenceSeq1 =
          webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createOrUpdateSentence(
                  offenderChargeIds = mutableListOf(offenderCharge1.id, offenderCharge2.id),
                  eventId = courtAppearance.id,
                ),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateSentenceResponse::class.java)
            .returnResult().responseBody!!.sentenceSeq

// create an aggregate sentence in between (although this will have a line seq, unlike when generated in nomis so not totally accurate)
        webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createOrUpdateSentence(
                offenderChargeIds = mutableListOf(),
                sentenceLevel = "AGG",
                calcType = "AGG_IND_ORA",
                category = "2020",
                eventId = courtAppearance.id,
              ),
            ),
          )
          .exchange()
          .expectStatus().isCreated

// create second sentence consecutive to first
        val sentenceSeq2 =
          webTestClient.post().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createOrUpdateSentence(
                  consecSentenceSeq = sentenceSeq1,
                  eventId = courtAppearance.id,
                ),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateSentenceResponse::class.java)
            .returnResult().responseBody!!.sentenceSeq

        val sentence1 = webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/$sentenceSeq1")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectBody(SentenceResponse::class.java)
          .returnResult().responseBody!!

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/$sentenceSeq2")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("sentenceSeq").isEqualTo(sentenceSeq2)
          .jsonPath("consecSequence").isEqualTo(sentence1.sentenceSeq)
          .jsonPath("lineSequence").isNotEmpty()
      }
    }

    @AfterEach
    internal fun deleteSentence() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/court-cases/{caseId}/sentences/{sequence}")
  inner class UpdateSentence {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var sentenceTwo: OffenderSentence
    private lateinit var courtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var courtOrder2: CourtOrder
    private lateinit var courtEvent: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private lateinit var newCourtCase: CourtCase
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge
    private lateinit var offenderCharge4: OffenderCharge
    private val aLaterDateString = "2023-01-05"
    private lateinit var previousBookingSentence: OffenderSentence
    private lateinit var previousBookingCourtCase: CourtCase
    private lateinit var previousBookingCourtEvent: CourtEvent

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 =
                  offenderCharge(offenceCode = "RR84700", offenceDate = LocalDate.parse(aLaterDateString))
                offenderCharge4 =
                  offenderCharge(offenceCode = "LG72004", offenceDate = LocalDate.parse(aLaterDateString))
                courtEvent = courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge)
                  courtEventCharge(offenderCharge = offenderCharge2)
                  courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                }
                sentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term(days = 35, sentenceTermType = "IMP")
                  term(days = 15, sentenceTermType = "LIC")
                }
              }
              newCourtCase = courtCase(reportingStaff = staff, caseSequence = 2) {
                offenderCharge3 = offenderCharge(offenceCode = "RT88074", resultCode1 = "1002")
                courtEvent2 = courtEvent(eventDateTime = LocalDateTime.of(2023, 2, 1, 9, 0)) {
                  courtEventCharge(offenderCharge = offenderCharge3)
                  courtOrder2 = courtOrder(courtDate = LocalDate.of(2023, 2, 1))
                }
                sentenceTwo = sentence(courtOrder = courtOrder2, statusUpdateStaff = staff) {
                  offenderSentenceCharge(offenderCharge = offenderCharge3)
                  term(days = 20, sentenceTermType = "IMP")
                }
              }
            }
            booking(agencyLocationId = "MDI") {
              previousBookingCourtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                lateinit var courtOrder: CourtOrder
                val offenderCharge = offenderCharge(offenceCode = "RT88074")
                previousBookingCourtEvent = courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge)
                  courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                }
                previousBookingSentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                }
              }
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent.id))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent.id))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent.id))
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when court case does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/33/sentences/${sentenceTwo.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent2.id))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 33 for A1234AB not found")
      }

      @Test
      internal fun `404 when sentence does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/5555")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent.id))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Sentence for booking $latestBookingId and sentence sequence 5555 not found")
      }

      @Test
      internal fun `400 when category code and calc type are individually valid but not a valid combination`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(calcType = "ZZZ", eventId = courtEvent.id))
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Sentence calculation with category 2020 and calculation type ZZZ not found")
      }

      @Test
      internal fun `404 when consecutive sequence doesn't exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(consecSentenceSeq = 234, eventId = courtEvent.id))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Consecutive sentence with sequence 234 and booking ${courtCase.offenderBooking.bookingId} not found")
      }

      @Test
      fun `will refuse to update sentence on a case that needs cloning`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${previousBookingCourtCase.id}/sentences/${previousBookingSentence.id.sequence}")
          .contentType(MediaType.APPLICATION_JSON)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .bodyValue(createOrUpdateSentence(eventId = previousBookingCourtEvent.id).copy(isBreach = true))
          .exchange()
          .expectStatus().isEqualTo(HttpStatus.FAILED_DEPENDENCY.value())
      }

      @Test
      fun `will allow non-breach sentence update on previous booking`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${previousBookingCourtCase.id}/sentences/${previousBookingSentence.id.sequence}")
          .contentType(MediaType.APPLICATION_JSON)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .bodyValue(createOrUpdateSentence(eventId = previousBookingCourtEvent.id).copy(isBreach = false))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class UpdateSentenceSuccess {

      @Test
      fun `can update a sentence`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${newCourtCase.id}/sentences/${sentenceTwo.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(
            createOrUpdateSentence(
              calcType = "FTR_ORA",
              category = "2020",
              eventId = courtEvent2.id,
              startDate = LocalDate.parse(aLaterDateString),
              endDate = null,
              sentenceLevel = "AGG",
              fine = BigDecimal.valueOf(9.7),
              offenderChargeIds = mutableListOf(offenderCharge2.id),
              consecSentenceSeq = sentence.id.sequence,
            ),
          )
          .exchange()
          .expectStatus().isOk

        nomisDataBuilder.runInTransaction {
          val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
            .imprisonmentStatuses.sortedBy { it.id.sequence }
          assertThat(imprisonmentStatuses).hasSize(1)

          with(imprisonmentStatuses[0]) {
            assertThat(status?.description).isEqualTo("ORA 28 Day Fixed Term Recall")
            assertThat(latestStatus).isTrue
          }
        }

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${newCourtCase.id}/sentences/${sentenceTwo.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("caseId").isEqualTo(newCourtCase.id)
          .jsonPath("sentenceSeq").isEqualTo(sentenceTwo.id.sequence)
          .jsonPath("status").isEqualTo("A")
          .jsonPath("calculationType.code").isEqualTo("FTR_ORA")
          .jsonPath("sentenceLevel").isEqualTo("AGG")
          .jsonPath("consecSequence").isEqualTo(sentence.id.sequence)
          .jsonPath("category.code").isEqualTo("2020")
          .jsonPath("startDate").isEqualTo(aLaterDateString)
          .jsonPath("endDate").doesNotExist()
          .jsonPath("fineAmount").isEqualTo("9.7")
          .jsonPath("createdDateTime").isNotEmpty
          .jsonPath("offenderCharges.size()").isEqualTo(1)
          // update doesn't affect terms, there was 1 existing
          .jsonPath("sentenceTerms.size()").isEqualTo(1)

        // now update to remove the consecutive sentence status

        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${newCourtCase.id}/sentences/${sentenceTwo.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent2.id))
          .exchange()
          .expectStatus().isOk

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${newCourtCase.id}/sentences/${sentenceTwo.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("bookingId").isEqualTo(latestBookingId)
          .jsonPath("caseId").isEqualTo(newCourtCase.id)
          .jsonPath("sentenceSeq").isEqualTo(sentenceTwo.id.sequence)
          .jsonPath("consecSequence").doesNotExist()
      }

      @Test
      fun `will track telemetry for the update`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(createOrUpdateSentence(eventId = courtEvent.id))
          .exchange()
          .expectStatus().isOk
      }
    }

    @AfterEach
    internal fun deleteSentence() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("DELETE /prisoners/{offenderNo}/court-cases/{caseId}/sentences/{sequence}")
  inner class DeleteSentence {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var caseNote: OffenderCaseNote
    private lateinit var courtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var courtEvent: CourtEvent
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderBooking: OffenderBooking
    private var licenceSeq: Long = 0
    private var sentenceStatusId: Long = 0
    private lateinit var reorderSentenceId: OffenderReorderSentenceId
    private lateinit var offenderCharge2: OffenderCharge
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            offenderBooking = booking(agencyLocationId = "MDI") {
              imprisonmentStatus(statusCode = "ADIMP_ORA20")
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074", resultCode1 = IMPRISONMENT.code)
                offenderCharge2 = offenderCharge(offenceDate = LocalDate.parse(aLaterDateString))
                courtEvent = courtEvent {
                  courtOrder = courtOrder { }
                }
                sentence = sentence(courtOrder = courtOrder, statusUpdateStaff = staff) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term {}
                  term(days = 35)
                  licenceSeq = licence().id.sequence
                  sentenceStatusId = offenderSentenceStatus(statusUpdateStaff = staff) {}.id
                  reorderSentenceId = reorderSentence()
                }
              }
              caseNote = caseNote(
                caseNoteType = "ALERT",
                caseNoteSubType = "ACTIVE",
                author = staff,
                caseNoteText = "A note",
              )
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.delete()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.delete()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.delete()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Test
    internal fun `204 even when sentence does not exist`() {
      webTestClient.get().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/9999 ")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNotFound

      webTestClient.delete().uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/9999")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      verify(telemetryClient).trackEvent(
        eq("sentence-delete-not-found"),
        check {
          assertThat(it).containsEntry("sentenceSequence", "9999")
          assertThat(it).containsEntry("bookingId", latestBookingId.toString())
        },
        isNull(),
      )
    }

    @Test
    internal fun `204 when sentence does exist`() {
      repository.addSentenceCaseNoteLink(caseNote.id, sentence.id.sequence)

      repository.runInTransaction {
        assertThat(offenderSentenceRepository.existsById(uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(offenderBooking = offenderBooking, sequence = sentence.id.sequence))).isTrue
        assertThat(offenderSentenceRepository.existsById(uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(offenderBooking = offenderBooking, sequence = licenceSeq))).isTrue
        assertThat(offenderSentenceStatusRepository.existsById(sentenceStatusId)).isTrue
        assertThat(offenderSentenceRepository.findByIdOrNull(uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(offenderBooking = offenderBooking, sequence = sentence.id.sequence))?.licenceSentences).hasSize(1)
        assertThat(offenderReorderSentenceRepository.existsById(reorderSentenceId)).isTrue
      }

      webTestClient.delete()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      repository.runInTransaction {
        assertThat(offenderCaseNoteRepository.existsById(caseNote.id)).isTrue
        // sentence has been deleted
        assertThat(offenderSentenceRepository.existsById(uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(offenderBooking = offenderBooking, sequence = sentence.id.sequence))).isFalse
        // licence remains
        assertThat(offenderSentenceRepository.existsById(uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(offenderBooking = offenderBooking, sequence = licenceSeq))).isTrue
        // status has been deleted
        assertThat(offenderSentenceStatusRepository.existsById(sentenceStatusId)).isFalse
        // reorder sentence has been deleted
        assertThat(offenderReorderSentenceRepository.existsById(reorderSentenceId)).isFalse
      }
    }

    @Test
    fun `will recalculate imprisonment status`() {
      webTestClient.delete()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      nomisDataBuilder.runInTransaction {
        val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(latestBookingId)!!
          .imprisonmentStatuses.sortedBy { it.id.sequence }
        assertThat(imprisonmentStatuses).hasSize(2)

        with(imprisonmentStatuses[1]) {
          assertThat(status?.description).isEqualTo("Unknown Sentenced")
          assertThat(commentText).isEqualTo("DPS Auto created - Deleted Sentence/Offence/Events.")
          assertThat(latestStatus).isTrue
        }
      }
    }

    @Test
    fun `will track telemetry for the delete`() {
      webTestClient.delete()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      verify(telemetryClient).trackEvent(
        eq("sentence-deleted"),
        check {
          assertThat(it).containsEntry("sentenceSequence", sentence.id.sequence.toString())
          assertThat(it).containsEntry("bookingId", latestBookingId.toString())
          assertThat(it).containsEntry("offenderNo", prisonerAtMoorland.nomsId)
        },
        isNull(),
      )
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.deleteCaseNotes()
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/court-cases/{caseId}/sentences/{sentenceSequence}/sentence-terms")
  inner class CreateSentenceTerm {
    private lateinit var courtCase: CourtCase
    private lateinit var previousBookingCourtCase: CourtCase
    private lateinit var courtAppearance: CourtEvent
    private lateinit var courtAppearanceNoCourtOrder: CourtEvent
    private lateinit var offenderCharge1: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var courtOrder: CourtOrder
    private lateinit var sentence: OffenderSentence
    private lateinit var previousBookingSentence: OffenderSentence
    private var latestBookingId: Long = 0

    @BeforeEach
    internal fun createPrisonerAndCourtCase() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI", bookingBeginDate = LocalDateTime.parse("2023-01-05T09:00:00")) {
              courtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                offenderCharge1 = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 =
                  offenderCharge(offenceCode = "RR84700", offenceDate = LocalDate.parse(aLaterDateString))
                courtAppearance = courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge1)
                  courtEventCharge(offenderCharge = offenderCharge2)
                  courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                }
                sentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder) {
                  offenderSentenceCharge(offenderCharge = offenderCharge1)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term(days = 35, sentenceTermType = "IMP")
                  term(days = 15, sentenceTermType = "LIC")
                }
                courtAppearanceNoCourtOrder = courtEvent {
                  courtEventCharge(
                    resultCode1 = offenderCharge2.resultCode1?.code,
                    offenderCharge = offenderCharge2,
                    plea = "NG",
                  )
                }
              }
            }
            booking(agencyLocationId = "MDI") {
              previousBookingCourtCase = courtCase(
                reportingStaff = staff,
                beginDate = LocalDate.parse(aDateString),
                statusUpdateDate = LocalDate.parse(aDateString),
                statusUpdateStaff = staff,
              ) {
                lateinit var courtOrder: CourtOrder
                val offenderCharge = offenderCharge(offenceCode = "RT88074")
                courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge)
                  courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                }
                previousBookingSentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                }
              }
            }
          }
        latestBookingId = prisonerAtMoorland.latestBooking().bookingId
      }
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when case does not exist`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/12345678/sentences/${sentence.id.sequence}/sentence-terms")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 12345678 for ${prisonerAtMoorland.nomsId} not found")
      }

      @Test
      internal fun `400 when sentence term type not valid`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(sentenceTermType = "TREE"),
            ),
          )
          .exchange()
          .expectStatus().isBadRequest
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Sentence term type TREE not found")
      }

      @Test
      fun `will refuse to add a breach term to a case that needs cloning`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${previousBookingCourtCase.id}/sentences/${previousBookingSentence.id.sequence}/sentence-terms")
          .contentType(MediaType.APPLICATION_JSON)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .bodyValue(createSentenceTerm().copy(isBreach = true))
          .exchange()
          .expectStatus().isEqualTo(HttpStatus.FAILED_DEPENDENCY.value())
      }

      @Test
      fun `will allow non-breach term to be added case on previous booking`() {
        webTestClient.post()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${previousBookingCourtCase.id}/sentences/${previousBookingSentence.id.sequence}/sentence-terms")
          .contentType(MediaType.APPLICATION_JSON)
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .bodyValue(createSentenceTerm().copy(isBreach = false))
          .exchange()
          .expectStatus().isCreated
      }
    }

    @Nested
    inner class CreateSentenceTermSuccess {
      @Test
      fun `can create a sentence term with data`() {
        val response =
          webTestClient.post()
            .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createSentenceTerm(),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateSentenceTermResponse::class.java)
            .returnResult().responseBody!!

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${response.bookingId}/sentence-sequence/${response.sentenceSeq}/term-sequence/${response.termSeq}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("startDate").isEqualTo(sentence.courtOrder!!.courtDate)
          .jsonPath("endDate").doesNotExist()
          .jsonPath("years").isEqualTo(7)
          .jsonPath("months").isEqualTo(2)
          .jsonPath("weeks").isEqualTo(3)
          .jsonPath("days").isEqualTo(4)
          .jsonPath("hours").isEqualTo(5)
          .jsonPath("sentenceTermType.description").isEqualTo("Imprisonment")
          .jsonPath("prisonId").isEqualTo("MDI")
          .jsonPath("lifeSentenceFlag").isEqualTo(true)
      }

      @Test
      fun `will track telemetry for the create`() {
        val response =
          webTestClient.post()
            .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                createSentenceTerm(),
              ),
            )
            .exchange()
            .expectStatus().isCreated.expectBody(CreateSentenceTermResponse::class.java)
            .returnResult().responseBody!!

        verify(telemetryClient).trackEvent(
          eq("sentence-term-created"),
          check {
            assertThat(it).containsEntry("sentenceSeq", response.sentenceSeq.toString())
            assertThat(it).containsEntry("termSeq", response.termSeq.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", prisonerAtMoorland.nomsId)
          },
          isNull(),
        )
      }
    }

    @AfterEach
    internal fun deleteSentence() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/court-cases/{caseId}/sentences/{sentenceSequence}/sentence-terms/{termSequence}")
  inner class UpdateSentenceTerm {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var term: OffenderSentenceTerm
    private lateinit var sentenceTwo: OffenderSentence
    private lateinit var courtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var courtOrder2: CourtOrder
    private lateinit var courtEvent: CourtEvent
    private lateinit var courtEvent2: CourtEvent
    private lateinit var newCourtCase: CourtCase
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private lateinit var offenderCharge3: OffenderCharge
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 =
                  offenderCharge(offenceCode = "RR84700", offenceDate = LocalDate.parse(aLaterDateString))
                courtEvent = courtEvent {
                  courtEventCharge(offenderCharge = offenderCharge)
                  courtEventCharge(offenderCharge = offenderCharge2)
                  courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                }
                sentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term = term(days = 35, sentenceTermType = "IMP")
                  term(days = 15, sentenceTermType = "LIC")
                }
              }
              newCourtCase = courtCase(reportingStaff = staff, caseSequence = 2) {
                offenderCharge3 = offenderCharge(offenceCode = "RT88074", resultCode1 = "1002")
                courtEvent2 = courtEvent(eventDateTime = LocalDateTime.of(2023, 2, 1, 9, 0)) {
                  courtEventCharge(offenderCharge = offenderCharge3)
                  courtOrder2 = courtOrder(courtDate = LocalDate.of(2023, 2, 1))
                }
                sentenceTwo = sentence(courtOrder = courtOrder2, statusUpdateStaff = staff) {
                  offenderSentenceCharge(offenderCharge = offenderCharge3)
                  term(days = 20, sentenceTermType = "IMP")
                }
              }
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      @Test
      internal fun `404 when court case does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/33/sentences/${sentenceTwo.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage").isEqualTo("Court case 33 for A1234AB not found")
      }

      @Test
      internal fun `404 when sentence term does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/5555/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Sentence term for offender ${prisonerAtMoorland.nomsId}, booking $latestBookingId, term sequence ${term.id.termSequence} and sentence sequence 5555 not found")
      }
    }

    @Nested
    inner class UpdateSentenceTermSuccess {

      @Test
      fun `can update a sentence`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${newCourtCase.id}/sentences/${sentenceTwo.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(days = 20),
            ),
          )
          .exchange()
          .expectStatus().isOk

        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentenceTwo.id.sequence}/term-sequence/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("days").isEqualTo(20)
          // not updated as taken from the court order
          .jsonPath("startDate").isEqualTo(courtOrder2.courtDate.toString())
      }

      @Test
      fun `will track telemetry for the update`() {
        webTestClient.put()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              createSentenceTerm(),
            ),
          )
          .exchange()
          .expectStatus().isOk

        verify(telemetryClient).trackEvent(
          eq("sentence-term-updated"),
          check {
            assertThat(it).containsEntry("sentenceSequence", sentence.id.sequence.toString())
            assertThat(it).containsEntry("termSequence", term.id.termSequence.toString())
            assertThat(it).containsEntry("bookingId", latestBookingId.toString())
            assertThat(it).containsEntry("offenderNo", prisonerAtMoorland.nomsId)
            assertThat(it).containsEntry("caseId", courtCase.id.toString())
          },
          isNull(),
        )
      }
    }

    @AfterEach
    internal fun deleteSentence() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @Nested
  @DisplayName("DELETE /prisoners/{offenderNo}/court-cases/{caseId}/sentences/{sentenceSequence}/sentence-terms/{termSequence}")
  inner class DeleteSentenceTerm {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var term: OffenderSentenceTerm
    private lateinit var courtCase: CourtCase
    private lateinit var courtOrder: CourtOrder
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 = offenderCharge(offenceDate = LocalDate.parse(aLaterDateString))
                courtEvent {
                  courtOrder = courtOrder { }
                }
                sentence = sentence(courtOrder = courtOrder, statusUpdateStaff = staff) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term {}
                  term = term(days = 35)
                }
              }
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.delete()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.delete()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.delete()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Test
    internal fun `204 even when sentence term does not exist`() {
      webTestClient.get()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/9999/term-sequence/${term.id.termSequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNotFound

      webTestClient.delete()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/9999/sentence-terms/${term.id.termSequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      verify(telemetryClient).trackEvent(
        eq("sentence-term-delete-not-found"),
        check {
          assertThat(it).containsEntry("sentenceSequence", "9999")
          assertThat(it).containsEntry("termSequence", term.id.termSequence.toString())
          assertThat(it).containsEntry("bookingId", latestBookingId.toString())
        },
        isNull(),
      )
    }

    @Test
    internal fun `204 when sentence term does exist`() {
      webTestClient.get()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isOk

      webTestClient.delete()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      webTestClient.get()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNotFound
    }

    @Test
    fun `will track telemetry for the delete`() {
      webTestClient.delete()
        .uri("/prisoners/${prisonerAtMoorland.nomsId}/court-cases/${courtCase.id}/sentences/${sentence.id.sequence}/sentence-terms/${term.id.termSequence}")
        .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
        .exchange()
        .expectStatus().isNoContent

      verify(telemetryClient).trackEvent(
        eq("sentence-term-deleted"),
        check {
          assertThat(it).containsEntry("sentenceSequence", sentence.id.sequence.toString())
          assertThat(it).containsEntry("termSequence", term.id.termSequence.toString())
          assertThat(it).containsEntry("bookingId", latestBookingId.toString())
          assertThat(it).containsEntry("offenderNo", prisonerAtMoorland.nomsId)
        },
        isNull(),
      )
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/booking-id/{bookingId}/sentences/recall")
  @Nested
  inner class GetActiveRecallSentences {
    private var latestBookingId: Long = 0
    private lateinit var recallSentence: OffenderSentence
    private lateinit var nonRecallSentence: OffenderSentence
    private lateinit var inactiveRecallSentence: OffenderSentence
    private lateinit var courtCase: CourtCase
    private lateinit var appearance: CourtEvent
    private lateinit var courtOrder: CourtOrder
    private lateinit var offenderCharge: OffenderCharge

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                appearance = courtEvent {
                  courtOrder = courtOrder()
                }
                // Active recall sentence
                recallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  status = "A",
                  category = "2020",
                  calculationType = "FTR_ORA",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
                // Non-recall sentence
                nonRecallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  status = "A",
                  category = "2003",
                  calculationType = "ADIMP_ORA",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
                // Inactive recall sentence
                inactiveRecallSentence = sentence(
                  statusUpdateStaff = staff,
                  courtOrder = courtOrder,
                  status = "I",
                  category = "2020",
                  calculationType = "FTR_ORA",
                ) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  term {}
                }
              }
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/recall")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/recall")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if booking not found`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/9999999/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Offender booking 9999999 not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return only active recall sentences`() {
        webTestClient.get()
          .uri("/prisoners/booking-id/$latestBookingId/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("$.length()").isEqualTo(1)
          .jsonPath("$[0].bookingId").isEqualTo(latestBookingId)
          .jsonPath("$[0].sentenceSeq").isEqualTo(recallSentence.id.sequence)
          .jsonPath("$[0].status").isEqualTo("A")
          .jsonPath("$[0].calculationType.code").isEqualTo("FTR_ORA")
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  @DisplayName("GET /prisoners/{offenderNo}/sentence-terms/booking-id/{bookingId}/sentence-sequence/{sentenceSequence}/term-sequence/{termSequence}")
  @Nested
  inner class GetOffenderSentenceTerm {
    private var latestBookingId: Long = 0
    private lateinit var sentence: OffenderSentence
    private lateinit var term: OffenderSentenceTerm
    private lateinit var courtCase: CourtCase
    private lateinit var appearance: CourtEvent
    private lateinit var courtOrder: CourtOrder
    private lateinit var offenderCharge: OffenderCharge
    private lateinit var offenderCharge2: OffenderCharge
    private val aLaterDateString = "2023-01-05"

    @BeforeEach
    internal fun createPrisonerAndSentence() {
      nomisDataBuilder.build {
        staff = staff {
          account {}
        }
        prisonerAtMoorland =
          offender(nomsId = "A1234AB") {
            booking(agencyLocationId = "MDI") {
              courtCase = courtCase(reportingStaff = staff) {
                offenderCharge = offenderCharge(offenceCode = "RT88074")
                offenderCharge2 = offenderCharge(offenceDate = LocalDate.parse(aLaterDateString))
                appearance = courtEvent {
                  courtOrder = courtOrder()
                }
                sentence = sentence(statusUpdateStaff = staff, courtOrder = courtOrder) {
                  offenderSentenceCharge(offenderCharge = offenderCharge)
                  offenderSentenceCharge(offenderCharge = offenderCharge2)
                  term = term {}
                  term(days = 35)
                }
              }
            }
          }
      }
      latestBookingId = prisonerAtMoorland.latestBooking().bookingId
    }

    @Nested
    inner class Security {
      @Test
      fun `access forbidden when no role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf()))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
          .exchange()
          .expectStatus().isUnauthorized
      }

      @Test
      fun `access allowed with correct role`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
      }
    }

    @Nested
    inner class Validation {
      @Test
      fun `will return 404 if sentence term not found`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/4444")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("developerMessage")
          .isEqualTo("Sentence term for offender ${prisonerAtMoorland.nomsId}, booking $latestBookingId, term sequence 4444 and sentence sequence ${sentence.id.sequence} not found")
      }
    }

    @Nested
    inner class HappyPath {
      @Test
      fun `will return the offender sentence term`() {
        webTestClient.get()
          .uri("/prisoners/${prisonerAtMoorland.nomsId}/sentence-terms/booking-id/${prisonerAtMoorland.latestBooking().bookingId}/sentence-sequence/${sentence.id.sequence}/term-sequence/${term.id.termSequence}")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .exchange()
          .expectStatus().isOk
          .expectBody()
          .jsonPath("startDate").isEqualTo(courtOrder.courtDate.toString())
          .jsonPath("endDate").doesNotExist()
          .jsonPath("years").isEqualTo(2)
          .jsonPath("months").isEqualTo(3)
          .jsonPath("weeks").isEqualTo(4)
          .jsonPath("days").isEqualTo(5)
          .jsonPath("hours").isEqualTo(6)
          .jsonPath("sentenceTermType.description").isEqualTo("Section 86 of 2000 Act")
          .jsonPath("lifeSentenceFlag").isEqualTo(true)
      }
    }

    @AfterEach
    internal fun deletePrisoner() {
// repository.delete(sentence)
      repository.delete(prisonerAtMoorland)
      repository.delete(staff)
    }
  }

  private fun createCourtCaseRequest(
    courtId: String = "COURT1",
    legalCaseType: String = "A",
    startDate: LocalDate = LocalDate.of(2023, 1, 1),
    status: String = "A",
  ) = CreateCourtCaseRequest(
    courtId = courtId,
    legalCaseType = legalCaseType,
    startDate = startDate,
    status = status,
    caseReference = "caseRef1",
  )

  private fun createUpdateCourtCaseRequest(
    status: String = "A",
  ) = UpdateCourtCaseRequest(
    status = status,
  )

  private fun createCourtCaseRepairRequest(
    courtId: String = "COURT1",
    legalCaseType: String = "A",
    startDate: LocalDate = LocalDate.of(2023, 1, 1),
    status: String = "A",
    courtAppearances: List<CourtAppearanceRepairRequest> = listOf(
      CourtAppearanceRepairRequest(
        eventDateTime = LocalDateTime.of(2023, 1, 5, 9, 0),
        courtId = "ABDRCT",
        courtEventType = "CRT",
        outcomeReasonCode = "1004",
        nextEventDateTime = LocalDateTime.of(2023, 2, 20, 9, 0),
        nextCourtId = "COURT1",
        comment = "a comment",
        nextEventRequestFlag = true,
        courtEventCharges = listOf(
          CourtEventChargeRepairRequest(
            id = "dps1",
            offenceDate = LocalDate.of(2023, 1, 1),
            offenceEndDate = LocalDate.of(2023, 1, 2),
            resultCode1 = "1067",
          ),
        ),
      ),
    ),
    offenderCharges: List<OffenderChargeRepairRequest> = listOf(
      OffenderChargeRepairRequest(
        id = "dps1",
        offenceCode = "RT88074",
        offenceDate = LocalDate.of(2023, 2, 1),
        offenceEndDate = LocalDate.of(2023, 2, 2),
        resultCode1 = "1012",
      ),
    ),
  ) = CourtCaseRepairRequest(
    legalCaseType = legalCaseType,
    startDate = startDate,
    status = status,
    caseReferences = CaseIdentifierRequest(listOf(CaseIdentifier("caseRef1", LocalDateTime.now().minusDays(4)), CaseIdentifier("caseRef2", LocalDateTime.now().minusDays(2)))),
    courtId = courtId,
    courtAppearances = courtAppearances,
    offenderCharges = offenderCharges,
  )

  private fun createOffenderChargeRequest(
    offenceCode: String = "RT88074",
    offenceDate: LocalDate? = LocalDate.of(2023, 1, 1),
    offenceEndDate: LocalDate? = LocalDate.of(2023, 1, 2),
    resultCode1: String? = "1067",
    futureAppearance: Boolean? = false,
    isBreach: Boolean = false,
    propertyValue: BigDecimal? = null,
  ) = OffenderChargeRequest(
    offenceCode = offenceCode,
    offenceDate = offenceDate,
    offenceEndDate = offenceEndDate,
    resultCode1 = resultCode1,
    futureAppearance = futureAppearance,
    isBreach = isBreach,
    propertyValue = propertyValue,
  )

  private fun createCourtAppearanceRequest(
    eventDateTime: LocalDateTime = LocalDateTime.of(2023, 1, 5, 9, 0),
    courtId: String = "ABDRCT",
    courtEventType: String = "CRT",
    outcomeReasonCode: String = "1004",
    nextEventDateTime: LocalDateTime = LocalDateTime.of(2023, 2, 20, 9, 0),
    nextCourtId: String = "COURT1",
    courtEventCharges: MutableList<CourtEventChargeRequest> = mutableListOf(),
    comment: String? = "a comment",
    nextEventRequestFlag: Boolean? = null,
  ) = CourtAppearanceRequest(
    eventDateTime = eventDateTime,
    courtId = courtId,
    courtEventType = courtEventType,
    nextEventDateTime = nextEventDateTime,
    outcomeReasonCode = outcomeReasonCode,
    nextCourtId = nextCourtId,
    courtEventChargesWithOutcomes = courtEventCharges,
    comment = comment,
    nextEventRequestFlag = nextEventRequestFlag,
  )

  private fun createBreachAppearanceRequest() = CreateBreachAppearanceRequest(
    createCourtAppearanceRequest(),
    CaseIdentifierRequest(emptyList()),
  )

  private fun createOrUpdateSentence(
    category: String = "2020",
    calcType: String = "ADIMP",
    startDate: LocalDate = LocalDate.parse(aDateString),
    endDate: LocalDate? = LocalDate.parse(aLaterDateString),
    status: String = "A",
    sentenceLevel: String = "IND",
    fine: BigDecimal? = BigDecimal.valueOf(8.5),
    offenderChargeIds: MutableList<Long> = mutableListOf(),
    consecSentenceSeq: Long? = null,
    eventId: Long,
  ) = CreateOrUpdateSentenceRequest(
    startDate = startDate,
    status = status,
    endDate = endDate,
    sentenceCalcType = calcType,
    sentenceCategory = category,
    sentenceLevel = sentenceLevel,
    fine = fine,
    offenderChargeIds = offenderChargeIds,
    consecutiveToSentenceSeq = consecSentenceSeq,
    eventId = eventId,
  )

  private fun createSentenceTerm(
    sentenceTermType: String = "IMP",
    lifeSentenceFlag: Boolean = true,
    years: Int = 7,
    months: Int = 2,
    weeks: Int = 3,
    days: Int = 4,
    hours: Int = 5,
  ) = SentenceTermRequest(
    sentenceTermType = sentenceTermType,
    lifeSentenceFlag = lifeSentenceFlag,
    years = years,
    months = months,
    weeks = weeks,
    days = days,
    hours = hours,
  )

  @Nested
  @DisplayName("POST /prisoners/{offenderNo}/sentences/recall")
  inner class RecallSentences {
    @Nested
    inner class Security {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: ConvertToRecallRequest

      @BeforeEach
      fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "ADIMP",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
              }
            }
        }
        request = ConvertToRecallRequest(
          returnToCustody = null,
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "FTR_ORA",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          recallRevocationDate = LocalDate.now(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `access forbidden when no role`() {
        webTestClient.post()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.post()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.post()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: ConvertToRecallRequest

      @BeforeEach
      fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "ADIMP",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
              }
            }
        }

        request = ConvertToRecallRequest(
          returnToCustody = null,
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "FTR_ORA",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          recallRevocationDate = LocalDate.now(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `400 when category code and calc type are individually valid but not a valid combination`() {
        webTestClient.post()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request.copy(sentences = request.sentences.map { it.copy(sentenceCategory = "1880") })))
          .exchange()
          .expectStatus().isBadRequest
      }

      @Test
      fun `404 when sentence does not exist`() {
        webTestClient.post()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              request.copy(
                sentences = request.sentences.map {
                  it.copy(
                    sentenceId = SentenceId(
                      offenderBookingId = booking.bookingId,
                      sentenceSequence = 99,
                    ),
                  )
                },
              ),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage")
          .isEqualTo("Not Found: Sentence for booking ${booking.bookingId} and sentence sequence 99 not found")
      }
    }

    @Nested
    inner class RecallSentencesSuccess {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var previousBooking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence1: OffenderSentence
      private lateinit var sentence2: OffenderSentence
      private lateinit var sentence3: OffenderSentence
      private lateinit var courtCase1: CourtCase
      private lateinit var courtCase2: CourtCase
      private lateinit var offenderCharge1: OffenderCharge
      private lateinit var offenderCharge2: OffenderCharge
      private lateinit var offenderCharge3: OffenderCharge
      private lateinit var request: ConvertToRecallRequest
      private lateinit var remandAdjustment: OffenderSentenceAdjustment
      private lateinit var taggedBailAdjustment: OffenderSentenceAdjustment
      private lateinit var unusedRemandAdjustment: OffenderSentenceAdjustment
      private lateinit var ualAdjustment: OffenderKeyDateAdjustment
      private lateinit var linkedUalAdjustment: OffenderSentenceAdjustment

      @Nested
      open inner class FirstFixedTermRecall {
        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                  ualAdjustment = adjustment(adjustmentTypeCode = "UAL", active = false)
                  courtCase1 = courtCase(reportingStaff = staff, agencyId = "ABDRCT", caseSequence = 1) {
                    lateinit var courtOrder: CourtOrder
                    offenderCharge1 = offenderCharge(offenceCode = "RT88074")
                    offenderCharge2 = offenderCharge(offenceCode = "RT88074")
                    courtEvent(eventDateTime = LocalDateTime.parse("2023-01-01T10:00"), court = "ABDRCT") {
                      courtEventCharge(offenderCharge = offenderCharge1)
                    }
                    courtEvent(eventDateTime = LocalDateTime.parse("2023-01-02T10:00"), court = "LEEDYC") {
                      courtEventCharge(offenderCharge = offenderCharge1)
                      courtEventCharge(offenderCharge = offenderCharge2)
                      courtOrder = courtOrder(courtDate = LocalDate.parse("2023-01-01"))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge1)
                      term(days = 35, sentenceTermType = "IMP")
                      remandAdjustment = adjustment(adjustmentTypeCode = "RX", active = false)
                      linkedUalAdjustment = adjustment(adjustmentTypeCode = "UAL", active = false, keyDateAdjustmentId = ualAdjustment.id)
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge2)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }
                  courtCase2 = courtCase(reportingStaff = staff, agencyId = "LEICYC", caseSequence = 2) {
                    lateinit var courtOrder: CourtOrder
                    offenderCharge3 = offenderCharge(offenceCode = "RT88074")
                    courtEvent(eventDateTime = LocalDateTime.parse("2023-05-02T10:00"), court = "LEICYC") {
                      courtEventCharge(offenderCharge = offenderCharge3)
                      courtOrder = courtOrder(courtDate = LocalDate.parse("2023-05-02"))
                    }
                    sentence3 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      taggedBailAdjustment = adjustment(adjustmentTypeCode = "S240A", active = false)
                      unusedRemandAdjustment = adjustment(adjustmentTypeCode = "UR", active = false)
                      offenderSentenceCharge(offenderCharge = offenderCharge3)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }
                }
              }
          }
          request = ConvertToRecallRequest(
            returnToCustody = ReturnToCustodyRequest(
              returnToCustodyDate = LocalDate.parse("2023-01-01"),
              enteredByStaffUsername = "T.SMITH",
              recallLength = 28,
            ),
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence3.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),

            ),
            recallRevocationDate = LocalDate.now(),
          )
        }

        @Test
        fun `can recall a sentence`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
            with(offenderSentenceRepository.findById(sentence3.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence3.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }
        }

        @Test
        fun `will add a return to custody data`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent()

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          val returnToCustodyData = offenderFixedTermRecallRepository.findById(booking.bookingId).orElseThrow()
          assertThat(returnToCustodyData.returnToCustodyDate).isEqualTo(LocalDate.parse("2023-01-01"))
          assertThat(returnToCustodyData.recallLength).isEqualTo(28L)
          assertThat(returnToCustodyData.staff.id).isEqualTo(staff.id)
        }

        @Test
        fun `will not add a return to custody data with not supplied`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent()

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request.copy(returnToCustody = null)))
            .exchange()
            .expectStatus().isOk

          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent()
        }

        @Test
        fun `will update the imprisonment status`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(1)

            with(imprisonmentStatuses[0]) {
              assertThat(status?.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will update remand adjustment to recall remand and activate`() {
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(remandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("RX")
            assertThat(active).isFalse
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          with(offenderSentenceAdjustmentRepository.findByIdOrNull(remandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("RSR")
            assertThat(active).isTrue
          }
        }

        @Test
        fun `will update tagged bail adjustment to recall tagged bail`() {
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("S240A")
            assertThat(active).isFalse
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("RST")
            assertThat(active).isTrue
          }
        }

        @Test
        fun `will activate all sentence adjustments and leave key date adjustments`() {
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(unusedRemandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UR")
            assertThat(active).isFalse
          }
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(linkedUalAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UAL")
            assertThat(active).isFalse
          }
          with(offenderKeyDateAdjustmentRepository.findByIdOrNull(ualAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UAL")
            assertThat(active).isFalse
          }

          val response: ConvertToRecallResponse = webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

          with(offenderSentenceAdjustmentRepository.findByIdOrNull(unusedRemandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UR")
            assertThat(active).isTrue
          }

          // these are kept inactive
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(linkedUalAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UAL")
            assertThat(active).isFalse
          }
          with(offenderKeyDateAdjustmentRepository.findByIdOrNull(ualAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UAL")
            assertThat(active).isFalse
          }

          assertThat(response.sentenceAdjustmentsActivated).hasSize(2)
          assertThat(response.sentenceAdjustmentsActivated[0].sentenceId.offenderBookingId).isEqualTo(sentence1.id.offenderBooking.bookingId)
          assertThat(response.sentenceAdjustmentsActivated[0].sentenceId.sentenceSequence).isEqualTo(sentence1.id.sequence)
          assertThat(response.sentenceAdjustmentsActivated[0].adjustmentIds).hasSize(1)
          assertThat(response.sentenceAdjustmentsActivated[0].adjustmentIds[0]).isEqualTo(remandAdjustment.id)
          assertThat(response.sentenceAdjustmentsActivated[1].sentenceId.offenderBookingId).isEqualTo(sentence3.id.offenderBooking.bookingId)
          assertThat(response.sentenceAdjustmentsActivated[1].sentenceId.sentenceSequence).isEqualTo(sentence3.id.sequence)
          assertThat(response.sentenceAdjustmentsActivated[1].adjustmentIds).hasSize(2)
          assertThat(response.sentenceAdjustmentsActivated[1].adjustmentIds[0]).isEqualTo(taggedBailAdjustment.id)
          assertThat(response.sentenceAdjustmentsActivated[1].adjustmentIds[1]).isEqualTo(unusedRemandAdjustment.id)
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          verify(telemetryClient).trackEvent(
            eq("sentences-recalled"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              assertThat(it["sentenceSequences"]).isEqualTo("${sentence1.id.sequence}, ${sentence2.id.sequence}, ${sentence3.id.sequence}")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
              assertThat(it["clonedCourtCaseIds"]).isEmpty()
              assertThat(it["courtCaseCloned"]).isEqualTo("false")
            },
            isNull(),
          )
        }

        @Test
        fun `will create a court event when recallRevocationDate is supplied`() {
          assertThat(courtCase1.courtEvents).hasSize(2)
          assertThat(courtCase2.courtEvents).hasSize(1)

          // Set a specific recall revocation date
          val recallRevocationDate = LocalDate.parse("2023-02-15")
          val requestWithSpecificDate = request.copy(recallRevocationDate = recallRevocationDate)

          val recallResponse: ConvertToRecallResponse = webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(requestWithSpecificDate))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

          nomisDataBuilder.runInTransaction {
            // Get the court case from the sentence
            with(courtCaseRepository.findById(courtCase1.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(3)
              with(this.courtEvents.first { it.eventDate == recallRevocationDate }) {
                assertThat(eventDate).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalDate()).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalTime()).isEqualTo(LocalTime.MIDNIGHT)
                assertThat(courtEventType.code).isEqualTo("BREACH")
                assertThat(outcomeReasonCode?.code).isEqualTo("1501")
                assertThat(court.id).isEqualTo("LEEDYC")
                assertThat(courtEventCharges).extracting<Long> { it.id.offenderCharge.id }
                  .containsExactly(offenderCharge1.id, offenderCharge2.id)
                assertThat(courtEventCharges).extracting<String> { it.resultCode1!!.code }
                  .containsExactly("1501", "1501")
                assertThat(recallResponse.courtEventIds).contains(this.id)
              }
            }
            with(courtCaseRepository.findById(courtCase2.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(2)
              with(this.courtEvents.first { it.eventDate == recallRevocationDate }) {
                assertThat(eventDate).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalDate()).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalTime()).isEqualTo(LocalTime.MIDNIGHT)
                assertThat(courtEventType.code).isEqualTo("BREACH")
                assertThat(outcomeReasonCode?.code).isEqualTo("1501")
                assertThat(court.id).isEqualTo("LEICYC")
                assertThat(courtEventCharges).extracting<Long> { it.id.offenderCharge.id }
                  .containsExactly(offenderCharge3.id)
                assertThat(courtEventCharges).extracting<String> { it.resultCode1!!.code }.containsExactly("1501")
                assertThat(recallResponse.courtEventIds).contains(this.id)
              }
            }
          }
        }
      }

      @Nested
      inner class SecondFixedTermRecall {
        private lateinit var prisoner: Offender
        private lateinit var booking: OffenderBooking
        private lateinit var staff: Staff
        private lateinit var otherStaff: Staff
        private lateinit var sentence1: OffenderSentence
        private lateinit var sentence2: OffenderSentence
        private lateinit var request: ConvertToRecallRequest

        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            otherStaff = staff {
              account(username = "T.JONES")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                  fixedTermRecall(
                    returnToCustodyDate = LocalDate.parse("2022-01-05"),
                    staff = otherStaff,
                    recallLength = 14,
                  )
                  lateinit var courtOrder: CourtOrder
                  courtCase(reportingStaff = staff) {
                    val offenderCharge = offenderCharge(offenceCode = "RT88074")
                    courtEvent {
                      courtEventCharge(offenderCharge = offenderCharge)
                      courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "14FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "14FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }
                }
              }
          }
          request = ConvertToRecallRequest(
            returnToCustody = ReturnToCustodyRequest(
              returnToCustodyDate = LocalDate.parse("2024-01-01"),
              enteredByStaffUsername = "T.SMITH",
              recallLength = 28,
            ),
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),

            ),
            recallRevocationDate = LocalDate.now(),
          )
        }

        @Test
        fun `can recall a sentence`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 14 Day Fixed Term Recall")
              assertThat(status).isEqualTo("I")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 14 Day Fixed Term Recall")
              assertThat(status).isEqualTo("I")
            }
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }
        }

        @Test
        fun `will update a return to custody data`() {
          with(offenderFixedTermRecallRepository.findById(booking.bookingId).orElseThrow()) {
            assertThat(returnToCustodyDate).isEqualTo(LocalDate.parse("2022-01-05"))
            assertThat(recallLength).isEqualTo(14L)
            assertThat(staff.id).isEqualTo(otherStaff.id)
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          with(offenderFixedTermRecallRepository.findById(booking.bookingId).orElseThrow()) {
            assertThat(returnToCustodyDate).isEqualTo(LocalDate.parse("2024-01-01"))
            assertThat(recallLength).isEqualTo(28L)
            assertThat(staff.id).isEqualTo(staff.id)
          }
        }

        @Test
        fun `will update the imprisonment status`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(1)

            with(imprisonmentStatuses[0]) {
              assertThat(status?.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          verify(telemetryClient).trackEvent(
            eq("sentences-recalled"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              assertThat(it["sentenceSequences"]).isEqualTo("${sentence1.id.sequence}, ${sentence2.id.sequence}")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
            },
            isNull(),
          )
        }
      }

      @Nested
      inner class RecallOnPreviousBooking {
        private lateinit var ualAdjustment: OffenderKeyDateAdjustment
        private lateinit var linkedUalAdjustment: OffenderSentenceAdjustment

        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                }
                previousBooking = booking(agencyLocationId = "MDI") {
                  ualAdjustment = adjustment(adjustmentTypeCode = "UAL", active = false)

                  release(date = LocalDateTime.parse("2022-06-02T10:00"))
                  courtCase1 = courtCase(reportingStaff = staff, agencyId = "LEICYC", caseSequence = 1) {
                    lateinit var courtOrder: CourtOrder
                    offenderCharge1 = offenderCharge(offenceCode = "RT88074")
                    offenderCharge2 = offenderCharge(offenceCode = "LG72004")

                    courtEvent(eventDateTime = LocalDateTime.parse("2022-05-02T10:00"), court = "LEICYC") {
                      courtEventCharge(offenderCharge = offenderCharge1)
                      courtEventCharge(offenderCharge = offenderCharge2)
                      courtOrder = courtOrder(courtDate = LocalDate.parse("2022-05-02"))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      taggedBailAdjustment = adjustment(adjustmentTypeCode = "S240A", active = false)
                      unusedRemandAdjustment = adjustment(adjustmentTypeCode = "UR", active = false)
                      linkedUalAdjustment = adjustment(adjustmentTypeCode = "UAL", active = false, keyDateAdjustmentId = ualAdjustment.id)
                      offenderSentenceCharge(offenderCharge = offenderCharge1)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge2)
                      term(days = 70, sentenceTermType = "IMP")
                    }
                  }
                }
              }
          }
          request = ConvertToRecallRequest(
            returnToCustody = ReturnToCustodyRequest(
              returnToCustodyDate = LocalDate.parse("2023-01-01"),
              enteredByStaffUsername = "T.SMITH",
              recallLength = 28,
            ),
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = previousBooking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = previousBooking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),

            ),
            recallRevocationDate = LocalDate.now(),
          )
        }

        @Test
        fun `recalling a sentence on previous booking will copy it to latest booking and convert it to a recall sentence`() {
          val sentence1OnLatestBookingId = uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(booking, 1)
          val sentence2OnLatestBookingId = uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(booking, 2)

          transaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
              assertThat(offenderSentenceCharges).hasSize(1)
              assertThat(offenderSentenceCharges[0].offenderCharge.offence.id.offenceCode).isEqualTo("RT88074")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
              assertThat(offenderSentenceCharges).hasSize(1)
              assertThat(offenderSentenceCharges[0].offenderCharge.offence.id.offenceCode).isEqualTo("LG72004")
            }
          }

          // does not exist in the latest booking
          assertThat(offenderSentenceRepository.findById(sentence1OnLatestBookingId)).isEmpty
          assertThat(offenderSentenceRepository.findById(sentence2OnLatestBookingId)).isEmpty

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          // still an original sentence on previous booking
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }

            // now exists on the latest booking as now a recall sentence
            with(offenderSentenceRepository.findById(sentence1OnLatestBookingId).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
              assertThat(offenderSentenceCharges).hasSize(1)
              assertThat(offenderSentenceCharges[0].offenderCharge.offence.id.offenceCode).isEqualTo("RT88074")
            }
            with(offenderSentenceRepository.findById(sentence2OnLatestBookingId).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
              assertThat(offenderSentenceCharges).hasSize(1)
              assertThat(offenderSentenceCharges[0].offenderCharge.offence.id.offenceCode).isEqualTo("LG72004")
            }
          }
        }

        @Test
        fun `will add a return to custody data on latest booking`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent()

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          val returnToCustodyData = offenderFixedTermRecallRepository.findById(booking.bookingId).orElseThrow()
          assertThat(returnToCustodyData.returnToCustodyDate).isEqualTo(LocalDate.parse("2023-01-01"))
          assertThat(returnToCustodyData.recallLength).isEqualTo(28L)
          assertThat(returnToCustodyData.staff.id).isEqualTo(staff.id)
        }

        @Test
        fun `will update the imprisonment status on latest booking`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(2)

            with(imprisonmentStatuses[1]) {
              assertThat(status?.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will copy and activate adjustments onto the latest booking`() {
          val sentence1OnLatestBookingId = uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(booking, 1)

          // on previous booking
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("S240A")
            assertThat(active).isFalse
          }
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(unusedRemandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UR")
            assertThat(active).isFalse
          }
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(linkedUalAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UAL")
            assertThat(active).isFalse
          }

          assertThat(
            offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
              offenderBooking = booking,
            ),
          ).isEmpty()
          assertThat(
            offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
              offenderBooking = previousBooking,
            ),
          ).hasSize(2)

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          // adjustment has not changed on old booking
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("S240A")
            assertThat(active).isFalse
          }
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(unusedRemandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UR")
            assertThat(active).isFalse
          }

          nomisDataBuilder.runInTransaction {
            // but now exists on the latest booking as RSR
            val adjustmentsOnLatestBooking =
              offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
                offenderBooking = booking,
              )
            assertThat(adjustmentsOnLatestBooking).hasSize(2)

            // copied and converted a S240A to an RST
            with(adjustmentsOnLatestBooking.find { it.sentenceAdjustment.id == "RST" }!!) {
              assertThat(active).isTrue
              assertThat(sentence.id).isEqualTo(sentence1OnLatestBookingId)
            }
            with(adjustmentsOnLatestBooking.find { it.sentenceAdjustment.id == "UR" }!!) {
              assertThat(active).isTrue
              assertThat(sentence.id).isEqualTo(sentence1OnLatestBookingId)
            }

            // linked UAL adjustment not copied
            assertThat(adjustmentsOnLatestBooking.find { it.sentenceAdjustment.id == "UAL" }).isNull()
          }
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          val createdCourtCase =
            courtCaseRepository.findByOffenderBookingOrderByCreateDatetimeDesc(offenderBooking = booking).first()

          verify(telemetryClient).trackEvent(
            eq("sentences-recalled"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              assertThat(it["sentenceSequences"]).isEqualTo("1, 2")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
              assertThat(it["clonedCourtCaseIds"]).isEqualTo("${createdCourtCase.id}")
              assertThat(it["courtCaseCloned"]).isEqualTo("true")
            },
            isNull(),
          )
        }

        @Test
        fun `will create a court event on the cloned court case`() {
          // Set a specific recall revocation date
          val recallRevocationDate = LocalDate.parse("2023-02-15")
          val requestWithSpecificDate = request.copy(recallRevocationDate = recallRevocationDate)

          val recallResponse: ConvertToRecallResponse = webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(requestWithSpecificDate))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

          nomisDataBuilder.runInTransaction {
            // Get the court case from the sentence
            with(courtCaseRepository.findByOffenderBookingOrderByCreateDatetimeDesc(booking).first()) {
              assertThat(this.courtEvents).hasSize(2)
              with(this.courtEvents.first { it.eventDate == recallRevocationDate }) {
                assertThat(eventDate).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalDate()).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalTime()).isEqualTo(LocalTime.MIDNIGHT)
                assertThat(courtEventType.code).isEqualTo("BREACH")
                assertThat(outcomeReasonCode?.code).isEqualTo("1501")
                assertThat(court.id).isEqualTo("LEICYC")
                assertThat(courtEventCharges).extracting<String> { it.resultCode1!!.code }
                  .containsExactly("1501", "1501")
                assertThat(recallResponse.courtEventIds).contains(this.id)
              }
            }

            // case on previous booking has not changed
            with(courtCaseRepository.findById(courtCase1.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(1)
            }
          }
        }
      }

      @Nested
      inner class RecallOnPreviousBookingAndLatestBooking {
        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                  courtCase1 = courtCase(reportingStaff = staff, agencyId = "ABDRCT", caseSequence = 1) {
                    lateinit var courtOrder: CourtOrder
                    offenderCharge1 = offenderCharge(offenceCode = HOUSE_DRAWN_VEHICLE_NOT_STOP.code, mostSeriousFlag = true)
                    offenderCharge2 = offenderCharge(offenceCode = HOUSE_DRAWN_VEHICLE_NOT_STOP.code, mostSeriousFlag = false)
                    courtEvent(eventDateTime = LocalDateTime.parse("2023-01-01T10:00"), court = "ABDRCT") {
                      courtEventCharge(offenderCharge = offenderCharge1)
                    }
                    courtEvent(eventDateTime = LocalDateTime.parse("2023-01-02T10:00"), court = "LEEDYC") {
                      courtEventCharge(offenderCharge = offenderCharge1)
                      courtEventCharge(offenderCharge = offenderCharge2)
                      courtOrder = courtOrder(courtDate = LocalDate.parse("2023-01-01"))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge1)
                      term(days = 35, sentenceTermType = "IMP")
                      remandAdjustment = adjustment(adjustmentTypeCode = "RX", active = false)
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge2)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }
                }
                previousBooking = booking(agencyLocationId = "MDI") {
                  release(date = LocalDateTime.parse("2022-06-02T10:00"))
                  courtCase2 = courtCase(reportingStaff = staff, agencyId = "LEICYC", caseSequence = 2) {
                    lateinit var courtOrder: CourtOrder
                    offenderCharge3 = offenderCharge(offenceCode = GENOCIDE.code, mostSeriousFlag = true)
                    courtEvent(eventDateTime = LocalDateTime.parse("2022-05-02T10:00"), court = "LEICYC") {
                      courtEventCharge(offenderCharge = offenderCharge3)
                      courtOrder = courtOrder(courtDate = LocalDate.parse("2022-05-02"))
                    }
                    sentence3 = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "I",
                    ) {
                      taggedBailAdjustment = adjustment(adjustmentTypeCode = "S240A", active = false)
                      unusedRemandAdjustment = adjustment(adjustmentTypeCode = "UR", active = false)
                      offenderSentenceCharge(offenderCharge = offenderCharge3)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }
                }
              }
          }
          request = ConvertToRecallRequest(
            returnToCustody = ReturnToCustodyRequest(
              returnToCustodyDate = LocalDate.parse("2023-01-01"),
              enteredByStaffUsername = "T.SMITH",
              recallLength = 28,
            ),
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = previousBooking.bookingId, sentenceSequence = sentence3.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "FTR_ORA",
              ),

            ),
            recallRevocationDate = LocalDate.now(),
          )
        }

        @Test
        fun `can recall the sentences on latest booking`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }
        }

        @Test
        fun `recalling a sentence on previous booking will move it to latest booking`() {
          val sentence3OnLatestBookingId = uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(booking, 3)
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence3.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }

            // does not exist in the latest booking
            assertThat(offenderSentenceRepository.findById(sentence3OnLatestBookingId)).isEmpty
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          // still an original sentence on previous booking
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence3.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
            // now exists on the latest booking as now a recall sentence
            with(offenderSentenceRepository.findById(sentence3OnLatestBookingId).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }
        }

        @Test
        fun `will add a return to custody data on latest booking`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent()

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          val returnToCustodyData = offenderFixedTermRecallRepository.findById(booking.bookingId).orElseThrow()
          assertThat(returnToCustodyData.returnToCustodyDate).isEqualTo(LocalDate.parse("2023-01-01"))
          assertThat(returnToCustodyData.recallLength).isEqualTo(28L)
          assertThat(returnToCustodyData.staff.id).isEqualTo(staff.id)
        }

        @Test
        fun `will update the imprisonment status on latest booking`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(2)

            with(imprisonmentStatuses[1]) {
              assertThat(status?.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will keep old booking adjustments but create and activate them on latest booking`() {
          val sentence3OnLatestBookingId = uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId(booking, 3)

          // already on latest booking
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(remandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("RX")
            assertThat(active).isFalse
          }

          // on previous booking
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("S240A")
            assertThat(active).isFalse
          }
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(unusedRemandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UR")
            assertThat(active).isFalse
          }

          assertThat(
            offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
              offenderBooking = booking,
            ),
          ).hasSize(1)

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          // adjustment already on latest booking is activated and converted to recall equivalent
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(remandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("RSR")
            assertThat(active).isTrue
          }

          // adjustment has not changed on old booking
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("S240A")
            assertThat(active).isFalse
          }
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(unusedRemandAdjustment.id)!!) {
            assertThat(sentenceAdjustment.id).isEqualTo("UR")
            assertThat(active).isFalse
          }

          nomisDataBuilder.runInTransaction {
            // but now exists on the latest booking as RSR
            val adjustmentsOnLatestBooking =
              offenderSentenceAdjustmentRepository.findByOffenderBookingAndOffenderKeyDateAdjustmentIdIsNull(
                offenderBooking = booking,
              )
            assertThat(adjustmentsOnLatestBooking).hasSize(3)

            // copied and converted a S240A to an RST
            with(adjustmentsOnLatestBooking.find { it.sentenceAdjustment.id == "RST" }!!) {
              assertThat(active).isTrue
              assertThat(sentence.id).isEqualTo(sentence3OnLatestBookingId)
            }
            with(adjustmentsOnLatestBooking.find { it.sentenceAdjustment.id == "UR" }!!) {
              assertThat(active).isTrue
              assertThat(sentence.id).isEqualTo(sentence3OnLatestBookingId)
            }
          }
        }

        @Test
        fun `will recalculate main offence`() {
          nomisDataBuilder.runInTransaction {
            val offenderCharges = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!.courtCases.flatMap { it.offenderCharges }

            assertThat(offenderCharges.filter { it.mostSeriousFlag }).hasSize(1)
            assertThat(offenderCharges.filter { it.mostSeriousFlag }.all { it.offence.id.offenceCode == HOUSE_DRAWN_VEHICLE_NOT_STOP.code }).isTrue()
          }

          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val offenderCharges = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!.courtCases.flatMap { it.offenderCharges }
            val courtEventCharges = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!.courtCases.flatMap { it.courtEvents }.flatMap { it.courtEventCharges }

            assertThat(offenderCharges.filter { it.mostSeriousFlag }).hasSize(1)
            assertThat(offenderCharges.first { it.mostSeriousFlag }.offence.id.offenceCode).isEqualTo(GENOCIDE.code)

            assertThat(courtEventCharges.filter { it.mostSeriousFlag }).hasSize(2)
            assertThat(courtEventCharges.filter { it.mostSeriousFlag }.all { it.id.offenderCharge.offence.id.offenceCode == GENOCIDE.code }).isTrue()
          }
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          verify(telemetryClient).trackEvent(
            eq("sentences-recalled"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              // a new sentence is created so sequence one more then the previous biggest sequence
              assertThat(it["sentenceSequences"]).isEqualTo("${sentence1.id.sequence}, ${sentence2.id.sequence}, ${sentence2.id.sequence + 1}")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
              assertThat(it["clonedCourtCaseIds"]).isNotEmpty
              assertThat(it["courtCaseCloned"]).isEqualTo("true")
            },
            isNull(),
          )
        }

        @Test
        fun `will create a court event when recallRevocationDate is supplied and on the cloned court case`() {
          assertThat(courtCase1.courtEvents).hasSize(2)
          assertThat(courtCase2.courtEvents).hasSize(1)

          // Set a specific recall revocation date
          val recallRevocationDate = LocalDate.parse("2023-02-15")
          val requestWithSpecificDate = request.copy(recallRevocationDate = recallRevocationDate)

          val recallResponse: ConvertToRecallResponse = webTestClient.post()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(requestWithSpecificDate))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

          nomisDataBuilder.runInTransaction {
            // Get the court case from the sentence
            with(courtCaseRepository.findById(courtCase1.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(3)
              with(this.courtEvents.first { it.eventDate == recallRevocationDate }) {
                assertThat(eventDate).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalDate()).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalTime()).isEqualTo(LocalTime.MIDNIGHT)
                assertThat(courtEventType.code).isEqualTo("BREACH")
                assertThat(outcomeReasonCode?.code).isEqualTo("1501")
                assertThat(court.id).isEqualTo("LEEDYC")
                assertThat(courtEventCharges).extracting<Long> { it.id.offenderCharge.id }
                  .containsExactly(offenderCharge1.id, offenderCharge2.id)
                assertThat(courtEventCharges).extracting<String> { it.resultCode1!!.code }
                  .containsExactly("1501", "1501")
                assertThat(recallResponse.courtEventIds).contains(this.id)
              }
            }

            // case on previous booking not changed
            with(courtCaseRepository.findById(courtCase2.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(1)
            }

            // case on the latest booking just added has been cloned and appearance has been added
            with(courtCaseRepository.findByOffenderBookingOrderByCreateDatetimeDesc(booking).first()) {
              assertThat(this.courtEvents).hasSize(2)
              with(this.courtEvents.first { it.eventDate == recallRevocationDate }) {
                assertThat(eventDate).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalDate()).isEqualTo(recallRevocationDate)
                assertThat(getEventDateAndTime().toLocalTime()).isEqualTo(LocalTime.MIDNIGHT)
                assertThat(courtEventType.code).isEqualTo("BREACH")
                assertThat(outcomeReasonCode?.code).isEqualTo("1501")
                assertThat(court.id).isEqualTo("LEICYC")
                assertThat(courtEventCharges).extracting<String> { it.resultCode1!!.code }.containsExactly("1501")
                assertThat(recallResponse.courtEventIds).contains(this.id)
              }
            }
          }
        }
      }
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentences/recall")
  inner class UpdateRecallSentences {
    @Nested
    inner class Security {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: UpdateRecallRequest

      @BeforeEach
      fun createPrisonerAndRecallSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "FTR_ORA",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
                fixedTermRecall(
                  staff = staff,
                )
              }
            }
        }
        request = UpdateRecallRequest(
          returnToCustody = null,
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "LR",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          recallRevocationDate = LocalDate.now(),
          beachCourtEventIds = emptyList(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: UpdateRecallRequest

      @BeforeEach
      fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "FTR_ORA",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
              }
            }
        }

        request = UpdateRecallRequest(
          returnToCustody = null,
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "LR",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          recallRevocationDate = LocalDate.now(),
          beachCourtEventIds = emptyList(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `400 when category code and calc type are individually valid but not a valid combination`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request.copy(sentences = request.sentences.map { it.copy(sentenceCategory = "1880") })))
          .exchange()
          .expectStatus().isBadRequest
      }

      @Test
      fun `404 when sentence does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              request.copy(
                sentences = request.sentences.map {
                  it.copy(
                    sentenceId = SentenceId(
                      offenderBookingId = booking.bookingId,
                      sentenceSequence = 99,
                    ),
                  )
                },
              ),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage")
          .isEqualTo("Not Found: Sentence for booking ${booking.bookingId} and sentence sequence 99 not found")
      }
    }

    @Nested
    inner class UpdateRecallSentencesSuccess {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence1: OffenderSentence
      private lateinit var sentence2: OffenderSentence
      private lateinit var sentence3: OffenderSentence
      private lateinit var sentenceRemovedFromRecall: OffenderSentence
      private lateinit var sentenceToBeAddedToRecall: OffenderSentence
      private lateinit var request: UpdateRecallRequest
      private lateinit var breachCourtEvent: CourtEvent
      private lateinit var breachCourtEventFromRemovedCase: CourtEvent
      private lateinit var caseToBeAddedToRecall: CourtCase
      val recallRevocationDate: LocalDate = LocalDate.parse("2023-06-06")

      @Nested
      inner class FirstFixedTermRecall {
        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                  lateinit var courtOrder: CourtOrder
                  courtCase(reportingStaff = staff) {
                    val offenderCharge = offenderCharge(offenceCode = "RT88074")
                    courtEvent {
                      courtEventCharge(offenderCharge = offenderCharge)
                      courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    sentence3 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    breachCourtEvent = courtEvent(
                      courtEventType = RECALL_BREACH_HEARING,
                      outcomeReasonCode = RECALL_TO_PRISON,
                      eventDateTime = LocalDate.parse("2023-01-01").atStartOfDay(),
                    ) {
                      courtEventCharge(offenderCharge = offenderCharge, resultCode1 = RECALL_TO_PRISON)
                      courtOrder(courtDate = LocalDate.parse("2023-01-01"))
                    }
                  }
                  courtCase(reportingStaff = staff, caseSequence = 2) {
                    val offenderCharge = offenderCharge(offenceCode = "RT88074")
                    courtEvent {
                      courtEventCharge(offenderCharge = offenderCharge)
                      courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                    }
                    breachCourtEventFromRemovedCase = courtEvent(
                      courtEventType = RECALL_BREACH_HEARING,
                      outcomeReasonCode = RECALL_TO_PRISON,
                      eventDateTime = LocalDate.parse("2023-01-01").atStartOfDay(),
                    ) {
                      courtEventCharge(offenderCharge = offenderCharge, resultCode1 = RECALL_TO_PRISON)
                      courtOrder(courtDate = LocalDate.parse("2023-01-01"))
                    }
                    sentenceRemovedFromRecall = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }
                  caseToBeAddedToRecall = courtCase(reportingStaff = staff, caseSequence = 3) {
                    val offenderCharge = offenderCharge(offenceCode = "RT88074")
                    courtEvent {
                      courtEventCharge(offenderCharge = offenderCharge)
                      courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                    }
                    sentenceToBeAddedToRecall = sentence(
                      category = "2020",
                      calculationType = "ADIMP",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                  }

                  fixedTermRecall(staff = staff)
                }
              }
          }
          request = UpdateRecallRequest(
            returnToCustody = null,
            beachCourtEventIds = listOf(breachCourtEvent.id, breachCourtEventFromRemovedCase.id),
            recallRevocationDate = recallRevocationDate,
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "LR",
                active = true,
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "LR",
                // no sure this will ever happen, but lets test it just in case
                active = false,
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentenceToBeAddedToRecall.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "LR",
                active = true,
              ),
            ),
            sentencesRemoved = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentenceRemovedFromRecall.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "ADIMP",
                active = false,
              ),
            ),
          )
        }

        @Test
        fun `can update recall a sentence`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("Licence Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("Licence Recall")
              assertThat(status).isEqualTo("I")
            }
          }
        }

        @Test
        fun `will update newly added sentence to recall`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentenceToBeAddedToRecall.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
            }
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentenceToBeAddedToRecall.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("Licence Recall")
            }
          }
        }

        @Test
        fun `will update removed recall sentence back to ordinary sentence`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence3.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                request.copy(
                  sentencesRemoved = listOf(
                    RecallRelatedSentenceDetails(
                      SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence3.id.sequence),
                      sentenceCategory = "2020",
                      sentenceCalcType = "ADIMP",
                      active = false,
                    ),
                  ),
                ),
              ),
            )
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence3.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
          }
        }

        @Test
        fun `will update the breach court appearance date`() {
          with(courtEventRepository.findByIdOrNull(breachCourtEvent.id)!!) {
            assertThat(eventDate).isEqualTo(LocalDate.parse("2023-01-01"))
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          with(courtEventRepository.findByIdOrNull(breachCourtEvent.id)!!) {
            assertThat(eventDate).isEqualTo(LocalDate.parse("2023-06-06"))
          }
        }

        @Test
        fun `will delete the breach court appearance no longer associated with recall`() {
          assertThat(courtEventRepository.findByIdOrNull(breachCourtEventFromRemovedCase.id)).isNotNull

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          assertThat(courtEventRepository.findByIdOrNull(breachCourtEventFromRemovedCase.id)).isNull()
        }

        @Test
        fun `will create breach court appearance for each new court case added`() {
          nomisDataBuilder.runInTransaction {
            with(courtCaseRepository.findById(caseToBeAddedToRecall.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(1)
            }
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(courtCaseRepository.findById(caseToBeAddedToRecall.id).orElseThrow()) {
              assertThat(this.courtEvents).hasSize(2)
              with(this.courtEvents.first { it.eventDate == recallRevocationDate }) {
                assertThat(eventDate).isEqualTo(recallRevocationDate)
                assertThat(courtEventType.code).isEqualTo("BREACH")
                assertThat(outcomeReasonCode?.code).isEqualTo("1501")
                assertThat(courtEventCharges).hasSize(1)
              }
            }
          }
        }

        @Test
        fun `will remove custody data when absent`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isPresent

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent
        }

        @Test
        fun `will add a return to custody data if supplied`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isPresent

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
              BodyInserters.fromValue(
                request.copy(
                  returnToCustody = ReturnToCustodyRequest(
                    returnToCustodyDate = LocalDate.parse("2023-01-01"),
                    enteredByStaffUsername = "T.SMITH",
                    recallLength = 28,
                  ),
                ),
              ),
            )
            .exchange()
            .expectStatus().isOk

          val returnToCustodyData = offenderFixedTermRecallRepository.findById(booking.bookingId).orElseThrow()
          assertThat(returnToCustodyData.returnToCustodyDate).isEqualTo(LocalDate.parse("2023-01-01"))
          assertThat(returnToCustodyData.recallLength).isEqualTo(28L)
          assertThat(returnToCustodyData.staff.id).isEqualTo(staff.id)
        }

        @Test
        fun `will update the imprisonment status`() {
          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(1)

            with(imprisonmentStatuses[0]) {
              assertThat(status?.description).isEqualTo("Recalled to Prison from Parole (Non HDC)")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          verify(telemetryClient).trackEvent(
            eq("recall-sentences-updated"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              assertThat(it["sentenceSequences"]).isEqualTo("${sentence1.id.sequence}, ${sentence2.id.sequence}, ${sentenceToBeAddedToRecall.id.sequence}")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
              assertThat(it["breachCourtEventIds"]).isEqualTo("${breachCourtEvent.id}, ${breachCourtEventFromRemovedCase.id}")
              assertThat(it["removedBreachCourtEventIds"]).isEqualTo("${breachCourtEventFromRemovedCase.id}")
              assertThat(it["removedSentenceSequences"]).isEqualTo("${sentenceRemovedFromRecall.id.sequence}")
              assertThat(it["createdBreachCourtEventIds"]).isNotEmpty
            },
            isNull(),
          )
        }

        @Test
        fun `will return information about the breach court appearances`() {
          val response: UpdateRecallResponse = webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk.expectBodyResponse()

          assertThat(response.updatedCourtEventIds).isEqualTo(listOf(breachCourtEvent.id))
          assertThat(response.deletedCourtEventIds).isEqualTo(listOf(breachCourtEventFromRemovedCase.id))
          assertThat(response.createdCourtEventIds).hasSize(1)
        }
      }
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentences/recall/restore-original")
  inner class DeleteRecallSentences {
    @Nested
    inner class Security {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: DeleteRecallRequest

      @BeforeEach
      fun createPrisonerAndRecallSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "FTR_ORA",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
                fixedTermRecall(
                  staff = staff,
                )
              }
            }
        }
        request = DeleteRecallRequest(
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "ADIMP",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          beachCourtEventIds = emptyList(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: DeleteRecallRequest

      @BeforeEach
      fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "FTR_ORA",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
              }
            }
        }

        request = DeleteRecallRequest(
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "ADIMP",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          beachCourtEventIds = emptyList(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `400 when category code and calc type are individually valid but not a valid combination`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request.copy(sentences = request.sentences.map { it.copy(sentenceCategory = "1880") })))
          .exchange()
          .expectStatus().isBadRequest
      }

      @Test
      fun `404 when sentence does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              request.copy(
                sentences = request.sentences.map {
                  it.copy(
                    sentenceId = SentenceId(
                      offenderBookingId = booking.bookingId,
                      sentenceSequence = 99,
                    ),
                  )
                },
              ),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage")
          .isEqualTo("Not Found: Sentence for booking ${booking.bookingId} and sentence sequence 99 not found")
      }
    }

    @Nested
    inner class UpdateRecallSentencesSuccess {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence1: OffenderSentence
      private lateinit var sentence2: OffenderSentence
      private lateinit var request: DeleteRecallRequest
      private lateinit var breachCourtEvent: CourtEvent
      private lateinit var remandAdjustment: OffenderSentenceAdjustment
      private lateinit var taggedBailAdjustment: OffenderSentenceAdjustment

      @Nested
      inner class FirstFixedTermRecall {
        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                  lateinit var courtOrder: CourtOrder
                  courtCase(reportingStaff = staff) {
                    val offenderCharge = offenderCharge(offenceCode = "RT88074")
                    courtEvent {
                      courtEventCharge(offenderCharge = offenderCharge)
                      courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                      remandAdjustment = adjustment(adjustmentTypeCode = "RSR")
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                      taggedBailAdjustment = adjustment(adjustmentTypeCode = "RST")
                    }
                    breachCourtEvent = courtEvent(
                      courtEventType = RECALL_BREACH_HEARING,
                      outcomeReasonCode = RECALL_TO_PRISON,
                      eventDateTime = LocalDate.parse("2023-01-01").atStartOfDay(),
                    ) {
                      courtEventCharge(offenderCharge = offenderCharge, resultCode1 = RECALL_TO_PRISON)
                      courtOrder(courtDate = LocalDate.parse("2023-01-01"))
                    }
                  }
                  fixedTermRecall(staff = staff)
                }
              }
          }
          request = DeleteRecallRequest(
            beachCourtEventIds = listOf(breachCourtEvent.id),
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "ADIMP",
                active = false,
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "ADIMP",
                active = false,
              ),

            ),
          )
        }

        @Test
        fun `can update recall a sentence`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isFalse
              assertThat(calculationType.description).isEqualTo("Sentencing Code Standard Determinate Sentence")
              assertThat(status).isEqualTo("I")
            }
          }
        }

        @Test
        fun `will remove custody data`() {
          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isPresent

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          assertThat(offenderFixedTermRecallRepository.findById(booking.bookingId)).isNotPresent
        }

        @Test
        fun `will remove breach court appearance data`() {
          assertThat(courtEventRepository.findById(breachCourtEvent.id)).isPresent

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          assertThat(courtEventRepository.findById(breachCourtEvent.id)).isNotPresent
        }

        @Test
        fun `will update remand adjustment to recall remand`() {
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(remandAdjustment.id)!!) {
            assertThat(this.sentenceAdjustment.id).isEqualTo("RSR")
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          with(offenderSentenceAdjustmentRepository.findByIdOrNull(remandAdjustment.id)!!) {
            assertThat(this.sentenceAdjustment.id).isEqualTo("RX")
          }
        }

        @Test
        fun `will update tagged bail adjustment to recall tagged bail`() {
          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(this.sentenceAdjustment.id).isEqualTo("RST")
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          with(offenderSentenceAdjustmentRepository.findByIdOrNull(taggedBailAdjustment.id)!!) {
            assertThat(this.sentenceAdjustment.id).isEqualTo("S240A")
          }
        }

        @Test
        fun `will update the imprisonment status`() {
          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(1)

            with(imprisonmentStatuses[0]) {
              assertThat(status?.description).isEqualTo("Disposal Not Known")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-original")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          verify(telemetryClient).trackEvent(
            eq("recall-sentences-replaced"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              assertThat(it["sentenceSequences"]).isEqualTo("${sentence1.id.sequence}, ${sentence2.id.sequence}")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
            },
            isNull(),
          )
        }
      }
    }
  }

  @Nested
  @DisplayName("PUT /prisoners/{offenderNo}/sentences/recall/restore-previous")
  inner class RevertRecallSentences {
    @Nested
    inner class Security {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: RevertRecallRequest

      @BeforeEach
      fun createPrisonerAndRecallSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "FTR_ORA",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
                fixedTermRecall(
                  staff = staff,
                )
              }
            }
        }
        request = RevertRecallRequest(
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "ADIMP",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          returnToCustody = null,
          beachCourtEventIds = emptyList(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `access forbidden when no role`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
          .headers(setAuthorisation(roles = listOf()))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access forbidden with wrong role`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
          .headers(setAuthorisation(roles = listOf("ROLE_BANANAS")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isForbidden
      }

      @Test
      fun `access unauthorised with no auth token`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request))
          .exchange()
          .expectStatus().isUnauthorized
      }
    }

    @Nested
    inner class Validation {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence: OffenderSentence
      private lateinit var request: RevertRecallRequest

      @BeforeEach
      fun createPrisonerAndSentence() {
        nomisDataBuilder.build {
          staff = staff {
            account(username = "T.SMITH")
          }
          prisoner =
            offender(nomsId = "A1234AB") {
              booking = booking(agencyLocationId = "MDI") {
                lateinit var courtOrder: CourtOrder
                courtCase(reportingStaff = staff) {
                  val offenderCharge = offenderCharge(offenceCode = "RT88074")
                  courtEvent {
                    courtEventCharge(offenderCharge = offenderCharge)
                    courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                  }
                  sentence = sentence(
                    category = "2020",
                    calculationType = "FTR_ORA",
                    statusUpdateStaff = staff,
                    courtOrder = courtOrder,
                    status = "I",
                  ) {
                    offenderSentenceCharge(offenderCharge = offenderCharge)
                    term(days = 35, sentenceTermType = "IMP")
                  }
                }
              }
            }
        }

        request = RevertRecallRequest(
          sentences = listOf(
            RecallRelatedSentenceDetails(
              sentenceCategory = "2020",
              sentenceCalcType = "ADIMP",
              sentenceId = SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence.id.sequence),
            ),
          ),
          beachCourtEventIds = emptyList(),
        )
      }

      @AfterEach
      internal fun deletePrisoner() {
        repository.delete(prisoner)
        repository.delete(staff)
      }

      @Test
      fun `400 when category code and calc type are individually valid but not a valid combination`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(BodyInserters.fromValue(request.copy(sentences = request.sentences.map { it.copy(sentenceCategory = "1880") })))
          .exchange()
          .expectStatus().isBadRequest
      }

      @Test
      fun `404 when sentence does not exist`() {
        webTestClient.put()
          .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
          .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
            BodyInserters.fromValue(
              request.copy(
                sentences = request.sentences.map {
                  it.copy(
                    sentenceId = SentenceId(
                      offenderBookingId = booking.bookingId,
                      sentenceSequence = 99,
                    ),
                  )
                },
              ),
            ),
          )
          .exchange()
          .expectStatus().isNotFound
          .expectBody()
          .jsonPath("userMessage")
          .isEqualTo("Not Found: Sentence for booking ${booking.bookingId} and sentence sequence 99 not found")
      }
    }

    @Nested
    inner class RevertRecallSentencesSuccess {
      private lateinit var prisoner: Offender
      private lateinit var booking: OffenderBooking
      private lateinit var staff: Staff
      private lateinit var sentence1: OffenderSentence
      private lateinit var sentence2: OffenderSentence
      private lateinit var request: RevertRecallRequest
      private lateinit var breachCourtEvent: CourtEvent
      private lateinit var previousBreachCourtEvent: CourtEvent

      @Nested
      inner class SecondFixedTermRecall {
        @BeforeEach
        fun createPrisonerAndSentence() {
          nomisDataBuilder.build {
            staff = staff {
              account(username = "T.SMITH")
            }
            prisoner =
              offender(nomsId = "A1234AB") {
                booking = booking(agencyLocationId = "MDI") {
                  lateinit var courtOrder: CourtOrder
                  courtCase(reportingStaff = staff) {
                    val offenderCharge = offenderCharge(offenceCode = "RT88074")
                    courtEvent {
                      courtEventCharge(offenderCharge = offenderCharge)
                      courtOrder = courtOrder(courtDate = LocalDate.of(2023, 1, 1))
                    }
                    sentence1 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    sentence2 = sentence(
                      category = "2020",
                      calculationType = "FTR_ORA",
                      statusUpdateStaff = staff,
                      courtOrder = courtOrder,
                      status = "A",
                    ) {
                      offenderSentenceCharge(offenderCharge = offenderCharge)
                      term(days = 35, sentenceTermType = "IMP")
                    }
                    breachCourtEvent = courtEvent(
                      courtEventType = RECALL_BREACH_HEARING,
                      outcomeReasonCode = RECALL_TO_PRISON,
                      eventDateTime = LocalDate.parse("2023-01-01").atStartOfDay(),
                    ) {
                      courtEventCharge(offenderCharge = offenderCharge, resultCode1 = RECALL_TO_PRISON)
                      courtOrder(courtDate = LocalDate.parse("2023-01-01"))
                    }

                    previousBreachCourtEvent = courtEvent(
                      courtEventType = RECALL_BREACH_HEARING,
                      outcomeReasonCode = RECALL_TO_PRISON,
                      eventDateTime = LocalDate.parse("2022-01-01").atStartOfDay(),
                    ) {
                      courtEventCharge(offenderCharge = offenderCharge, resultCode1 = RECALL_TO_PRISON)
                      courtOrder(courtDate = LocalDate.parse("2022-01-01"))
                    }
                  }
                  fixedTermRecall(staff = staff, returnToCustodyDate = LocalDate.parse("2023-01-03"))
                }
              }
          }
          request = RevertRecallRequest(
            beachCourtEventIds = listOf(breachCourtEvent.id),
            returnToCustody = ReturnToCustodyRequest(
              returnToCustodyDate = LocalDate.parse("2022-01-03"),
              enteredByStaffUsername = "T.SMITH",
              recallLength = 28,
            ),
            sentences = listOf(
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence1.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "14FTR_ORA",
                active = true,
              ),
              RecallRelatedSentenceDetails(
                SentenceId(offenderBookingId = booking.bookingId, sentenceSequence = sentence2.id.sequence),
                sentenceCategory = "2020",
                sentenceCalcType = "14FTR_ORA",
                active = true,
              ),
            ),
          )
        }

        @Test
        fun `can update recall to previous sentence`() {
          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 28 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            with(offenderSentenceRepository.findById(sentence1.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 14 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
            with(offenderSentenceRepository.findById(sentence2.id).orElseThrow()) {
              assertThat(calculationType.isRecallSentence()).isTrue
              assertThat(calculationType.description).isEqualTo("ORA 14 Day Fixed Term Recall")
              assertThat(status).isEqualTo("A")
            }
          }
        }

        @Test
        fun `will update custody data`() {
          assertThat(offenderFixedTermRecallRepository.findByIdOrNull(booking.bookingId)!!.returnToCustodyDate).isEqualTo(
            LocalDate.parse("2023-01-03"),
          )

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          assertThat(offenderFixedTermRecallRepository.findByIdOrNull(booking.bookingId)!!.returnToCustodyDate).isEqualTo(
            LocalDate.parse("2022-01-03"),
          )
        }

        @Test
        fun `will update custody data when username is not found`() {
          assertThat(offenderFixedTermRecallRepository.findByIdOrNull(booking.bookingId)!!.staff.id).isEqualTo(
            staff.id,
          )

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request.copy(returnToCustody = request.returnToCustody!!.copy(enteredByStaffUsername = "someclientcredndentials"))))
            .exchange()
            .expectStatus().isOk

          // will be system staff ID
          assertThat(offenderFixedTermRecallRepository.findByIdOrNull(booking.bookingId)!!.staff.id).isEqualTo(
            -1,
          )
        }

        @Test
        fun `will remove breach court appearance data`() {
          assertThat(courtEventRepository.findById(breachCourtEvent.id)).isPresent
          assertThat(courtEventRepository.findById(previousBreachCourtEvent.id)).isPresent

          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          assertThat(courtEventRepository.findById(previousBreachCourtEvent.id)).isPresent
          assertThat(courtEventRepository.findById(breachCourtEvent.id)).isNotPresent
        }

        @Test
        fun `will update the imprisonment status`() {
          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          nomisDataBuilder.runInTransaction {
            val imprisonmentStatuses = offenderBookingRepository.findByIdOrNull(booking.bookingId)!!
              .imprisonmentStatuses.sortedBy { it.id.sequence }
            assertThat(imprisonmentStatuses).hasSize(1)

            with(imprisonmentStatuses[0]) {
              assertThat(status?.description).isEqualTo("ORA 14 Day Fixed Term Recall")
              assertThat(latestStatus).isTrue
            }
          }
        }

        @Test
        fun `will track telemetry for the recall`() {
          webTestClient.put()
            .uri("/prisoners/${prisoner.nomsId}/sentences/recall/restore-previous")
            .headers(setAuthorisation(roles = listOf("ROLE_NOMIS_PRISONER_API__SYNCHRONISATION__RW")))
            .contentType(MediaType.APPLICATION_JSON)
            .body(BodyInserters.fromValue(request))
            .exchange()
            .expectStatus().isOk

          verify(telemetryClient).trackEvent(
            eq("recall-sentences-reverted"),
            check {
              assertThat(it["bookingId"]).isEqualTo(booking.bookingId.toString())
              assertThat(it["sentenceSequences"]).isEqualTo("${sentence1.id.sequence}, ${sentence2.id.sequence}")
              assertThat(it["offenderNo"]).isEqualTo(prisoner.nomsId)
            },
            isNull(),
          )
        }
      }
    }
  }
}

private fun BookingCourtCaseCloneResponse.findSourceByCaseInfoNumberOrNull(reference: String) = courtCases.map { it.sourceCourtCase }.find { it.primaryCaseInfoNumber == reference }

private fun BookingCourtCaseCloneResponse.findByCaseInfoNumberOrNull(reference: String) = courtCases.map { it.courtCase }.find { it.primaryCaseInfoNumber == reference }

private fun BookingCourtCaseCloneResponse.getByCaseInfoNumber(reference: String) = findByCaseInfoNumberOrNull(reference)!!

private fun OffenderBooking?.getByCaseInfoNumber(reference: String) = this!!.courtCases.getByCaseInfoNumber(reference)
private fun OffenderBooking?.findByCaseInfoNumber(reference: String) = this!!.courtCases.find { it.primaryCaseInfoNumber == reference }

private fun List<CourtCase>.getByCaseInfoNumber(reference: String) = this.find { it.primaryCaseInfoNumber == reference }!!
