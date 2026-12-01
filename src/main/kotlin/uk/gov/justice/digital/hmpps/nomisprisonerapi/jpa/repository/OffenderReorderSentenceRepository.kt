package uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReorderSentence
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.OffenderReorderSentenceId

@Repository
interface OffenderReorderSentenceRepository : JpaRepository<OffenderReorderSentence, OffenderReorderSentenceId> {
  @Query(
    """
    select r.id from OffenderReorderSentence r
    where r.id.offenderBookId in (select b.bookingId from OffenderBooking b where b.offender.nomsId = :offenderNo)
    and not exists (
      select 1 from OffenderSentence s
      where s.id.offenderBooking.bookingId = r.id.offenderBookId and s.id.sequence = r.id.sentenceSeq
      and (s.courtCase.id = r.caseId or (s.courtCase is null and r.caseId is null))
    )
    """,
  )
  fun findIdsWithoutSentenceByOffenderNo(offenderNo: String): List<OffenderReorderSentenceId>
}
