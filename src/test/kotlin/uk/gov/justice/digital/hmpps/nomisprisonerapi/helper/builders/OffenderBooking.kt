package uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders

import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.nomisprisonerapi.csra.EvaluationResultCode
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helper.builders.PartyRole.WITNESS
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Address
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AdjudicationIncident
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AdjudicationIncidentParty
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AgencyInternalLocation
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AgencyLocation
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AgencyVisitSlot
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AlertStatus
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentLevel
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentStatusType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AssessmentType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.BedAssignmentHistory
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CSIPReport
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourseActivity
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtCase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEvent
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtOrder
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.DirectionType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.IWPDocument
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.IWPTemplate
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Incentive
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.IncidentDecisionAction
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.LinkCaseTxn
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.NoteSourceCode
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Offender
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderAdmissionMovementIn
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderAlert
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderAssessment
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBelief
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBookingImage
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCaseNote
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderContactPerson
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCourtMovementIn
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCourtMovementOut
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderFixedTermRecall
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderIdentifyingMark
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderImprisonmentStatus
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderKeyDateAdjustment
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderPhysicalAttributes
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderProfile
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderProfileDetail
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderProgramProfile
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderPropertyContainer
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReleaseDetails
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReleaseMovementOut
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderRestrictions
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentence
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceCalculation
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderTapApplication
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderTapMovementIn
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderTapMovementOut
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderTransaction
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderTransferMovementOut
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderTransferScheduleOut
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderVisitBalance
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Person
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.PostingType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.PropertyContainerCode
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Staff
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SubAccountType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Visit
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.VisitOrder
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.AgencyInternalLocationRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.AgencyLocationRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBookingRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

@DslMarker
annotation class BookingDslMarker

/**
 * Movements are modelled in 2 ways:
 * - composite movements, e.g. prisonTransfer, courtMovement, tapMovement etc. These add both outbound and inbound movements
 *   and should be used when you just need a movement but don't care much about the details.
 * - single movements, e.g. transferOut, courtMovementOut, courtMovementIn etc. These add only the movement specified and
 *   should be used when you're saving the movements for assertions, or where the movement is nested in a plan / schedule.
 * Every booking automatically gets an admnission movement - if you need the prisoner to be OUT and/or inactive
 * then you'll need to add a release or tap/court movement.
 * Note that you generally only need to specify the to location of an outbound movement. The builders will attempt to
 * default the prison from the booking and inbound locations from the outbound movement or schedule.
 */
@NomisDataDslMarker
interface BookingDsl {

  fun restriction(
    restrictionType: String = "BAN",
    enteredStaff: Staff,
    authorisedStaff: Staff,
    comment: String? = null,
    effectiveDate: LocalDate = LocalDate.now(),
    expiryDate: LocalDate? = null,
    whenCreated: LocalDateTime? = null,
    whoCreated: String? = null,
    dsl: OffenderRestrictionsDsl.() -> Unit = {},
  ): OffenderRestrictions

  fun adjudicationParty(
    incident: AdjudicationIncident,
    comment: String = "They witnessed everything",
    role: PartyRole = WITNESS,
    partyAddedDate: LocalDate = LocalDate.of(2023, 5, 10),
    staff: Staff? = null,
    adjudicationNumber: Long? = null,
    actionDecision: String = IncidentDecisionAction.NO_FURTHER_ACTION_CODE,
    dsl: AdjudicationPartyDsl.() -> Unit = {},
  ): AdjudicationIncidentParty

  fun incentive(
    iepLevelCode: String = "ENT",
    userId: String? = null,
    sequence: Long = 1,
    commentText: String = "comment",
    auditModuleName: String? = null,
    iepDateTime: LocalDateTime = LocalDateTime.now(),
  ): Incentive

  fun courseAllocation(
    courseActivity: CourseActivity,
    startDate: String? = "2022-10-31",
    programStatusCode: String = "ALLOC",
    endDate: String? = null,
    endReasonCode: String? = null,
    endComment: String? = null,
    suspended: Boolean = false,
    prisonId: String? = null,
    dsl: CourseAllocationDsl.() -> Unit = { payBand() },
  ): OffenderProgramProfile

  fun csipReport(
    type: String = "INT",
    location: String = "LIB",
    areaOfWork: String = "EDU",
    reportedBy: String = "Jane Reporter",
    incidentDate: LocalDate = LocalDate.now(),
    incidentTime: LocalTime? = null,
    staffAssaulted: Boolean = false,
    staffAssaultedName: String? = null,
    releaseDate: LocalDate? = null,
    involvement: String? = null,
    concern: String? = null,
    knownReasons: String? = null,
    otherInformation: String? = null,
    referralComplete: Boolean = false,
    referralCompletedBy: String? = null,
    referralCompletedDate: LocalDate? = null,
    caseManager: String? = null,
    planReason: String? = null,
    firstCaseReviewDate: LocalDate? = null,
    logNumber: String? = null,
    dsl: CSIPReportDsl.() -> Unit = {},
  ): CSIPReport

  fun document(
    fileName: String = "doc1.txt",
    template: IWPTemplate,
    status: String = "PUBLIC",
    body: String? = null,
    dsl: IWPDocumentDsl.() -> Unit = {},
  ): IWPDocument

  fun sentence(
    calculationType: String = "ADIMP_ORA",
    category: String = "2003",
    startDate: LocalDate = LocalDate.of(2023, 1, 1),
    status: String = "I",
    sentenceLevel: String = "AGG",
    consecSequence: Int? = 2,
    courtOrder: CourtOrder? = null,
    endDate: LocalDate = LocalDate.of(2023, 1, 5),
    commentText: String? = "a sentence comment",
    absenceCount: Int? = 2,
    etdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-02"),
    mtdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-03"),
    ltdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-04"),
    ardCalculatedDate: LocalDate? = LocalDate.parse("2023-01-05"),
    crdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-06"),
    pedCalculatedDate: LocalDate? = LocalDate.parse("2023-01-07"),
    npdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-08"),
    ledCalculatedDate: LocalDate? = LocalDate.parse("2023-01-09"),
    sedCalculatedDate: LocalDate? = LocalDate.parse("2023-01-10"),
    prrdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-11"),
    tariffCalculatedDate: LocalDate? = LocalDate.parse("2023-01-12"),
    dprrdCalculatedDate: LocalDate? = LocalDate.parse("2023-01-13"),
    tusedCalculatedDate: LocalDate? = LocalDate.parse("2023-01-14"),
    aggAdjustDays: Int? = 6,
    aggSentenceSequence: Int? = 3,
    extendedDays: Int? = 4,
    counts: Int? = 5,
    statusUpdateReason: String? = "update rsn",
    statusUpdateComment: String? = "update comment",
    statusUpdateDate: LocalDate? = LocalDate.parse("2023-01-05"),
    statusUpdateStaff: Staff? = null,
    fineAmount: BigDecimal? = BigDecimal.valueOf(12.5),
    dischargeDate: LocalDate? = LocalDate.parse("2023-01-05"),
    nomSentDetailRef: Long? = 11,
    nomConsToSentDetailRef: Long? = 12,
    nomConsFromSentDetailRef: Long? = 13,
    nomConsWithSentDetailRef: Long? = 14,
    lineSequence: Int? = 1,
    hdcExclusionFlag: Boolean? = true,
    hdcExclusionReason: String? = "hdc reason",
    cjaAct: String? = "A",
    sled2Calc: LocalDate? = LocalDate.parse("2023-01-20"),
    startDate2Calc: LocalDate? = LocalDate.parse("2023-01-21"),
    dsl: OffenderSentenceDsl.() -> Unit = { },
  ): OffenderSentence

  fun adjustment(
    adjustmentTypeCode: String = "ADA",
    adjustmentDate: LocalDate = LocalDate.now(),
    // used in migration date filtering
    createdDate: LocalDateTime = LocalDateTime.now(),
    adjustmentNumberOfDays: Long = 10,
    active: Boolean = true,
    dsl: OffenderKeyDateAdjustmentDsl.() -> Unit = { },
  ): OffenderKeyDateAdjustment

  fun sentenceCalculation(
    calculationDate: LocalDateTime = LocalDateTime.now(),
    staff: Staff? = null,
    calculationReasonCode: String = "NEW",
    commentText: String? = null,
    effectiveSentenceEndDate: LocalDate? = null,
    effectiveSentenceLength: String? = null,
    judiciallyImposedSentenceLength: String? = null,
    workflowHistoryId: Long? = null,
    recordDatetime: LocalDateTime = LocalDateTime.now(),
    recordUserId: String = "TEST_USER",
    hdcedCalculatedDate: LocalDate? = null,
    hdcedOverridedDate: LocalDate? = null,
    hdcadCalculatedDate: LocalDate? = null,
    hdcadOverridedDate: LocalDate? = null,
    etdCalculatedDate: LocalDate? = null,
    etdOverridedDate: LocalDate? = null,
    mtdCalculatedDate: LocalDate? = null,
    mtdOverridedDate: LocalDate? = null,
    ltdCalculatedDate: LocalDate? = null,
    ltdOverridedDate: LocalDate? = null,
    ardCalculatedDate: LocalDate? = null,
    ardOverridedDate: LocalDate? = null,
    crdCalculatedDate: LocalDate? = null,
    crdOverridedDate: LocalDate? = null,
    pedCalculatedDate: LocalDate? = null,
    pedOverridedDate: LocalDate? = null,
    apdCalculatedDate: LocalDate? = null,
    apdOverridedDate: LocalDate? = null,
    npdCalculatedDate: LocalDate? = null,
    npdOverridedDate: LocalDate? = null,
    ledCalculatedDate: LocalDate? = null,
    ledOverridedDate: LocalDate? = null,
    sedCalculatedDate: LocalDate? = null,
    sedOverridedDate: LocalDate? = null,
    prrdCalculatedDate: LocalDate? = null,
    prrdOverridedDate: LocalDate? = null,
    tariffCalculatedDate: LocalDate? = null,
    tariffOverridedDate: LocalDate? = null,
    dprrdCalculatedDate: LocalDate? = null,
    dprrdOverridedDate: LocalDate? = null,
    tusedCalculatedDate: LocalDate? = null,
    tusedOverridedDate: LocalDate? = null,
    ersedOverridedDate: LocalDate? = null,
    tersedOverridedDate: LocalDate? = null,
    rotlOverridedDate: LocalDate? = null,
    dsl: OffenderSentenceCalculationDsl.() -> Unit = {},
  ): OffenderSentenceCalculation

