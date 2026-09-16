package ru.rightstep.logistic.domain.entity.ppm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.PropertyCodesEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;

import jakarta.persistence.*;

/** Акты (модуль "Логистика") */
@Entity
@Table(
  name = "ppm_voucher_logistic",
  uniqueConstraints = @UniqueConstraint(columnNames = "voucher_id")
)
public class VoucherLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private VoucherEntity voucher; //Референс на основную сущность

  @ManyToOne(fetch = FetchType.LAZY)
  private PropertyCodesEntity propertyCode; //Код имущества


  public VoucherEntity getVoucher() {
    return voucher;
  }

  public void setVoucher(VoucherEntity voucher) {
    this.voucher = voucher;
  }

  public PropertyCodesEntity getPropertyCode() {
    return propertyCode;
  }

  public void setPropertyCode(PropertyCodesEntity propertyCode) {
    this.propertyCode = propertyCode;
  }

 }
