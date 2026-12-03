package uk.gov.justice.digital.hmpps.nomisprisonerapi.courtsentencing

import com.microsoft.applicationinsights.TelemetryClient
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.nomisprisonerapi.audit.AuditRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.courtsentencing.ImprisonmentStatusService.Companion.ChangeType.DELETE
import uk.gov.justice.digital.hmpps.nomisprisonerapi.courtsentencing.ImprisonmentStatusService.Companion.ChangeType.UPDATE_RESULT
import uk.gov.justice.digital.hmpps.nomisprisonerapi.courtsentencing.ImprisonmentStatusService.Companion.ChangeType.UPDATE_SENTENCE
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.BadDataException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.CodeDescription
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.DependencyException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.NotFoundException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.toCodeDescription
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helpers.truncateToUtf8Length
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AgencyLocation
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CaseIdentifierType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CaseStatus
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.ChargeStatusType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtCase
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEvent
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEventCharge
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtEventChargeId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.CourtOrder
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.DirectionType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.EventStatus
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.LegalCaseType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.LinkCaseTxn
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.LinkCaseTxnId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.MovementReason
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.MovementReason.Companion.RECALL_BREACH_HEARING
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Offence
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenceId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenceResultCode
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenceResultCode.Companion.RECALL_TO_PRISON
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBooking
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCaseIdentifier
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCaseIdentifierPK
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderCharge
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderFixedTermRecall
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentence
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceCharge
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceChargeId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceTerm
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderSentenceTermId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceCalculationType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceCalculationTypeId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceCategoryType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentencePurpose
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentencePurposeId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.SentenceTermType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Staff
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.AgencyLocationRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.CourtCaseRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.CourtEventChargeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.CourtEventRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.CourtOrderRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.LinkCaseTxnRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.MergeTransactionRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenceRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenceResultCodeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBookingRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderChargeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderFixedTermRecallRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderReorderSentenceRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderSentenceRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderSentenceTermRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.ReferenceCodeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.SentenceCalculationTypeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.StaffUserAccountRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.repository.CourtOrderInsertRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.sentencingadjustments.SentencingAdjustmentService
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Service
@Transactional
class CourtSentencingService(
  private val courtCaseRepository: CourtCaseRepository,
  private val offenderRepository: OffenderRepository,
  private val offenderSentenceRepository: OffenderSentenceRepository,
  private val offenderSentenceTermRepository: OffenderSentenceTermRepository,
  private val offenderBookingRepository: OffenderBookingRepository,
  private val telemetryClient: TelemetryClient,
  private val legalCaseTypeRepository: ReferenceCodeRepository<LegalCaseType>,
  private val sentenceTermTypeRepository: ReferenceCodeRepository<SentenceTermType>,
  private val sentenceCategoryRepository: ReferenceCodeRepository<SentenceCategoryType>,
  private val caseStatusRepository: ReferenceCodeRepository<CaseStatus>,
  private val agencyLocationRepository: AgencyLocationRepository,
  private val eventStatusTypeRepository: ReferenceCodeRepository<EventStatus>,
  private val chargeStatusTypeRepository: ReferenceCodeRepository<ChargeStatusType>,
  private val movementReasonTypeRepository: ReferenceCodeRepository<MovementReason>,
  private val directionTypeRepository: ReferenceCodeRepository<DirectionType>,
  private val offenceRepository: OffenceRepository,
  private val offenderChargeRepository: OffenderChargeRepository,
  private val courtEventChargeRepository: CourtEventChargeRepository,
  private val courtEventRepository: CourtEventRepository,
  private val offenceResultCodeRepository: OffenceResultCodeRepository,
  private val courtOrderRepository: CourtOrderRepository,
  private val courtOrderInsertRepository: CourtOrderInsertRepository,
  private val sentenceCalculationTypeRepository: SentenceCalculationTypeRepository,
  private val mergeTransactionRepository: MergeTransactionRepository,
  private val staffUserAccountRepository: StaffUserAccountRepository,
  private val offenderFixedTermRecallRepository: OffenderFixedTermRecallRepository,
  private val sentencingAdjustmentService: SentencingAdjustmentService,
  private val linkCaseTxnRepository: LinkCaseTxnRepository,
  private val auditRepository: AuditRepository,
  private val imprisonmentStatusService: ImprisonmentStatusService,
  private val offenderReorderSentenceRepository: OffenderReorderSentenceRepository,
  @Value("\${spring.datasource.username}") val datasourceUsername: String,
) {
  private companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
    private const val ACTIVE_CHARGE_STATUS = "A"
    private const val PARTIAL_RESULT_CODE_INDICATOR = "P"
    private const val FINAL_RESULT_CODE_INDICATOR = "F"
    private const val MAX_COURT_EVENT_COMMENT_LENGTH = 225
  }

  fun getCourtCase(id: Long, offenderNo: String): CourtCaseResponse {
    checkOffenderExists(offenderNo)
    return courtCaseRepository.findByIdOrNull(id)?.toCourtCaseResponse()
      ?: throw NotFoundException("Court case $id not found")
  }

  fun updateCourtCase(
    offenderNo: String,
    caseId: Long,
    request: UpdateCourtCaseRequest,
  ) {
    checkOffenderExists(offenderNo)
    findCourtCase(caseId, offenderNo).also { courtCase ->
      // immigration - status only
      courtCase.caseStatus = lookupCaseStatus(request.status)

      telemetryClient.trackEvent(
        "court-case-updated",
        mapOf(
          "courtCaseId" to caseId.toString(),
          "bookingId" to courtCase.offenderBooking.bookingId.toString(),
          "offenderNo" to offenderNo,
          "status" to courtCase.caseStatus.code,
        ),
        null,
      )
    }
  }

  fun getCourtCaseForMigration(id: Long): CourtCaseResponse = courtCaseRepository.findByIdOrNull(id)?.toCourtCaseResponse()
    ?: throw NotFoundException("Court case $id not found")

  fun getCourtCasesByOffender(offenderNo: String): List<CourtCaseResponse> = courtCaseRepository.findByOffenderBookingOffenderNomsIdOrderByCreateDatetimeDesc(offenderNo)
    .map { courtCase ->
      courtCase.toCourtCaseResponse()
    }

  fun getCourtCases(offenderNo: String, idList: List<Long>): List<CourtCaseResponse> = getCourtCasesByOffender(offenderNo).filter { it.id in idList }

  fun getCourtCasesChangedByMergePrisoners(offenderNo: String): PostPrisonerMergeCaseChanges {
    val lastMerge = mergeTransactionRepository.findLatestByNomsId(offenderNo)
      ?: throw BadDataException("Prisoner $offenderNo has no merges")
    val sentencesAffected = offenderSentenceRepository.findByIdOffenderBookingBookingIdInAndAuditModuleNameAndStatusAndCourtCaseIsNotNull(listOf(lastMerge.offenderBookId1, lastMerge.offenderBookId2)).filter { it.wasDeactivatedByMerge(lastMerge.requestDate) }
    val allCases = courtCaseRepository.findByOffenderBookingOffenderNomsIdOrderByCreateDatetimeDesc(offenderNo)
    val casesDeactivatedByMerge = allCases.filter { it.wasDeactivatedByMerge(lastMerge.requestDate) }
    val sentencesInDeactivatedCases = casesDeactivatedByMerge.flatMap { it.sentences }.toSet()
    val sentencedDeactivatedInCasesNotDeactivated = sentencesAffected - sentencesInDeactivatedCases
    val casesCreated = allCases.filter { it.wasCreatedByMerge(lastMerge.requestDate) }
    return PostPrisonerMergeCaseChanges(
      courtCasesCreated = casesCreated.map { it.toCourtCaseResponse() },
      courtCasesDeactivated = casesDeactivatedByMerge.map { it.toCourtCaseResponse() },
      sentencesDeactivated = sentencedDeactivatedInCasesNotDeactivated.map { it.toSentenceResponse() },
    )
  }

  private fun CourtCase.wasDeactivatedByMerge(mergeRequestDate: LocalDateTime) = caseStatus.code == CaseStatus.INACTIVE && auditModuleName == "MERGE" && modifyDatetime != null && mergeRequestDate < modifyDatetime && mergeRequestDate > createDatetime

  private fun OffenderSentence.wasDeactivatedByMerge(mergeRequestDate: LocalDateTime) = status == "I" && auditModuleName == "MERGE" && modifyDatetime != null && mergeRequestDate < modifyDatetime && mergeRequestDate > createDatetime

  private fun CourtCase.wasCreatedByMerge(mergeRequestDate: LocalDateTime) = mergeRequestDate < createDatetime && createUsername == "SYS"

  fun getOffenderCharge(id: Long): OffenderCharge = offenderChargeRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Offender Charge $id not found")

  fun createCourtCase(offenderNo: String, request: CreateCourtCaseRequest) = findLatestBooking(offenderNo).let { booking ->

    val courtCase = courtCaseRepository.saveAndFlush(
      CourtCase(
        offenderBooking = booking,
        legalCaseType = lookupLegalCaseType(request.legalCaseType),
        beginDate = request.startDate,
        caseStatus = lookupCaseStatus(request.status),
        primaryCaseInfoNumber = request.caseReference,
        court = lookupEstablishment(request.courtId),
        caseSequence = courtCaseRepository.getNextCaseSequence(booking),
        statusUpdateReason = "A",
      ),
    )
    courtCaseRepository.saveAndFlush(courtCase)
    CreateCourtCaseResponse(
      id = courtCase.id,
      courtAppearanceIds = emptyList(),
    ).also {
      telemetryClient.trackEvent(
        "court-case-created",
        mapOf(
          "courtCaseId" to courtCase.id.toString(),
          "bookingId" to booking.bookingId.toString(),
          "offenderNo" to offenderNo,
          "court" to request.courtId,
          "legalCaseType" to request.legalCaseType,
        ),
        null,
      )
    }
  }

  fun courtCaseRepair(caseId: Long, offenderNo: String, request: CourtCaseRepairRequest) = findLatestBooking(offenderNo).let { booking ->
    deleteCourtCase(offenderNo = offenderNo, caseId = caseId)
    val primaryCaseIdentifier = request.caseReferences?.caseIdentifiers?.takeIf { it.isNotEmpty() }?.get(0)?.reference
    val courtCase =
      CourtCase(
        offenderBooking = booking,
        legalCaseType = lookupLegalCaseType(request.legalCaseType),
        beginDate = request.startDate,
        caseStatus = lookupCaseStatus(request.status),
        court = lookupEstablishment(request.courtId),
        caseSequence = courtCaseRepository.getNextCaseSequence(booking),
        primaryCaseInfoNumber = primaryCaseIdentifier,
        statusUpdateReason = "A",
      )
    courtCase.offenderCharges.addAll(
      request.offenderCharges.map {
        val resultCode =
          it.resultCode1?.let { code -> lookupOffenceResultCode(code) }
        OffenderCharge(
          courtCase = courtCase,
          offenderBooking = booking,
          offence = lookupOffence(it.offenceCode),
          offenceDate = it.offenceDate,
          offenceEndDate = it.offenceEndDate,
          resultCode1 = resultCode,
          resultCode1Indicator = resultCode?.dispositionCode,
          chargeStatus = resultCode?.chargeStatus?.let { status -> lookupChargeStatusType(status) },
        )
      },
    )
    courtCaseRepository.save(courtCase)
    courtCase.courtEvents.addAll(
      request.courtAppearances.map { appearanceRequest ->
        val courtEventType = lookupMovementReasonType(appearanceRequest.courtEventType)
        CourtEvent(
          offenderBooking = booking,
          courtCase = courtCase,
          eventDate = appearanceRequest.eventDateTime.toLocalDate(),
          startTime = appearanceRequest.eventDateTime,
          courtEventType = courtEventType,
          eventStatus = determineEventStatus(
            appearanceRequest.eventDateTime.toLocalDate(),
            booking,
          ),
          court = lookupEstablishment(appearanceRequest.courtId),
          outcomeReasonCode = appearanceRequest.outcomeReasonCode?.let { lookupOffenceResultCode(it) },
          nextEventDate = appearanceRequest.nextEventDateTime?.toLocalDate(),
          nextEventStartTime = appearanceRequest.nextEventDateTime,
          nextEventRequestFlag = appearanceRequest.nextEventRequestFlag ?: false,
          directionCode = lookupDirectionType(DirectionType.OUT),
          commentText = appearanceRequest.comment?.truncateToUtf8Length(MAX_COURT_EVENT_COMMENT_LENGTH, includeSeeDpsSuffix = true),
        ).also { courtEvent ->
          courtEventRepository.saveAndFlush(courtEvent)
          // create map of request.offenderCharges ids to the ones created on the case
          // so we can link the charges to the appearance
          val offenderChargeIdMap = request.offenderCharges.mapIndexed { idx, chargeRequest ->
            chargeRequest.id.let { it to (courtCase.offenderCharges.get(idx).id) }
          }.toMap()
          courtEvent.courtEventCharges.addAll(
            appearanceRequest.courtEventCharges.map { cec ->
              val offenderCharge = courtCase.offenderCharges.find { it.id == offenderChargeIdMap.get(cec.id) }
                ?: throw BadDataException("Offender charge ${cec.id} not found in created case")
              val resultCode = cec.resultCode1?.let { lookupOffenceResultCode(it) } ?: offenderCharge.resultCode1
              CourtEventCharge(
                CourtEventChargeId(
                  courtEvent = courtEvent,
                  offenderCharge = offenderCharge,
                ),
                offenceDate = cec.offenceDate,
                offenceEndDate = cec.offenceEndDate,
                mostSeriousFlag = offenderCharge.mostSeriousFlag,
                resultCode1 = resultCode,
                resultCode1Indicator = resultCode?.dispositionCode,
              )
            },
          )
        }
      },
    )

    refreshCourtOrder(courtEvent = courtCase.courtEvents[0], offenderNo = offenderNo)
    imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
      bookingId = booking.bookingId,
      reason = UPDATE_RESULT,
    )

    if (request.caseReferences != null) {
      val caseIdentifiersWithoutPrimary = CaseIdentifierRequest(request.caseReferences.caseIdentifiers.filter { it.reference != primaryCaseIdentifier })
      refreshCaseIdentifiers(offenderNo = offenderNo, caseId = courtCase.id, request = caseIdentifiersWithoutPrimary)
    }

    CourtCaseRepairResponse(
      caseId = courtCase.id,
      bookingId = booking.bookingId,
      courtAppearanceIds = courtCase.courtEvents.map { courtEvent -> courtEvent.id },
      offenderChargeIds = courtCase.offenderCharges.map { it.id },
    ).also { response ->
      telemetryClient.trackEvent(
        "court-case-repaired",
        mapOf(
          "courtCaseId" to courtCase.id.toString(),
          "bookingId" to booking.bookingId.toString(),
          "offenderNo" to offenderNo,
          "court" to request.courtId,
          "legalCaseType" to request.legalCaseType,
          "courtEventIds" to response.courtAppearanceIds.joinToString(","),
          "offenderChargeIds" to response.offenderChargeIds.joinToString(","),
        ),
        null,
      )
    }
  }

  fun findCourtCaseIdsByFilter(pageRequest: Pageable, courtCaseFilter: CourtCaseFilter): Page<CourtCaseIdResponse> = if (courtCaseFilter.toDateTime == null && courtCaseFilter.fromDateTime == null) {
    courtCaseRepository.findAllCourtCaseIds(pageable = pageRequest).map { CourtCaseIdResponse(it) }
  } else {
    courtCaseRepository.findAllCourtCaseIds(
      fromDateTime = courtCaseFilter.fromDateTime,
      toDateTime = courtCaseFilter.toDateTime,
      pageable = pageRequest,
    ).map { CourtCaseIdResponse(it) }
  }

  fun findCourtEventChargeIdsWithPropertyValue(pageRequest: Pageable): Page<CourtEventChargeIdResponse> = courtEventChargeRepository.findAllIdsWithPropertyValue(pageable = pageRequest)
    .map { CourtEventChargeIdResponse(offenderChargeId = it.getOffenderChargeId(), eventId = it.getEventId()) }

  fun findCourtEventChargeIdsWithPropertyValueFromId(offenderChargeId: Long, eventId: Long, pageSize: Int): CourtEventChargeIdsWithLast = courtEventChargeRepository.findAllIdsWithPropertyValueFromId(
    offenderChargeId = offenderChargeId,
    eventId = eventId,
    pageSize = pageSize,
  ).map { CourtEventChargeIdResponse(offenderChargeId = it.getOffenderChargeId(), eventId = it.getEventId()) }
    .let { ids ->
      CourtEventChargeIdsWithLast(
        courtEventChargeIds = ids,
        lastOffenderChargeId = ids.lastOrNull()?.offenderChargeId ?: offenderChargeId,
        lastEventId = ids.lastOrNull()?.eventId ?: eventId,
      )
    }

  fun findCourtCaseIdsByOffender(offenderNo: String): List<Long> = courtCaseRepository.findCourtCaseIdsForOffender(
    offenderNo = offenderNo,
  )

  // updates to charges are triggered by a separate endpoint
  fun createCourtAppearance(
    offenderNo: String,
    caseId: Long,
    request: CourtAppearanceRequest,
  ): CreateCourtAppearanceResponse {
    checkOffenderExists(offenderNo)
    findCourtCaseWithLock(caseId, offenderNo).let {
      val (courtCase, courtAppearanceRequest, clonedCourtCases) = cloneCasesIfRequired(it, request)
      val courtEventType = lookupMovementReasonType(courtAppearanceRequest.courtEventType)
      val courtEvent = CourtEvent(
        offenderBooking = courtCase.offenderBooking,
        courtCase = courtCase,
        eventDate = courtAppearanceRequest.eventDateTime.toLocalDate(),
        startTime = courtAppearanceRequest.eventDateTime,
        courtEventType = courtEventType,
        eventStatus = determineEventStatus(
          courtAppearanceRequest.eventDateTime.toLocalDate(),
          courtCase.offenderBooking,
        ),
        court = lookupEstablishment(courtAppearanceRequest.courtId),
        outcomeReasonCode = courtAppearanceRequest.outcomeReasonCode?.let { lookupOffenceResultCode(it) },
        nextEventDate = courtAppearanceRequest.nextEventDateTime?.toLocalDate(),
        nextEventStartTime = courtAppearanceRequest.nextEventDateTime,
        nextEventRequestFlag = courtAppearanceRequest.nextEventRequestFlag ?: false,
        directionCode = lookupDirectionType(DirectionType.OUT),
        commentText = courtAppearanceRequest.comment?.truncateToUtf8Length(MAX_COURT_EVENT_COMMENT_LENGTH, includeSeeDpsSuffix = true),
      )

      associateChargesWithAppearance(courtAppearanceRequest.courtEventChargesWithOutcomes, courtEvent)

      courtCase.courtEvents.add(
        courtEvent,
      )

      updateCourtIfNecessary(courtCase)

      courtEventRepository.saveAndFlush(courtEvent).let { createdCourtEvent ->
        refreshCourtOrder(courtEvent = createdCourtEvent, offenderNo = offenderNo)
        imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
          bookingId = courtCase.offenderBooking.bookingId,
          reason = UPDATE_RESULT,
        )
        return CreateCourtAppearanceResponse(
          id = createdCourtEvent.id,
          clonedCourtCases = clonedCourtCases,
        ).also { response ->
          telemetryClient.trackEvent(
            "court-appearance-created",
            mapOf(
              "courtCaseId" to caseId.toString(),
              "clonedCourtCaseId" to courtCase.id.toString(),
              "courtCaseCloned" to (caseId != courtCase.id).toString(),
              "bookingId" to courtCase.offenderBooking.bookingId.toString(),
              "offenderNo" to offenderNo,
              "court" to courtAppearanceRequest.courtId,
              "courtEventId" to response.id.toString(),
              "eventStatus" to courtEvent.eventStatus.code,
            ),
            null,
          )
        }
      }
    }
  }

  fun createBreachCourtAppearance(
    offenderNo: String,
    caseId: Long,
    request: CreateBreachAppearanceRequest,
  ): CreateCourtAppearanceResponse = createCourtAppearance(offenderNo, caseId, request = request.courtAppearance).also {
    refreshCaseIdentifiers(offenderNo = offenderNo, caseId = it.clonedCaseIdOrSuppliedCaseId(caseId), request = request.caseIdentifiers)
  }
  private fun CreateCourtAppearanceResponse.clonedCaseIdOrSuppliedCaseId(caseId: Long): Long = clonedCourtCases?.courtCases?.find { it.sourceCourtCase.id == caseId }?.courtCase?.id ?: caseId

  private fun cloneCasesIfRequired(courtCase: CourtCase, courtAppearanceRequest: CourtAppearanceRequest): ClonedCaseCreateAppearance = if (courtCase.offenderBooking.bookingSequence == 1 || courtAppearanceRequest.forcePreventClone == true) {
    ClonedCaseCreateAppearance(
      courtCase = courtCase,
      courtAppearanceRequest = courtAppearanceRequest,
      clonedCourtCases = null,
    )
  } else {
    // assume we are adding this future dated appearance at same time as we are adding
    // the main warrant - so allow this to fail until cloning has finished
    // unless we force a clone because this is not part of a new parent appearance
    if (courtAppearanceRequest.futureAppearance == true && courtAppearanceRequest.forceClone == false) {
      throw DependencyException("Cannot add future dated appearance until case has been cloned to latest booking", entityId = courtCase.id)
    }
    cloneCourtCasesToLatestBookingFrom(courtCase).let {
      val sourceCase = it.courtCases.find { cases -> cases.sourceCourtCase.id == courtCase.id }!!
      val indexOfSourceCase = it.courtCases.indexOf(sourceCase)
      val clonedCourtCase = findCourtCase(id = it.courtCases[indexOfSourceCase].courtCase.id, sourceCase.sourceCourtCase.offenderNo)
      val offenderChargesIndexes = courtAppearanceRequest.courtEventChargesWithOutcomes.map { courtEventCharge -> courtCase.offenderCharges.indexOf(courtCase.offenderCharges.find { offenderCharge -> offenderCharge.id == courtEventCharge.offenderChargeId }) }
      val convertedOffenderChargeIds = offenderChargesIndexes.map { index -> clonedCourtCase.offenderCharges[index].id }
      ClonedCaseCreateAppearance(
        // this will switch the case that has been created by the clone if it was cloned
        courtCase = clonedCourtCase,
        // offender charges in request now point at the newly created ones
        courtAppearanceRequest = courtAppearanceRequest.copy(
          courtEventChargesWithOutcomes = courtAppearanceRequest.courtEventChargesWithOutcomes.mapIndexed { index, dto -> dto.copy(convertedOffenderChargeIds[index]) },
        ),
        clonedCourtCases = it,
      )
    }
  }

  data class ClonedCaseConvertToRecall(val convertToRecallRequest: ConvertToRecallRequest, val clonedCourtCases: BookingCourtCaseCloneResponse?)

  private fun cloneCasesIfRequired(convertToRecallRequest: ConvertToRecallRequest): ClonedCaseConvertToRecall {
    val casesRequiringCloning: List<Pair<CourtCase, RecallRelatedSentenceDetails>> = convertToRecallRequest.sentences.mapNotNull { sentence ->
      sentence.takeIf { findOffenderBooking(sentence.sentenceId.offenderBookingId).bookingSequence != 1 }?.let {
        findSentence(it.sentenceId.sentenceSequence, findOffenderBooking(sentence.sentenceId.offenderBookingId)).courtCase!! to it
      }
    }

    val sentencesToBeCloned = casesRequiringCloning.map { it.second }

    if (casesRequiringCloning.isNotEmpty()) {
      cloneCourtCasesToLatestBookingFrom(casesRequiringCloning.map { it.first }).let { bookingCloneResponse ->
        return ClonedCaseConvertToRecall(
          convertToRecallRequest = convertToRecallRequest.copy(
            sentences = convertToRecallRequest.sentences.map { sentence ->
              if (sentence in sentencesToBeCloned) {
                // now sentence has been cloned update the request to point at the cloned sentence and booking
                bookingCloneResponse.findClonedSentence(sentence)
              } else {
                sentence
              }
            },
          ),
          clonedCourtCases = bookingCloneResponse,
        )
      }
    } else {
      return ClonedCaseConvertToRecall(
        convertToRecallRequest = convertToRecallRequest,
        clonedCourtCases = null,
      )
    }
  }

  private fun BookingCourtCaseCloneResponse.findClonedSentence(sentence: RecallRelatedSentenceDetails): RecallRelatedSentenceDetails {
    val sourceCaseContainingSentence = this.courtCases.map { it.sourceCourtCase }.find { sourceCourtCase -> sourceCourtCase.sentences.find { it.sentenceSeq == sentence.sentenceId.sentenceSequence && it.bookingId == sentence.sentenceId.offenderBookingId } != null }!!
    val courtCaseClonePair = this.courtCases.find { it.sourceCourtCase == sourceCaseContainingSentence }!!
    val sentenceIndex = sourceCaseContainingSentence.sentences.indexOf(sourceCaseContainingSentence.sentences.find { it.sentenceSeq == sentence.sentenceId.sentenceSequence && it.bookingId == sentence.sentenceId.offenderBookingId })
    val clonedSentence = courtCaseClonePair.courtCase.sentences[sentenceIndex]
    return RecallRelatedSentenceDetails(
      sentenceId = SentenceId(
        offenderBookingId = clonedSentence.bookingId,
        sentenceSequence = clonedSentence.sentenceSeq,
      ),
      sentenceCategory = sentence.sentenceCategory,
      sentenceCalcType = sentence.sentenceCalcType,
      active = sentence.active,
    )
  }

  // creates offender charge without associating with a Court Event
  fun createCourtCharge(
    offenderNo: String,
    caseId: Long,
    offenderChargeRequest: OffenderChargeRequest,
  ): OffenderChargeIdResponse {
    checkOffenderExists(offenderNo)
    findCourtCaseWithLock(caseId, offenderNo).let {
      val (courtCase, clonedCourtCases) = cloneCasesIfRequired(it, offenderChargeRequest)
      val resultCode =
        offenderChargeRequest.resultCode1?.let { lookupOffenceResultCode(it) }
      val offenderCharge = OffenderCharge(
        courtCase = courtCase,
        offenderBooking = courtCase.offenderBooking,
        offence = lookupOffence(offenderChargeRequest.offenceCode),
        offenceDate = offenderChargeRequest.offenceDate,
        propertyValue = offenderChargeRequest.propertyValue,
        offenceEndDate = offenderChargeRequest.offenceEndDate,
        resultCode1 = resultCode,
        resultCode1Indicator = resultCode?.dispositionCode,
        chargeStatus = resultCode?.chargeStatus?.let { lookupChargeStatusType(it) },
      )
      offenderChargeRepository.saveAndFlush(offenderCharge).let { createdOffenderCharge ->
        return OffenderChargeIdResponse(
          offenderChargeId = createdOffenderCharge.id,
          clonedCourtCases = clonedCourtCases,
        ).also { response ->
          // calculates main offence
          imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
            bookingId = courtCase.offenderBooking.bookingId,
            reason = UPDATE_RESULT,
          )
          telemetryClient.trackEvent(
            "offender-charge-created",
            mapOf(
              "courtCaseId" to caseId.toString(),
              "bookingId" to courtCase.offenderBooking.bookingId.toString(),
              "offenderNo" to offenderNo,
              "offenderChargeId" to response.offenderChargeId.toString(),
              "offenceCode" to createdOffenderCharge.offence.id.offenceCode,
              "resultCode" to (createdOffenderCharge.resultCode1?.code ?: "null"),
            ),
            null,
          )
        }
      }
    }
  }
  private fun cloneCasesIfRequired(courtCase: CourtCase, offenderChargeRequest: OffenderChargeRequest): ClonedCaseCreateCharge = if (courtCase.offenderBooking.bookingSequence == 1 || !offenderChargeRequest.isBreach) {
    ClonedCaseCreateCharge(
      courtCase = courtCase,
      clonedCourtCases = null,
    )
  } else {
    cloneCourtCasesToLatestBookingFrom(courtCase).let {
      val sourceCase = it.courtCases.find { cases -> cases.sourceCourtCase.id == courtCase.id }!!
      val clonedCourtCase = findCourtCase(id = sourceCase.courtCase.id, offenderNo = sourceCase.sourceCourtCase.offenderNo)
      ClonedCaseCreateCharge(
        courtCase = clonedCourtCase,
        clonedCourtCases = it,
      )
    }
  }

  fun getCourtAppearance(id: Long, offenderNo: String): CourtEventResponse {
    checkOffenderExists(offenderNo)
    return findCourtAppearance(offenderNo = offenderNo, id = id).toCourtEvent()
  }

  // associate (or remove) charges with appearance if not already associated
  private fun associateChargesWithAppearanceUsingCourtEventOutcome(
    courtEventChargesToUpdate: List<Long>,
    courtEvent: CourtEvent,
  ) {
    val originalList = courtEvent.courtEventCharges
    val newChargeList = mutableListOf<CourtEventCharge>()
    val appearanceLogText = if (courtEvent.id == 0L) "new appearance" else "existing appearance ${courtEvent.id}"
    courtEventChargesToUpdate.map { requestChargeId ->
      courtEvent.courtEventCharges.firstOrNull { it.id.offenderCharge.id == requestChargeId }
        ?.let { existingCourtEventCharge ->
          newChargeList.add(existingCourtEventCharge)
        } ?: let {
        getOffenderCharge(requestChargeId).let { offenderCharge ->
          val resultCode = courtEvent.outcomeReasonCode
          log.info("Adding charge ${offenderCharge.id} to $appearanceLogText with result code ${resultCode?.code}\n  appearance outcome: ${courtEvent.outcomeReasonCode?.code}\n underlying offenderCharge result code: ${offenderCharge.resultCode1?.code}")
          newChargeList.add(
            CourtEventCharge(
              CourtEventChargeId(
                courtEvent = courtEvent,
                offenderCharge = offenderCharge,
              ),
              offenceDate = offenderCharge.offenceDate,
              offenceEndDate = offenderCharge.offenceEndDate,
              propertyValue = offenderCharge.propertyValue,
              mostSeriousFlag = offenderCharge.mostSeriousFlag,
              resultCode1 = resultCode,
              resultCode1Indicator = resultCode?.dispositionCode,
            ),
          )
        }
      }
    }
    log.info("Court event charges for $appearanceLogText on date ${courtEvent.eventDate} \noriginalList: $originalList\nnewList: $newChargeList")
    courtEvent.courtEventCharges.clear()
    courtEvent.courtEventCharges.addAll(newChargeList)
  }

  // associate (or remove) charges with appearance if not already associated.
  // Use provided outcomes FOR NEW CHARGE associations, a separate charge update event will handle any outcome changes for existing associations
  private fun associateChargesWithAppearance(
    courtEventChargesToUpdate: List<CourtEventChargeRequest>,
    courtEvent: CourtEvent,
  ): List<OffenderCharge> {
    val chargesToRemove = courtEvent.courtEventCharges.filter { charge ->
      charge.id.offenderCharge.id !in courtEventChargesToUpdate.map { it.offenderChargeId }
    }
    // the linked transaction remains but no longer points at the court event charge, just the court event and offender charge
    chargesToRemove.forEach { it.linkedCaseTransaction?.courtEventCharge = null }
    courtEvent.courtEventCharges.removeAll(chargesToRemove)

    courtEventChargesToUpdate.forEach { chargeRequest ->
      val resultCode = chargeRequest.resultCode1?.let { lookupOffenceResultCode(it) }
      val existingCourtEventCharge = courtEvent.courtEventCharges.firstOrNull { it.id.offenderCharge.id == chargeRequest.offenderChargeId }
      if (existingCourtEventCharge != null) {
        existingCourtEventCharge.resultCode1 = resultCode
        existingCourtEventCharge.resultCode1Indicator = resultCode?.dispositionCode
      } else {
        val offenderCharge = getOffenderCharge(chargeRequest.offenderChargeId)
        log.info("Adding charge ${offenderCharge.id} to appearance ${courtEvent.id} with result code ${resultCode?.code}\n  appearance outcome: ${courtEvent.outcomeReasonCode?.code}\n offenderCharge result code: ${offenderCharge.resultCode1?.code}")
        courtEvent.courtEventCharges.add(
          CourtEventCharge(
            CourtEventChargeId(
              courtEvent = courtEvent,
              offenderCharge = offenderCharge,
            ),
            offenceDate = offenderCharge.offenceDate,
            offenceEndDate = offenderCharge.offenceEndDate,
            propertyValue = offenderCharge.propertyValue,
            mostSeriousFlag = offenderCharge.mostSeriousFlag,
            resultCode1 = resultCode,
            resultCode1Indicator = resultCode?.dispositionCode,
          ),
        )
      }
    }
    return chargesToRemove.map { it.id.offenderCharge }
  }

  fun updateCourtAppearance(
    offenderNo: String,
    caseId: Long,
    eventId: Long,
    request: CourtAppearanceRequest,
  ): UpdateCourtAppearanceResponse {
    checkOffenderExists(offenderNo)
    findCourtCaseWithLock(caseId, offenderNo).let { courtCase ->
      findCourtAppearanceWithLock(eventId, offenderNo).let { courtAppearance ->
        val courtEventType = lookupMovementReasonType(request.courtEventType)
        courtAppearance.setEventDateAndTime(request.eventDateTime)
        courtAppearance.courtEventType = courtEventType
        courtAppearance.eventStatus = determineEventStatus(
          request.eventDateTime.toLocalDate(),
          courtCase.offenderBooking,
        )
        courtAppearance.court = lookupEstablishment(request.courtId)
        courtAppearance.outcomeReasonCode =
          request.outcomeReasonCode?.let { lookupOffenceResultCode(it) }
        courtAppearance.nextEventDate = request.nextEventDateTime?.toLocalDate()
        courtAppearance.nextEventStartTime = request.nextEventDateTime
        request.nextEventRequestFlag?.let { courtAppearance.nextEventRequestFlag = it }
        courtAppearance.commentText = request.comment?.truncateToUtf8Length(MAX_COURT_EVENT_COMMENT_LENGTH, includeSeeDpsSuffix = true)

        val offenderChargesRemoved =
          associateChargesWithAppearance(request.courtEventChargesWithOutcomes, courtAppearance)

        courtEventRepository.saveAndFlush(courtAppearance)

        // Offender charges are deleted if no longer associated with an appearance
        val deletedOffenderCharges = deleteOrphanedCharges(
          courtCase = courtCase,
          offenderNo = offenderNo,
          eventId = eventId,
          offenderChargesRemovedFromAppearance = offenderChargesRemoved,
        )

        refreshOffenderChargesAfterCourtEventChargeDeletion(courtCase, offenderChargesRemoved - deletedOffenderCharges.toSet())
        refreshCourtOrder(courtEvent = courtAppearance, offenderNo = offenderNo)
        imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
          bookingId = courtCase.offenderBooking.bookingId,
          reason = UPDATE_RESULT,
        )

        updateCourtIfNecessary(courtCase)

        return UpdateCourtAppearanceResponse(
          deletedOffenderChargesIds = deletedOffenderCharges.map { offenderCharge ->
            OffenderChargeIdResponse(
              offenderChargeId = offenderCharge.id,
              // never clone on an update
              clonedCourtCases = null,
            )
          },
        ).also {
          telemetryClient.trackEvent(
            "court-appearance-updated",
            mapOf(
              "courtCaseId" to caseId.toString(),
              "bookingId" to courtCase.offenderBooking.bookingId.toString(),
              "offenderNo" to offenderNo,
              "court" to request.courtId,
              "courtEventId" to eventId.toString(),
              "deletedOffenderCharges" to it.deletedOffenderChargesIds.toString(),
            ),
            null,
          )
        }
      }
    }
  }

  private fun updateCourtIfNecessary(courtCase: CourtCase) {
    courtCase.courtEvents.maxWithOrNull(compareBy { it.getEventDateAndTime() })
      ?.let { latestEvent ->
        if (courtCase.court != latestEvent.court) {
          courtCase.court = latestEvent.court
        }
      }
  }

  fun deleteCourtAppearance(
    offenderNo: String,
    caseId: Long,
    eventId: Long,
  ) {
    findCourtCase(caseId, offenderNo).let { case ->
      val telemetry = mutableMapOf(
        "bookingId" to case.offenderBooking.bookingId.toString(),
        "offenderNo" to offenderNo,
        "eventId" to eventId.toString(),
        "caseId" to caseId.toString(),
      )

      courtEventRepository.findByIdOrNullWaitForLock(eventId)?.also {
        val offenderCharges = it.courtEventCharges.map { cec -> cec.id.offenderCharge }
        case.courtEvents.remove(it)
        courtCaseRepository.saveAndFlush(case)
        // Offender charges are deleted if no longer associated with an appearance
        val deletedOffenderCharges = deleteOrphanedCharges(
          courtCase = case,
          offenderNo = offenderNo,
          eventId = eventId,
          offenderChargesRemovedFromAppearance = offenderCharges,
        )
        telemetry["deletedOffenderCharges"] = deletedOffenderCharges.map { it.id }.toString()
        refreshOffenderChargesAfterCourtEventChargeDeletion(case, offenderCharges - deletedOffenderCharges.toSet())
        imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
          bookingId = case.offenderBooking.bookingId,
          reason = DELETE,
        )
        telemetryClient.trackEvent(
          "court-appearance-deleted",
          telemetry,
          null,
        )
      }
        ?: telemetryClient.trackEvent(
          "court-appearance-delete-not-found",
          telemetry,
          null,
        )
    }
  }

  // fields and outcome follow the latest remaining court event charge with an outcome, or the latest one if none has an outcome
  private fun refreshOffenderChargesAfterCourtEventChargeDeletion(courtCase: CourtCase, offenderCharges: List<OffenderCharge>) {
    offenderCharges.forEach { offenderCharge ->
      val courtEventCharges = courtCase.courtEvents
        .flatMap { it.courtEventCharges }
        .filter { it.id.offenderCharge == offenderCharge }
        .filter { !it.id.courtEvent.eventDate.isAfter(LocalDate.now()) }
      // future dated court event charges are ignored; prefer the latest with an outcome, falling back to the latest without one
      val latest = courtEventCharges.filter { it.resultCode1 != null }.maxByOrNull { it.id.courtEvent.getEventDateAndTime() }
        ?: courtEventCharges.maxByOrNull { it.id.courtEvent.getEventDateAndTime() }
      latest?.let {
        refreshOffenderCharge(
          courtEventCharge = it,
          offenderChargeRequest = ExistingOffenderChargeRequest(
            offenderChargeId = offenderCharge.id,
            offenceCode = offenderCharge.offence.id.offenceCode,
            offenceDate = it.offenceDate,
            offenceEndDate = it.offenceEndDate,
            resultCode1 = it.resultCode1?.code,
            propertyValue = it.propertyValue,
          ),
          resultCode = it.resultCode1,
          shouldUpdateOutcome = true,
        )
      }
    }
  }

  private fun deleteOrphanedCharges(
    courtCase: CourtCase,
    offenderNo: String,
    eventId: Long,
    offenderChargesRemovedFromAppearance: List<OffenderCharge>,
  ): List<OffenderCharge> = getOffenderChargesWithoutAssociations(offenderChargesRemovedFromAppearance).also { orphanedOffenderCharges ->
    orphanedOffenderCharges
      .forEach {
        courtCase.offenderCharges.remove(it)
        log.debug("Offender charge deleted: ${it.id}")
        telemetryClient.trackEvent(
          "offender-charge-deleted",
          mapOf(
            "courtCaseId" to courtCase.id.toString(),
            "bookingId" to courtCase.offenderBooking.bookingId.toString(),
            "offenderNo" to offenderNo,
            "offenderChargeId" to it.id.toString(),
            "courtEventId" to eventId.toString(),
          ),
          null,
        )
      }
  }

  fun deleteCourtCase(
    offenderNo: String,
    caseId: Long,
  ) {
    var telemetry = mapOf(
      "offenderNo" to offenderNo,
      "caseId" to caseId.toString(),
    )
    courtCaseRepository.findByIdOrNull(caseId)?.also {
      telemetry = telemetry + ("bookingId" to it.offenderBooking.bookingId.toString())
      courtCaseRepository.delete(it)
      imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
        bookingId = it.offenderBooking.bookingId,
        reason = DELETE,
      )
      telemetryClient.trackEvent(
        "court-case-deleted",
        telemetry,
        null,
      )
    }
      ?: telemetryClient.trackEvent(
        "court-case-delete-not-found",
        telemetry,
        null,
      )
  }

  fun updateCourtCharge(
    offenderNo: String,
    caseId: Long,
    chargeId: Long,
    courtEventId: Long,
    request: OffenderChargeRequest,
  ) {
    checkOffenderExists(offenderNo)
    findCourtCaseWithLock(caseId, offenderNo).let { courtCase ->
      findCourtAppearanceWithLock(courtEventId, offenderNo).let { courtAppearance ->
        val offenderCharge = findOffenderChargeWithLock(offenderNo = offenderNo, id = chargeId)
        findCourtEventChargeWithLock(
          offenderNo = offenderNo,
          id = CourtEventChargeId(offenderCharge, courtAppearance),
        ).let { courtEventCharge ->

          val resultCode = request.resultCode1?.let { lookupOffenceResultCode(it) }
          courtEventCharge.offenceDate = request.offenceDate
          courtEventCharge.offenceEndDate = request.offenceEndDate
          courtEventCharge.propertyValue = request.propertyValue
          courtEventCharge.resultCode1 = resultCode
          courtEventCharge.resultCode1Indicator = resultCode?.dispositionCode
          log.info("updateCourtCharge: court_event_charge updated for charge ${offenderCharge.id} on appearance ${courtAppearance.id} with result code ${resultCode?.code}")

          val shouldUpdateOutcome = isLatestCourtEventChargeWithAResultCode(courtEventCharge)

          refreshOffenderCharge(
            courtEventCharge = courtEventCharge,
            offenderChargeRequest = request.toExistingOffenderChargeRequest(chargeId),
            resultCode = resultCode,
            shouldUpdateOutcome = shouldUpdateOutcome,
          ).also {
            courtCase.courtEvents.forEach { courtAppearance ->
              courtEventRepository.saveAndFlush(courtAppearance).also {
                refreshCourtOrder(courtEvent = courtAppearance, offenderNo = offenderNo)
              }
            }
            imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
              bookingId = courtCase.offenderBooking.bookingId,
              reason = UPDATE_RESULT,
            )
            telemetryClient.trackEvent(
              "court-charge-updated",
              mapOf(
                "courtCaseId" to caseId.toString(),
                "futureAppearance" to request.futureAppearance.toString(),
                "bookingId" to courtCase.offenderBooking.bookingId.toString(),
                "offenderNo" to offenderNo,
                "offenderChargeId" to chargeId.toString(),
                "resultCode" to (courtEventCharge.resultCode1?.code ?: "null"),
              ),
              null,
            )
          }
        }
      }
    }
  }

  fun repairNullOffenderChargeOutcomes(
    offenderNo: String,
  ) {
    val latestBooking = findLatestBooking(offenderNo)
    latestBooking.courtCases.forEach { courtCase ->
      // find last court event charge with outcome
      courtCase.offenderCharges
        .filter { it.resultCode1 == null }
        .forEach { offenderCharge ->
          val lastCourtEventChargeWithOutcome = courtCase.courtEvents
            .flatMap { it.courtEventCharges }
            .filter { it.id.offenderCharge == offenderCharge }
            .filter { it.resultCode1 != null }
            .maxByOrNull { it.id.courtEvent.eventDate }

          if (lastCourtEventChargeWithOutcome != null) {
            offenderCharge.resultCode1 = lastCourtEventChargeWithOutcome.resultCode1
            offenderCharge.resultCode1Indicator = lastCourtEventChargeWithOutcome.resultCode1?.dispositionCode
            offenderCharge.chargeStatus = lastCourtEventChargeWithOutcome.resultCode1?.chargeStatus?.let { lookupChargeStatusType(it) }
            offenderChargeRepository.saveAndFlush(offenderCharge)

            log.info("\nOffender charge null outcome repair: The court_event_charge has result code ${lastCourtEventChargeWithOutcome.resultCode1?.code} \nbut offender_charge ${offenderCharge.id} has null result code. \nUpdated offender_charge with result code ${offenderCharge.resultCode1?.code}\nCourt event: $lastCourtEventChargeWithOutcome.id.courtEvent.id\nOffender no: $offenderNo\nCase: ${courtCase.id}")

            telemetryClient.trackEvent(
              "court-charge-updated-repair",
              mapOf(
                "courtCaseId" to courtCase.id.toString(),
                "bookingId" to courtCase.offenderBooking.bookingId.toString(),
                "offenderNo" to offenderNo,
                "offenderChargeId" to offenderCharge.toString(),
                "resultCode" to (lastCourtEventChargeWithOutcome.resultCode1?.code ?: "null"),
                "courtEventId" to lastCourtEventChargeWithOutcome.id.courtEvent.id.toString(),
              ),
              null,
            )
          }
        }
    }
    imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
      bookingId = latestBooking.bookingId,
      reason = UPDATE_RESULT,
    )
  }

  fun repairReorderSentencesWithoutSentence(offenderNo: String): RepairReorderSentencesResponse {
    checkOffenderExists(offenderNo)
    val orphanIds = offenderReorderSentenceRepository.findIdsWithoutSentenceByOffenderNo(offenderNo)
    orphanIds.forEach {
      offenderReorderSentenceRepository.deleteById(it)
      telemetryClient.trackEvent(
        "reorder-sentence-deleted-repair",
        mapOf(
          "offenderNo" to offenderNo,
          "bookingId" to it.offenderBookId.toString(),
          "sentenceSequence" to it.sentenceSeq.toString(),
        ),
        null,
      )
    }
    return RepairReorderSentencesResponse(
      deletedReorderSentences = orphanIds.map { ReorderSentenceId(bookingId = it.offenderBookId, sentenceSequence = it.sentenceSeq) },
    )
  }

  fun isLatestCourtEventChargeWithAResultCode(
    courtEventCharge: CourtEventCharge,
  ): Boolean {
    val latestWithResultCode = courtEventCharge.id.courtEvent.courtCase?.courtEvents
      ?.flatMap { it.courtEventCharges }
      ?.filter { it.id.offenderCharge == courtEventCharge.id.offenderCharge }
      ?.filter { cec ->
        cec.resultCode1 != null
      }
      ?.maxByOrNull { it.id.courtEvent.getEventDateAndTime() }

    return latestWithResultCode == courtEventCharge
  }

  fun createSentence(offenderNo: String, caseId: Long, request: CreateOrUpdateSentenceRequest): CreateSentenceResponse {
    findCourtCaseWithLock(id = caseId, offenderNo = offenderNo).let { case ->
      val offenderBooking = findOffenderBookingWithLock(case.offenderBooking.bookingId)
      checkConsecutiveSentenceExists(request, offenderBooking)
      val newSequence = offenderSentenceRepository.getNextSequence(offenderBooking)
      val sentence = OffenderSentence(
        id = SentenceId(offenderBooking, sequence = newSequence),
        category = lookupSentenceCategory(request.sentenceCategory),
        calculationType = lookupSentenceCalculationType(
          categoryCode = request.sentenceCategory,
          calcType = request.sentenceCalcType,
        ),
        courtCase = case,
        startDate = request.startDate,
        endDate = request.endDate,
        status = request.status,
        fineAmount = request.fine,
        sentenceLevel = request.sentenceLevel,
        // will always have to be a court order (via the court event) - throw exception if not
        courtOrder = existingCourtOrder(
          offenderBooking = offenderBooking,
          courtEvent = findCourtAppearance(offenderNo = offenderNo, id = request.eventId),
        )
          ?: throw BadDataException("Court order not found for booking ${offenderBooking.bookingId} and court event ${request.eventId}"),
        // this is the sentence sequence this sentence is consecutive to
        consecSequence = request.consecutiveToSentenceSeq?.toInt(),
        lineSequence = offenderSentenceRepository.getNextLineSequence(offenderBooking).toInt(),
        statusUpdateReason = "A",
      )

      sentence.offenderSentenceCharges.addAll(
        request.offenderChargeIds.map { chargeId ->
          OffenderSentenceCharge(
            id = OffenderSentenceChargeId(
              offenderBooking = offenderBooking,
              sequence = sentence.id.sequence,
              offenderChargeId = chargeId,
            ),
            offenderSentence = sentence,
            offenderCharge = findOffenderCharge(offenderNo = offenderNo, id = chargeId),
          )
        },
      )

      offenderSentenceRepository.saveAndFlush(sentence).also {
        imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
          bookingId = offenderBooking.bookingId,
          reason = UPDATE_SENTENCE,
        )
      }

      return CreateSentenceResponse(
        sentenceSeq = sentence.id.sequence,
        bookingId = offenderBooking.bookingId,
      ).also { response ->
        telemetryClient.trackEvent(
          "sentence-created",
          mapOf(
            "sentenceSeq" to response.sentenceSeq.toString(),
            "bookingId" to offenderBooking.bookingId.toString(),
            "offenderNo" to offenderNo,
          ),
          null,
        )
      }
    }
  }

  fun createSentenceTerm(offenderNo: String, caseId: Long, sentenceSequence: Long, termRequest: SentenceTermRequest) = findCourtCaseWithLock(id = caseId, offenderNo = offenderNo).let { case ->
    // this is breach that needs to move to latest booking, but this hasn't happened yet, but will when appearance is added
    if (case.offenderBooking.isPreviousBooking() && termRequest.isBreach) {
      throw DependencyException("Cannot add breach term until case has been cloned to latest booking", entityId = case.id)
    }
    val offenderBooking = case.offenderBooking
    val termSequence = offenderSentenceTermRepository.getNextTermSequence(
      offenderBookId = offenderBooking.bookingId,
      sentenceSeq = sentenceSequence,
    )
    val sentence = findSentence(sentenceSequence = sentenceSequence, booking = offenderBooking)
    val term = OffenderSentenceTerm(
      id = OffenderSentenceTermId(
        offenderBooking = offenderBooking,
        sentenceSequence = sentenceSequence,
        termSequence = termSequence,
      ),
      years = termRequest.years,
      months = termRequest.months,
      weeks = termRequest.weeks,
      days = termRequest.days,
      hours = termRequest.hours,
      lifeSentenceFlag = termRequest.lifeSentenceFlag,
      offenderSentence = sentence,
      // DPS have requested that the court date from Court orders is used here, always present
      startDate = sentence.courtOrder!!.courtDate,
      endDate = null,
      sentenceTermType = lookupSentenceTermType(termRequest.sentenceTermType),
    )
    offenderSentenceTermRepository.saveAndFlush(term)

    CreateSentenceTermResponse(
      sentenceSeq = sentenceSequence,
      termSeq = term.id.termSequence,
      bookingId = offenderBooking.bookingId,
    ).also { response ->
      telemetryClient.trackEvent(
        "sentence-term-created",
        mapOf(
          "sentenceSeq" to response.sentenceSeq.toString(),
          "termSeq" to response.termSeq.toString(),
          "bookingId" to offenderBooking.bookingId.toString(),
          "offenderNo" to offenderNo,
        ),
        null,
      )
    }
  }

  fun deleteSentence(offenderNo: String, caseId: Long, sentenceSequence: Long) {
    findCourtCase(id = caseId, offenderNo = offenderNo).let { case ->
      val offenderBooking = case.offenderBooking
      offenderSentenceRepository.findByIdOrNullWaitForLock(
        SentenceId(
          offenderBooking = offenderBooking,
          sequence = sentenceSequence,
        ),
      )?.also {
        offenderSentenceRepository.delete(it)
        imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
          bookingId = offenderBooking.bookingId,
          reason = DELETE,
        )
        telemetryClient.trackEvent(
          "sentence-deleted",
          mapOf(
            "bookingId" to offenderBooking.bookingId.toString(),
            "offenderNo" to offenderNo,
            "sentenceSequence" to it.id.sequence.toString(),
          ),
          null,
        )
      }
        ?: telemetryClient.trackEvent(
          "sentence-delete-not-found",
          mapOf(
            "bookingId" to offenderBooking.bookingId.toString(),
            "sentenceSequence" to sentenceSequence.toString(),
          ),
          null,
        )
    }
  }

  fun deleteSentenceTerm(offenderNo: String, caseId: Long, sentenceSequence: Long, termSequence: Long) {
    findCourtCase(id = caseId, offenderNo = offenderNo).let { case ->
      val offenderBooking = case.offenderBooking
      offenderSentenceTermRepository.findByIdOrNullWaitForLock(
        OffenderSentenceTermId(
          offenderBooking = offenderBooking,
          sentenceSequence = sentenceSequence,
          termSequence = termSequence,
        ),
      )?.also {
        offenderSentenceTermRepository.delete(it)
        telemetryClient.trackEvent(
          "sentence-term-deleted",
          mapOf(
            "bookingId" to offenderBooking.bookingId.toString(),
            "offenderNo" to offenderNo,
            "sentenceSequence" to sentenceSequence.toString(),
            "termSequence" to termSequence.toString(),
          ),
          null,
        )
      }
        ?: telemetryClient.trackEvent(
          "sentence-term-delete-not-found",
          mapOf(
            "bookingId" to offenderBooking.bookingId.toString(),
            "sentenceSequence" to sentenceSequence.toString(),
            "termSequence" to termSequence.toString(),
          ),
          null,
        )
    }
  }

  fun updateSentence(
    caseId: Long,
    sentenceSequence: Long,
    request: CreateOrUpdateSentenceRequest,
    offenderNo: String,
  ) {
    findCourtCase(id = caseId, offenderNo = offenderNo).let { case ->
      if (case.offenderBooking.isPreviousBooking() && request.isBreach) {
        throw DependencyException("Cannot update breach supervision related sentence until case has been cloned to latest booking", entityId = case.id)
      }

      findSentenceWithLock(booking = case.offenderBooking, sentenceSequence = sentenceSequence).let { sentence ->
        val offenderBooking = case.offenderBooking
        checkConsecutiveSentenceExists(request, offenderBooking)
        sentence.category = lookupSentenceCategory(request.sentenceCategory)
        sentence.calculationType = lookupSentenceCalculationType(
          categoryCode = request.sentenceCategory,
          calcType = request.sentenceCalcType,
        )
        sentence.courtCase =
          findCourtCase(id = caseId, offenderNo = case.offenderBooking.offender.nomsId)
        sentence.startDate = request.startDate
        sentence.endDate = request.endDate
        sentence.status = request.status
        sentence.fineAmount = request.fine
        sentence.sentenceLevel = request.sentenceLevel
        sentence.consecSequence = request.consecutiveToSentenceSeq?.toInt()
        sentence.courtOrder = existingCourtOrder(
          offenderBooking = offenderBooking,
          courtEvent = findCourtAppearance(offenderNo = offenderNo, id = request.eventId),
        )
          ?: throw BadDataException("Court order not found for booking ${offenderBooking.bookingId} and court event ${request.eventId}")

        log.info(
          "\nUpdating sentence charges for sentence $sentenceSequence, booking ${case.offenderBooking.bookingId} and offender $offenderNo " +
            "\nwith charges: ${request.offenderChargeIds} " +
            "\noriginal charges: ${sentence.offenderSentenceCharges.map { it.offenderCharge.id }}",
        )
        if (sentence.offenderSentenceCharges.map { it.offenderCharge.id }
            .toSet() != request.offenderChargeIds.toSet()
        ) {
          sentence.offenderSentenceCharges.clear()
          sentence.offenderSentenceCharges.addAll(
            request.offenderChargeIds.map { chargeId ->
              OffenderSentenceCharge(
                id = OffenderSentenceChargeId(
                  offenderBooking = case.offenderBooking,
                  sequence = sentence.id.sequence,
                  offenderChargeId = chargeId,
                ),
                offenderSentence = sentence,
                offenderCharge = findOffenderCharge(offenderNo = offenderNo, id = chargeId),
              )
            },
          )
        }

        offenderSentenceRepository.saveAndFlush(sentence).also {
          imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
            bookingId = case.offenderBooking.bookingId,
            reason = UPDATE_SENTENCE,
          )
        }

        telemetryClient.trackEvent(
          "sentence-updated",
          mapOf(
            "bookingId" to case.offenderBooking.bookingId.toString(),
            "sentenceSequence" to sentenceSequence.toString(),
            "caseId" to caseId.toString(),
            "offenderNo" to offenderNo,
            "charges" to request.offenderChargeIds.toString(),
          ),
          null,
        )
      }
    }
  }

  private fun checkConsecutiveSentenceExists(
    request: CreateOrUpdateSentenceRequest,
    offenderBooking: OffenderBooking,
  ) {
    request.consecutiveToSentenceSeq?.let {
      offenderSentenceRepository.findByIdOrNull(
        SentenceId(
          sequence = it,
          offenderBooking = offenderBooking,
        ),
      )
        ?: throw NotFoundException("Consecutive sentence with sequence ${request.consecutiveToSentenceSeq} and booking ${offenderBooking.bookingId} not found")
    }
  }

  fun updateSentenceTerm(
    caseId: Long,
    sentenceSequence: Long,
    termSequence: Long,
    termRequest: SentenceTermRequest,
    offenderNo: String,
  ) {
    findCourtCase(id = caseId, offenderNo = offenderNo).let { case ->
      findSentenceTermWithLock(
        booking = case.offenderBooking,
        sentenceSequence = sentenceSequence,
        termSequence = termSequence,
        offenderNo = offenderNo,
      ).let { term ->

        term.years = termRequest.years
        term.months = termRequest.months
        term.weeks = termRequest.weeks
        term.days = termRequest.days
        term.hours = termRequest.hours
        term.lifeSentenceFlag = termRequest.lifeSentenceFlag
        term.sentenceTermType = lookupSentenceTermType(termRequest.sentenceTermType)

        offenderSentenceTermRepository.saveAndFlush(term)

        telemetryClient.trackEvent(
          "sentence-term-updated",
          mapOf(
            "bookingId" to case.offenderBooking.bookingId.toString(),
            "sentenceSequence" to sentenceSequence.toString(),
            "caseId" to caseId.toString(),
            "offenderNo" to offenderNo,
            "termSequence" to termSequence.toString(),
          ),
          null,
        )
      }
    }
  }

  // nomis only updates the outcome/result on the Offender Charge if a change is made to the latest Court Event Charge with an outcome
  private fun CourtSentencingService.refreshOffenderCharge(
    courtEventCharge: CourtEventCharge,
    offenderChargeRequest: ExistingOffenderChargeRequest,
    resultCode: OffenceResultCode?,
    shouldUpdateOutcome: Boolean = true,
  ) {
    with(courtEventCharge.id.offenderCharge) {
      offenceDate = offenderChargeRequest.offenceDate
      offenceEndDate = offenderChargeRequest.offenceEndDate
      propertyValue = offenderChargeRequest.propertyValue
      if (shouldUpdateOutcome) {
        resultCode1 = resultCode
        resultCode1Indicator = resultCode?.dispositionCode
        chargeStatus = resultCode?.chargeStatus?.let { lookupChargeStatusType(it) }
        log.info("refreshOffenderCharge: offender charge $id updated with result code ${resultCode?.code} because this is the latest court event charge with an outcome. Court event: ${courtEventCharge.id.courtEvent.id} date ${courtEventCharge.id.courtEvent.eventDate}")
      } else {
        log.info("refreshOffenderCharge: offender charge $id result code NOT updated because this court event charge is not the latest CEC with an outcome. Court event: ${courtEventCharge.id.courtEvent.id} date ${courtEventCharge.id.courtEvent.eventDate}")
      }
    }
  }

  fun refreshCourtOrder(
    courtEvent: CourtEvent,
    offenderNo: String,
  ) {
    if (courtEvent.courtEventCharges.any { charge -> charge.resultCode1?.resultRequiresACourtOrder() == true }) {
      existingCourtOrder(courtEvent.offenderBooking, courtEvent)?.let { order ->
        // only allow amending orders without a sentence, unless created today to allow for out of sequence appearance date updates
        if (courtEvent.courtEventCharges.all { it.id.offenderCharge.offenderSentenceCharges.isEmpty() } ||
          order.createDatetime.toLocalDate().isEqual(LocalDate.now())
        ) {
          if (order.courtDate != courtEvent.eventDate) {
            order.courtDate = courtEvent.eventDate
            telemetryClient.trackEvent(
              "court-order-updated",
              mapOf(
                "courtCaseId" to courtEvent.courtCase!!.id.toString(),
                "bookingId" to courtEvent.offenderBooking.bookingId.toString(),
                "offenderNo" to offenderNo,
                "court" to courtEvent.court.id,
                "courtEventId" to courtEvent.id.toString(),
                "orderId" to order.id.toString(),
                "orderDate" to courtEvent.eventDate.toString(),
              ),
              null,
            )
          }
        }
      } ?: let {
        // for a race condition when multiple charges updated at same time the row may not be created by this thread but another thread
        // since the order be identical we can happily ignore the insert "failure" but it will be logged in "orderForAppearanceAlreadyExists" property
        val orderForAppearanceAlreadyExists = courtOrderInsertRepository.insertOnePerEvent(
          CourtOrder(
            offenderBooking = courtEvent.offenderBooking,
            courtCase = courtEvent.courtCase!!,
            courtEvent = courtEvent,
            orderType = "AUTO",
            courtDate = courtEvent.eventDate,
            issuingCourt = courtEvent.court,
          ),
        ) == 0
        telemetryClient.trackEvent(
          "court-order-created",
          mapOf(
            "courtCaseId" to courtEvent.courtCase!!.id.toString(),
            "bookingId" to courtEvent.offenderBooking.bookingId.toString(),
            "offenderNo" to offenderNo,
            "court" to courtEvent.court.id,
            "courtEventId" to courtEvent.id.toString(),
            "orderForAppearanceAlreadyExists" to orderForAppearanceAlreadyExists.toString(),
          ),
          null,
        )
      }
    } else {
      existingCourtOrder(courtEvent.offenderBooking, courtEvent)?.let { courtOrder ->
        courtOrderRepository.delete(courtOrder)
        telemetryClient.trackEvent(
          "court-order-deleted",
          mapOf(
            "courtCaseId" to courtEvent.courtCase!!.id.toString(),
            "bookingId" to courtEvent.offenderBooking.bookingId.toString(),
            "offenderNo" to offenderNo,
            "court" to courtEvent.court.id,
            "courtEventId" to courtEvent.id.toString(),
            "courtOrderId" to courtOrder.id.toString(),
          ),
          null,
        )
      }
    }
  }

  fun OffenceResultCode.resultRequiresACourtOrder(): Boolean = this.chargeStatus == ACTIVE_CHARGE_STATUS && (this.dispositionCode == PARTIAL_RESULT_CODE_INDICATOR || this.dispositionCode == FINAL_RESULT_CODE_INDICATOR)

  private fun existingCourtOrder(offenderBooking: OffenderBooking, courtEvent: CourtEvent) = courtOrderRepository.findFirstByCourtEventAndOrderTypeOrderByIdAsc(courtEvent)

  fun determineEventStatus(eventDate: LocalDate, booking: OffenderBooking): EventStatus = if (eventDate < booking.bookingBeginDate.toLocalDate()
      .plusDays(1)
  ) {
    return lookupEventStatusType(EventStatus.COMPLETED)
  } else {
    booking.externalMovements.maxByOrNull { it.id.sequence }?.let { lastMovement ->
      if (eventDate < lastMovement.movementDate) {
        return lookupEventStatusType(EventStatus.COMPLETED)
      }
    }
    return lookupEventStatusType(EventStatus.SCHEDULED)
  }

  fun getOffenderSentence(offenderNo: String, caseId: Long, sentenceSequence: Long): SentenceResponse = findCourtCase(id = caseId, offenderNo = offenderNo).let { case ->
    val offenderBooking = case.offenderBooking

    return offenderSentenceRepository.findByIdAndCourtCaseId(
      sentenceId = SentenceId(
        offenderBooking = offenderBooking,
        sequence = sentenceSequence,
      ),
      courtCaseId = caseId,
    )?.toSentenceResponse()
      ?: throw NotFoundException("Offender sentence for case id $caseId, booking ${offenderBooking.bookingId} and sentence sequence $sentenceSequence not found")
  }

  fun getOffenderSentenceWithoutCase(bookingId: Long, sentenceSequence: Long): SentenceResponse = findOffenderBooking(id = bookingId).let { booking ->
    return offenderSentenceRepository.findByIdOrNull(
      SentenceId(
        offenderBooking = booking,
        sequence = sentenceSequence,
      ),
    )?.toSentenceResponse()
      ?: throw NotFoundException("Offender sentence for booking $bookingId and sentence sequence $sentenceSequence not found")
  }

  fun getOffenderSentenceTerm(
    offenderNo: String,
    offenderBookingId: Long,
    termSequence: Long,
    sentenceSequence: Long,
  ): SentenceTermResponse = findOffenderBooking(id = offenderBookingId).let { offenderBooking ->
    return findSentenceTerm(
      offenderNo = offenderNo,
      booking = offenderBooking,
      sentenceSequence = sentenceSequence,
      termSequence = termSequence,
    ).toSentenceTermResponse()
  }

  fun getActiveRecallSentencesByBookingId(bookingId: Long): List<SentenceResponse> {
    val offenderBooking = findOffenderBooking(id = bookingId)
    return offenderBooking.sentences
      .filter { it.isActiveRecallSentence() }
      .map { it.toSentenceResponse() }
  }

  fun getOffenderCharge(id: Long, offenderNo: String): OffenderChargeResponse {
    checkOffenderExists(offenderNo)
    return findOffenderCharge(offenderNo = offenderNo, id = id).toOffenderCharge()
  }

  fun getCourtEventCharge(chargeId: Long, eventId: Long, offenderNo: String): CourtEventChargeResponse {
    val charge = getOffenderCharge(chargeId)
    val appearance = findCourtAppearance(offenderNo = offenderNo, id = eventId)
    return findCourtEventCharge(
      CourtEventChargeId(offenderCharge = charge, courtEvent = appearance),
      offenderNo = offenderNo,
    ).toCourtEventCharge()
  }

  fun getCourtEventChargeForMigration(chargeId: Long, eventId: Long): CourtEventChargeResponse {
    val charge = getOffenderCharge(chargeId)
    val appearance = findCourtAppearance(id = eventId)
    return findCourtEventCharge(
      CourtEventChargeId(offenderCharge = charge, courtEvent = appearance),
    ).toCourtEventCharge()
  }

  fun refreshCaseIdentifiers(offenderNo: String, caseId: Long, request: CaseIdentifierRequest) {
    val courtCase = courtCaseRepository.findByIdOrNull(caseId)
      ?: throw NotFoundException("Court case $caseId not found")
    val existingDpsCaseIdentifiers = courtCase.getDpsCaseInfoNumbers()
    val requestCaseIdentifierReferences = request.caseIdentifiers.map { it.reference }

    val caseIdentifiersToRemove =
      existingDpsCaseIdentifiers.filter { it.id.reference !in request.caseIdentifiers.map { it.reference } }
    val caseIdentifiersToAdd =
      (requestCaseIdentifierReferences - existingDpsCaseIdentifiers.map { it.id.reference }).map {
        OffenderCaseIdentifier(
          id = OffenderCaseIdentifierPK(
            identifierType = CaseIdentifierType.DPS_CASE_REFERENCE,
            courtCase = courtCase,
            reference = it,
          ),

        )
      }

    log.info("Removing case identifiers for offender $offenderNo: ${caseIdentifiersToRemove.map { it.id }}")
    log.info("Adding case identifiers offender $offenderNo: ${caseIdentifiersToAdd.map { it.id }}")
    courtCase.caseInfoNumbers.removeAll(caseIdentifiersToRemove)
    courtCase.caseInfoNumbers.addAll(caseIdentifiersToAdd)
  }

  fun convertToRecallSentences(offenderNo: String, request: ConvertToRecallRequest): ConvertToRecallResponse {
    val (convertToRecallRequest, clonedCourtCases) = cloneCasesIfRequired(request)

    // It would be odd for the sentences to sit across bookings, but given DPS is booking agnostic,
    // it would make sense to not make any assumptions
    val bookingIds = convertToRecallRequest.sentences.map { it.sentenceId.offenderBookingId }.toSet()

    val sentencesInRecall = convertToRecallRequest.sentences.updateSentences()
    sentencingAdjustmentService.convertAdjustmentsToRecallEquivalents(sentencesInRecall)
    val adjustmentsUpdated = sentencingAdjustmentService.activateAllAdjustment(sentencesInRecall)
    convertToRecallRequest.returnToCustody.createOrUpdateBooking(bookingIds)

    // Create a new CourtEvent for each unique CourtCase associated with each OffenderSentence
    val uniqueCourtCases = sentencesInRecall.mapNotNull { it.courtCase }.toSet()
    // Create a new CourtEvent for each unique CourtCase
    val courtEvents = uniqueCourtCases.map { courtCase ->
      createRecallBreachCourtAppearance(
        courtCase = courtCase,
        recallRevocationDate = convertToRecallRequest.recallRevocationDate,
        sentencesInRecall = sentencesInRecall,
      )
    }

    bookingIds.forEach { bookingId ->
      imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
        bookingId = bookingId,
        reason = UPDATE_SENTENCE,
      )
    }
    telemetryClient.trackEvent(
      "sentences-recalled",
      mapOf(
        "bookingId" to bookingIds.joinToString { it.toString() },
        "sentenceSequences" to convertToRecallRequest.sentences.map { it.sentenceId.sentenceSequence }.joinToString { it.toString() },
        "offenderNo" to offenderNo,
        "clonedCourtCaseIds" to (clonedCourtCases?.courtCases?.map { it.courtCase.id } ?: emptyList()).joinToString { it.toString() },
        "courtCaseCloned" to (clonedCourtCases != null).toString(),
      ),
      null,
    )

    return ConvertToRecallResponse(
      courtEventIds = courtEvents.map { it.id },
      sentenceAdjustmentsActivated = adjustmentsUpdated.filter { it.adjustmentIds.isNotEmpty() }.map {
        SentenceIdAndAdjustmentIds(
          sentenceId = SentenceId(
            offenderBookingId = it.sentenceId.offenderBooking.bookingId,
            sentenceSequence = it.sentenceId.sequence,
          ),
          adjustmentIds = it.adjustmentIds,
        )
      },
      clonedCourtCases = clonedCourtCases,
    )
  }

  fun updateRecallSentences(offenderNo: String, request: UpdateRecallRequest): UpdateRecallResponse {
    val removedBreachCourtEventIds = mutableListOf<Long>()
    val updatedBreachCourtEventIds = mutableListOf<Long>()
    val bookingIds = request.sentences.map { it.sentenceId.offenderBookingId }.toSet()
    val sentencesInRecall = request.sentences.updateSentences()
    val courtCasesInRecall = sentencesInRecall.mapNotNull { it.courtCase }.toSet()
    request.sentencesRemoved.updateSentences()
    request.returnToCustody.createOrUpdateBooking(bookingIds)
    val casesUpdated = request.beachCourtEventIds.mapNotNull {
      courtEventRepository.findByIdOrNullWaitForLock(it)?.let { courtEvent ->
        if (courtEvent.courtCase in courtCasesInRecall) {
          courtEvent.setEventDateAndTime(request.recallRevocationDate.atTime(LocalTime.MIDNIGHT))
          updatedBreachCourtEventIds.add(it)
          courtEvent.courtCase
        } else {
          courtEventRepository.delete(courtEvent)
          removedBreachCourtEventIds.add(it)
          null
        }
      }
    }
    bookingIds.forEach { bookingId ->
      imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
        bookingId = bookingId,
        reason = UPDATE_SENTENCE,
      )
    }

    val newCasesAddedToRecall = courtCasesInRecall - casesUpdated.toSet()
    val createdBreachCourtEventIds = newCasesAddedToRecall.map { courtCase ->
      createRecallBreachCourtAppearance(
        courtCase = courtCase,
        recallRevocationDate = request.recallRevocationDate,
        sentencesInRecall = sentencesInRecall,
      )
    }.map { it.id }

    telemetryClient.trackEvent(
      "recall-sentences-updated",
      mapOf(
        "bookingId" to bookingIds.joinToString { it.toString() },
        "sentenceSequences" to request.sentences.map { it.sentenceId.sentenceSequence }.joinToString { it.toString() },
        "removedSentenceSequences" to request.sentencesRemoved.map { it.sentenceId.sentenceSequence }.joinToString { it.toString() },
        "offenderNo" to offenderNo,
        "breachCourtEventIds" to request.beachCourtEventIds.joinToString { it.toString() },
        "removedBreachCourtEventIds" to removedBreachCourtEventIds.joinToString { it.toString() },
        "createdBreachCourtEventIds" to createdBreachCourtEventIds.joinToString { it.toString() },
      ),
      null,
    )

    return UpdateRecallResponse(
      createdCourtEventIds = createdBreachCourtEventIds,
      updatedCourtEventIds = updatedBreachCourtEventIds,
      deletedCourtEventIds = removedBreachCourtEventIds,
    )
  }

  fun revertRecallSentences(offenderNo: String, request: RevertRecallRequest) {
    val bookingIds = request.sentences.map { it.sentenceId.offenderBookingId }.toSet()

    request.sentences.updateSentences()
    request.returnToCustody.createOrUpdateBooking(bookingIds)
    request.beachCourtEventIds.forEach {
      courtEventRepository.findByIdOrNullWaitForLock(it)?.run {
        courtEventRepository.delete(this)
      }
    }
    bookingIds.forEach { bookingId ->
      imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
        bookingId = bookingId,
        reason = UPDATE_SENTENCE,
      )
    }

    telemetryClient.trackEvent(
      "recall-sentences-reverted",
      mapOf(
        "bookingId" to bookingIds.joinToString { it.toString() },
        "sentenceSequences" to request.sentences.map { it.sentenceId.sentenceSequence }.joinToString { it.toString() },
        "offenderNo" to offenderNo,
        "beachCourtEventIds" to request.beachCourtEventIds.joinToString { it.toString() },
      ),
      null,
    )
  }

  fun replaceRecallSentences(offenderNo: String, request: DeleteRecallRequest) {
    val bookingIds = request.sentences.map { it.sentenceId.offenderBookingId }.toSet()

    val sentencesUpdated = request.sentences.updateSentences()
    sentencingAdjustmentService.convertAdjustmentsToPreRecallEquivalents(sentencesUpdated)
    request.beachCourtEventIds.forEach {
      courtEventRepository.findByIdOrNullWaitForLock(it)?.run {
        courtEventRepository.delete(this)
      }
    }
    bookingIds.forEach { bookingId ->
      findOffenderBooking(bookingId).fixedTermRecall = null
      offenderFixedTermRecallRepository.deleteById(bookingId)
      imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
        bookingId = bookingId,
        reason = UPDATE_SENTENCE,
      )
    }

    telemetryClient.trackEvent(
      "recall-sentences-replaced",
      mapOf(
        "bookingId" to bookingIds.joinToString { it.toString() },
        "sentenceSequences" to request.sentences.map { it.sentenceId.sentenceSequence }.joinToString { it.toString() },
        "offenderNo" to offenderNo,
        "beachCourtEventIds" to request.beachCourtEventIds.joinToString { it.toString() },
      ),
      null,
    )
  }

  private fun createRecallBreachCourtAppearance(courtCase: CourtCase, recallRevocationDate: LocalDate, sentencesInRecall: List<OffenderSentence>): CourtEvent {
    // Find all sentences associated with this court case that are being recalled
    val sentencesForCase = sentencesInRecall.filter {
      it.courtCase == courtCase
    }

    // Find the court from the last appearance
    val court = courtCase.courtEvents.maxByOrNull(CourtEvent::eventDate)!!.court

    // Create the court event
    val courtEvent = CourtEvent(
      offenderBooking = courtCase.offenderBooking,
      courtCase = courtCase,
      eventDate = recallRevocationDate,
      startTime = LocalDateTime.of(recallRevocationDate, LocalTime.MIDNIGHT),
      courtEventType = lookupMovementReasonType(RECALL_BREACH_HEARING),
      eventStatus = determineEventStatus(
        recallRevocationDate,
        courtCase.offenderBooking,
      ),
      court = court,
      outcomeReasonCode = lookupOffenceResultCode(RECALL_TO_PRISON),
      nextEventRequestFlag = false,
      directionCode = lookupDirectionType(DirectionType.OUT),
    )

    // Create CourtEventCharge for each offenderSentenceCharge in the OffenderSentence
    val offenderChargeIds =
      sentencesForCase.flatMap { sentence -> sentence.offenderSentenceCharges.map { it.offenderCharge.id } }.toSet()
    // Associate charges with the court event
    associateChargesWithAppearanceUsingCourtEventOutcome(
      courtEventChargesToUpdate = offenderChargeIds.toList(),
      courtEvent = courtEvent,
    )

    return courtEventRepository.saveAndFlush(courtEvent)
  }

  private fun ReturnToCustodyRequest?.createOrUpdateBooking(bookingIds: Set<Long>) {
    if (this != null) {
      val enteredByStaff = findStaffByUsername(this.enteredByStaffUsername, fallBackUsername = datasourceUsername.uppercase())
      bookingIds.forEach { bookingId ->
        with(findOffenderBooking(bookingId)) {
          if (fixedTermRecall == null) {
            fixedTermRecall = OffenderFixedTermRecall(
              returnToCustodyDate = this@createOrUpdateBooking.returnToCustodyDate,
              staff = enteredByStaff,
              recallLength = this@createOrUpdateBooking.recallLength.toLong(),
              offenderBooking = this,
            )
          } else {
            with(fixedTermRecall!!) {
              returnToCustodyDate = this@createOrUpdateBooking.returnToCustodyDate
              staff = enteredByStaff
              recallLength = this@createOrUpdateBooking.recallLength.toLong()
            }
          }
        }
      }
    } else {
      bookingIds.forEach { bookingId ->
        findOffenderBooking(bookingId).fixedTermRecall = null
        offenderFixedTermRecallRepository.deleteById(bookingId)
      }
    }
  }

  private fun List<RecallRelatedSentenceDetails>.updateSentences(): List<OffenderSentence> = this.map { sentence ->
    val offenderBooking = findOffenderBooking(sentence.sentenceId.offenderBookingId)
    with(findSentenceWithLock(booking = offenderBooking, sentenceSequence = sentence.sentenceId.sentenceSequence)) {
      category = lookupSentenceCategory(sentence.sentenceCategory)
      calculationType = lookupSentenceCalculationType(
        categoryCode = sentence.sentenceCategory,
        calcType = sentence.sentenceCalcType,
      )
      status = if (sentence.active) "A" else "I"
      offenderSentenceRepository.saveAndFlush(this)
    }
  }

  private fun findLatestBooking(offenderNo: String): OffenderBooking = offenderBookingRepository.findLatestByOffenderNomsId(offenderNo)
    ?: throw NotFoundException("Prisoner $offenderNo not found or has no bookings")

  private fun checkOffenderExists(offenderNo: String): Boolean {
    if (offenderRepository.existsByNomsId(offenderNo)) {
      return true
    }
    throw NotFoundException("Prisoner $offenderNo not found")
  }

  private fun findOffenderBooking(id: Long): OffenderBooking = offenderBookingRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Offender booking $id not found")

  private fun findOffenderBookingWithLock(id: Long): OffenderBooking = offenderBookingRepository.findByIdOrNullWaitForLock(id)
    ?: throw NotFoundException("Offender booking $id not found")

  private fun findCourtCase(id: Long, offenderNo: String): CourtCase = courtCaseRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Court case $id for $offenderNo not found")

  private fun findCourtCaseWithLock(id: Long, offenderNo: String): CourtCase = courtCaseRepository.findByIdOrNullWaitForLock(id)
    ?: throw NotFoundException("Court case $id for $offenderNo not found")

  private fun findCourtAppearance(id: Long, offenderNo: String): CourtEvent = courtEventRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Court appearance $id for $offenderNo not found")

  private fun findCourtAppearance(id: Long): CourtEvent = courtEventRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Court appearance $id not found")

  private fun findCourtAppearanceWithLock(id: Long, offenderNo: String): CourtEvent = courtEventRepository.findByIdOrNullWaitForLock(id)
    ?: throw NotFoundException("Court appearance $id for $offenderNo not found")

  private fun findSentence(sentenceSequence: Long, booking: OffenderBooking): OffenderSentence = offenderSentenceRepository.findByIdOrNull(
    SentenceId(
      sequence = sentenceSequence,
      offenderBooking = booking,
    ),
  )
    ?: throw NotFoundException("Sentence for booking ${booking.bookingId} and sentence sequence $sentenceSequence not found")

  private fun findSentenceWithLock(sentenceSequence: Long, booking: OffenderBooking): OffenderSentence = offenderSentenceRepository.findByIdOrNullWaitForLock(
    SentenceId(
      sequence = sentenceSequence,
      offenderBooking = booking,
    ),
  )
    ?: throw NotFoundException("Sentence for booking ${booking.bookingId} and sentence sequence $sentenceSequence not found")

  private fun findSentenceTerm(
    termSequence: Long,
    sentenceSequence: Long,
    booking: OffenderBooking,
    offenderNo: String,
  ): OffenderSentenceTerm = offenderSentenceTermRepository.findByIdOrNull(
    OffenderSentenceTermId(
      termSequence = termSequence,
      sentenceSequence = sentenceSequence,
      offenderBooking = booking,
    ),
  )
    ?: throw NotFoundException("Sentence term for offender $offenderNo, booking ${booking.bookingId}, term sequence $termSequence and sentence sequence $sentenceSequence not found")

  private fun findSentenceTermWithLock(
    termSequence: Long,
    sentenceSequence: Long,
    booking: OffenderBooking,
    offenderNo: String,
  ): OffenderSentenceTerm = offenderSentenceTermRepository.findByIdOrNullWaitForLock(
    OffenderSentenceTermId(
      termSequence = termSequence,
      sentenceSequence = sentenceSequence,
      offenderBooking = booking,
    ),
  )
    ?: throw NotFoundException("Sentence term for offender $offenderNo, booking ${booking.bookingId}, term sequence $termSequence and sentence sequence $sentenceSequence not found")

  private fun findOffenderCharge(id: Long, offenderNo: String): OffenderCharge = offenderChargeRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Offender Charge $id for $offenderNo not found")

  private fun findOffenderChargeWithLock(id: Long, offenderNo: String): OffenderCharge = offenderChargeRepository.findByIdOrNullWaitForLock(id)
    ?: throw NotFoundException("Offender Charge $id for $offenderNo not found")

  private fun findCourtEventCharge(id: CourtEventChargeId, offenderNo: String): CourtEventCharge = courtEventChargeRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Court event charge with offenderChargeId ${id.offenderCharge.id} for $offenderNo not found")

  private fun findCourtEventCharge(id: CourtEventChargeId): CourtEventCharge = courtEventChargeRepository.findByIdOrNull(id)
    ?: throw NotFoundException("Court event charge with offenderChargeId ${id.offenderCharge.id} not found")

  private fun findCourtEventChargeWithLock(id: CourtEventChargeId, offenderNo: String): CourtEventCharge = courtEventChargeRepository.findByIdOrNullWaitForLock(id)
    ?: throw NotFoundException("Court event charge with offenderChargeId ${id.offenderCharge.id} for $offenderNo not found")

  private fun lookupLegalCaseType(code: String): LegalCaseType = legalCaseTypeRepository.findByIdOrNull(
    LegalCaseType.pk(code),
  ) ?: throw BadDataException("Legal Case Type $code not found")

  private fun lookupSentenceTermType(code: String): SentenceTermType = sentenceTermTypeRepository.findByIdOrNull(
    SentenceTermType.pk(code),
  ) ?: throw BadDataException("Sentence term type $code not found")

  private fun lookupSentenceCategory(code: String): SentenceCategoryType = sentenceCategoryRepository.findByIdOrNull(
    SentenceCategoryType.pk(code),
  ) ?: throw BadDataException("Sentence category $code not found")

  private fun lookupSentenceCalculationType(categoryCode: String, calcType: String): SentenceCalculationType = sentenceCalculationTypeRepository.findByIdOrNull(
    SentenceCalculationTypeId(calculationType = calcType, category = categoryCode),
  )
    ?: throw BadDataException("Sentence calculation with category $categoryCode and calculation type $calcType not found")

  @Suppress("SameParameterValue")
  private fun lookupDirectionType(code: String): DirectionType = directionTypeRepository.findByIdOrNull(
    DirectionType.pk(code),
  ) ?: throw BadDataException("Case status $code not found")

  private fun lookupCaseStatus(code: String): CaseStatus = caseStatusRepository.findByIdOrNull(
    CaseStatus.pk(code),
  ) ?: throw BadDataException("Case status $code not found")

  private fun lookupEstablishment(courtId: String): AgencyLocation = agencyLocationRepository.findByIdOrNull(courtId)
    ?: throw BadDataException("Establishment $courtId not found")

  private fun lookupEventStatusType(code: String): EventStatus = eventStatusTypeRepository.findByIdOrNull(
    EventStatus.pk(code),
  ) ?: throw BadDataException("EventStatus Type $code not found")

  private fun lookupMovementReasonType(code: String): MovementReason = movementReasonTypeRepository.findByIdOrNull(
    MovementReason.pk(code),
  ) ?: throw BadDataException("Movement reason $code not found")

  private fun lookupOffence(offenceCode: String): Offence {
    val statuteCode = offenceCode.take(4)
    return offenceRepository.findByIdOrNull(OffenceId(offenceCode = offenceCode, statuteCode = statuteCode))
      ?: throw BadDataException("Offence with offence code $offenceCode: and statute code: $statuteCode not found")
  }

  private fun lookupOffenceResultCode(code: String): OffenceResultCode = offenceResultCodeRepository.findByIdOrNull(code)
    ?: throw BadDataException("Offence result code $code not found")

  private fun lookupChargeStatusType(code: String): ChargeStatusType = chargeStatusTypeRepository.findByIdOrNull(
    ChargeStatusType.pk(code),
  ) ?: throw BadDataException("Charge status Type $code not found")

  private fun findStaffByUsername(username: String): Staff = staffUserAccountRepository.findByUsername(username)?.staff
    ?: throw BadDataException("Username $username not found")

  private fun findStaffByUsername(username: String, fallBackUsername: String): Staff = runCatching { findStaffByUsername(username) }.getOrElse { findStaffByUsername(fallBackUsername) }

  fun cloneCourtCasesToLatestBookingFor(offenderNo: String, caseId: Long): BookingCourtCaseCloneResponse {
    val case = courtCaseRepository.findByIdOrNull(caseId) ?: throw NotFoundException("Court case $caseId not found")
    val latestBooking = findLatestBooking(offenderNo)
    if (case.offenderBooking == latestBooking) {
      throw BadDataException("Cannot clone court cased from the latest booking ${case.offenderBooking.bookingId} on to itself")
    }

    if (case.offenderBooking.offender.nomsId != offenderNo) {
      throw BadDataException("Cannot clone court case $caseId for offender $offenderNo since case belongs to offender ${case.offenderBooking.offender.nomsId}")
    }

    return cloneCourtCasesToLatestBookingFrom(case)
  }

  fun cloneCourtCasesToLatestBookingFrom(case: CourtCase): BookingCourtCaseCloneResponse {
    val booking = offenderBookingRepository.findByIdOrNull(case.offenderBooking.bookingId)!!
    val relevantCourtCases = findRelatedCasesFrom(case)
    val latestBooking = findLatestBooking(booking.offender.nomsId)

    if (booking == latestBooking) {
      throw BadDataException("Cannot clone court cased from the latest booking ${booking.bookingId} on to itself")
    }

    return cloneCourtCasesToLatestBookingFrom(latestBooking, booking.courtCases.filter { relevantCourtCases.contains(it) })
  }
  fun cloneCourtCasesToLatestBookingFrom(cases: List<CourtCase>): BookingCourtCaseCloneResponse {
    // though unlikely, there is nothing to stop DPS recalling sentences over several bookings - so deal with it here
    // by cloning booking by booking and aggregating the response
    val groupedByBooking = cases.groupBy { it.offenderBooking.bookingId }
    val cloneResponse = groupedByBooking.map { (bookingId, cases) ->
      val booking = offenderBookingRepository.findByIdOrNull(bookingId)!!
      val relevantCourtCases = cases.flatMap { findRelatedCasesFrom(it) }.toSet()
      val latestBooking = findLatestBooking(booking.offender.nomsId)

      if (booking == latestBooking) {
        throw BadDataException("Cannot clone court cased from the latest booking ${booking.bookingId} on to itself")
      }
      cloneCourtCasesToLatestBookingFrom(latestBooking, booking.courtCases.filter { relevantCourtCases.contains(it) })
    }

    return cloneResponse.let { response ->
      BookingCourtCaseCloneResponse(
        courtCases = response.flatMap { it.courtCases },
        sentenceAdjustments = response.flatMap { it.sentenceAdjustments },
      )
    }
  }

  private fun findRelatedCasesFrom(rootCase: CourtCase): Set<CourtCase> = rootCase.linkedOrConsecutiveSentenceLinked(mutableSetOf(rootCase)).toSet()

  private fun CourtCase.linkedOrConsecutiveSentenceLinked(alreadyRelatedCases: Set<CourtCase>): Set<CourtCase> {
    val casesLinkedFromThisCase = sourceCombinedCases.toMutableList()
    val casesLinkedFromToCase = targetCombinedCase?.let { mutableListOf(it) } ?: mutableListOf()
    val casesLinkedViaConsecutiveSentencesFromThisCase = sentences
      .mapNotNull { it.consecutiveSentence }
      .filter { it.courtCase != this }
      .mapNotNull { it.courtCase }
    val casesLinkedViaConsecutiveSentencesToThisCase = this.offenderBooking.courtCases
      .flatMap { it.sentences }
      .filter { it.consecutiveSentence?.courtCase == this && it.courtCase != this }
      .mapNotNull { it.courtCase }

    val casesLinked = mutableSetOf<CourtCase>()
    casesLinked += casesLinkedViaConsecutiveSentencesFromThisCase
    casesLinked += casesLinkedViaConsecutiveSentencesToThisCase
    casesLinked += casesLinkedFromThisCase
    casesLinked += casesLinkedFromToCase

    val newCasesLinked = casesLinked.filter { !alreadyRelatedCases.contains(it) }.toSet()

    return alreadyRelatedCases + newCasesLinked.flatMap { it.linkedOrConsecutiveSentenceLinked(alreadyRelatedCases + newCasesLinked) }
  }

  private fun cloneCourtCasesToLatestBookingFrom(latestBooking: OffenderBooking, sourceCourtCases: List<CourtCase>): BookingCourtCaseCloneResponse {
    val clonedCasesWithSource = sourceCourtCases.map { sourceCase ->
      auditRepository.withAdditionalInfo("DPS Clone from case ${sourceCase.id}") {
        courtCaseRepository.saveAndFlush(
          CourtCase(
            offenderBooking = latestBooking,
            legalCaseType = sourceCase.legalCaseType,
            beginDate = sourceCase.beginDate,
            // make case active unless this is a source of a linked case
            caseStatus = if (sourceCase.targetCombinedCase != null) sourceCase.caseStatus else lookupCaseStatus("A"),
            court = sourceCase.court,
            // set this later as the last update to offender case to prevent NOMIS trigger adding ti identifiers table
            primaryCaseInfoNumber = null,
            caseSequence = courtCaseRepository.getNextCaseSequence(latestBooking),
            caseInfoNumbers = mutableListOf(),
            statusUpdateReason = sourceCase.statusUpdateReason,

          ).also { clonedCase ->
            clonedCase.offenderCharges += sourceCase.offenderCharges.map { offenderCharge ->
              OffenderCharge(
                offenderBooking = latestBooking,
                offence = offenderCharge.offence,
                courtCase = clonedCase,
                offencesCount = offenderCharge.offencesCount,
                offenceDate = offenderCharge.offenceDate,
                offenceEndDate = offenderCharge.offenceEndDate,
                plea = offenderCharge.plea,
                propertyValue = offenderCharge.propertyValue,
                totalPropertyValue = offenderCharge.totalPropertyValue,
                cjitCode1 = offenderCharge.cjitCode1,
                cjitCode2 = offenderCharge.cjitCode2,
                cjitCode3 = offenderCharge.cjitCode3,
                chargeStatus = offenderCharge.chargeStatus,
                resultCode1 = offenderCharge.resultCode1,
                resultCode2 = offenderCharge.resultCode2,
                resultCode1Indicator = offenderCharge.resultCode1Indicator,
                resultCode2Indicator = offenderCharge.resultCode2Indicator,
                mostSeriousFlag = offenderCharge.mostSeriousFlag,
              )
            }
          },
        ).also { clonedCase ->
          clonedCase.courtEvents += sourceCase.courtEvents.map { courtEvent ->
            CourtEvent(
              offenderBooking = latestBooking,
              courtCase = clonedCase,
              eventDate = courtEvent.eventDate,
              startTime = courtEvent.getEventDateAndTime(),
              courtEventType = courtEvent.courtEventType,
              judgeName = courtEvent.judgeName,
              eventStatus = courtEvent.eventStatus,
              court = courtEvent.court,
              outcomeReasonCode = courtEvent.outcomeReasonCode,
              commentText = courtEvent.commentText,
              nextEventRequestFlag = courtEvent.nextEventRequestFlag,
              orderRequestedFlag = courtEvent.orderRequestedFlag,
              nextEventDate = courtEvent.nextEventDate,
              nextEventStartTime = courtEvent.nextEventStartTime,
              directionCode = courtEvent.directionCode,
              holdFlag = courtEvent.holdFlag,
            ).also { clonedCourtEvent ->
              clonedCourtEvent.courtOrders += courtEvent.courtOrders.map { courtOrder ->
                CourtOrder(
                  offenderBooking = latestBooking,
                  courtCase = clonedCase,
                  courtEvent = clonedCourtEvent,
                  courtDate = courtOrder.courtDate,
                  issuingCourt = courtOrder.issuingCourt,
                  courtInfoId = courtOrder.courtInfoId,
                  orderType = courtOrder.orderType,
                  orderStatus = courtOrder.orderStatus,
                  dueDate = courtOrder.dueDate,
                  seriousnessLevel = courtOrder.seriousnessLevel,
                  requestDate = courtOrder.requestDate,
                  nonReportFlag = courtOrder.nonReportFlag,
                  commentText = courtOrder.commentText,
                ).also { clonedCourtOrder ->
                  clonedCourtOrder.sentencePurposes += courtOrder.sentencePurposes.map { sentencePurpose ->
                    SentencePurpose(
                      id = SentencePurposeId(
                        order = clonedCourtOrder,
                        orderPartyCode = sentencePurpose.id.orderPartyCode,
                        purposeCode = sentencePurpose.id.purposeCode,
                      ),
                    )
                  }
                }
              }
            }
          }
          clonedCase.sentences += sourceCase.sentences.map { offenderSentence ->
            val lineSequence = offenderSentenceRepository.getNextLineSequence(latestBooking).toInt()
            val newSequence = offenderSentenceRepository.getNextSequence(latestBooking)
            val sourceCourtOrders = sourceCase.courtEvents.flatMap { it.courtOrders }
            val clonedCourtOrders = clonedCase.courtEvents.flatMap { it.courtOrders }
            offenderSentenceRepository.saveAndFlush(
              OffenderSentence(
                id = SentenceId(
                  offenderBooking = latestBooking,
                  sequence = newSequence,
                ),
                status = offenderSentence.status,
                calculationType = offenderSentence.calculationType,
                courtOrder = clonedCourtOrders[sourceCourtOrders.indexOf(offenderSentence.courtOrder)],
                startDate = offenderSentence.startDate,
                // set to null then reset to real value once all cases have been cloned
                consecSequence = null,
                endDate = offenderSentence.endDate,
                commentText = offenderSentence.commentText,
                absenceCount = offenderSentence.absenceCount,
                courtCase = clonedCase,
                etdCalculatedDate = offenderSentence.etdCalculatedDate,
                mtdCalculatedDate = offenderSentence.mtdCalculatedDate,
                ltdCalculatedDate = offenderSentence.ltdCalculatedDate,
                ardCalculatedDate = offenderSentence.ardCalculatedDate,
                crdCalculatedDate = offenderSentence.crdCalculatedDate,
                pedCalculatedDate = offenderSentence.pedCalculatedDate,
                npdCalculatedDate = offenderSentence.npdCalculatedDate,
                ledCalculatedDate = offenderSentence.ledCalculatedDate,
                sedCalculatedDate = offenderSentence.sedCalculatedDate,
                prrdCalculatedDate = offenderSentence.prrdCalculatedDate,
                tariffCalculatedDate = offenderSentence.tariffCalculatedDate,
                dprrdCalculatedDate = offenderSentence.dprrdCalculatedDate,
                tusedCalculatedDate = offenderSentence.tusedCalculatedDate,
                aggSentenceSequence = offenderSentence.aggSentenceSequence,
                aggAdjustDays = offenderSentence.aggAdjustDays,
                sentenceLevel = offenderSentence.sentenceLevel,
                extendedDays = offenderSentence.extendedDays,
                counts = offenderSentence.counts,
                statusUpdateReason = offenderSentence.statusUpdateReason,
                category = offenderSentence.category,
                fineAmount = offenderSentence.fineAmount,
                dischargeDate = offenderSentence.dischargeDate,
                nomSentDetailRef = offenderSentence.nomSentDetailRef,
                nomConsToSentDetailRef = offenderSentence.nomConsToSentDetailRef,
                nomConsFromSentDetailRef = offenderSentence.nomConsFromSentDetailRef,
                nomConsWithSentDetailRef = offenderSentence.nomConsWithSentDetailRef,
                lineSequence = lineSequence,
                hdcExclusionFlag = offenderSentence.hdcExclusionFlag,
                hdcExclusionReason = offenderSentence.hdcExclusionReason,
                cjaAct = offenderSentence.cjaAct,
                sled2Calc = offenderSentence.sled2Calc,
                startDate2Calc = offenderSentence.startDate2Calc,
                adjustments = mutableListOf(),
              ).also { clonedSentence ->
                clonedSentence.offenderSentenceCharges += offenderSentence.offenderSentenceCharges.map { sourceOffenderSentenceCharge ->
                  val clonedOffenderSentenceCharge =
                    clonedCase.offenderCharges[sourceCase.offenderCharges.indexOf(sourceOffenderSentenceCharge.offenderCharge)]
                  OffenderSentenceCharge(
                    id = OffenderSentenceChargeId(
                      offenderBooking = latestBooking,
                      sequence = clonedSentence.id.sequence,
                      offenderChargeId = clonedOffenderSentenceCharge.id,
                    ),
                    offenderSentence = clonedSentence,
                    offenderCharge = clonedOffenderSentenceCharge,
                  )
                }
              },
            ).also { clonedSentence ->
              clonedSentence.offenderSentenceTerms += offenderSentence.offenderSentenceTerms.map { sourceOffenderSentenceTerm ->
                val termSequence = offenderSentenceTermRepository.getNextTermSequence(
                  offenderBookId = latestBooking.bookingId,
                  sentenceSeq = clonedSentence.id.sequence,
                )
                offenderSentenceTermRepository.saveAndFlush(
                  OffenderSentenceTerm(
                    id = OffenderSentenceTermId(
                      offenderBooking = latestBooking,
                      sentenceSequence = clonedSentence.id.sequence,
                      termSequence = termSequence,
                    ),
                    years = sourceOffenderSentenceTerm.years,
                    months = sourceOffenderSentenceTerm.months,
                    weeks = sourceOffenderSentenceTerm.weeks,
                    days = sourceOffenderSentenceTerm.days,
                    hours = sourceOffenderSentenceTerm.hours,
                    lifeSentenceFlag = sourceOffenderSentenceTerm.lifeSentenceFlag,
                    offenderSentence = clonedSentence,
                    startDate = sourceOffenderSentenceTerm.startDate,
                    endDate = sourceOffenderSentenceTerm.endDate,
                    sentenceTermType = sourceOffenderSentenceTerm.sentenceTermType,
                  ),
                )
              }
            }
          }
        }.let { courtCaseRepository.saveAndFlush(it) }
      }
    }.let { clonedCases ->
      // fix linked case
      clonedCases.forEachIndexed { caseIndex, clonedCase ->
        val sourceCase = sourceCourtCases[caseIndex]
        if (sourceCase.targetCombinedCase != null) {
          clonedCase.targetCombinedCase = clonedCases[sourceCourtCases.indexOf(sourceCase.targetCombinedCase)]
          clonedCase.targetCombinedCase!!.sourceCombinedCases += clonedCase
        }
      }

      // copy court event charges since we can have some pointing at a linked case that is only copied to booking after all cases are copied
      val sourceOffenderCharges = sourceCourtCases.flatMap { it.offenderCharges }
      val clonedOffenderCharges = clonedCases.flatMap { it.offenderCharges }
      clonedCases.forEachIndexed { caseIndex, clonedCase ->
        clonedCase.courtEvents.forEachIndexed { courtEventIndex, clonedCourtEvent ->
          val sourceCourtEvent = sourceCourtCases[caseIndex].courtEvents[courtEventIndex]

          clonedCourtEvent.courtEventCharges += sourceCourtEvent.courtEventCharges.map { sourceCourtEventCharge ->
            courtEventChargeRepository.saveAndFlush(
              CourtEventCharge(
                id = CourtEventChargeId(
                  offenderCharge = clonedOffenderCharges[sourceOffenderCharges.indexOf(sourceCourtEventCharge.id.offenderCharge)],
                  courtEvent = clonedCourtEvent,
                ),
                offencesCount = sourceCourtEventCharge.offencesCount,
                offenceDate = sourceCourtEventCharge.offenceDate,
                offenceEndDate = sourceCourtEventCharge.offenceEndDate,
                plea = sourceCourtEventCharge.plea,
                propertyValue = sourceCourtEventCharge.propertyValue,
                totalPropertyValue = sourceCourtEventCharge.totalPropertyValue,
                cjitCode1 = sourceCourtEventCharge.cjitCode1,
                cjitCode2 = sourceCourtEventCharge.cjitCode2,
                cjitCode3 = sourceCourtEventCharge.cjitCode3,
                resultCode1 = sourceCourtEventCharge.resultCode1,
                resultCode2 = sourceCourtEventCharge.resultCode2,
                resultCode1Indicator = sourceCourtEventCharge.resultCode1Indicator,
                resultCode2Indicator = sourceCourtEventCharge.resultCode2Indicator,
                mostSeriousFlag = sourceCourtEventCharge.mostSeriousFlag,
              ),
            ).also { clonedCourtEventCharge ->
              if (sourceCourtEventCharge.linkedCaseTransaction != null) {
                clonedCourtEventCharge.linkedCaseTransaction = sourceCourtEventCharge.linkedCaseTransaction.let { sourceLinkedCaseTransaction ->
                  val sourceLinkedCase = clonedCases[sourceCourtCases.indexOf(sourceLinkedCaseTransaction!!.sourceCase)]
                  val linkCaseTxnId = LinkCaseTxnId(
                    caseId = sourceLinkedCase.id,
                    combinedCaseId = clonedCase.id,
                    offenderChargeId = clonedCourtEventCharge.id.offenderCharge.id,
                  )
                  linkCaseTxnRepository.saveAndFlush(
                    LinkCaseTxn(
                      id = linkCaseTxnId,
                      courtEventId = clonedCourtEvent.id,
                      courtEventCharge = clonedCourtEventCharge,
                      sourceCase = sourceLinkedCase,
                      targetCase = clonedCase,
                      offenderCharge = clonedCourtEventCharge.id.offenderCharge,
                      courtEvent = clonedCourtEvent,
                    ),
                  )
                }
              }
            }
          }
        }
      }

      // fix up consecutive sequence numbers
      val sourceSentences = sourceCourtCases.flatMap { it.sentences }
      val clonedSentences = clonedCases.flatMap { it.sentences }

      sourceSentences.forEachIndexed { index, sourceSentence ->
        if (sourceSentence.consecutiveSentence != null) {
          val clonedSentence = clonedSentences[index]
          val nextSentenceIndex = sourceSentences.indexOf(sourceSentence.consecutiveSentence)
          clonedSentence.consecutiveSentence = clonedSentences[nextSentenceIndex]
          clonedSentence.consecSequence = clonedSentence.consecutiveSentence!!.id.sequence.toInt()
        }
      }

      // fix up case identifiers; this needs doing at the end to avoid NOMIS trigger seeing an insert and update to offender cases and trying
      // to insert the primary identifier into the case identifier table twice
      courtCaseRepository.saveAllAndFlush(clonedCases).also { clonedCases ->
        clonedCases.forEachIndexed { caseIndex, clonedCase ->
          val sourceCase = sourceCourtCases[caseIndex]
          sourceCase.primaryCaseInfoNumber?.also { primaryCaseInfoNumber ->
            clonedCase.primaryCaseInfoNumber = sourceCase.primaryCaseInfoNumber
            courtCaseRepository.updatePrimaryCaseInfoNumber(caseId = clonedCase.id, caseInfoNumber = primaryCaseInfoNumber)
          }

          // NOMIS trigger will insert primaryCaseInfoNumber - so exclude from our manually insert else we will have duplicate keys
          clonedCase.caseInfoNumbers += sourceCase.caseInfoNumbers.filterNot { caseIdentifier -> caseIdentifier.id.identifierType == "CASE/INFO#" && caseIdentifier.id.reference == sourceCase.primaryCaseInfoNumber }.map { caseInfoNumber ->
            OffenderCaseIdentifier(
              id = OffenderCaseIdentifierPK(
                identifierType = caseInfoNumber.id.identifierType,
                reference = caseInfoNumber.id.reference,
                courtCase = clonedCase,
              ),
            )
          }
        }
      }

      courtCaseRepository.saveAllAndFlush(clonedCases).also {
        imprisonmentStatusService.recalculateImprisonmentStatusAndMainOffence(
          bookingId = latestBooking.bookingId,
          reason = UPDATE_RESULT,
        )
      }
    }.zip(sourceCourtCases)

    val sourceSentences = clonedCasesWithSource.flatMap { (_, source) -> source.sentences }
    val clonedSentences = clonedCasesWithSource.flatMap { (cloned, _) -> cloned.sentences }

    return BookingCourtCaseCloneResponse(
      courtCases = clonedCasesWithSource.map { (cloned, source) ->
        ClonedCourtCaseResponse(
          courtCase = cloned.toCourtCaseResponse(),
          sourceCourtCase = source.toCourtCaseResponse(),
        )
      },
      sentenceAdjustments = sentencingAdjustmentService.copyAllAdjustment(
        fromSentences = sourceSentences,
        toSentences = clonedSentences,
      ).map {
        SentenceIdAndAdjustmentsCreated(
          sentenceId = SentenceId(
            offenderBookingId = it.sentenceId.offenderBooking.bookingId,
            sentenceSequence = it.sentenceId.sequence,
          ),
          adjustmentIds = it.adjustmentIds,
        )
      },
    )
  }

  private fun getOffenderChargesWithoutAssociations(offenderChargeList: List<OffenderCharge>): List<OffenderCharge> = offenderChargeList
    .filterNot { oc ->
      courtEventChargeRepository.existsByIdOffenderChargeId(
        offenderChargeId = oc.id,
      )
    }
}

