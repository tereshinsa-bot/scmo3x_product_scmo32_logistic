package ru.rightstep.logistic.domain.entity.lgstcs;

/*-
 * #%L
 * RightStep Core
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.scmo.domain.entity.mdm.ServiceTypeForVoucherEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;


@Entity
@Table(name = "lgstcs_leveragedocument_package_amount",
  uniqueConstraints = @UniqueConstraint(columnNames = {"serviceTypeForVoucher_id", "documentPackage_id"})
)
public class LeverageDocumentPackageAmountEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  private ServiceTypeForVoucherEntity serviceTypeForVoucher; //Виды услуг для Актов

  @ManyToOne(fetch = FetchType.LAZY)
  private LeverageDocumentPackageEntity documentPackage; //Тарное место из документа исполнения

  @Column(name = "services_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal totalServicesAmountBasicCurrency; //Сумма услуг в рублях с НДС

  @Column(name = "services_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal totalServicesAmount; //Стоимость услуг с НДС


  public ServiceTypeForVoucherEntity getServiceTypeForVoucher() {
    return serviceTypeForVoucher;
  }

  public void setServiceTypeForVoucher(ServiceTypeForVoucherEntity serviceTypeForVoucher) {
    this.serviceTypeForVoucher = serviceTypeForVoucher;
  }

  public LeverageDocumentPackageEntity getDocumentPackage() {
    return documentPackage;
  }

  public void setDocumentPackage(LeverageDocumentPackageEntity documentPackage) {
    this.documentPackage = documentPackage;
  }

  public BigDecimal getTotalServicesAmountBasicCurrency() {
    return totalServicesAmountBasicCurrency;
  }

  public void setTotalServicesAmountBasicCurrency(BigDecimal totalServicesAmountBasicCurrency) {
    this.totalServicesAmountBasicCurrency = totalServicesAmountBasicCurrency;
  }

  public BigDecimal getTotalServicesAmount() {
    return totalServicesAmount;
  }

  public void setTotalServicesAmount(BigDecimal totalServicesAmount) {
    this.totalServicesAmount = totalServicesAmount;
  }

}
