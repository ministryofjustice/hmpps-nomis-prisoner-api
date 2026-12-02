package uk.gov.justice.digital.hmpps.nomisprisonerapi.jpa

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.MapsId
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import org.hibernate.Hibernate
import org.hibernate.annotations.JoinColumnOrFormula
import org.hibernate.annotations.JoinColumnsOrFormulas
import org.hibernate.annotations.JoinFormula
import org.hibernate.type.YesNoConverter
import java.time.LocalDate

@Entity
@Table(name = "OFFENDER_RELEASE_DETAILS")
class OffenderReleaseDetails(
  @Id
  @Column(name = "OFFENDER_BOOK_ID", nullable = false)
  var id: Long? = null,

  @OneToOne(fetch = FetchType.LAZY)
  @MapsId
  @JoinColumn(name = "OFFENDER_BOOK_ID")
  var offenderBooking: OffenderBooking,

  // Assigned by a database trigger in NOMIS so the value is supplied by the caller
  @Column(name = "EVENT_ID", nullable = false)
  var eventId: Long,

  @Column(name = "RELEASE_DATE")
  var releaseDate: LocalDate? = null,

  @Column(name = "COMMENT_TEXT")
  var comment: String? = null,

  @Column(name = "MOVEMENT_REASON_CODE")
  var movementReasonCode: String? = null,

  @ManyToOne
  @JoinColumnsOrFormulas(
    value = [
      JoinColumnOrFormula(formula = JoinFormula(value = "'${EventStatus.EVENT_STS}'", referencedColumnName = "domain")),
      JoinColumnOrFormula(column = JoinColumn(name = "EVENT_STATUS", referencedColumnName = "code")),
    ],
  )
  var eventStatus: EventStatus,

  @Column(name = "APPROVED_RELEASE_DATE")
  var approvedReleaseDate: LocalDate? = null,

  @Column(name = "AUTO_RELEASE_DATE")
  var autoReleaseDate: LocalDate? = null,

  @Column(name = "DTO_APPROVED_DATE")
  var dtoApprovedDate: LocalDate? = null,

  @Column(name = "DTO_MID_TERM_DATE")
  var dtoMidTermDate: LocalDate? = null,

  @Column(name = "VERIFIED_FLAG")
  @Convert(converter = YesNoConverter::class)
  var verified: Boolean = false,
) : NomisAuditableEntityBasic() {
  // Release details are always a release in NOMIS, so the type is fixed
  @Column(name = "MOVEMENT_TYPE", nullable = false)
  val movementType: String = "REL"

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other == null || Hibernate.getClass(this) != Hibernate.getClass(other)) return false
    other as OffenderReleaseDetails
    return id == other.id
  }

  override fun hashCode(): Int = javaClass.hashCode()

  @Override
  override fun toString(): String = this::class.simpleName + "(id = $id )"
}