private fun OffenderChargeRequest.toExistingOffenderChargeRequest(chargeId: Long): ExistingOffenderChargeRequest = ExistingOffenderChargeRequest(
  offenceCode = this.offenceCode,
  offenceDate = this.offenceDate,
  offenceEndDate = this.offenceEndDate,
  resultCode1 = this.resultCode1,
  propertyValue = this.propertyValue,
  offenderChargeId = chargeId,
)

private fun CourtCase.toCourtCaseResponse(): CourtCaseResponse = CourtCaseResponse(
  id = this.id,
  offenderNo = this.offenderBooking.offender.nomsId,
  bookingId = this.offenderBooking.bookingId,
  primaryCaseInfoNumber = this.primaryCaseInfoNumber,
  caseSequence = this.caseSequence,
  caseStatus = this.caseStatus.toCodeDescription(),
  legalCaseType = this.legalCaseType.toCodeDescription(),
  beginDate = this.beginDate,
  courtId = this.court.id,
  combinedCaseId = this.targetCombinedCase?.id,
  sourceCombinedCaseIds = this.sourceCombinedCases.map { it.id },
  lidsCaseId = this.lidsCaseId,
  lidsCombinedCaseId = this.lidsCombinedCaseId,
  statusUpdateReason = this.statusUpdateReason,
  statusUpdateComment = this.statusUpdateComment,
  statusUpdateDate = this.statusUpdateDate,
  statusUpdateStaffId = this.statusUpdateStaff?.id,
  createdDateTime = this.createDatetime,
  createdByUsername = this.createUsername,
  modifiedByUsername = this.modifyUserId,
  courtEvents = this.courtEvents.map { it.toCourtEvent() },
  offenderCharges = this.offenderCharges.map { it.toOffenderCharge() },
  caseInfoNumbers = this.caseInfoNumbers.filter { it.isDpsCaseInfoNumber() }.map { it.toCaseIdentifier() },
  sentences = this.sentences.filter { it.offenderSentenceCharges.isNotEmpty() }.map { it.toSentenceResponse() },
)

