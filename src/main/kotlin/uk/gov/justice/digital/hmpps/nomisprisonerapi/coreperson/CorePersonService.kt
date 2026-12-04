package uk.gov.justice.digital.hmpps.nomisprisonerapi.coreperson

import com.microsoft.applicationinsights.TelemetryClient
import jakarta.persistence.EntityManager
import jakarta.transaction.Transactional
import org.slf4j.LoggerFactory
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.nomisprisonerapi.audit.Audit
import uk.gov.justice.digital.hmpps.nomisprisonerapi.config.trackEvent
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.BadDataException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.ConflictException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.NotFoundException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.toCodeDescription
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helpers.toAudit
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helpers.truncateToUtf8Length
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AddressPhone
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AddressUsage
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AddressUsageId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.AddressUsageType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.City
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Country
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.County
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.IdentifierType
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Offender
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderIdentifier
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderIdentifierPK
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderInternetAddress
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderPhone
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.PhoneUsage
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.ProfileCode
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.ProfileCodeId
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.AddressPhoneRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderAddressRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBeliefRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderBookingRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderIdentifierRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderInternetAddressRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderPhoneRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.OffenderRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.ProfileCodeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.ReferenceCodeRepository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderAddress as JpaOffenderAddress
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderBelief as JpaOffenderBelief

