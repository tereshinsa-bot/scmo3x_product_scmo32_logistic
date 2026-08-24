package ru.rightstep.logistic.domain.entity.mdm;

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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.scmo.domain.entity.mdm.AreaEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;

import jakarta.persistence.*;

@Entity
@Table(name = "mdm_itemlogistic",
  uniqueConstraints = @UniqueConstraint(columnNames = "item_id"))
public class ItemLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private ItemEntity item;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "servicetype_id")
  private ServiceTypeEntity serviceType; //Тип услуги

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity shipper;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipper_address_id")
  private ContractorAddressEntity shipperAddress;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receiver_address_id")
  private ContractorAddressEntity receiverAddress;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipping_area_id")
  private AreaEntity shippingArea; //Зона отгрузки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "delivery_area_id")
  private AreaEntity deliveryArea; //Зона доставки


  @Transient
  public Integer getSn() {
    try {
      return this.getItem() != null ? Integer.parseInt(this.getItem().getCode()) : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }


  public ItemEntity getItem() {
    return item;
  }

  public void setItem(ItemEntity item) {
    this.item = item;
  }

  public ServiceTypeEntity getServiceType() {
    return serviceType;
  }

  public void setServiceType(ServiceTypeEntity serviceType) {
    this.serviceType = serviceType;
  }

  public ContractorEntity getShipper() {
    return shipper;
  }

  public void setShipper(ContractorEntity shipper) {
    this.shipper = shipper;
  }

  public ContractorAddressEntity getShipperAddress() {
    return shipperAddress;
  }

  public void setShipperAddress(ContractorAddressEntity shipperAddress) {
    this.shipperAddress = shipperAddress;
  }

  public ContractorEntity getReceiver() {
    return receiver;
  }

  public void setReceiver(ContractorEntity receiver) {
    this.receiver = receiver;
  }

  public ContractorAddressEntity getReceiverAddress() {
    return receiverAddress;
  }

  public void setReceiverAddress(ContractorAddressEntity receiverAddress) {
    this.receiverAddress = receiverAddress;
  }

  public AreaEntity getShippingArea() {
    return shippingArea;
  }

  public void setShippingArea(AreaEntity shippingArea) {
    this.shippingArea = shippingArea;
  }

  public AreaEntity getDeliveryArea() {
    return deliveryArea;
  }

  public void setDeliveryArea(AreaEntity deliveryArea) {
    this.deliveryArea = deliveryArea;
  }

}