private fun OffenderCaseIdentifier.toCaseIdentifier(): CaseIdentifierResponse = CaseIdentifierResponse(
  reference = this.id.reference,
  type = this.id.identifierType,
  createDateTime = this.createDatetime,
  auditModuleName = this.auditModuleName,
  modifiedDateTime = this.modifyDatetime,
)

private fun OffenderCharge.toOffenderCharge(): OffenderChargeResponse = OffenderChargeResponse(
  id = this.id,
  offence = this.offence.toOffence(),
  offencesCount = this.offencesCount,
  offenceDate = this.offenceDate,
  offenceEndDate = this.offenceEndDate,
  plea = this.plea?.toCodeDescription(),
  propertyValue = this.propertyValue,
  totalPropertyValue = totalPropertyValue,
  cjitCode1 = this.cjitCode1,
  cjitCode2 = this.cjitCode2,
  cjitCode3 = this.cjitCode3,
  chargeStatus = this.chargeStatus?.toCodeDescription(),
  resultCode1 = this.resultCode1?.toOffenceResultCodeResponse(),
  resultCode2 = this.resultCode2?.toOffenceResultCodeResponse(),
  mostSeriousFlag = this.mostSeriousFlag,
  lidsOffenceNumber = this.lidsOffenceNumber,
  createdByUsername = this.createUsername,
  modifiedByUsername = this.modifyUserId,
)