@Transactional
@Service
class CorePersonService(
  private val entityManager: EntityManager,
  private val offenderRepository: OffenderRepository,
  private val offenderBookingRepository: OffenderBookingRepository,
  private val offenderBeliefRepository: OffenderBeliefRepository,
  private val offenderIdentifierRepository: OffenderIdentifierRepository,
  private val offenderInternetAddressRepository: OffenderInternetAddressRepository,
  private val offenderPhoneRepository: OffenderPhoneRepository,
  private val offenderAddressRepository: OffenderAddressRepository,
  private val addressPhoneRepository: AddressPhoneRepository,
  private val phoneUsageRepository: ReferenceCodeRepository<PhoneUsage>,
  private val identifierTypeRepository: ReferenceCodeRepository<IdentifierType>,
  private val addressUsageTypeRepository: ReferenceCodeRepository<AddressUsageType>,
  private val cityRepository: ReferenceCodeRepository<City>,
  private val countyRepository: ReferenceCodeRepository<County>,
  private val countryRepository: ReferenceCodeRepository<Country>,
  private val profileCodeRepository: ProfileCodeRepository,
  private val telemetryClient: TelemetryClient,
) {
  fun getOffender(prisonNumber: String): CorePerson {
    val latestBooking = offenderBookingRepository.findLatestByOffenderNomsId(prisonNumber)
    val (currentAlias, rootOffender) = currentAliasAndRootOffender(prisonNumber)
    val allOffenders = offenderRepository.findByNomsId(prisonNumber).sortedBy { it.id }

    return CorePerson(
      prisonNumber = prisonNumber,
      inOutStatus = latestBooking?.inOutStatus ?: "OUT",
      activeFlag = latestBooking?.active ?: false,
      offenders = allOffenders.map {
        it.toCoreOffender(currentAlias.id)
      },
      addresses = getAddresses(rootOffender),
      phoneNumbers = getPhoneNumbers(rootOffender),
      emailAddresses = getEmailAddresses(rootOffender),
      beliefs = offenderBeliefRepository.findBeliefsByRootOffenderId(rootOffender.id).map { it.toBelief() },
    )
  }

  fun getOffenderForReconciliation(prisonNumber: String): CorePerson {
    val (currentAlias, rootOffender) = currentAliasAndRootOffender(prisonNumber)
    return CorePerson(
      prisonNumber = prisonNumber,
      inOutStatus = null,
      activeFlag = false,
      offenders = offenderRepository.findByNomsId(prisonNumber).sortedBy { it.id }.map {
        it.toCoreOffender(currentAliasId = currentAlias.id, includeIdentifiers = true)
      },
      addresses = getAddresses(rootOffender),
      phoneNumbers = getPhoneNumbers(rootOffender),
      emailAddresses = getEmailAddresses(rootOffender),
      beliefs = offenderBeliefRepository.findBeliefsByRootOffenderId(rootOffender.id).map { it.toBelief() },
    )
  }

  fun getOffenderReligions(prisonNumber: String): List<OffenderBelief> = offenderBeliefRepository.findBeliefsByPrisonNumber(prisonNumber).map { it.toBelief() }

  fun getOffenderEmail(offenderId: Long, emailAddressId: Long): OffenderEmailAddress = emailOf(
    offenderId = offenderId,
    emailAddressId = emailAddressId,
  ).toOffenderEmailAddress()

  fun createOffenderEmail(prisonNumber: String, request: CreateOffenderEmailRequest): CreateOffenderEmailResponse = offenderInternetAddressRepository.saveAndFlush(
    OffenderInternetAddress(
      offender = rootOffender(prisonNumber),
      emailAddress = request.email,
    ),
  ).let { CreateOffenderEmailResponse(emailAddressId = it.internetAddressId) }

  fun updateOffenderEmail(prisonNumber: String, emailAddressId: Long, request: UpdateOffenderEmailRequest) {
    emailOf(prisonNumber = prisonNumber, emailAddressId = emailAddressId).run {
      request.also {
        internetAddress = it.email
      }
    }
  }

  fun deleteOffenderEmail(prisonNumber: String, emailAddressId: Long) {
    val rootOffenderId = rootOffender(prisonNumber).id
    offenderInternetAddressRepository.findByIdOrNull(emailAddressId)?.also {
      if (it.offender.id != rootOffenderId) throw BadDataException("Internet Address of $emailAddressId does not exist on offender $prisonNumber but does on offender ${it.offender.id}")
    }
    offenderInternetAddressRepository.deleteById(emailAddressId)
  }

  fun getOffenderPhone(offenderId: Long, phoneId: Long): OffenderPhoneNumber = phoneOf(
    offenderId = offenderId,
    phoneId = phoneId,
  ).toOffenderPhoneNumber()

  fun createOffenderPhone(prisonNumber: String, request: CreateOffenderPhoneRequest): CreateOffenderPhoneResponse = offenderPhoneRepository.saveAndFlush(
    OffenderPhone(
      offender = rootOffender(prisonNumber),
      phoneNo = request.number,
      extNo = request.extension,
      phoneType = phoneTypeOf(request.typeCode),
    ),
  ).let { CreateOffenderPhoneResponse(phoneId = it.phoneId) }

  fun updateOffenderPhone(prisonNumber: String, phoneId: Long, request: UpdateOffenderPhoneRequest) {
    phoneOf(prisonNumber = prisonNumber, phoneId = phoneId).run {
      request.also {
        phoneNo = it.number
        extNo = it.extension
        phoneType = phoneTypeOf(it.typeCode)
      }
    }
  }

  fun deleteOffenderPhone(prisonNumber: String, phoneId: Long) {
    val rootOffenderId = rootOffender(prisonNumber).id
    offenderPhoneRepository.findByIdOrNull(phoneId)?.also {
      if (it.offender.id != rootOffenderId) throw BadDataException("Phone of $phoneId does not exist on offender $prisonNumber but does on offender ${it.offender.id}")
    }
    offenderPhoneRepository.deleteById(phoneId)
  }

  fun getOffenderAddress(offenderId: Long, addressId: Long): OffenderAddress = offenderAddressOf(
    offenderId = offenderId,
    addressId = addressId,
  ).toOffenderAddress()

  @Audit("DPS_SYNCHRONISATION_CORE_PERSON")
  fun createOffenderAddress(prisonNumber: String, request: CreateOffenderAddressRequest): CreateOffenderAddressResponse {
    val lookupFailures = mutableMapOf<String, String>()
    val offender = rootOffender(prisonNumber)
    clearOtherPrimaryAndMailFlags(rootOffenderId = offender.id, primary = request.primaryAddress, mail = request.mailAddress)
    val address = offenderAddressRepository.saveAndFlush(
      request.let {
        JpaOffenderAddress(
          offender = offender,
          premise = it.premise,
          street = it.street,
          locality = it.locality,
          flat = it.flat,
          postalCode = it.postcode,
          city = cityOf(it.city, lookupFailures),
          county = countyOf(it.county, lookupFailures),
          country = countryOf(it.countryCode),
          noFixedAddress = it.noFixedAddress,
          primaryAddress = it.primaryAddress,
          mailAddress = it.mailAddress,
          comment = it.comment,
          startDate = it.startDate,
          endDate = it.endDate,
        ).also { newAddress ->
          newAddress.usages.addAll(
            request.addressUsages?.map { usage ->
              AddressUsage(
                AddressUsageId(newAddress, usage),
                active = true,
                addressUsage = addressUsageTypeOf(usage),
              )
            } ?: emptyList(),
          )
        }
      },
    )
    if (lookupFailures.isNotEmpty()) {
      telemetryClient.trackEvent(
        "offender-address-lookup-failed",
        mapOf(
          "prisonNumber" to prisonNumber,
          "addressId" to address.addressId.toString(),
        ) + lookupFailures,
      )
    }
    return CreateOffenderAddressResponse(addressId = address.addressId)
  }

  @Audit("DPS_SYNCHRONISATION_CORE_PERSON")
  fun updateOffenderAddress(prisonNumber: String, addressId: Long, request: UpdateOffenderAddressRequest) {
    val lookupFailures = mutableMapOf<String, String>()
    offenderAddressOf(prisonNumber = prisonNumber, addressId = addressId).run {
      clearOtherPrimaryAndMailFlags(rootOffenderId = offender.id, primary = request.primaryAddress, mail = request.mailAddress, excludeAddressId = addressId)
      request.also {
        premise = it.premise
        street = it.street
        locality = it.locality
        flat = it.flat
        postalCode = it.postcode
        city = cityOf(it.city, lookupFailures)
        county = countyOf(it.county, lookupFailures)
        country = countryOf(it.countryCode)
        noFixedAddress = it.noFixedAddress
        primaryAddress = it.primaryAddress
        mailAddress = it.mailAddress
        comment = it.comment
        startDate = it.startDate
        endDate = it.endDate
      }
    }
    if (lookupFailures.isNotEmpty()) {
      telemetryClient.trackEvent(
        "offender-address-lookup-failed",
        mapOf(
          "prisonNumber" to prisonNumber,
          "addressId" to addressId.toString(),
        ) + lookupFailures,
      )
    }
  }

  @Audit("DPS_SYNCHRONISATION_CORE_PERSON")
  fun deleteOffenderAddress(prisonNumber: String, addressId: Long) {
    val rootOffenderId = rootOffender(prisonNumber).id
    offenderAddressRepository.findByIdOrNull(addressId)?.also {
      if (it.offender.id != rootOffenderId) throw BadDataException("Address of $addressId does not exist on offender $prisonNumber but does on offender ${it.offender.id}")
    }
    offenderAddressRepository.deleteById(addressId)
  }

  fun getOffenderAddressPhone(offenderId: Long, addressId: Long, phoneId: Long): OffenderPhoneNumber = addressPhoneOf(
    offenderId = offenderId,
    addressId = addressId,
    phoneId = phoneId,
  ).toOffenderPhoneNumber()

  fun createOffenderAddressPhone(
    prisonNumber: String,
    addressId: Long,
    request: CreateOffenderPhoneRequest,
  ): CreateOffenderPhoneResponse = addressPhoneRepository.saveAndFlush(
    AddressPhone(
      address = offenderAddressOf(prisonNumber = prisonNumber, addressId = addressId),
      phoneNo = request.number,
      extNo = request.extension,
      phoneType = phoneTypeOf(request.typeCode),
    ),
  ).let { CreateOffenderPhoneResponse(phoneId = it.phoneId) }

  fun updateOffenderAddressPhone(
    prisonNumber: String,
    addressId: Long,
    phoneId: Long,
    request: UpdateOffenderPhoneRequest,
  ) {
    addressPhoneOf(prisonNumber = prisonNumber, addressId = addressId, phoneId = phoneId).run {
      request.also {
        phoneNo = it.number
        extNo = it.extension
        phoneType = phoneTypeOf(it.typeCode)
      }
    }
  }

  fun deleteOffenderAddressPhone(prisonNumber: String, addressId: Long, phoneId: Long) {
    val rootOffenderId = rootOffender(prisonNumber).id
    addressPhoneRepository.findByIdOrNull(phoneId)?.also {
      if (it.address.addressId != addressId) throw BadDataException("Phone of $phoneId does not exist on address $addressId but does on address ${it.address.addressId}")
    }
    offenderAddressRepository.findByIdOrNull(addressId)?.also {
      if (it.offender.id != rootOffenderId) throw BadDataException("Address of $addressId does not exist on offender $prisonNumber but does on offender ${it.offender.id}")
    }

    addressPhoneRepository.deleteById(phoneId)
  }

  fun getOffenderAddressUsage(offenderId: Long, addressId: Long, usageCode: String): OffenderAddressUsage = addressUsageOf(offenderId, addressId, usageCode).toOffenderAddressUsage()

  @Audit("DPS_SYNCHRONISATION_CORE_PERSON")
  fun createOffenderAddressUsage(
    prisonNumber: String,
    addressId: Long,
    request: CreateOffenderAddressUsageRequest,
  ): OffenderAddressUsage {
    val address = offenderAddressOf(prisonNumber, addressId)
    if (address.usages.any { it.id.usageCode == request.usageCode }) {
      throw BadDataException("Usage of ${request.usageCode} already exists on address $addressId")
    }
    AddressUsage(
      id = AddressUsageId(address = address, usageCode = request.usageCode),
      active = request.active,
      addressUsage = addressUsageTypeOf(request.usageCode),
    ).also { address.usages.add(it) }
    offenderAddressRepository.saveAndFlush(address)
    entityManager.clear()
    return offenderAddressRepository.findByIdOrNull(address.addressId)!!
      .usages.first { it.id.usageCode == request.usageCode }
      .toOffenderAddressUsage()
  }

  @Audit("DPS_SYNCHRONISATION_CORE_PERSON")
  fun updateOffenderAddressUsage(
    prisonNumber: String,
    addressId: Long,
    usageCode: String,
    request: UpdateOffenderAddressUsageRequest,
  ) {
    addressUsageOf(prisonNumber, addressId, usageCode).let {
      // Address usage records are immutable, apart from their active flag.
      it.active = request.active
    }
  }

  @Audit("DPS_SYNCHRONISATION_CORE_PERSON")
  fun deleteOffenderAddressUsage(prisonNumber: String, addressId: Long, usageCode: String) {
    val address = offenderAddressOf(prisonNumber, addressId)
    if (!address.usages.removeIf { it.id.usageCode == usageCode }) {
      throw NotFoundException("Usage $usageCode not found on address $addressId")
    }
  }

  fun updateOffenderAfterMerge(prisonNumber: String, request: CorePersonMergeRequest) {
    log.info("Updating offender {} after merge", prisonNumber)
    val offender =
      offenderRepository.findRootByNomsId(prisonNumber) ?: throw NotFoundException("Offender not found $prisonNumber")
    val religionsToUpdate =
      offenderBeliefRepository.findAllById(request.religions.map { it.beliefId }).associateBy { it.beliefId }
    for ((beliefId, endDate) in request.religions) {
      val toUpdate = religionsToUpdate[beliefId] ?: throw NotFoundException("Religion not found $beliefId")
      if (toUpdate.rootOffenderId != offender.id) {
        toUpdate.rootOffenderId = offender.id
      }
      toUpdate.endDate = endDate
    }
  }

  fun insertReligion(prisonNumber: String, request: CorePersonInsertReligionRequest): Long {
    val offender =
      offenderRepository.findRootByNomsId(prisonNumber) ?: throw NotFoundException("Offender not found $prisonNumber")
    val latestReligion = offenderBeliefRepository.findBeliefsByPrisonNumber(prisonNumber).firstOrNull()
    if (latestReligion != null) {
      latestReligion.endDate = request.startDate
    }

    val belief = offenderBeliefRepository.save(
      request.toOffenderBelief(
        rootOffenderId = offender.id,
        bookingId = offender.latestBooking().bookingId,
        profileCode = profileCodeRepository.findByIdOrNull(ProfileCodeId("RELF", request.beliefCode))
          ?: throw BadDataException("Belief code ${request.beliefCode} does not exist"),
      ),
    )
    return belief.beliefId
  }

  fun getIdentifier(offenderId: Long, sequenceNumber: Int): Identifier = offenderIdentifierRepository.findById(OffenderIdentifierPK(offenderOf(offenderId), sequenceNumber.toLong()))
    .orElseThrow { NotFoundException("Identifier not found for offender $offenderId and sequence $sequenceNumber") }
    .toIdentifier()

  fun getIdentifiers(offenderId: Long): List<Identifier> = offenderOf(offenderId).identifiers
    .sortedBy { it.id.sequence }
    .map { it.toIdentifier() }

  fun createOffenderIdentifiers(prisonNumber: String, request: CreateOffenderIdentifiersRequest): CreateOffenderIdentifiersResponse {
    val offender = currentAliasAndRootOffender(prisonNumber).currentAlias
    val types = request.identifiers.map { it.type }.distinct().associateWith { identifierTypeOf(it) }
    val requests = request.identifiers.map {
      it.copy(
        identifier = it.identifier.truncateToUtf8Length(20),
        issuedAuthority = it.issuedAuthority?.truncateToUtf8Length(240, includeSeeDpsSuffix = true),
      )
    }
    checkForDuplicateIdentifiers(prisonNumber, offender.rootOffenderId!!, requests)
    val firstSequence = offenderIdentifierRepository.getNextSequence(offender)
    val identifiers = offenderIdentifierRepository.saveAllAndFlush(
      requests.mapIndexed { index, it ->
        OffenderIdentifier(
          id = OffenderIdentifierPK(offender = offender, sequence = firstSequence + index),
          identifierType = types.getValue(it.type),
          identifier = it.identifier,
          issuedAuthority = it.issuedAuthority,
          issuedDate = it.issuedDate,
          rootOffenderId = offender.rootOffenderId!!,
          verified = it.verified,
        )
      },
    )
    return CreateOffenderIdentifiersResponse(
      offenderId = offender.id,
      identifiers = identifiers.map { CreatedOffenderIdentifier(sequence = it.id.sequence) },
    )
  }

  private fun checkForDuplicateIdentifiers(prisonNumber: String, rootOffenderId: Long, requests: List<CreateOffenderIdentifierRequest>) {
    requests.groupBy { it.type to it.identifier }.entries.firstOrNull { it.value.size > 1 }?.key?.let { (type, identifier) ->
      throw BadDataException("Identifier $type $identifier is duplicated in the request")
    }
    val existing = offenderIdentifierRepository.findByRootOffenderId(rootOffenderId).map { it.identifierType.code to it.identifier }.toSet()
    requests.firstOrNull { (it.type to it.identifier) in existing }?.let {
      throw ConflictException("Identifier ${it.type} ${it.identifier} already exists for prisoner $prisonNumber")
    }
  }

  fun getAlias(offenderId: Long): CoreOffender {
    val offender = offenderOf(offenderId)
    val prisonNumber = offender.nomsId
    val (currentAlias, _) = currentAliasAndRootOffender(prisonNumber)
    return offender.toCoreOffender(currentAliasId = currentAlias.id, includeIdentifiers = false)
  }

  fun getWorkingName(prisonNumber: String): WorkingName = WorkingName(offenderId = currentAliasAndRootOffender(prisonNumber).currentAlias.id)

  fun getOffenderAliasesAndIdentifiers(prisonNumber: String): List<CoreOffender> {
    val (currentAlias, _) = currentAliasAndRootOffender(prisonNumber)
    return offenderRepository.findByNomsId(prisonNumber).sortedBy { it.id }.map {
      it.toCoreOffender(currentAliasId = currentAlias.id, includeIdentifiers = true)
    }
  }

  fun getAddressesAndContacts(prisonNumber: String): CorePersonAddressContact = rootOffender(prisonNumber).let { rootOffender ->
    CorePersonAddressContact(
      addresses = getAddresses(rootOffender),
      emailAddresses = getEmailAddresses(rootOffender),
      phoneNumbers = getPhoneNumbers(rootOffender),
    )
  }

  private fun getAddresses(rootOffender: Offender): List<OffenderAddress> = rootOffender.addresses.map { it.toOffenderAddress() }

  private fun JpaOffenderAddress.toOffenderAddress(): OffenderAddress = OffenderAddress(
    addressId = addressId,
    flat = flat,
    premise = premise,
    street = street,
    locality = locality,
    postcode = postalCode,
    city = city?.toCodeDescription(),
    county = county?.toCodeDescription(),
    country = country?.toCodeDescription(),
    primaryAddress = primaryAddress,
    noFixedAddress = noFixedAddress,
    mailAddress = mailAddress,
    comment = comment,
    startDate = startDate,
    endDate = endDate,
    phoneNumbers = phones.map { it.toOffenderPhoneNumber() },
    usages = usages.filter { it.id.usageCode != "DISC" }.map { it.toOffenderAddressUsage() },
    createdDateTime = createDatetime,
    createdByUsername = createUsername,
    lastUpdatedDateTime = modifyDatetime,
    lastUpdatedByUsername = modifyUserId,
  )

  private fun getPhoneNumbers(rootOffender: Offender): List<OffenderPhoneNumber> = rootOffender.phones.map { number ->
    number.toOffenderPhoneNumber()
  }

  private fun uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Phone.toOffenderPhoneNumber() = OffenderPhoneNumber(
    phoneId = phoneId,
    number = phoneNo,
    type = phoneType.toCodeDescription(),
    extension = extNo,
    createdDateTime = createDatetime,
    createdByUsername = createUsername,
    lastUpdatedDateTime = modifyDatetime,
    lastUpdatedByUsername = modifyUserId,
  )

  private fun AddressUsage.toOffenderAddressUsage() = OffenderAddressUsage(
    addressId = id.address.addressId,
    usage = id.usageCode,
    active = active,
    createdDateTime = createDatetime,
    createdByUsername = createUsername,
    lastUpdatedDateTime = modifyDatetime,
    lastUpdatedByUsername = modifyUserId,
  )

  private fun getEmailAddresses(rootOffender: Offender): List<OffenderEmailAddress> = rootOffender.internetAddresses.map { address ->
    address.toOffenderEmailAddress()
  }

  private fun OffenderInternetAddress.toOffenderEmailAddress() = OffenderEmailAddress(
    emailAddressId = internetAddressId,
    email = internetAddress,
    createdDateTime = createDatetime,
    createdByUsername = createUsername,
    lastUpdatedDateTime = modifyDatetime,
    lastUpdatedByUsername = modifyUserId,
  )

  private fun currentAliasAndRootOffender(prisonNumber: String): CurrentAliasAndRoot {
    val rootOffender = rootOffender(prisonNumber)
    val currentAlias = offenderBookingRepository.findLatestByOffenderNomsId(prisonNumber)?.offender ?: rootOffender
    return CurrentAliasAndRoot(currentAlias, rootOffender)
  }

  private fun rootOffender(prisonNumber: String): Offender = offenderRepository.findRootByNomsId(prisonNumber) ?: throw NotFoundException("Offender not found $prisonNumber")

  private data class CurrentAliasAndRoot(val currentAlias: Offender, val rootOffender: Offender)

  private fun offenderOf(offenderId: Long) = offenderRepository.findById(offenderId).orElseThrow { NotFoundException("Offender not found $offenderId") }

  private fun emailOf(offenderId: Long, emailAddressId: Long): OffenderInternetAddress = (
    offenderInternetAddressRepository.findByIdOrNull(emailAddressId)
      ?: throw NotFoundException("Email with id=$emailAddressId does not exist")
    ).takeIf { it.offender.id == offenderId }
    ?: throw NotFoundException("Email with id=$emailAddressId on Offender with id=$offenderId does not exist")

  private fun emailOf(prisonNumber: String, emailAddressId: Long): OffenderInternetAddress = emailOf(
    offenderId = rootOffender(prisonNumber).id,
    emailAddressId = emailAddressId,
  )

  private fun phoneOf(offenderId: Long, phoneId: Long): OffenderPhone = (
    offenderPhoneRepository.findByIdOrNull(phoneId)
      ?: throw NotFoundException("Phone with id=$phoneId does not exist")
    ).takeIf { it.offender.id == offenderId }
    ?: throw NotFoundException("Phone with id=$phoneId on Offender with id=$offenderId does not exist")

  private fun phoneOf(prisonNumber: String, phoneId: Long): OffenderPhone = phoneOf(
    offenderId = rootOffender(prisonNumber).id,
    phoneId = phoneId,
  )

  private fun phoneTypeOf(code: String): PhoneUsage = phoneUsageRepository.findByIdOrNull(PhoneUsage.pk(code))
    ?: throw BadDataException("PhoneUsage with code $code does not exist")

  private fun identifierTypeOf(code: String): IdentifierType = identifierTypeRepository.findByIdOrNull(IdentifierType.pk(code))
    ?: throw BadDataException("IdentifierType with code $code does not exist")

  private fun addressUsageTypeOf(code: String): AddressUsageType = addressUsageTypeRepository.findByIdOrNull(AddressUsageType.pk(code))
    ?: throw BadDataException("Address usage with code $code does not exist")

  private fun cityOf(description: String?, lookupFailures: MutableMap<String, String>, key: String = "cityLookupFailure"): City? = description?.let {
    cityRepository.findByDomainAndDescriptionIgnoreCase(City.CITY, description)
      .also { city -> if (city == null) lookupFailures[key] = description }
  }

  private fun countyOf(description: String?, lookupFailures: MutableMap<String, String>, key: String = "countyLookupFailure"): County? = description?.let {
    countyRepository.findByDomainAndDescriptionIgnoreCase(County.COUNTY, description)
      .also { county -> if (county == null) lookupFailures[key] = description }
  }

  private fun countryOf(code: String?): Country? = code?.let {
    countryRepository.findByIdOrNull(Country.pk(code))
      ?: throw BadDataException("Country with code $code does not exist")
  }

  private fun offenderAddressOf(
    offenderId: Long,
    addressId: Long,
  ): JpaOffenderAddress = (
    offenderAddressRepository.findByIdOrNull(addressId)
      ?: throw NotFoundException("Address with id=$addressId does not exist")
    ).takeIf { it.offender.id == offenderId }
    ?: throw NotFoundException("Address with id=$addressId on Offender with id=$offenderId does not exist")

  private fun clearOtherPrimaryAndMailFlags(rootOffenderId: Long, primary: Boolean, mail: Boolean, excludeAddressId: Long? = null) {
    if (!primary && !mail) return
    offenderAddressRepository.findByOffender_RootOffenderId(rootOffenderId)
      .filter { it.addressId != excludeAddressId }
      .forEach {
        if (primary && it.primaryAddress) it.primaryAddress = false
        if (mail && it.mailAddress) it.mailAddress = false
      }
  }

  private fun offenderAddressOf(
    prisonNumber: String,
    addressId: Long,
  ): JpaOffenderAddress = offenderAddressOf(
    offenderId = rootOffender(prisonNumber).id,
    addressId = addressId,
  )

  private fun addressUsageOf(
    offenderId: Long,
    addressId: Long,
    usageCode: String,
  ): AddressUsage {
    val address = offenderAddressOf(offenderId, addressId)
    return address.usages.firstOrNull { it.id.usageCode == usageCode }
      ?: throw NotFoundException("Usage $usageCode not found on address $addressId")
  }

  private fun addressUsageOf(
    prisonNumber: String,
    addressId: Long,
    usageCode: String,
  ): AddressUsage = addressUsageOf(
    offenderId = rootOffender(prisonNumber).id,
    addressId = addressId,
    usageCode = usageCode,
  )

  private fun addressPhoneOf(
    offenderId: Long,
    addressId: Long,
    phoneId: Long,
  ): AddressPhone = (
    addressPhoneRepository.findByIdOrNull(phoneId)
      ?: throw NotFoundException("Address Phone with id=$phoneId does not exist")
    ).takeIf {
    it.address.addressId == offenderAddressOf(
      offenderId = offenderId,
      addressId = addressId,
    ).addressId
  }
    ?: throw NotFoundException("Address Phone with id=$phoneId on Address with id=$addressId on Offender with id=$offenderId does not exist")

  private fun addressPhoneOf(
    prisonNumber: String,
    addressId: Long,
    phoneId: Long,
  ): AddressPhone = addressPhoneOf(
    offenderId = rootOffender(prisonNumber).id,
    addressId = addressId,
    phoneId = phoneId,
  )

  private fun OffenderIdentifier.toIdentifier(): Identifier = Identifier(
    offenderId = id.offender.id,
    sequence = id.sequence,
    type = identifierType.toCodeDescription(),
    identifier = identifier,
    issuedAuthority = issuedAuthority,
    issuedDate = issuedDate,
    verified = verified ?: false,
    createdDateTime = createDatetime,
    createdByUsername = createUsername,
    lastUpdatedDateTime = modifyDatetime,
    lastUpdatedByUsername = modifyUserId,
  )

  private fun Offender.toCoreOffender(currentAliasId: Long, includeIdentifiers: Boolean = true): CoreOffender = CoreOffender(
    offenderId = id,
    title = title?.toCodeDescription(),
    firstName = firstName,
    middleName1 = middleName,
    middleName2 = middleName2,
    lastName = lastName,
    suffix = suffix?.toCodeDescription(),
    dateOfBirth = birthDate,
    birthPlace = birthPlace,
    birthCountry = birthCountry?.toCodeDescription(),
    ethnicity = ethnicity?.toCodeDescription(),
    sex = gender.toCodeDescription(),
    nameType = nameType?.toCodeDescription(),
    createDate = createDate,
    workingName = id == currentAliasId,
    identifiers = if (includeIdentifiers) {
      identifiers.map { it.toIdentifier() }
    } else {
      emptyList()
    },
    createdDateTime = createDatetime,
    createdByUsername = createUsername,
    lastUpdatedDateTime = modifyDatetime,
    lastUpdatedByUsername = modifyUserId,
  )

  companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
  }
}

private fun CorePersonInsertReligionRequest.toOffenderBelief(
  rootOffenderId: Long,
  bookingId: Long,
  profileCode: ProfileCode,
): JpaOffenderBelief = JpaOffenderBelief(
  rootOffenderId = rootOffenderId,
  bookingId = bookingId,
  beliefCode = profileCode,
  startDate = startDate,
  changeReason = comments?.isNotBlank() ?: false,
  comments = comments?.truncateToUtf8Length(4000, true),
  verified = false,
)

private fun JpaOffenderBelief.toBelief(): OffenderBelief = OffenderBelief(
  beliefId = beliefId,
  belief = beliefCode.toCodeDescription(),
  startDate = startDate,
  endDate = endDate,
  changeReason = changeReason,
  comments = comments,
  audit = toAudit(),
)
