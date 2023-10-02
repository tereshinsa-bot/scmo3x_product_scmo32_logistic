package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.logistic.models.scmo_lgstcs.DocumentType;
import ru.rightstep.scmo.models.scmo_mlm.ResourceType;

import javax.persistence.*;

/** Типы документов */
@Entity
@Table(name="lgstcs_document_type", uniqueConstraints={
  @UniqueConstraint(name="bk_lgstcs_document_type_code_idx", columnNames="str_code"),
  @UniqueConstraint(name="bk_lgstcs_document_type_name_idx", columnNames="name")
})
public class DocumentTypeEntity extends DictEntityBase {

  @Enumerated(EnumType.STRING)
  @Column(name="format")
  private DocumentType.Format format;

  @Column
  @ColumnDefault("false")
  private Boolean invoice = false;


  public DocumentType.Format getFormat() {
    return format;
  }

  public void setFormat(DocumentType.Format format) {
    this.format = format;
  }

  public Boolean getInvoice() {
    return invoice;
  }

  public void setInvoice(Boolean invoice) {
    this.invoice = invoice;
  }

}