private fun OffenceResultCode.toOffenceResultCodeResponse(): OffenceResultCodeResponse = OffenceResultCodeResponse(
  code = this.code,
  description = this.description,
  chargeStatus = this.chargeStatus,
  dispositionCode = this.dispositionCode,
  conviction = this.conviction,
)

private fun Offence.toOffence(): OffenceResponse = OffenceResponse(
  offenceCode = this.id.offenceCode,
  statuteCode = this.id.statuteCode,
  description = this.description,
)

private fun CourtEventCharge.toCourtEventCharge(): CourtEventChargeResponse = CourtEventChargeResponse(
  offenderCharge = this.id.offenderCharge.toOffenderCharge(),
  eventId = this.id.courtEvent.id,
  offencesCount = this.offencesCount,
  offenceDate = this.offenceDate,
  offenceEndDate = this.offenceEndDate,
  plea = this.plea?.toCodeDescription(),
  propertyValue = this.propertyValue,
  totalPropertyValue = totalPropertyValue,
  cjitCode1 = this.cjitCode1,
  cjitCode2 = this.cjitCode2,
  cjitCode3 = this.cjitCode3,
  resultCode1 = this.resultCode1?.toOffenceResultCodeResponse(),
  resultCode2 = this.resultCode2?.toOffenceResultCodeResponse(),
  mostSeriousFlag = this.mostSeriousFlag,
  linkedCaseDetails = this.linkedCaseTransaction?.toLinkedCaseDetails(),
  createdByUsername = this.createUsername,
  modifiedByUsername = this.modifyUserId,
)

