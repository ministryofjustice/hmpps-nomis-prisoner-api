package uk.gov.justice.digital.hmpps.nomisprisonerapi.staff

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.nomisprisonerapi.core.IdRange
import uk.gov.justice.digital.hmpps.nomisprisonerapi.core.toIdRanges
import uk.gov.justice.digital.hmpps.nomisprisonerapi.data.NotFoundException
import uk.gov.justice.digital.hmpps.nomisprisonerapi.helpers.toAudit
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Caseload
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.InternetAddress
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.Staff
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.StaffUserAccount
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.UserCaseload
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.UserCaseloadRole
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.UserGroupCaseloadAdministrator
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.UserGroupMember
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository.StaffRepository

@Service
@Transactional
class StaffService(
  private val staffRepository: StaffRepository,
) {
  fun getStaffDetails(staffId: Long, dpsRolesOnly: Boolean): StaffResponse = staffRepository.findByIdOrNull(staffId)
    ?.toStaffResponse(dpsRolesOnly)
    ?: throw NotFoundException("Staff with id=$staffId does not exist")

  fun getStaffDetails(username: String, dpsRolesOnly: Boolean): StaffResponse = staffRepository.findByAccountsUsername(username)
    ?.toStaffResponse(dpsRolesOnly)
    ?: throw NotFoundException("Staff with username=$username does not exist")

  fun findStaffIdRanges(pageSize: Int, active: Boolean): List<IdRange> = staffRepository.findEveryPageSizeStaffId(pageSize, if (active) 1 else 0)
    .toIdRanges()

  fun findStaffIdsInRange(fromStaffId: Long, toStaffId: Long, active: Boolean): List<Long> = staffRepository.findStaffIdsBetweenIds(fromStaffId, toStaffId, if (active) 1 else 0)

  fun getStaffIdsFromId(
    staffId: Long,
    pageSize: Int,
  ): StaffIdsPage = staffRepository.getStaffIdsFromId(
    staffId = staffId,
    pageSize = pageSize,
  )
    .map { StaffIdResponse(staffId = it.id) }.let { StaffIdsPage(it) }

  fun getStaffIds(
    pageRequest: Pageable,
  ): Page<StaffIdResponse> = staffRepository.findAllStaffIds(pageRequest).map {
    StaffIdResponse(staffId = it.id)
  }

  fun Staff.toStaffResponse(dpsRolesOnly: Boolean): StaffResponse = StaffResponse(
    id = id,
    firstName = firstName,
    lastName = lastName,
    emailAddresses = emails.sortedBy { it.internetAddressId }.map { it.toStaffEmail() },
    status = status.code,
    accounts = accounts.map { it.toUserAccount(dpsRolesOnly) },
    audit = toAudit(),
  )

  fun InternetAddress.toStaffEmail() = StaffEmail(
    emailAddressId = internetAddressId,
    email = internetAddress,
    audit = toAudit(),
  )

  fun StaffUserAccount.toUserAccount(dpsRolesOnly: Boolean) = StaffAccount(
    username = username,
    typeCode = type.code,
    status = accountDetail?.status ?: "",
    sourceCode = source.code,
    activeCaseloadId = activeCaseloadId,
    lastLoggedIn = lastLoggedIn,
    caseloads = userCaseloads.sortedBy { it.id.caseloadId }.map { it.toStaffAccountCaseload(dpsRolesOnly) },
    audit = toAudit(),
    adminCaseloads = adminCaseloads.sortedBy { it.id.caseloadId }.map { it.toAdminCaseload() },
    memberCaseloads = memberCaseloads.sortedBy { it.id.caseloadId }.map { it.toMemberCaseload() },
  )

  fun UserCaseload.toStaffAccountCaseload(dpsRolesOnly: Boolean): StaffAccountCaseload = StaffAccountCaseload(
    caseloadId = id.caseloadId,
    roles = if (!dpsRolesOnly || id.caseloadId == Caseload.DPS_CASELOAD) {
      userCaseloadRoles.map { it.toRole() }
    } else {
      emptyList()
    },
    audit = toAudit(),
  )

  fun UserCaseloadRole.toRole(): Role = Role(
    code = role.code,
    name = role.name,
    audit = toAudit(),
  )
  fun UserGroupCaseloadAdministrator.toAdminCaseload(): AdminCaseload = AdminCaseload(
    caseloadId = id.caseloadId,
    active = active,
    expiryDate = expiryDate,
    audit = toAudit(),
  )
  fun UserGroupMember.toMemberCaseload(): MemberCaseload = MemberCaseload(
    caseloadId = id.caseloadId,
    active = active,
    startDate = startDate,
    expiryDate = expiryDate,
    audit = toAudit(),
  )
}