  fun courtCase(
    whenCreated: LocalDateTime = LocalDateTime.now(),
    caseStatus: String = "A",
    legalCaseType: String = "A",
    beginDate: LocalDate = LocalDate.now(),
    caseSequence: Int = 1,
    caseInfoNumber: String? = "AB1",
    agencyId: String = "COURT1",
    combinedCase: CourtCase? = null,
    reportingStaff: Staff,
    statusUpdateStaff: Staff? = null,
    statusUpdateDate: LocalDate? = null,
    statusUpdateReason: String? = "a reason",
    statusUpdateComment: String? = "a comment",
    lidsCaseNumber: Int = 1,
    lidsCaseId: Int? = 2,
    lidsCombinedCaseId: Int? = 3,
    dsl: CourtCaseDsl.() -> Unit = { },
  ): CourtCase

  fun linkCases(
    sourceCourtCase: CourtCase,
    targetCourtCase: CourtCase,
    targetCourtEvent: CourtEvent,
    whenCreated: LocalDateTime = LocalDateTime.now(),
  ): List<LinkCaseTxn>

  fun courtEventOut(
    commentText: String? = "Court event comment",
    court: String = "LEEDYC",
    courtEventType: String = "TRIAL",
    eventStatusCode: String = "SCH",
    eventDateTime: LocalDateTime = LocalDateTime.of(2023, 1, 1, 10, 30),
    whenCreated: LocalDateTime? = null,
    dsl: CourtEventDsl.() -> Unit = {},
  ): CourtEvent

  fun transferScheduleOut(
    eventDate: LocalDate? = LocalDate.now().plusDays(1),
    startTime: LocalDateTime? = eventDate?.atTime(10, 0),
    eventSubType: String = "NOTR",
    eventStatus: String = "SCH",
    comment: String? = null,
    hiddenComment: String? = null,
    escort: String? = null,
    fromPrison: String = "BXI",
    toPrison: String? = "LEI",
    cancellationReasonCode: String? = null,
    dsl: OffenderTransferScheduleOutDsl.() -> Unit = {},
  ): OffenderTransferScheduleOut

  fun bedAssignmentHistory(
    sequence: Int = 1,
    livingUnitId: Long = -3009,
    assignmentDateTime: LocalDateTime = LocalDateTime.now(),
    assignmentReasonCode: String? = "ADM",
    assignmentEndDateTime: LocalDateTime? = null,
  ): BedAssignmentHistory

  fun fixedTermRecall(
    returnToCustodyDate: LocalDate = LocalDate.now(),
    comments: String? = null,
    recallLength: Long = 28,
    staff: Staff,
    dsl: OffenderFixedTermRecallDsl.() -> Unit = { },
  ): OffenderFixedTermRecall

  fun releaseDetails(
    releaseDate: LocalDate? = LocalDate.now().plusDays(7),
    comment: String? = null,
    movementReasonCode: String? = "CR",
    eventStatus: String = "SCH",
    approvedReleaseDate: LocalDate? = null,
    autoReleaseDate: LocalDate? = null,
    dtoApprovedDate: LocalDate? = null,
    dtoMidTermDate: LocalDate? = null,
    verified: Boolean = false,
  ): OffenderReleaseDetails

  fun alert(
    sequence: Long? = null,
    alertCode: String = "XA",
    typeCode: String = "X",
    date: LocalDate = LocalDate.now(),
    expiryDate: LocalDate? = null,
    authorizePersonText: String? = null,
    status: AlertStatus = AlertStatus.ACTIVE,
    commentText: String? = null,
    verifiedFlag: Boolean = false,
    createUsername: String = "SA",
    modifyUsername: String? = null,
    dsl: OffenderAlertDsl.() -> Unit = { },
  ): OffenderAlert

  fun caseNote(
    caseNoteType: String,
    caseNoteSubType: String,
    date: LocalDateTime = LocalDateTime.now(),
    author: Staff,
    caseNoteText: String,
    amendmentFlag: Boolean = false,
    noteSourceCode: NoteSourceCode = NoteSourceCode.INST,
    timeCreation: LocalDateTime? = date,
    dsl: OffenderCaseNoteDsl.() -> Unit = { },
  ): OffenderCaseNote

  fun physicalAttributes(
    heightCentimetres: Int? = 180,
    heightFeet: Int? = null,
    heightInches: Int? = null,
    weightKilograms: Int? = 80,
    weightPounds: Int? = null,
    sequence: Long? = null,
  ): OffenderPhysicalAttributes

  fun profile(
    checkDate: LocalDateTime = LocalDateTime.now(),
    sequence: Int = 1,
    dsl: OffenderProfileDsl.() -> Unit = {},
  ): OffenderProfile

  fun profileDetail(
    listSequence: Int = 99,
    profileType: String = "BUILD",
    profileCode: String? = "SMALL",
    sequence: Int = 1,
  ): OffenderProfileDetail

  /** A null [from] location is defaulted from the booking **/
  fun prisonTransfer(
    from: String? = null,
    to: String = "MDI",
    date: LocalDateTime = LocalDateTime.now(),
    arrivalDate: LocalDateTime = date.plusSeconds(1),
  ): Pair<OffenderTransferMovementOut, OffenderAdmissionMovementIn>

  /** A null [prison] is defaulted from the booking **/
  fun tapMovement(
    prison: String? = null,
    toAgency: String? = null,
    toCity: String? = null,
    toAddress: Address? = null,
    movementReason: String = "C5",
    escort: String? = null,
    date: LocalDateTime = LocalDateTime.now(),
    returnDate: LocalDateTime = date.plusSeconds(1),
  ): Pair<OffenderTapMovementOut, OffenderTapMovementIn>

  /** A null [prison] is defaulted from the booking **/
  fun courtMovement(
    prison: String? = null,
    court: String = "ABDRCT",
    movementReason: String = "CRT",
    date: LocalDateTime = LocalDateTime.now(),
    returnDate: LocalDateTime = date.plusSeconds(1),
  ): Pair<OffenderCourtMovementOut, OffenderCourtMovementIn>

  /** A null [fromPrison] is defaulted from the booking **/
  fun tapTransfer(
    fromPrison: String? = null,
    toPrison: String = "MDI",
    toAgency: String? = null,
    toCity: String? = null,
    toAddress: Address? = null,
    movementReason: String = "C5",
    escort: String? = null,
    date: LocalDateTime = LocalDateTime.now(),
    arrivalDate: LocalDateTime = date.plusSeconds(1),
  ): Pair<OffenderTapMovementOut, OffenderAdmissionMovementIn>

  /** A null [fromPrison] is defaulted from the booking **/
  fun courtTransfer(
    fromPrison: String? = null,
    toPrison: String = "MDI",
    court: String = "ABDRCT",
    date: LocalDateTime = LocalDateTime.now(),
    arrivalDate: LocalDateTime = date.plusSeconds(1),
  ): Pair<OffenderCourtMovementOut, OffenderAdmissionMovementIn>

  fun release(
    date: LocalDateTime = LocalDateTime.now(),
    movementReason: String = "CR",
    toAgency: String = "OUT",
    escort: String? = null,
    comment: String? = null,
  ): OffenderReleaseMovementOut

  /** Null [movementReason], [fromAgency] or [toPrison] are derived if not provided */
  fun receive(
    date: LocalDateTime = LocalDateTime.now(),
    movementReason: String? = null,
    fromAgency: String? = null,
    toPrison: String? = null,
    escort: String? = null,
    comment: String? = null,
  ): OffenderAdmissionMovementIn

  /** A null [fromPrison] is derived from the booking **/
  fun tapMovementOut(
    date: LocalDateTime = LocalDateTime.now(),
    fromPrison: String? = null,
    toAgency: String? = null,
    movementReason: String = "C5",
    arrestAgency: String? = null,
    escort: String? = null,
    escortText: String? = null,
    comment: String? = null,
    toCity: String? = null,
    toAddress: Address? = null,
  ): OffenderTapMovementOut

  /**
   * If [toPrison] is null it's derived from the movement out
   * If the [fromAgency]/[fromCity]/[fromAddress] are null, they are derived from the movement out
   */
  fun tapMovementIn(
    date: LocalDateTime = LocalDateTime.now(),
    fromAgency: String? = null,
    toPrison: String? = null,
    movementReason: String = "C5",
    escort: String? = null,
    escortText: String? = null,
    comment: String? = null,
    fromCity: String? = null,
    fromAddress: Address? = null,
  ): OffenderTapMovementIn

  fun courtScheduleOut(
    commentText: String? = "Court event comment",
    court: String = "ABDRCT",
    courtEventType: String = "TRIAL",
    eventStatusCode: String = "SCH",
    eventDateTime: LocalDateTime = LocalDateTime.of(2023, 1, 1, 10, 30),
    whenCreated: LocalDateTime? = null,
    dsl: CourtEventDsl.() -> Unit = {},
  ): CourtEvent

