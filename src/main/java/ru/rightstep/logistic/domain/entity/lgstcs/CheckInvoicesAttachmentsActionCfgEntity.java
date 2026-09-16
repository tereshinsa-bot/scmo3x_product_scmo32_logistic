package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="lgstcs_check_invoices_attachments_action")
public class CheckInvoicesAttachmentsActionCfgEntity extends ActionAbstractEntity {


  @Column(name = "services_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal totalAmountBasicCurrency = BigDecimal.ZERO; //Сумма в рублях с НДС


  public BigDecimal getTotalAmountBasicCurrency() {
    return totalAmountBasicCurrency;
  }

  public void setTotalAmountBasicCurrency(BigDecimal totalAmountBasicCurrency) {
    this.totalAmountBasicCurrency = totalAmountBasicCurrency;
  }

}