private fun LinkCaseTxn.toLinkedCaseDetails(): LinkedCaseChargeDetails = LinkedCaseChargeDetails(
  caseId = this.sourceCase.id,
  eventId = this.courtEvent.id,
  dateLinked = this.createDatetime.toLocalDate(),
)

private fun CourtEvent.toCourtEvent(): CourtEventResponse = CourtEventResponse(
  id = this.id,
  caseId = this.courtCase?.id,
  offenderNo = this.offenderBooking.offender.nomsId,
  eventDateTime = this.getEventDateAndTime(),
  courtEventType = this.courtEventType.toCodeDescription(),
  eventStatus = this.eventStatus.toCodeDescription(),
  directionCode = this.directionCode?.toCodeDescription(),
  judgeName = this.judgeName,
  courtId = this.court.id,
  outcomeReasonCode = this.outcomeReasonCode?.toOffenceResultCodeResponse(),
  commentText = this.commentText,
  orderRequestedFlag = this.orderRequestedFlag,
  holdFlag = this.holdFlag,
  nextEventRequestFlag = this.nextEventRequestFlag,
  nextEventDateTime = this.nextEventDate?.let {
    this.nextEventStartTime?.let {
      LocalDateTime.of(
        this.nextEventDate,
        this.nextEventStartTime!!.toLocalTime(),
      )
    } ?: LocalDateTime.of(this.nextEventDate, LocalTime.MIDNIGHT)
  },
  createdDateTime = this.createDatetime,
  createdByUsername = this.createUsername,
  modifiedByUsername = this.modifyUserId,
  courtEventCharges = this.courtEventCharges.map { it.toCourtEventCharge() },
  courtOrders = this.courtOrders.map { it.toCourtOrder() },
  isClone = this.auditAdditionalInfo?.startsWith("DPS Clone") == true,
)