  /** A null [fromPrison] is derived from the booking **/
  fun courtMovementOut(
    date: LocalDateTime = LocalDateTime.now(),
    fromPrison: String? = null,
    toCourt: String = "ABDRCT",
    movementReason: String = "CRT",
    comment: String? = null,
  ): OffenderCourtMovementOut

  /** Null [toPrison] or [fromCourt] are derived from the booking */
  fun courtMovementIn(
    date: LocalDateTime = LocalDateTime.now(),
    toPrison: String? = null,
    fromCourt: String? = null,
    movementReason: String = "CRT",
    comment: String? = null,
  ): OffenderCourtMovementIn

  /** A null [fromPrison] is derived from the booking **/
  fun transferMovementOut(
    date: LocalDateTime = LocalDateTime.now(),
    fromPrison: String? = null,
    toPrison: String? = "MDI",
    movementReason: String = "28",
    escort: String? = null,
    comment: String? = null,
    transferScheduleOutId: Long? = null,
  ): OffenderTransferMovementOut

  fun visitBalance(
    remainingVisitOrders: Int? = 7,
    remainingPrivilegedVisitOrders: Int? = 4,
    dsl: VisitBalanceDsl.() -> Unit = {},
  ): OffenderVisitBalance

  fun visit(
    visitTypeCode: String = "SCON",
    visitStatusCode: String = "SCH",
    startDateTimeString: String = "2022-01-01T12:05",
    endDateTimeString: String = "2022-01-01T13:05",
    agyLocId: String = "MDI",
    agencyInternalLocationDescription: String? = "MDI-1-1-001",
    createdDatetime: LocalDateTime? = null,
    dsl: VisitDsl.() -> Unit = {},
  ): Visit

  fun visitOrder(
    orderNumber: Long,
    visitOrderTypeCode: String = "VO",
    visitStatusCode: String = "SCH",
    issueDate: LocalDate = LocalDate.now(),
    dsl: VisitOrderDsl.() -> Unit = {},
  ): VisitOrder

  fun officialVisit(
    visitTypeCode: String = "OFFI",
    visitStatusCode: String = "SCH",
    visitDate: LocalDate = LocalDate.parse("2022-01-01"),
    visitSlot: AgencyVisitSlot,
    comment: String? = null,
    visitorConcern: String? = null,
    overrideBanStaff: Staff? = null,
    prisonerSearchTypeCode: String? = null,
    visitOrder: VisitOrder? = null,
    dsl: VisitDsl.() -> Unit = {},
  ): Visit

  fun contact(
    person: Person,
    relationshipType: String = "FRI",
    contactType: String = "S",
    active: Boolean = true,
    nextOfKin: Boolean = false,
    emergencyContact: Boolean = false,
    approvedVisitor: Boolean = true,
    comment: String? = null,
    expiryDate: String? = null,
    whenCreated: LocalDateTime? = null,
    whoCreated: String? = null,
    dsl: OffenderContactPersonDsl.() -> Unit = {},
  ): OffenderContactPerson

  fun image(
    captureDateTime: LocalDateTime = LocalDateTime.now(),
    fullSizeImage: ByteArray = byteArrayOf(1, 2, 3),
    thumbnailImage: ByteArray = byteArrayOf(4, 5, 6),
    active: Boolean = true,
    imageSourceCode: String = "FILE",
    dsl: OffenderBookingImageDsl.() -> Unit = {},
  ): OffenderBookingImage

  fun identifyingMark(
    sequence: Long = 1,
    bodyPartCode: String = "HEAD",
    markTypeCode: String = "TAT",
    sideCode: String? = "L",
    partOrientationCode: String? = "FACE",
    commentText: String? = "head tattoo left front",
    dsl: OffenderIdentifyingMarkDsl.() -> Unit = {},
  ): OffenderIdentifyingMark

  fun belief(
    beliefCode: String,
    startDate: LocalDate = LocalDate.parse("2021-01-01"),
    endDate: LocalDate? = null,
    changeReason: Boolean? = null,
    comments: String? = null,
    verified: Boolean? = null,
    whenCreated: LocalDateTime? = null,
    whoCreated: String? = null,
    dsl: OffenderBeliefDsl.() -> Unit = {},
  ): OffenderBelief

  fun transaction(
    transactionId: Long = 1,
    transactionEntrySequence: Int = 1,
    transactionType: String,
    entryDate: LocalDate = LocalDate.parse("2025-06-01"),
    entryAmount: BigDecimal = BigDecimal.valueOf(2.34),
    subAccountType: SubAccountType,
    holdNumber: Long? = null,
    holdClearFlag: Boolean = false,
    clientUniqueRef: String = "clientUniqueRef" + Random.nextInt(),
    postingType: PostingType = PostingType.CR,
    dsl: OffenderTransactionDsl.() -> Unit = {},
  ): OffenderTransaction

  fun assessment(
    sequence: Int = 1,
    username: String,
    assessmentDate: LocalDate = LocalDate.now(),
    assessmentType: AssessmentType = AssessmentType.CSR,
    assessmentStatus: AssessmentStatusType = AssessmentStatusType.I,
    calculatedLevel: AssessmentLevel? = AssessmentLevel.STANDARD,
    overrideLevel: AssessmentLevel? = AssessmentLevel.MED,
    reviewLevel: AssessmentLevel? = AssessmentLevel.PEND,
    placementAgency: String? = null,
    overrideReasonCode: String? = null,
    evaluationResultCode: EvaluationResultCode? = EvaluationResultCode.APP,
    dsl: OffenderAssessmentDsl.() -> Unit = {},
  ): OffenderAssessment

  fun property(
    prisonId: String? = null,
    internalLocationId: Long? = null,
    active: Boolean = true,
    sealMark: String = "SEAL1234",
    containerCode: PropertyContainerCode = PropertyContainerCode.BRA,
    expiryDate: LocalDate? = null,
    proposedDisposalDate: LocalDate? = null,
    dsl: OffenderPropertyContainerDsl.() -> Unit = {},
  ): OffenderPropertyContainer

  fun tapApplication(
    eventSubType: String = "C5",
    applicationDate: LocalDateTime = LocalDateTime.now(),
    applicationTime: LocalDateTime = LocalDateTime.now(),
    fromDate: LocalDate = LocalDate.now(),
    releaseTime: LocalDateTime = LocalDateTime.now(),
    toDate: LocalDate = LocalDate.now().plusDays(1),
    returnTime: LocalDateTime = LocalDateTime.now().plusDays(1),
    applicationStatus: String = "APP-SCH",
    escort: String? = "L",
    transportType: String? = "VAN",
    comment: String? = "Some application comment",
    toAddress: Address? = null,
    prison: String = "LEI",
    toAgency: String? = "HAZLWD",
    contactPersonName: String? = null,
    applicationType: String = "SINGLE",
    tapType: String? = "RR",
    tapSubType: String? = "RDR",
    dsl: OffenderTapApplicationDsl.() -> Unit = {},
  ): OffenderTapApplication

  fun imprisonmentStatus(
    statusCode: String,
    effectiveDateTime: LocalDateTime = LocalDateTime.now(),
    expiryDate: LocalDate? = null,
    createDate: LocalDate = LocalDate.now(),
    latestStatus: Boolean = true,
  ): OffenderImprisonmentStatus
}

@Component
class BookingBuilderRepository(
  private val offenderBookingRepository: OffenderBookingRepository,
  private val agencyLocationRepository: AgencyLocationRepository,
  private val agencyInternalLocationRepository: AgencyInternalLocationRepository,
) {
  fun save(offenderBooking: OffenderBooking): OffenderBooking = offenderBookingRepository.save(offenderBooking)
  fun lookupAgencyLocation(id: String): AgencyLocation = agencyLocationRepository.findByIdOrNull(id)!!
  fun lookupAgencyInternalLocation(id: Long): AgencyInternalLocation = agencyInternalLocationRepository.findByIdOrNull(id)!!
}

