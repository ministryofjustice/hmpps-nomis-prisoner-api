package uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinColumns
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.Hibernate
import uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa.helper.EntityOpen
import java.io.Serializable

@Embeddable
data class OffenderReorderSentenceId(
  @Column(name = "OFFENDER_BOOK_ID", nullable = false)
  val offenderBookId: Long,

  @Column(name = "SENTENCE_SEQ", nullable = false)
  val sentenceSeq: Long,
) : Serializable

/**
 * Legacy NOMIS table holding a copy of a sentence when sentences were reordered. Only mapped so that rows are
 * removed when the associated sentence is deleted, otherwise the ORDER_ID foreign key blocks court order deletion.
 * There is no database foreign key to OFFENDER_SENTENCES so orphaned rows can exist.
 */
@Entity
@Table(name = "OFFENDER_REORDER_SENTENCES")
@EntityOpen
class OffenderReorderSentence(
  @EmbeddedId
  val id: OffenderReorderSentenceId,

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumns(
    value = [
      JoinColumn(
        name = "OFFENDER_BOOK_ID",
        referencedColumnName = "OFFENDER_BOOK_ID",
        insertable = false,
        updatable = false,
      ),
      JoinColumn(
        name = "SENTENCE_SEQ",
        referencedColumnName = "SENTENCE_SEQ",
        insertable = false,
        updatable = false,
      ),
    ],
  )
  val sentence: OffenderSentence,

  // mapped so Hibernate nulls the reference when the order is deleted in the same flush ahead of this row (e.g. court case delete)
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ORDER_ID")
  var courtOrder: CourtOrder? = null,

  // a sentence sequence can be reused on a different case after the original case is deleted
  @Column(name = "CASE_ID")
  val caseId: Long? = null,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other == null || Hibernate.getClass(this) != Hibernate.getClass(other)) return false
    other as OffenderReorderSentence
    return id == other.id
  }

  override fun hashCode(): Int = javaClass.hashCode()
}