private fun CourtOrder.toCourtOrder(): CourtOrderResponse = CourtOrderResponse(
  id = this.id,
  courtDate = this.courtDate,
  issuingCourt = this.issuingCourt.id,
  courtInfoId = this.courtInfoId,
  orderType = this.orderType,
  orderStatus = this.orderStatus,
  dueDate = this.dueDate,
  requestDate = this.requestDate,
  seriousnessLevel = this.seriousnessLevel?.toCodeDescription(),
  commentText = this.commentText,
  nonReportFlag = this.nonReportFlag,
  sentencePurposes = this.sentencePurposes.map { it.toSentencePurpose() },
  eventId = this.courtEvent!!.id,
)

private fun SentencePurpose.toSentencePurpose(): SentencePurposeResponse = SentencePurposeResponse(
  orderId = this.id.order.id,
  orderPartyCode = this.id.orderPartyCode,
  purposeCode = this.id.purposeCode,
)

private fun OffenderSentenceTerm.toSentenceTermResponse(): SentenceTermResponse = SentenceTermResponse(
  termSequence = this.id.termSequence,
  years = this.years,
  months = this.months,
  weeks = this.weeks,
  days = this.days,
  hours = this.hours,
  startDate = this.startDate,
  endDate = this.endDate,
  lifeSentenceFlag = this.lifeSentenceFlag,
  sentenceTermType = this.sentenceTermType.toCodeDescription(),
  prisonId = this.id.offenderBooking.location.id,
  createdByUsername = this.createUsername,
  modifiedByUsername = this.modifyUserId,
)