@Component
class BookingBuilderFactory(
  private val repository: BookingBuilderRepository,
  private val courseAllocationBuilderFactory: CourseAllocationBuilderFactory,
  private val incentiveBuilderFactory: IncentiveBuilderFactory,
  private val adjudicationPartyBuilderFactory: AdjudicationPartyBuilderFactory,
  private val offenderSentenceBuilderFactory: OffenderSentenceBuilderFactory,
  private val courtCaseBuilderFactory: CourtCaseBuilderFactory,
  private val offenderFixedTermRecallBuilderFactory: OffenderFixedTermRecallBuilderFactory,
  private val offenderKeyDateAdjustmentBuilderFactory: OffenderKeyDateAdjustmentBuilderFactory,
  private val offenderSentenceCalculationBuilderFactory: OffenderSentenceCalculationBuilderFactory,
  private val offenderExternalMovementBuilderFactory: OffenderExternalMovementBuilderFactory,
  private val offenderAlertBuilderFactory: OffenderAlertBuilderFactory,
  private val offenderCaseNoteBuilderFactory: OffenderCaseNoteBuilderFactory,
  private val csipReportBuilderFactory: CSIPReportBuilderFactory,
  private val documentBuilderFactory: IWPDocumentBuilderFactory,
  private val offenderPhysicalAttributesBuilderFactory: OffenderPhysicalAttributesBuilderFactory,
  private val offenderProfileBuilderFactory: OffenderProfileBuilderFactory,
  private val visitBalanceBuilderFactory: VisitBalanceBuilderFactory,
  private val offenderContactPersonBuilderFactory: OffenderContactPersonBuilderFactory,
  private val visitBuilderFactory: VisitBuilderFactory,
  private val visitOrderBuilderFactory: VisitOrderBuilderFactory,
  private val profileDetailBuilderFactory: OffenderProfileDetailBuilderFactory,
  private val offenderBookingImageBuilderFactory: OffenderBookingImageBuilderFactory,
  private val offenderIdentifyingMarkBuilderFactory: OffenderIdentifyingMarkBuilderFactory,
  private val offenderBeliefBuilderFactory: OffenderBeliefBuilderFactory,
  private val offenderTransactionBuilderFactory: OffenderTransactionBuilderFactory,
  private val offenderAssessmentBuilderFactory: OffenderAssessmentBuilderFactory,
  private val offenderPropertyContainerBuilderFactory: OffenderPropertyContainerBuilderFactory,
  private val offenderRestrictionsBuilderFactory: OffenderRestrictionsBuilderFactory,
  private val offenderTapApplicationBuilderFactory: OffenderTapApplicationBuilderFactory,
  private val linkCaseTxnBuilderFactory: LinkCaseTxnBuilderFactory,
  private val courtEventBuilderFactory: CourtEventBuilderFactory,
  private val offenderTransferScheduleOutBuilderFactory: OffenderTransferScheduleOutBuilderFactory,
  private val bedAssignmentHistoryBuilderFactory: BedAssignmentHistoryBuilderFactory,
  private val offenderImprisonmentStatusBuilderFactory: OffenderImprisonmentStatusBuilderFactory,
  private val offenderReleaseDetailsBuilderFactory: OffenderReleaseDetailsBuilderFactory,
) {
  fun builder() = BookingBuilder(
    repository,
    courseAllocationBuilderFactory,
    incentiveBuilderFactory,
    adjudicationPartyBuilderFactory,
    offenderSentenceBuilderFactory,
    courtCaseBuilderFactory,
    courtEventBuilderFactory,
    offenderFixedTermRecallBuilderFactory,
    offenderKeyDateAdjustmentBuilderFactory,
    offenderSentenceCalculationBuilderFactory,
    offenderExternalMovementBuilderFactory,
    offenderAlertBuilderFactory,
    offenderCaseNoteBuilderFactory,
    csipReportBuilderFactory,
    documentBuilderFactory,
    offenderPhysicalAttributesBuilderFactory,
    offenderProfileBuilderFactory,
    visitBalanceBuilderFactory,
    offenderContactPersonBuilderFactory,
    visitBuilderFactory,
    visitOrderBuilderFactory,
    profileDetailBuilderFactory,
    offenderBookingImageBuilderFactory,
    offenderIdentifyingMarkBuilderFactory,
    offenderBeliefBuilderFactory,
    offenderTransactionBuilderFactory,
    offenderAssessmentBuilderFactory,
    offenderPropertyContainerBuilderFactory,
    offenderRestrictionsBuilderFactory,
    offenderTapApplicationBuilderFactory,
    linkCaseTxnBuilderFactory,
    offenderTransferScheduleOutBuilderFactory,
    bedAssignmentHistoryBuilderFactory,
    offenderImprisonmentStatusBuilderFactory,
    offenderReleaseDetailsBuilderFactory,
  )
}

