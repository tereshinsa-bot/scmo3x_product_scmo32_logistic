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

import org.hibernate.annotations.Type;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Логистическая заявка */
@Entity
@Table(name = "lgstcs_logisticsorder",
  uniqueConstraints = @UniqueConstraint(name = "bk_lgstcs_logisticsorder_code_idx", columnNames = "str_code")
)
public class LogisticsOrderEntity extends PrimaryDemandEntity {

  @Column(name = "str_code")
  private String code; // Номер

  @Column(name = "date_receive")
  private LocalDateTime dateReceive; //Дата получения

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_type_id")
  private LogisticsOrderTypeEntity logisticsOrderType; //Вид

  @Column(name = "date_ready_to_ship")
  private LocalDateTime dateReadyToShip; //Готовность груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_primarydemand_id")
  private LogisticsOrderEntity parentPrimaryDemand; //Связанная заявка

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity supplier; //Поставщик

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "supplier_contract_id")
  private ContractEntity supplierContract; //Договор с поставщиком

  @Deprecated
  @Column(name = "delivery_terms_str")
  private String deliveryTerms_str; //Условия поставки

  @Enumerated(EnumType.STRING)
  private LogisticsOrder.BASIS basis; //Основание

  @Column
  private String sdo; //ГОЗ

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity shipper; //Грузоотправитель

  @Deprecated
  @Column(name = "shipment_address_str")
  private String shipmentAddress_str; //Адрес места отправки груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipper_contact_id")
  private EmployeeEntity shipperContact; //Контактное лицо юридического лица-отправителя груза

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver; //Грузополучатель

  @Deprecated
  @Column(name = "delivery_address_str")
  private String deliveryAddress_str; //Адрес места доставки груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receiver_contact_id")
  private EmployeeEntity receiverContact; //Контактное лицо юридического лица-получателя груза

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity customer; //Заказчик

  @Deprecated
  @Column(name = "customer_department_str")
  private String customerDepartment_str; //Подразделение-заказчик логистических услуг

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "customer_contact_id")
  private EmployeeEntity customerContact; //Контактное лицо Заказчика

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "planner_company_id")
  private ContractorEntity plannerCompany; //Организация, в которой работает Плановик

  @Deprecated
  @Column(name = "planner_department_str")
  private String plannerDepartment_str; //Подразделение, в котором работает Плановик

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "planner_contact_id")
  private EmployeeEntity plannerContact; //Плановик, отвечающий за согласование, маршрутизацию и исполнение заявки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "analytical_object_id")
  private AnalyticalObjectEntity analyticalObject; //Код объекта аналитического учета

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "program_classification_id")
  private ClassifierEntity programClassification; //Программа

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "project_classification_id")
  private ClassifierEntity projectClassification; //Проект

  @ManyToOne(fetch = FetchType.LAZY)
  private MVZEntity mvz; //МВЗ

  @Deprecated
  @Column(name = "company_str")
  private String company_str; //Компания

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "section_bdds_id")
  private SectionBDDSEntity sectionBDDS; //Статьи БДДС

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "section_bdr_id")
  private SectionBDREntity sectionBDR; //Статьи БДР

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "delivery_objective_id")
  private DeliveryObjectiveEntity deliveryObjective; //Цели поставок

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "funding_source_id")
  private FundingSourceEntity fundingSource; //Источники финансирования

  @Column(name = "funding_source_other")
  private String fundingSourceOther; //Иной источник финансирования

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "goods_owner_id")
  private GoodsOwnerEntity goodsOwner; //Собственник имущества

  @Column(name = "goods_owner_other")
  private String goodsOwnerOther; //Иной собственник имущества

  @Column(name = "shipment_name")
  private String shipmentName; //Наименование груза

  @Column(name = "shipment_name_eng")
  private String shipmentNameEng; //Наименование груза (eng)

  @Column
  private Boolean hazardous; //Опасный

