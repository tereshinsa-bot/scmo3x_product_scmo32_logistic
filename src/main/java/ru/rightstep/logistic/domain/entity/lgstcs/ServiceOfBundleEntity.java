package ru.rightstep.logistic.domain.entity.lgstcs;

/*-
 * #%L
 * RightStep SCMO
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

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IParent;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.Service2ContractEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Услуги Пакета */
@Entity
@Table(
  name = "lgstcs_service_of_bundle",
  uniqueConstraints = @UniqueConstraint(columnNames = {"bundle_id", "service2contract_id"})
)
public class ServiceOfBundleEntity extends EntityBase implements IParent {

  @ManyToOne(fetch = FetchType.LAZY)
  private BundleEntity bundle; //Номер пакета

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "service2contract_id")
  private Service2ContractEntity service2Contract;

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal qty;

  /** ПД аванса*/
  @Column(name="date_due_prepayment")
  private LocalDateTime dateDuePrepayment;

  /** ПД постоплаты*/
  @Column(name="date_due_postpayment")
  private LocalDateTime dateDuePostpayment;

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal cost; //Тариф

  @Column(length = 4000)
  private String comment; //Комментарий

  @ColumnDefault("false")
  private Boolean priceconfirmed = false; //Ставка согласована


  @Override
  public EntityBase getParent() {
    return bundle;
  }


  @Transient
  public CurrencyEntity getCurrency() {
    if (this.getService2Contract() == null || this.getService2Contract().getContract() == null) {
      return null;
    }
    return this.getService2Contract().getContract().getCurrency();
  }


  public BundleEntity getBundle() {
    return bundle;
  }

  public void setBundle(BundleEntity bundle) {
    this.bundle = bundle;
  }

  public Service2ContractEntity getService2Contract() {
    return service2Contract;
  }

  public void setService2Contract(Service2ContractEntity service2Contract) {
    this.service2Contract = service2Contract;
  }

  public BigDecimal getQty() {
    return qty;
  }

  public void setQty(BigDecimal qty) {
    this.qty = qty;
  }

  /** ПД аванса*/
  public LocalDateTime getDateDuePrepayment() {
    return dateDuePrepayment;
  }
  /** ПД аванса*/
  public void setDateDuePrepayment(LocalDateTime dateDuePrepayment) {
    this.dateDuePrepayment = dateDuePrepayment;
  }

  /** ПД постоплаты*/
  public LocalDateTime getDateDuePostpayment() {
    return dateDuePostpayment;
  }
  /** ПД постоплаты*/
  public void setDateDuePostpayment(LocalDateTime dateDuePostpayment) {
    this.dateDuePostpayment = dateDuePostpayment;
  }

  public BigDecimal getCost() {
    return cost;
  }

  public void setCost(BigDecimal cost) {
    this.cost = cost;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }

  public Boolean getPriceconfirmed() {
    return priceconfirmed;
  }

  public void setPriceconfirmed(Boolean priceconfirmed) {
    this.priceconfirmed = priceconfirmed;
  }

}