fun OffenderSentence.toSentenceResponse(): SentenceResponse = SentenceResponse(
  bookingId = this.id.offenderBooking.bookingId,
  sentenceSeq = this.id.sequence,
  status = this.status,
  calculationType = CodeDescription(
    code = this.calculationType.id.calculationType,
    description = this.calculationType.description,
  ),
  startDate = this.startDate,
  // no referential integrity on courtEvent
  courtOrder = this.courtOrder?.takeIf { it.courtEvent != null }?.toCourtOrder(),
  consecSequence = this.consecutiveSentence?.id?.sequence?.toInt(),
  endDate = this.endDate,
  commentText = this.commentText,
  absenceCount = this.absenceCount,
  caseId = this.courtCase?.id,
  etdCalculatedDate = this.etdCalculatedDate,
  mtdCalculatedDate = this.mtdCalculatedDate,
  ltdCalculatedDate = this.ltdCalculatedDate,
  ardCalculatedDate = this.ardCalculatedDate,
  crdCalculatedDate = this.crdCalculatedDate,
  pedCalculatedDate = this.pedCalculatedDate,
  npdCalculatedDate = this.npdCalculatedDate,
  ledCalculatedDate = this.ledCalculatedDate,
  sedCalculatedDate = this.sedCalculatedDate,
  prrdCalculatedDate = this.prrdCalculatedDate,
  tariffCalculatedDate = this.tariffCalculatedDate,
  dprrdCalculatedDate = this.dprrdCalculatedDate,
  tusedCalculatedDate = this.tusedCalculatedDate,
  aggSentenceSequence = this.aggSentenceSequence,
  aggAdjustDays = this.aggAdjustDays,
  sentenceLevel = this.sentenceLevel,
  extendedDays = this.extendedDays,
  counts = this.counts,
  statusUpdateReason = this.statusUpdateReason,
  statusUpdateComment = this.statusUpdateComment,
  statusUpdateDate = this.statusUpdateDate,
  statusUpdateStaffId = this.statusUpdateStaff?.id,
  category = this.category.toCodeDescription(),
  fineAmount = this.fineAmount,
  dischargeDate = this.dischargeDate,
  nomSentDetailRef = this.nomSentDetailRef,
  nomConsToSentDetailRef = this.nomConsToSentDetailRef,
  nomConsFromSentDetailRef = this.nomConsFromSentDetailRef,
  nomConsWithSentDetailRef = this.nomConsWithSentDetailRef,
  lineSequence = this.lineSequence,
  hdcExclusionFlag = this.hdcExclusionFlag,
  hdcExclusionReason = this.hdcExclusionReason,
  cjaAct = this.cjaAct,
  sled2Calc = this.sled2Calc,
  startDate2Calc = this.startDate2Calc,
  createdDateTime = this.createDatetime,
  createdByUsername = this.createUsername,
  modifiedByUsername = this.modifyUserId,
  sentenceTerms = this.offenderSentenceTerms.map { it.toSentenceTermResponse() },
  offenderCharges = this.offenderSentenceCharges.map { it.offenderCharge.toOffenderCharge() },
  missingCourtOffenderChargeIds = emptyList(),
  prisonId = this.id.offenderBooking.location.id,
  recallCustodyDate = this.id.offenderBooking.fixedTermRecall?.takeIf { this.isActiveRecallSentence() }?.let {
    RecallCustodyDate(
      returnToCustodyDate = it.returnToCustodyDate,
      recallLength = it.recallLength,
      comments = it.comments,
    )
  },
)

fun OffenderSentence.isActiveRecallSentence() = this.status == "A" && this.isRecallSentence()
fun OffenderSentence.isRecallSentence() = this.calculationType.isRecallSentence()

fun SentenceCalculationType.isRecallSentence() = with(this.id.calculationType) {
  startsWith("LR") ||
    contains("FTR") ||
    this in listOf("CUR", "CUR_ORA", "HDR", "HDR_ORA")
}

data class ClonedCaseCreateAppearance(val courtCase: CourtCase, val courtAppearanceRequest: CourtAppearanceRequest, val clonedCourtCases: BookingCourtCaseCloneResponse?)
data class ClonedCaseCreateCharge(val courtCase: CourtCase, val clonedCourtCases: BookingCourtCaseCloneResponse?)
fun OffenderBooking.isPreviousBooking() = bookingSequence != 1