//TODO удалить из базы
//  @Column(name = "hazard_class")
//  private Integer hazardClass; //Класс опасности

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "hazard_class_id")
  private DangerClassesEntity hazardClass; //Класс опасности

  @Column(name = "stacking_control")
  private Boolean stackingControl; //Контроль штабелирования

  @Column(name = "number_stacking_tiers")
  private Integer numberStackingTiers; //Кол-во ярусов штабелирования

  @Column(name = "temperature_control")
  private Boolean temperatureControl; //Температурный контроль

  @Column(name = "temperature_min")
  private BigDecimal temperatureMin; //Минимальная температура

  @Column(name = "temperature_max")
  private BigDecimal temperatureMax; //Максимальная температура

  @Column
  private Boolean fragile; //Хрупкий

  @Column(name = "prone_to_broke")
  private Boolean proneToBroke; //Подвержен бою

  @Column(name = "do_not_tilt")
  private Boolean doNotTilt; //Запрещено кантовать

  @Lob
  @Type(type = "text")
  private String note; //Особые отметки


  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    setDemandType(PrimaryDemand.DEMAND_TYPE.LOG);
  }


  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public LocalDateTime getDateReceive() {
    return dateReceive;
  }

  public void setDateReceive(LocalDateTime dateReceive) {
    this.dateReceive = dateReceive;
  }

  public LogisticsOrderTypeEntity getLogisticsOrderType() {
    return logisticsOrderType;
  }

  public void setLogisticsOrderType(LogisticsOrderTypeEntity logisticsOrderType) {
    this.logisticsOrderType = logisticsOrderType;
  }

  public LocalDateTime getDateReadyToShip() {
    return dateReadyToShip;
  }

  public void setDateReadyToShip(LocalDateTime dateReadyToShip) {
    this.dateReadyToShip = dateReadyToShip;
  }

  public LogisticsOrderEntity getParentPrimaryDemand() {
    return parentPrimaryDemand;
  }

  public void setParentPrimaryDemand(LogisticsOrderEntity parentPrimaryDemand) {
    this.parentPrimaryDemand = parentPrimaryDemand;
  }

  public ContractorEntity getSupplier() {
    return supplier;
  }

  public void setSupplier(ContractorEntity supplier) {
    this.supplier = supplier;
  }

  public ContractEntity getSupplierContract() {
    return supplierContract;
  }

  public void setSupplierContract(ContractEntity supplierContract) {
    this.supplierContract = supplierContract;
  }

  public String getDeliveryTerms_str() {
    return deliveryTerms_str;
  }

  public void setDeliveryTerms_str(String deliveryTerms_str) {
    this.deliveryTerms_str = deliveryTerms_str;
  }

  public LogisticsOrder.BASIS getBasis() {
    return basis;
  }

  public void setBasis(LogisticsOrder.BASIS basis) {
    this.basis = basis;
  }

  public String getSdo() {
    return sdo;
  }

  public void setSdo(String sdo) {
    this.sdo = sdo;
  }

  public ContractorEntity getShipper() {
    return shipper;
  }

  public void setShipper(ContractorEntity shipper) {
    this.shipper = shipper;
  }

  public String getShipmentAddress_str() {
    return shipmentAddress_str;
  }

  public void setShipmentAddress_str(String shipmentAddress_str) {
    this.shipmentAddress_str = shipmentAddress_str;
  }

  public EmployeeEntity getShipperContact() {
    return shipperContact;
  }

  public void setShipperContact(EmployeeEntity shipperContact) {
    this.shipperContact = shipperContact;
  }

  public ContractorEntity getReceiver() {
    return receiver;
  }

  public void setReceiver(ContractorEntity receiver) {
    this.receiver = receiver;
  }

  public String getDeliveryAddress_str() {
    return deliveryAddress_str;
  }

  public void setDeliveryAddress_str(String deliveryAddress_str) {
    this.deliveryAddress_str = deliveryAddress_str;
  }

  public EmployeeEntity getReceiverContact() {
    return receiverContact;
  }

  public void setReceiverContact(EmployeeEntity receiverContact) {
    this.receiverContact = receiverContact;
  }

  public ContractorEntity getCustomer() {
    return customer;
  }

  public void setCustomer(ContractorEntity customer) {
    this.customer = customer;
  }

  public String getCustomerDepartment_str() {
    return customerDepartment_str;
  }

  public void setCustomerDepartment_str(String customerDepartment_str) {
    this.customerDepartment_str = customerDepartment_str;
  }

  public EmployeeEntity getCustomerContact() {
    return customerContact;
  }

  public void setCustomerContact(EmployeeEntity customerContact) {
    this.customerContact = customerContact;
  }

  public ContractorEntity getPlannerCompany() {
    return plannerCompany;
  }

  public void setPlannerCompany(ContractorEntity plannerCompany) {
    this.plannerCompany = plannerCompany;
  }

  public String getPlannerDepartment_str() {
    return plannerDepartment_str;
  }

  public void setPlannerDepartment_str(String plannerDepartment_str) {
    this.plannerDepartment_str = plannerDepartment_str;
  }

  public EmployeeEntity getPlannerContact() {
    return plannerContact;
  }

  public void setPlannerContact(EmployeeEntity plannerContact) {
    this.plannerContact = plannerContact;
  }

  public AnalyticalObjectEntity getAnalyticalObject() {
    return analyticalObject;
  }

  public void setAnalyticalObject(AnalyticalObjectEntity analyticalObject) {
    this.analyticalObject = analyticalObject;
  }

  public ClassifierEntity getProgramClassification() {
    return programClassification;
  }

  public void setProgramClassification(ClassifierEntity programClassification) {
    this.programClassification = programClassification;
  }

  public ClassifierEntity getProjectClassification() {
    return projectClassification;
  }

  public void setProjectClassification(ClassifierEntity projectClassification) {
    this.projectClassification = projectClassification;
  }

  public MVZEntity getMvz() {
    return mvz;
  }

  public void setMvz(MVZEntity mvz) {
    this.mvz = mvz;
  }

  public String getCompany_str() {
    return company_str;
  }

  public void setCompany_str(String company_str) {
    this.company_str = company_str;
  }

  public SectionBDDSEntity getSectionBDDS() {
    return sectionBDDS;
  }

  public void setSectionBDDS(SectionBDDSEntity sectionBDDS) {
    this.sectionBDDS = sectionBDDS;
  }

  public SectionBDREntity getSectionBDR() {
    return sectionBDR;
  }

  public void setSectionBDR(SectionBDREntity sectionBDR) {
    this.sectionBDR = sectionBDR;
  }

  public DeliveryObjectiveEntity getDeliveryObjective() {
    return deliveryObjective;
  }

  public void setDeliveryObjective(DeliveryObjectiveEntity deliveryObjective) {
    this.deliveryObjective = deliveryObjective;
  }

  public FundingSourceEntity getFundingSource() {
    return fundingSource;
  }

  public void setFundingSource(FundingSourceEntity fundingSource) {
    this.fundingSource = fundingSource;
  }

  public String getFundingSourceOther() {
    return fundingSourceOther;
  }

  public void setFundingSourceOther(String fundingSourceOther) {
    this.fundingSourceOther = fundingSourceOther;
  }

  public GoodsOwnerEntity getGoodsOwner() {
    return goodsOwner;
  }

  public void setGoodsOwner(GoodsOwnerEntity goodsOwner) {
    this.goodsOwner = goodsOwner;
  }

  public String getGoodsOwnerOther() {
    return goodsOwnerOther;
  }

  public void setGoodsOwnerOther(String goodsOwnerOther) {
    this.goodsOwnerOther = goodsOwnerOther;
  }

  public String getShipmentName() {
    return shipmentName;
  }

  public void setShipmentName(String shipmentName) {
    this.shipmentName = shipmentName;
  }

  public String getShipmentNameEng() {
    return shipmentNameEng;
  }

  public void setShipmentNameEng(String shipmentNameEng) {
    this.shipmentNameEng = shipmentNameEng;
  }

  public Boolean getHazardous() {
    return hazardous;
  }

  public void setHazardous(Boolean hazardous) {
    this.hazardous = hazardous;
  }

  public DangerClassesEntity getHazardClass() {
    return hazardClass;
  }

  public void setHazardClass(DangerClassesEntity hazardClass) {
    this.hazardClass = hazardClass;
  }

  public Boolean getStackingControl() {
    return stackingControl;
  }

  public void setStackingControl(Boolean stackingControl) {
    this.stackingControl = stackingControl;
  }

  public Integer getNumberStackingTiers() {
    return numberStackingTiers;
  }

  public void setNumberStackingTiers(Integer numberStackingTiers) {
    this.numberStackingTiers = numberStackingTiers;
  }

  public Boolean getTemperatureControl() {
    return temperatureControl;
  }

  public void setTemperatureControl(Boolean temperatureControl) {
    this.temperatureControl = temperatureControl;
  }

  public BigDecimal getTemperatureMin() {
    return temperatureMin;
  }

  public void setTemperatureMin(BigDecimal temperatureMin) {
    this.temperatureMin = temperatureMin;
  }

  public BigDecimal getTemperatureMax() {
    return temperatureMax;
  }

  public void setTemperatureMax(BigDecimal temperatureMax) {
    this.temperatureMax = temperatureMax;
  }

  public Boolean getFragile() {
    return fragile;
  }

  public void setFragile(Boolean fragile) {
    this.fragile = fragile;
  }

  public Boolean getProneToBroke() {
    return proneToBroke;
  }

  public void setProneToBroke(Boolean proneToBroke) {
    this.proneToBroke = proneToBroke;
  }

  public Boolean getDoNotTilt() {
    return doNotTilt;
  }

  public void setDoNotTilt(Boolean doNotTilt) {
    this.doNotTilt = doNotTilt;
  }

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

}