class BookingBuilder(
  private val repository: BookingBuilderRepository,
  private val courseAllocationBuilderFactory: CourseAllocationBuilderFactory,
  private val incentiveBuilderFactory: IncentiveBuilderFactory,
  private val adjudicationPartyBuilderFactory: AdjudicationPartyBuilderFactory,
  private val offenderSentenceBuilderFactory: OffenderSentenceBuilderFactory,
  private val courtCaseBuilderFactory: CourtCaseBuilderFactory,
  private val courtEventBuilderFactory: CourtEventBuilderFactory,
  private val offenderFixedTermRecallBuilderFactory: OffenderFixedTermRecallBuilderFactory,
  private val offenderKeyDateAdjustmentBuilderFactory: OffenderKeyDateAdjustmentBuilderFactory,
  private val offenderSentenceCalculationBuilderFactory: OffenderSentenceCalculationBuilderFactory,
  private val offenderExternalMovementBuilderFactory: OffenderExternalMovementBuilderFactory,
  private val offenderAlertBuilderFactory: OffenderAlertBuilderFactory,
  private val offenderCaseNoteBuilderFactory: OffenderCaseNoteBuilderFactory,
  private val csipReportBuilderFactory: CSIPReportBuilderFactory,
  private val documentBuilderFactory: IWPDocumentBuilderFactory,
  private val offenderPhysicalAttributesBuilderFactory: OffenderPhysicalAttributesBuilderFactory,
  private val offenderProfileBuilderFactory: OffenderProfileBuilderFactory,
  private val visitBalanceBuilderFactory: VisitBalanceBuilderFactory,
  private val offenderContactPersonBuilderFactory: OffenderContactPersonBuilderFactory,
  private val visitBuilderFactory: VisitBuilderFactory,
  private val visitOrderBuilderFactory: VisitOrderBuilderFactory,
  private val profileDetailBuilderFactory: OffenderProfileDetailBuilderFactory,
  private val offenderBookingImageBuilderFactory: OffenderBookingImageBuilderFactory,
  private val offenderIdentifyingMarkBuilderFactory: OffenderIdentifyingMarkBuilderFactory,
  private val offenderBeliefBuilderFactory: OffenderBeliefBuilderFactory,
  private val offenderTransactionBuilderFactory: OffenderTransactionBuilderFactory,
  private val offenderAssessmentBuilderFactory: OffenderAssessmentBuilderFactory,
  private val offenderPropertyContainerBuilderFactory: OffenderPropertyContainerBuilderFactory,
  private val offenderRestrictionsBuilderFactory: OffenderRestrictionsBuilderFactory,
  private val offenderTapApplicationBuilderFactory: OffenderTapApplicationBuilderFactory,
  private val linkCaseTxnBuilderFactory: LinkCaseTxnBuilderFactory,
  private val offenderTransferScheduleOutBuilderFactory: OffenderTransferScheduleOutBuilderFactory,
  private val bedAssignmentHistoryBuilderFactory: BedAssignmentHistoryBuilderFactory,
  private val offenderImprisonmentStatusBuilderFactory: OffenderImprisonmentStatusBuilderFactory,
  private val offenderReleaseDetailsBuilderFactory: OffenderReleaseDetailsBuilderFactory,
) : BookingDsl {

  private lateinit var offenderBooking: OffenderBooking

  fun build(
    offender: Offender,
    bookingSequence: Int,
    agencyLocationCode: String,
    bookingBeginDate: LocalDateTime = LocalDateTime.now(),
    youthAdultCode: String,
    livingUnitId: Long,
  ): OffenderBooking {
    val agencyLocation = repository.lookupAgencyLocation(agencyLocationCode)
    return OffenderBooking(
      offender = offender,
      rootOffender = offender.rootOffender,
      bookingSequence = bookingSequence,
      createLocation = agencyLocation,
      location = agencyLocation,
      bookingBeginDate = bookingBeginDate,
      youthAdultCode = youthAdultCode,
      assignedLivingUnit = repository.lookupAgencyInternalLocation(livingUnitId),
      bookingStatus = "O",
      inOutStatus = "IN",
      bookNumber = "AA1234",
    )
      .also {
        offenderExternalMovementBuilderFactory.builder()
          .buildAdmissionMovementIn(
            date = bookingBeginDate,
            offenderBooking = it,
            movementReason = "N",
            fromAgency = "ABDRCT",
            toPrison = agencyLocationCode,
            escort = null,
            comment = null,
          )
      }
      .let { repository.save(it) }
      .also { offenderBooking = it }
  }

  override fun courseAllocation(
    courseActivity: CourseActivity,
    startDate: String?,
    programStatusCode: String,
    endDate: String?,
    endReasonCode: String?,
    endComment: String?,
    suspended: Boolean,
    prisonId: String?,
    dsl: CourseAllocationDsl.() -> Unit,
  ) = courseAllocationBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking,
        startDate,
        programStatusCode,
        endDate,
        endReasonCode,
        endComment,
        suspended,
        prisonId,
        courseActivity,
      )
        .also { offenderBooking.offenderProgramProfiles += it }
        .also { courseActivity.offenderProgramProfiles += it }
        .also { builder.apply(dsl) }
    }

  override fun sentence(
    calculationType: String,
    category: String,
    startDate: LocalDate,
    status: String,
    sentenceLevel: String,
    consecSequence: Int?,
    courtOrder: CourtOrder?,
    endDate: LocalDate,
    commentText: String?,
    absenceCount: Int?,
    etdCalculatedDate: LocalDate?,
    mtdCalculatedDate: LocalDate?,
    ltdCalculatedDate: LocalDate?,
    ardCalculatedDate: LocalDate?,
    crdCalculatedDate: LocalDate?,
    pedCalculatedDate: LocalDate?,
    npdCalculatedDate: LocalDate?,
    ledCalculatedDate: LocalDate?,
    sedCalculatedDate: LocalDate?,
    prrdCalculatedDate: LocalDate?,
    tariffCalculatedDate: LocalDate?,
    dprrdCalculatedDate: LocalDate?,
    tusedCalculatedDate: LocalDate?,
    aggAdjustDays: Int?,
    aggSentenceSequence: Int?,
    extendedDays: Int?,
    counts: Int?,
    statusUpdateReason: String?,
    statusUpdateComment: String?,
    statusUpdateDate: LocalDate?,
    statusUpdateStaff: Staff?,
    fineAmount: BigDecimal?,
    dischargeDate: LocalDate?,
    nomSentDetailRef: Long?,
    nomConsToSentDetailRef: Long?,
    nomConsFromSentDetailRef: Long?,
    nomConsWithSentDetailRef: Long?,
    lineSequence: Int?,
    hdcExclusionFlag: Boolean?,
    hdcExclusionReason: String?,
    cjaAct: String?,
    sled2Calc: LocalDate?,
    startDate2Calc: LocalDate?,
    dsl: OffenderSentenceDsl.() -> Unit,
  ): OffenderSentence = offenderSentenceBuilderFactory.builder()
    .let { builder ->
      builder.build(
        courtCase = null,
        calculationType = calculationType,
        category = category,
        startDate = startDate,
        status = status,
        offenderBooking = offenderBooking,
        sequence = offenderBooking.sentences.size.toLong() + 1,
        sentenceLevel = sentenceLevel,
        consecLineSequence = consecSequence,
        courtOrder = courtOrder,
        endDate = endDate,
        commentText = commentText,
        absenceCount = absenceCount,
        etdCalculatedDate = etdCalculatedDate,
        mtdCalculatedDate = mtdCalculatedDate,
        ltdCalculatedDate = ltdCalculatedDate,
        ardCalculatedDate = ardCalculatedDate,
        crdCalculatedDate = crdCalculatedDate,
        pedCalculatedDate = pedCalculatedDate,
        npdCalculatedDate = npdCalculatedDate,
        ledCalculatedDate = ledCalculatedDate,
        sedCalculatedDate = sedCalculatedDate,
        prrdCalculatedDate = prrdCalculatedDate,
        tariffCalculatedDate = tariffCalculatedDate,
        dprrdCalculatedDate = dprrdCalculatedDate,
        tusedCalculatedDate = tusedCalculatedDate,
        aggAdjustDays = aggAdjustDays,
        aggSentenceSequence = aggSentenceSequence,
        extendedDays = extendedDays,
        counts = counts,
        statusUpdateReason = statusUpdateReason,
        statusUpdateComment = statusUpdateComment,
        statusUpdateDate = statusUpdateDate,
        statusUpdateStaff = statusUpdateStaff,
        fineAmount = fineAmount,
        dischargeDate = dischargeDate,
        nomSentDetailRef = nomSentDetailRef,
        nomConsToSentDetailRef = nomConsToSentDetailRef,
        nomConsFromSentDetailRef = nomConsFromSentDetailRef,
        nomConsWithSentDetailRef = nomConsWithSentDetailRef,
        lineSequence = lineSequence,
        hdcExclusionFlag = hdcExclusionFlag,
        hdcExclusionReason = hdcExclusionReason,
        cjaAct = cjaAct,
        sled2Calc = sled2Calc,
        startDate2Calc = startDate2Calc,
      )
        .also { offenderBooking.sentences += it }
        .also { builder.apply(dsl) }
    }

  override fun csipReport(
    type: String,
    location: String,
    areaOfWork: String,
    reportedBy: String,
    incidentDate: LocalDate,
    incidentTime: LocalTime?,
    staffAssaulted: Boolean,
    staffAssaultedName: String?,
    releaseDate: LocalDate?,
    involvement: String?,
    concern: String?,
    knownReasons: String?,
    otherInformation: String?,
    referralComplete: Boolean,
    referralCompletedBy: String?,
    referralCompletedDate: LocalDate?,
    caseManager: String?,
    planReason: String?,
    firstCaseReviewDate: LocalDate?,
    logNumber: String?,
    dsl: CSIPReportDsl.() -> Unit,
  ): CSIPReport = csipReportBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        type = type,
        location = location,
        areaOfWork = areaOfWork,
        reportedBy = reportedBy,
        incidentDate = incidentDate,
        incidentTime = incidentTime,
        releaseDate = releaseDate,
        involvement = involvement,
        concern = concern,
        staffAssaulted = staffAssaulted,
        staffAssaultedName = staffAssaultedName,
        knownReasons = knownReasons,
        otherInformation = otherInformation,
        referralComplete = referralComplete,
        referralCompletedBy = referralCompletedBy,
        referralCompletedDate = referralCompletedDate,
        caseManager = caseManager,
        planReason = planReason,
        firstCaseReviewDate = firstCaseReviewDate,
        logNumber = logNumber,
      )
        .also {
          builder.apply(dsl)
        }
    }

  override fun courtCase(
    whenCreated: LocalDateTime,
    caseStatus: String,
    legalCaseType: String,
    beginDate: LocalDate,
    caseSequence: Int,
    caseInfoNumber: String?,
    agencyId: String,
    combinedCase: CourtCase?,
    reportingStaff: Staff,
    statusUpdateStaff: Staff?,
    statusUpdateDate: LocalDate?,
    statusUpdateReason: String?,
    statusUpdateComment: String?,
    lidsCaseNumber: Int,
    lidsCaseId: Int?,
    lidsCombinedCaseId: Int?,
    dsl: CourtCaseDsl.() -> Unit,
  ): CourtCase = courtCaseBuilderFactory.builder()
    .let { builder ->
      builder.build(
        whenCreated = whenCreated,
        offenderBooking = offenderBooking,
        combinedCase = combinedCase,
        caseStatus = caseStatus,
        legalCaseType = legalCaseType,
        caseSequence = caseSequence,
        beginDate = beginDate,
        caseInfoNumber = caseInfoNumber,
        agencyId = agencyId,
        statusUpdateStaff = statusUpdateStaff,
        statusUpdateDate = statusUpdateDate,
        statusUpdateComment = statusUpdateComment,
        statusUpdateReason = statusUpdateReason,
        lidsCaseNumber = lidsCaseNumber,
        lidsCaseId = lidsCaseId,
        lidsCombinedCaseId = lidsCombinedCaseId,
      )
        .also {
          builder.apply(dsl)
        }
    }

  override fun courtEventOut(
    commentText: String?,
    court: String,
    courtEventType: String,
    eventStatusCode: String,
    eventDateTime: LocalDateTime,
    whenCreated: LocalDateTime?,
    dsl: CourtEventDsl.() -> Unit,
  ) = courtEventBuilderFactory.builder().let { builder ->
    builder.build(
      commentText = commentText,
      court = court,
      courtEventType = courtEventType,
      eventStatusCode = eventStatusCode,
      outcomeReasonCode = null,
      judgeName = null,
      eventDateTime = eventDateTime,
      nextEventDateTime = null,
      offenderBooking = offenderBooking,
      courtCase = null,
      orderRequestedFlag = null,
      directionCode = DirectionType.OUT,
      whenCreated = whenCreated,
    )
      .also { builder.apply(dsl) }
  }

  override fun linkCases(
    sourceCourtCase: CourtCase,
    targetCourtCase: CourtCase,
    targetCourtEvent: CourtEvent,
    whenCreated: LocalDateTime,
  ): List<LinkCaseTxn> = linkCaseTxnBuilderFactory.builder().linkCases(
    sourceCase = sourceCourtCase,
    targetCase = targetCourtCase,
    courtEvent = targetCourtEvent,
    whenCreated = whenCreated,
  )

  override fun transferScheduleOut(
    eventDate: LocalDate?,
    startTime: LocalDateTime?,
    eventSubType: String,
    eventStatus: String,
    comment: String?,
    hiddenComment: String?,
    escort: String?,
    fromPrison: String,
    toPrison: String?,
    cancellationReasonCode: String?,
    dsl: OffenderTransferScheduleOutDsl.() -> Unit,
  ): OffenderTransferScheduleOut = offenderTransferScheduleOutBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      eventDate = eventDate,
      startTime = startTime,
      eventSubType = eventSubType,
      eventStatus = eventStatus,
      comment = comment,
      hiddenComment = hiddenComment,
      escort = escort,
      fromPrison = fromPrison,
      toPrison = toPrison,
      cancellationReasonCode = cancellationReasonCode,
    )
      .also { offenderBooking.transferScheduleOuts += it }
      .also { builder.apply(dsl) }
  }

  override fun bedAssignmentHistory(
    sequence: Int,
    livingUnitId: Long,
    assignmentDateTime: LocalDateTime,
    assignmentReasonCode: String?,
    assignmentEndDateTime: LocalDateTime?,
  ): BedAssignmentHistory = bedAssignmentHistoryBuilderFactory.builder()
    .build(
      offenderBooking = offenderBooking,
      sequence = sequence,
      livingUnitId = livingUnitId,
      assignmentDateTime = assignmentDateTime,
      assignmentReasonCode = assignmentReasonCode,
      assignmentEndDateTime = assignmentEndDateTime,
    )
    .also { offenderBooking.bedAssignmentHistories += it }

  override fun fixedTermRecall(
    returnToCustodyDate: LocalDate,
    comments: String?,
    recallLength: Long,
    staff: Staff,
    dsl: OffenderFixedTermRecallDsl.() -> Unit,
  ): OffenderFixedTermRecall = offenderFixedTermRecallBuilderFactory.builder()
    .let { builder ->
      builder.build(
        booking = offenderBooking,
        returnToCustodyDate = returnToCustodyDate,
        comments = comments,
        staff = staff,
        recallLength = recallLength,
      )
        .also {
          builder.apply(dsl)
        }
    }

  override fun releaseDetails(
    releaseDate: LocalDate?,
    comment: String?,
    movementReasonCode: String?,
    eventStatus: String,
    approvedReleaseDate: LocalDate?,
    autoReleaseDate: LocalDate?,
    dtoApprovedDate: LocalDate?,
    dtoMidTermDate: LocalDate?,
    verified: Boolean,
  ): OffenderReleaseDetails = offenderReleaseDetailsBuilderFactory.builder()
    .build(
      booking = offenderBooking,
      releaseDate = releaseDate,
      comment = comment,
      movementReasonCode = movementReasonCode,
      eventStatus = eventStatus,
      approvedReleaseDate = approvedReleaseDate,
      autoReleaseDate = autoReleaseDate,
      dtoApprovedDate = dtoApprovedDate,
      dtoMidTermDate = dtoMidTermDate,
      verified = verified,
    )
    .also { offenderBooking.releaseDetails = it }

  override fun alert(
    sequence: Long?,
    alertCode: String,
    typeCode: String,
    date: LocalDate,
    expiryDate: LocalDate?,
    authorizePersonText: String?,
    status: AlertStatus,
    commentText: String?,
    verifiedFlag: Boolean,
    createUsername: String,
    modifyUsername: String?,
    dsl: OffenderAlertDsl.() -> Unit,
  ): OffenderAlert = offenderAlertBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking,
        sequence,
        alertCode,
        typeCode,
        date,
        expiryDate,
        authorizePersonText,
        status,
        commentText,
        verifiedFlag,
        createUsername,
        modifyUsername,
      ).also {
        builder.apply(dsl)
      }
    }

  override fun caseNote(
    caseNoteType: String,
    caseNoteSubType: String,
    date: LocalDateTime,
    author: Staff,
    caseNoteText: String,
    amendmentFlag: Boolean,
    noteSourceCode: NoteSourceCode,
    timeCreation: LocalDateTime?,
    dsl: OffenderCaseNoteDsl.() -> Unit,
  ): OffenderCaseNote = offenderCaseNoteBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking,
        caseNoteType,
        caseNoteSubType,
        date,
        author,
        caseNoteText,
        amendmentFlag,
        noteSourceCode,
        timeCreation,
      ).also {
        builder.apply(dsl)
      }
    }

  override fun physicalAttributes(
    heightCentimetres: Int?,
    heightFeet: Int?,
    heightInches: Int?,
    weightKilograms: Int?,
    weightPounds: Int?,
    sequence: Long?,
  ): OffenderPhysicalAttributes = offenderPhysicalAttributesBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        sequence = sequence,
        heightCentimetres = heightCentimetres,
        heightFeet = heightFeet,
        heightInches = heightInches,
        weightKilograms = weightKilograms,
        weightPounds = weightPounds,
      ).also {
        offenderBooking.physicalAttributes += it
      }
    }

  override fun profile(
    checkDate: LocalDateTime,
    sequence: Int,
    dsl: OffenderProfileDsl.() -> Unit,
  ): OffenderProfile = offenderProfileBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        checkDate = checkDate,
        sequence = sequence,
      ).also {
        offenderBooking.profiles += it
        builder.apply(dsl)
      }
    }

  override fun profileDetail(
    listSequence: Int,
    profileType: String,
    profileCode: String?,
    sequence: Int,
  ): OffenderProfileDetail = profileDetailBuilderFactory.builder().build(
    listSequence = listSequence,
    profileTypeId = profileType,
    profileCodeId = profileCode,
    offenderBooking = offenderBooking,
    sequence = sequence,
  ).also {
    offenderBooking.profileDetails += it
  }

  override fun prisonTransfer(
    from: String?,
    to: String,
    date: LocalDateTime,
    arrivalDate: LocalDateTime,
  ): Pair<OffenderTransferMovementOut, OffenderAdmissionMovementIn> = transferMovementOut(
    date = date,
    fromPrison = from,
    toPrison = to,
  ) to receive(date = arrivalDate)

  override fun tapMovement(
    prison: String?,
    toAgency: String?,
    toCity: String?,
    toAddress: Address?,
    movementReason: String,
    escort: String?,
    date: LocalDateTime,
    returnDate: LocalDateTime,
  ): Pair<OffenderTapMovementOut, OffenderTapMovementIn> = tapMovementOut(
    date = date,
    fromPrison = prison,
    toAgency = toAgency,
    toCity = toCity,
    toAddress = toAddress,
    movementReason = movementReason,
    escort = escort,
  ) to tapMovementIn(date = returnDate, movementReason = movementReason)

  override fun courtMovement(
    prison: String?,
    court: String,
    movementReason: String,
    date: LocalDateTime,
    returnDate: LocalDateTime,
  ): Pair<OffenderCourtMovementOut, OffenderCourtMovementIn> = courtMovementOut(
    date = date,
    fromPrison = prison,
    toCourt = court,
    movementReason = movementReason,
  ) to courtMovementIn(date = returnDate, movementReason = movementReason)

  override fun tapTransfer(
    fromPrison: String?,
    toPrison: String,
    toAgency: String?,
    toCity: String?,
    toAddress: Address?,
    movementReason: String,
    escort: String?,
    date: LocalDateTime,
    arrivalDate: LocalDateTime,
  ): Pair<OffenderTapMovementOut, OffenderAdmissionMovementIn> = tapMovementOut(
    date = date,
    fromPrison = fromPrison,
    toAgency = toAgency,
    toCity = toCity,
    toAddress = toAddress,
    movementReason = movementReason,
    escort = escort,
  ) to receive(date = arrivalDate, toPrison = toPrison)

  override fun courtTransfer(
    fromPrison: String?,
    toPrison: String,
    court: String,
    date: LocalDateTime,
    arrivalDate: LocalDateTime,
  ): Pair<OffenderCourtMovementOut, OffenderAdmissionMovementIn> = courtMovementOut(
    date = date,
    fromPrison = fromPrison,
    toCourt = court,
  ) to receive(date = arrivalDate, toPrison = toPrison)

  override fun release(
    date: LocalDateTime,
    movementReason: String,
    toAgency: String,
    escort: String?,
    comment: String?,
  ): OffenderReleaseMovementOut = offenderExternalMovementBuilderFactory.builder()
    .buildReleaseMovementOut(
      offenderBooking = offenderBooking,
      date = date,
      movementReason = movementReason,
      toAgency = toAgency,
      escort = escort,
      comment = comment,
    )

  override fun receive(
    date: LocalDateTime,
    movementReason: String?,
    fromAgency: String?,
    toPrison: String?,
    escort: String?,
    comment: String?,
  ): OffenderAdmissionMovementIn = offenderExternalMovementBuilderFactory.builder()
    .let { builder ->
      val defaults = defaultAdmission()
      builder.buildAdmissionMovementIn(
        offenderBooking = offenderBooking,
        date = date,
        movementReason = movementReason ?: defaults.reason,
        fromAgency = fromAgency ?: defaults.fromAgency,
        toPrison = toPrison ?: defaults.toPrison,
        escort = escort,
        comment = comment,
      )
    }

  private data class AdmissionDefaults(val reason: String, val fromAgency: String, val toPrison: String)

  private fun defaultAdmission() = when (val previous = offenderBooking.externalMovements.maxByOrNull { it.id.sequence }) {
    is OffenderCourtMovementOut -> AdmissionDefaults("TRNCRT", previous.toAgency?.id ?: "ABDRCT", "BXI")
    is OffenderTransferMovementOut -> AdmissionDefaults("INT", previous.fromAgency?.id ?: "ABDRCT", previous.toAgency?.id ?: "BXI")
    is OffenderTapMovementOut -> AdmissionDefaults("TRNTAP", previous.toAgency?.id ?: "ABDRCT", "BXI")
    else -> AdmissionDefaults("N", "ABDRCT", "BXI")
  }

  override fun tapMovementOut(
    date: LocalDateTime,
    fromPrison: String?,
    toAgency: String?,
    movementReason: String,
    arrestAgency: String?,
    escort: String?,
    escortText: String?,
    comment: String?,
    toCity: String?,
    toAddress: Address?,
  ): OffenderTapMovementOut = offenderExternalMovementBuilderFactory.builder()
    .buildTapMovementOut(
      offenderBooking = offenderBooking,
      date = date,
      fromPrison = fromPrison ?: offenderBooking.location.id,
      toAgency = toAgency,
      movementReason = movementReason,
      arrestAgency = arrestAgency,
      escort = escort,
      escortText = escortText,
      comment = comment,
      toCity = toCity,
      toAddress = toAddress,
    )

  override fun tapMovementIn(
    date: LocalDateTime,
    fromAgency: String?,
    toPrison: String?,
    movementReason: String,
    escort: String?,
    escortText: String?,
    comment: String?,
    fromCity: String?,
    fromAddress: Address?,
  ): OffenderTapMovementIn = offenderExternalMovementBuilderFactory.builder().let { builder ->
    val previous = offenderBooking.externalMovements.maxByOrNull { it.id.sequence } as? OffenderTapMovementOut
    builder.buildTapMovementIn(
      offenderBooking = offenderBooking,
      date = date,
      fromAgency = fromAgency ?: previous?.toAgency?.id,
      toPrison = toPrison ?: previous?.fromAgency?.id ?: "BXI",
      movementReason = movementReason,
      escort = escort,
      escortText = escortText,
      comment = comment,
      fromCity = fromCity ?: previous?.toCity?.code,
      fromAddress = fromAddress ?: previous?.toAddress,
    )
  }

  override fun courtScheduleOut(
    commentText: String?,
    court: String,
    courtEventType: String,
    eventStatusCode: String,
    eventDateTime: LocalDateTime,
    whenCreated: LocalDateTime?,
    dsl: CourtEventDsl.() -> Unit,
  ) = courtEventBuilderFactory.builder().let { builder ->
    builder.build(
      commentText = commentText,
      court = court,
      courtEventType = courtEventType,
      eventStatusCode = eventStatusCode,
      eventDateTime = eventDateTime,
      offenderBooking = offenderBooking,
      directionCode = DirectionType.OUT,
      whenCreated = whenCreated,
      outcomeReasonCode = null,
      judgeName = null,
      nextEventDateTime = null,
      courtCase = null,
      orderRequestedFlag = null,
    )
      .also { builder.apply(dsl) }
  }

  override fun courtMovementOut(
    date: LocalDateTime,
    fromPrison: String?,
    toCourt: String,
    movementReason: String,
    comment: String?,
  ): OffenderCourtMovementOut = offenderExternalMovementBuilderFactory.builder()
    .buildCourtMovementOut(
      offenderBooking = offenderBooking,
      date = date,
      fromPrison = fromPrison ?: offenderBooking.location.id,
      toCourt = toCourt,
      movementReason = movementReason,
      comment = comment,
    )

  override fun courtMovementIn(
    date: LocalDateTime,
    toPrison: String?,
    fromCourt: String?,
    movementReason: String,
    comment: String?,
  ): OffenderCourtMovementIn = offenderExternalMovementBuilderFactory.builder().let { builder ->
    val previous = offenderBooking.externalMovements.maxByOrNull { it.id.sequence } as? OffenderCourtMovementOut
    builder.buildCourtMovementIn(
      offenderBooking = offenderBooking,
      date = date,
      toPrison = toPrison ?: previous?.fromAgency?.id ?: "BXI",
      fromCourt = fromCourt ?: previous?.toAgency?.id ?: "ABDRCT",
      movementReason = movementReason,
      comment = comment,
    )
  }

  override fun transferMovementOut(
    date: LocalDateTime,
    fromPrison: String?,
    toPrison: String?,
    movementReason: String,
    escort: String?,
    comment: String?,
    transferScheduleOutId: Long?,
  ): OffenderTransferMovementOut = offenderExternalMovementBuilderFactory.builder()
    .buildTransferMovementOut(
      offenderBooking = offenderBooking,
      date = date.withNano(0),
      fromPrison = fromPrison ?: offenderBooking.location.id,
      toPrison = toPrison,
      movementReason = movementReason,
      escort = escort,
      comment = comment,
      transferScheduleOutId = transferScheduleOutId,
    )

  override fun visitBalance(
    remainingVisitOrders: Int?,
    remainingPrivilegedVisitOrders: Int?,
    dsl: VisitBalanceDsl.() -> Unit,
  ): OffenderVisitBalance = visitBalanceBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        remainingVisitOrders = remainingVisitOrders,
        remainingPrivilegedVisitOrders = remainingPrivilegedVisitOrders,
      ).also {
        builder.apply(dsl)
      }
    }

  override fun visit(
    visitTypeCode: String,
    visitStatusCode: String,
    startDateTimeString: String,
    endDateTimeString: String,
    agyLocId: String,
    agencyInternalLocationDescription: String?,
    createdDatetime: LocalDateTime?,
    dsl: VisitDsl.() -> Unit,
  ): Visit = visitBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        visitTypeCode = visitTypeCode,
        visitStatusCode = visitStatusCode,
        startDateTimeString = startDateTimeString,
        endDateTimeString = endDateTimeString,
        agyLocId = agyLocId,
        agencyInternalLocationDescription = agencyInternalLocationDescription,
        visitSlot = null,
        createdDatetime = createdDatetime,
      ).also {
        offenderBooking.visits += it
        builder.apply(dsl)
      }
    }
  override fun visitOrder(
    orderNumber: Long,
    visitOrderTypeCode: String,
    visitStatusCode: String,
    issueDate: LocalDate,
    dsl: VisitOrderDsl.() -> Unit,
  ): VisitOrder = visitOrderBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        visitOrderTypeCode = visitOrderTypeCode,
        visitStatusCode = visitStatusCode,
        orderNumber = orderNumber,
        issueDate = issueDate,
      ).also {
        builder.apply(dsl)
      }
    }
  override fun officialVisit(
    visitTypeCode: String,
    visitStatusCode: String,
    visitDate: LocalDate,
    visitSlot: AgencyVisitSlot,
    comment: String?,
    visitorConcern: String?,
    overrideBanStaff: Staff?,
    prisonerSearchTypeCode: String?,
    visitOrder: VisitOrder?,
    dsl: VisitDsl.() -> Unit,
  ): Visit = visitBuilderFactory.builder()
    .let { builder ->
      builder.build(
        offenderBooking = offenderBooking,
        visitTypeCode = visitTypeCode,
        visitStatusCode = visitStatusCode,
        startDateTimeString = visitDate.atTime(visitSlot.agencyVisitTime.startTime).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
        endDateTimeString = visitDate.atTime(visitSlot.agencyVisitTime.endTime).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
        agyLocId = visitSlot.location.id,
        agencyInternalLocationDescription = visitSlot.agencyInternalLocation.description,
        visitSlot = visitSlot,
        comment = comment,
        visitorConcern = visitorConcern,
        overrideBanStaff = overrideBanStaff,
        prisonerSearchTypeCode = prisonerSearchTypeCode,
        visitOrder = visitOrder,
      ).also {
        offenderBooking.visits += it
        builder.apply(dsl)
      }
    }

  override fun restriction(
    restrictionType: String,
    enteredStaff: Staff,
    authorisedStaff: Staff,
    comment: String?,
    effectiveDate: LocalDate,
    expiryDate: LocalDate?,
    whenCreated: LocalDateTime?,
    whoCreated: String?,
    dsl: OffenderRestrictionsDsl.() -> Unit,
  ): OffenderRestrictions = offenderRestrictionsBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      restrictionType = restrictionType,
      enteredStaff = enteredStaff,
      authorisedStaff = authorisedStaff,
      comment = comment,
      effectiveDate = effectiveDate,
      expiryDate = expiryDate,
      whenCreated = whenCreated,
      whoCreated = whoCreated,
    )
      .also { offenderBooking.restrictions += it }
      .also { builder.apply(dsl) }
  }

  override fun contact(
    person: Person,
    relationshipType: String,
    contactType: String,
    active: Boolean,
    nextOfKin: Boolean,
    emergencyContact: Boolean,
    approvedVisitor: Boolean,
    comment: String?,
    expiryDate: String?,
    whenCreated: LocalDateTime?,
    whoCreated: String?,
    dsl: OffenderContactPersonDsl.() -> Unit,
  ): OffenderContactPerson = offenderContactPersonBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      person = person,
      relationshipType = relationshipType,
      contactType = contactType,
      active = active,
      nextOfKin = nextOfKin,
      emergencyContact = emergencyContact,
      approvedVisitor = approvedVisitor,
      comment = comment,
      expiryDate = expiryDate?.let { LocalDate.parse(it) },
      whenCreated = whenCreated,
      whoCreated = whoCreated,
    )
      .also { offenderBooking.contacts += it }
      .also { builder.apply(dsl) }
  }

  override fun adjustment(
    adjustmentTypeCode: String,
    adjustmentDate: LocalDate,
    createdDate: LocalDateTime,
    adjustmentNumberOfDays: Long,
    active: Boolean,
    dsl: OffenderKeyDateAdjustmentDsl.() -> Unit,
  ): OffenderKeyDateAdjustment = offenderKeyDateAdjustmentBuilderFactory.builder().let { builder ->
    builder.build(
      adjustmentTypeCode = adjustmentTypeCode,
      adjustmentDate = adjustmentDate,
      createdDate = createdDate,
      adjustmentNumberOfDays = adjustmentNumberOfDays,
      active = active,
      offenderBooking = offenderBooking,
    )
      .also { offenderBooking.keyDateAdjustments += it }
      .also { builder.apply(dsl) }
  }

  override fun sentenceCalculation(
    calculationDate: LocalDateTime,
    staff: Staff?,
    calculationReasonCode: String,
    commentText: String?,
    effectiveSentenceEndDate: LocalDate?,
    effectiveSentenceLength: String?,
    judiciallyImposedSentenceLength: String?,
    workflowHistoryId: Long?,
    recordDatetime: LocalDateTime,
    recordUserId: String,
    hdcedCalculatedDate: LocalDate?,
    hdcedOverridedDate: LocalDate?,
    hdcadCalculatedDate: LocalDate?,
    hdcadOverridedDate: LocalDate?,
    etdCalculatedDate: LocalDate?,
    etdOverridedDate: LocalDate?,
    mtdCalculatedDate: LocalDate?,
    mtdOverridedDate: LocalDate?,
    ltdCalculatedDate: LocalDate?,
    ltdOverridedDate: LocalDate?,
    ardCalculatedDate: LocalDate?,
    ardOverridedDate: LocalDate?,
    crdCalculatedDate: LocalDate?,
    crdOverridedDate: LocalDate?,
    pedCalculatedDate: LocalDate?,
    pedOverridedDate: LocalDate?,
    apdCalculatedDate: LocalDate?,
    apdOverridedDate: LocalDate?,
    npdCalculatedDate: LocalDate?,
    npdOverridedDate: LocalDate?,
    ledCalculatedDate: LocalDate?,
    ledOverridedDate: LocalDate?,
    sedCalculatedDate: LocalDate?,
    sedOverridedDate: LocalDate?,
    prrdCalculatedDate: LocalDate?,
    prrdOverridedDate: LocalDate?,
    tariffCalculatedDate: LocalDate?,
    tariffOverridedDate: LocalDate?,
    dprrdCalculatedDate: LocalDate?,
    dprrdOverridedDate: LocalDate?,
    tusedCalculatedDate: LocalDate?,
    tusedOverridedDate: LocalDate?,
    ersedOverridedDate: LocalDate?,
    tersedOverridedDate: LocalDate?,
    rotlOverridedDate: LocalDate?,
    dsl: OffenderSentenceCalculationDsl.() -> Unit,
  ): OffenderSentenceCalculation = offenderSentenceCalculationBuilderFactory.builder().let { builder ->
    builder.build(
      calculationDate = calculationDate,
      staff = staff,
      calculationReasonCode = calculationReasonCode,
      commentText = commentText,
      effectiveSentenceEndDate = effectiveSentenceEndDate,
      effectiveSentenceLength = effectiveSentenceLength,
      judiciallyImposedSentenceLength = judiciallyImposedSentenceLength,
      workflowHistoryId = workflowHistoryId,
      recordDatetime = recordDatetime,
      recordUserId = recordUserId,
      hdcedCalculatedDate = hdcedCalculatedDate,
      hdcedOverridedDate = hdcedOverridedDate,
      hdcadCalculatedDate = hdcadCalculatedDate,
      hdcadOverridedDate = hdcadOverridedDate,
      etdCalculatedDate = etdCalculatedDate,
      etdOverridedDate = etdOverridedDate,
      mtdCalculatedDate = mtdCalculatedDate,
      mtdOverridedDate = mtdOverridedDate,
      ltdCalculatedDate = ltdCalculatedDate,
      ltdOverridedDate = ltdOverridedDate,
      ardCalculatedDate = ardCalculatedDate,
      ardOverridedDate = ardOverridedDate,
      crdCalculatedDate = crdCalculatedDate,
      crdOverridedDate = crdOverridedDate,
      pedCalculatedDate = pedCalculatedDate,
      pedOverridedDate = pedOverridedDate,
      apdCalculatedDate = apdCalculatedDate,
      apdOverridedDate = apdOverridedDate,
      npdCalculatedDate = npdCalculatedDate,
      npdOverridedDate = npdOverridedDate,
      ledCalculatedDate = ledCalculatedDate,
      ledOverridedDate = ledOverridedDate,
      sedCalculatedDate = sedCalculatedDate,
      sedOverridedDate = sedOverridedDate,
      prrdCalculatedDate = prrdCalculatedDate,
      prrdOverridedDate = prrdOverridedDate,
      tariffCalculatedDate = tariffCalculatedDate,
      tariffOverridedDate = tariffOverridedDate,
      dprrdCalculatedDate = dprrdCalculatedDate,
      dprrdOverridedDate = dprrdOverridedDate,
      tusedCalculatedDate = tusedCalculatedDate,
      tusedOverridedDate = tusedOverridedDate,
      ersedOverridedDate = ersedOverridedDate,
      tersedOverridedDate = tersedOverridedDate,
      rotlOverridedDate = rotlOverridedDate,
      offenderBooking = offenderBooking,
    )
      .also { offenderBooking.sentenceCalculations += it }
      .also { builder.apply(dsl) }
  }

  override fun incentive(
    iepLevelCode: String,
    userId: String?,
    sequence: Long,
    commentText: String,
    auditModuleName: String?,
    iepDateTime: LocalDateTime,
  ) = incentiveBuilderFactory.builder()
    .build(
      offenderBooking,
      iepLevelCode,
      userId,
      sequence,
      commentText,
      auditModuleName,
      iepDateTime,
    )
    .also { offenderBooking.incentives += it }

  override fun adjudicationParty(
    incident: AdjudicationIncident,
    comment: String,
    role: PartyRole,
    partyAddedDate: LocalDate,
    staff: Staff?,
    adjudicationNumber: Long?,
    actionDecision: String,
    dsl: AdjudicationPartyDsl.() -> Unit,
  ) = adjudicationPartyBuilderFactory.builder().let { builder ->
    builder.build(
      adjudicationNumber = adjudicationNumber,
      comment = comment,
      staff = staff,
      incidentRole = role.code,
      actionDecision = actionDecision,
      partyAddedDate = partyAddedDate,
      incident = incident,
      offenderBooking = offenderBooking,
      whenCreated = LocalDateTime.now(),
      index = incident.parties.size + 1,
    )
      .also { incident.parties += it }
      .also { builder.apply(dsl) }
  }

  override fun document(
    fileName: String,
    template: IWPTemplate,
    status: String,
    body: String?,
    dsl: IWPDocumentDsl.() -> Unit,
  ) = documentBuilderFactory.builder().let { builder ->
    builder.build(
      fileName = fileName,
      offenderBooking = offenderBooking,
      status = status,
      template = template,
      body = body,
    )
      .also { offenderBooking.documents += it }
      .also { builder.apply(dsl) }
  }

  override fun image(
    captureDateTime: LocalDateTime,
    fullSizeImage: ByteArray,
    thumbnailImage: ByteArray,
    active: Boolean,
    imageSourceCode: String,
    dsl: OffenderBookingImageDsl.() -> Unit,
  ): OffenderBookingImage = offenderBookingImageBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      captureDateTime = captureDateTime,
      fullSizeImage = fullSizeImage,
      thumbnailImage = thumbnailImage,
      active = active,
      imageSourceCode = imageSourceCode,
    )
      .also { offenderBooking.images += it }
      .also { builder.apply(dsl) }
  }

  override fun identifyingMark(
    sequence: Long,
    bodyPartCode: String,
    markTypeCode: String,
    sideCode: String?,
    partOrientationCode: String?,
    commentText: String?,
    dsl: OffenderIdentifyingMarkDsl.() -> Unit,
  ): OffenderIdentifyingMark = offenderIdentifyingMarkBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      sequence = sequence,
      bodyPartCode = bodyPartCode,
      markTypeCode = markTypeCode,
      sideCode = sideCode,
      partOrientationCode = partOrientationCode,
      commentText = commentText,
    )
      .also { offenderBooking.identifyingMarks += it }
      .also { builder.apply(dsl) }
  }

  override fun belief(
    beliefCode: String,
    startDate: LocalDate,
    endDate: LocalDate?,
    changeReason: Boolean?,
    comments: String?,
    verified: Boolean?,
    whenCreated: LocalDateTime?,
    whoCreated: String?,
    dsl: OffenderBeliefDsl.() -> Unit,
  ): OffenderBelief = offenderBeliefBuilderFactory.builder().let { builder ->
    builder.build(
      booking = offenderBooking,
      offender = offenderBooking.offender,
      beliefCode = beliefCode,
      startDate = startDate,
      endDate = endDate,
      changeReason = changeReason,
      comments = comments,
      verified = verified,
      whenCreated = whenCreated,
      whoCreated = whoCreated,
    )
      .also { builder.apply(dsl) }
  }

  override fun transaction(
    transactionId: Long,
    transactionEntrySequence: Int,
    transactionType: String,
    entryDate: LocalDate,
    entryAmount: BigDecimal,
    subAccountType: SubAccountType,
    holdNumber: Long?,
    holdClearFlag: Boolean,
    clientUniqueRef: String,
    postingType: PostingType,
    dsl: OffenderTransactionDsl.() -> Unit,
  ): OffenderTransaction = offenderTransactionBuilderFactory.builder().let { builder ->
    builder.build(
      transactionId,
      transactionEntrySequence,
      offenderBooking,
      offenderBooking.offender,
      offenderBooking.location.id,
      transactionType,
      entryDate,
      createDateTime = LocalDateTime.now(),
      entryAmount,
      subAccountType,
      holdNumber,
      holdClearFlag,
      clientUniqueRef,
      postingType,
    )
      .also { builder.apply(dsl) }
  }

  override fun assessment(
    sequence: Int,
    username: String,
    assessmentDate: LocalDate,
    assessmentType: AssessmentType,
    assessmentStatus: AssessmentStatusType,
    calculatedLevel: AssessmentLevel?,
    overrideLevel: AssessmentLevel?,
    reviewLevel: AssessmentLevel?,
    placementAgency: String?,
    overrideReasonCode: String?,
    evaluationResultCode: EvaluationResultCode?,
    dsl: OffenderAssessmentDsl.() -> Unit,
  ): OffenderAssessment = offenderAssessmentBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking,
      sequence,
      username,
      assessmentDate,
      assessmentType,
      assessmentStatus,
      calculatedLevel,
      overrideLevel,
      reviewLevel,
      placementAgency,
      overrideReasonCode,
      evaluationResultCode,
    )
      .also { builder.apply(dsl) }
  }

  override fun property(
    prisonId: String?,
    internalLocationId: Long?,
    active: Boolean,
    sealMark: String,
    containerCode: PropertyContainerCode,
    expiryDate: LocalDate?,
    proposedDisposalDate: LocalDate?,
    dsl: OffenderPropertyContainerDsl.() -> Unit,
  ): OffenderPropertyContainer = offenderPropertyContainerBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking,
      prisonId ?: offenderBooking.location.id,
      internalLocationId,
      active,
      sealMark,
      containerCode,
      expiryDate,
      proposedDisposalDate,
    )
      .also { builder.apply(dsl) }
  }

  override fun tapApplication(
    eventSubType: String,
    applicationDate: LocalDateTime,
    applicationTime: LocalDateTime,
    fromDate: LocalDate,
    releaseTime: LocalDateTime,
    toDate: LocalDate,
    returnTime: LocalDateTime,
    applicationStatus: String,
    escort: String?,
    transportType: String?,
    comment: String?,
    toAddress: Address?,
    prison: String,
    toAgency: String?,
    contactPersonName: String?,
    applicationType: String,
    tapType: String?,
    tapSubType: String?,
    dsl: OffenderTapApplicationDsl.() -> Unit,
  ): OffenderTapApplication = offenderTapApplicationBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      eventSubType = eventSubType,
      applicationDate = applicationDate,
      applicationTime = applicationTime,
      fromDate = fromDate,
      releaseTime = releaseTime,
      toDate = toDate,
      returnTime = returnTime,
      applicationStatus = applicationStatus,
      escort = escort,
      transportType = transportType,
      comment = comment,
      toAddress = toAddress,
      prison = prison,
      toAgency = toAgency,
      contactPersonName = contactPersonName,
      applicationType = applicationType,
      tapType = tapType,
      tapSubType = tapSubType,
    )
      .also { offenderBooking.tapApplications += it }
      .also { builder.apply(dsl) }
  }

  override fun imprisonmentStatus(
    statusCode: String,
    effectiveDateTime: LocalDateTime,
    expiryDate: LocalDate?,
    createDate: LocalDate,
    latestStatus: Boolean,
  ): OffenderImprisonmentStatus = offenderImprisonmentStatusBuilderFactory.builder().let { builder ->
    builder.build(
      offenderBooking = offenderBooking,
      statusCode = statusCode,
      effectiveDateTime = effectiveDateTime,
      expiryDate = expiryDate,
      createDate = createDate,
      latestStatus = latestStatus,
    )
      .also { offenderBooking.imprisonmentStatuses += it }
  }
}
