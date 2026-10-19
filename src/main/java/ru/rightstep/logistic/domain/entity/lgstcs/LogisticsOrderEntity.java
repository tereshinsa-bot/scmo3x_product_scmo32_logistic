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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.rightstep.core.annotations.ReferenceSearchIgnored;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.interfaces.IParent;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.scmo.domain.entity.dm.CustomerOrderLineEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Логистическая заявка */
@Entity
@Table(name = "lgstcs_logisticsorder",
  uniqueConstraints = @UniqueConstraint(name = "bk_lgstcs_logisticsorder_code_idx", columnNames = "str_code")
)
public class LogisticsOrderEntity extends PrimaryDemandEntity implements IParent{

  @Column(name = "str_code")
  private String code; // Номер

  @Column(name = "date_receive")
  private LocalDateTime dateReceive; //Дата получения

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_type_id")
  private LogisticsOrderTypeEntity logisticsOrderType; //Вид

  @Column(name = "date_ready_to_ship")
  private LocalDateTime dateReadyToShip; //Готовность груза

  @Column(name = "requested_date")
  private LocalDateTime requestedDate; //Требуемая дата доставки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_primarydemand_id")
  private LogisticsOrderEntity parentPrimaryDemand; //Связанная заявка

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity supplier; //Поставщик

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "supplier_contract_id")
  private ContractEntity supplierContract; //Договор с поставщиком

  @ManyToOne(fetch = FetchType.LAZY)
  private IncotermEntity incoterm; //Условия поставки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipping_reason_id")
  private ShippingReasonEntity shippingReason; //Основание

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity shipper; //Грузоотправитель

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipper_address_id")
  private ContractorAddressEntity shipperAddress; //Адрес места отправки груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shippercontact_id")
  private ContractorContactEntity shipperContact; //Контактное лицо юридического лица-отправителя груза

  @ManyToMany()
  @JoinTable(name = "lgstcs_logisticsorder_shipper_phone",
    joinColumns = @JoinColumn(name = "logisticsorder_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> shipperPhones; //Телефоны контактного лица юридического лица-отправителя груза

  @ManyToMany()
  @JoinTable(name = "lgstcs_logisticsorder_shipper_email",
    joinColumns = @JoinColumn(name = "logisticsorder_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> shipperEmails; //Email'ы контактного лица юридического лица-отправителя груза

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver; //Грузополучатель

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receiver_address_id")
  private ContractorAddressEntity receiverAddress; //Адрес места доставки груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receivercontact_id")
  private ContractorContactEntity receiverContact; //Контактное лицо юридического лица-получателя груза

  @ManyToMany()
  @JoinTable(name = "lgstcs_logisticsorder_receiver_phone",
    joinColumns = @JoinColumn(name = "logisticsorder_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> receiverPhones; //Телефоны контактного лица юридического лица-получателя груза

  @ManyToMany()
  @JoinTable(name = "lgstcs_logisticsorder_receiver_email",
    joinColumns = @JoinColumn(name = "logisticsorder_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> receiverEmails; //Email'ы контактного лица юридического лица-получателя груза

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
  private CostCenterEntity costcenter; //МВЗ

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "cashflowbidgetitem_id")
  private CashFlowBidgetItemEntity cashflowbidgetitem; //Статья БДДС

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "delivery_objective_id")
  private DeliveryObjectiveEntity deliveryObjective; //Типы потребности

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "funding_source_id")
  private FundingSourceEntity fundingSource; //Источники финансирования

  @Column(name = "funding_source_other")
  private String fundingSourceOther; //Иной источник финансирования

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "goods_owner_id")
  private GoodsOwnerEntity goodsOwner; //Собственник имущества

  @Column(name = "shipment_name")
  private String shipmentName; //Наименование груза

  @Column(name = "shipment_name_eng")
  private String shipmentNameEng; //Наименование груза (eng)

  @Column
  @ColumnDefault("false")
  private Boolean hazardous = false; //Опасный

//TODO удалить из базы
//  @Column(name = "hazard_class")
//  private Integer hazardClass; //Класс опасности

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "hazard_class_id")
  private DangerClassesEntity hazardClass; //Класс опасности

  @Column(name = "stacking_control")
  @ColumnDefault("false")
  private Boolean stackingControl = false; //Контроль штабелирования

  @Column(name = "number_stacking_tiers")
  private Integer numberStackingTiers; //Кол-во ярусов штабелирования

  @Column(name = "temperature_control")
  @ColumnDefault("false")
  private Boolean temperatureControl = false; //Температурный контроль

  @Column(name = "temperature_min", length=22, precision=20, scale=8)
  private BigDecimal temperatureMin; //Минимальная температура

  @Column(name = "temperature_max", length=22, precision=20, scale=8)
  private BigDecimal temperatureMax; //Максимальная температура

  @Column
  @ColumnDefault("false")
  private Boolean fragile = false; //Хрупкий

  @Column(name = "prone_to_broke")
  @ColumnDefault("false")
  private Boolean proneToBroke = false; //Подвержен бою

  @Column(name = "do_not_tilt")
  @ColumnDefault("false")
  private Boolean doNotTilt = false; //Запрещено кантовать

  @ManyToMany
  @ReferenceSearchIgnored
  @JoinTable(name = "lgstcs_logisticsorder_coline",
    joinColumns = @JoinColumn(name = "logisticsorder_id"),
    inverseJoinColumns = @JoinColumn(name = "customerorderline_id")
  )
  private Set<CustomerOrderLineEntity> colList;  //№ ВС множественный выбор

  @Column(name = "shipment_rf")
  @ColumnDefault("false")
  private Boolean shipmentRF = false; //Транспортировка РФ

  @Column(name = "shipment_abroad")
  @ColumnDefault("false")
  private Boolean shipmentAbroad = false; //Транспортировка м/н

  @ColumnDefault("false")
  private Boolean customs = false; //Таможенное оформление

  @ColumnDefault("false")
  private Boolean storing = false; //Хранение

  @ManyToOne(fetch = FetchType.LAZY)
  private InsuranceEntity insurance; //Страхование

  @Lob
  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  private String note; //Особые отметки

  @Column(name = "cost_reclaim")
  @ColumnDefault("false")
  private Boolean costReclaim = false; //Перевыставить затраты

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "id", insertable = false, updatable = false)
  private LogisticsOrderViewEntity view;

  @ColumnDefault("false")
  private boolean isChanged = false; //Заявка скорректирована

  @ManyToMany()
  @JoinTable(name = "lgstcs_logisticsorder_government_contract",
    joinColumns = @JoinColumn(name = "logisticsorder_id"),
    inverseJoinColumns = @JoinColumn(name = "government_contract_id")
  )
  private Set<GovernmentContractEntity> governmentContracts;  //Идентификатор контракта по гособоронзаказу (ИГК), множественный выбор

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "customer_contact_id")
  private EmployeeEntity customerContact; //Заказчик

  @ManyToOne(fetch = FetchType.LAZY)
  private UserEntityBase leader; //Руководитель заказчика

  @ManyToOne(fetch = FetchType.LAZY)
  private UserEntityBase economist; //Экономист

  @ColumnDefault("false")
  private boolean isArchive = false; //Архивная заявка

  @Column(name = "delivery_by_supplier")
  @ColumnDefault("false")
  private Boolean deliveryBySupplier = false; //Доставка силами поставщика

  @Column(name = "shipment_by_supplier")
  @ColumnDefault("false")
  private Boolean shipmentBySupplier = false; //Отгрузка со склада силами поставщика

  @OneToMany(mappedBy = "logisticsOrder")
  private Set<LogisticsOrderInvoiceEntity> logOrderInvoiceList;

  @OneToMany(mappedBy = "logisticsOrder")
  private List<LogisticsOrderPackagesEntity> logOrderPackageList;

  @OneToMany(mappedBy = "logisticsorder")
  private List<JobComponentLogisticViewEntity> jcLogViews;

  @OneToMany(mappedBy = "primarydemand")
  private List<JobComponentEntity> jc;

  @OneToMany(mappedBy = "parentPrimaryDemand")
  private List<LogisticsOrderEntity> childPrimaryDemands; //дочерние Связанные заявки


  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    setDemandType(PrimaryDemand.DEMAND_TYPE.LOG);
  }

	@Override
	public EntityBase getParent() {
		return parentPrimaryDemand;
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

  public LocalDateTime getRequestedDate() {
    return requestedDate;
  }

  public void setRequestedDate(LocalDateTime requestedDate) {
    this.requestedDate = requestedDate;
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

  public IncotermEntity getIncoterm() {
    return incoterm;
  }

  public void setIncoterm(IncotermEntity incoterm) {
    this.incoterm = incoterm;
  }

  public ShippingReasonEntity getShippingReason() {
    return shippingReason;
  }

  public void setShippingReason(ShippingReasonEntity shippingReason) {
    this.shippingReason = shippingReason;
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

  public ContractorContactEntity getShipperContact() {
    return shipperContact;
  }

  public void setShipperContact(ContractorContactEntity shipperContact) {
    this.shipperContact = shipperContact;
  }

  public Set<ContractorContactPhoneEntity> getShipperPhones() {
    return shipperPhones;
  }

  public void setShipperPhones(Set<ContractorContactPhoneEntity> shipperPhones) {
    this.shipperPhones = shipperPhones;
  }

  public Set<ContractorContactEmailEntity> getShipperEmails() {
    return shipperEmails;
  }

  public void setShipperEmails(Set<ContractorContactEmailEntity> shipperEmails) {
    this.shipperEmails = shipperEmails;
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

  public ContractorContactEntity getReceiverContact() {
    return receiverContact;
  }

  public void setReceiverContact(ContractorContactEntity receiverContact) {
    this.receiverContact = receiverContact;
  }

  public Set<ContractorContactPhoneEntity> getReceiverPhones() {
    return receiverPhones;
  }

  public void setReceiverPhones(Set<ContractorContactPhoneEntity> receiverPhones) {
    this.receiverPhones = receiverPhones;
  }

  public Set<ContractorContactEmailEntity> getReceiverEmails() {
    return receiverEmails;
  }

  public void setReceiverEmails(Set<ContractorContactEmailEntity> receiverEmails) {
    this.receiverEmails = receiverEmails;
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

  public CostCenterEntity getCostcenter() {
    return costcenter;
  }

  public void setCostcenter(CostCenterEntity costcenter) {
    this.costcenter = costcenter;
  }

  public CashFlowBidgetItemEntity getCashflowbidgetitem() {
    return cashflowbidgetitem;
  }

  public void setCashflowbidgetitem(CashFlowBidgetItemEntity cashflowbidgetitem) {
    this.cashflowbidgetitem = cashflowbidgetitem;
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

  public Set<CustomerOrderLineEntity> getColList() {
    return colList;
  }

  public void setColList(Set<CustomerOrderLineEntity> colList) {
    this.colList = colList;
  }

  public Boolean getShipmentRF() {
    return shipmentRF;
  }

  public void setShipmentRF(Boolean shipmentRF) {
    this.shipmentRF = shipmentRF;
  }

  public Boolean getShipmentAbroad() {
    return shipmentAbroad;
  }

  public void setShipmentAbroad(Boolean shipmentAbroad) {
    this.shipmentAbroad = shipmentAbroad;
  }

  public Boolean getCustoms() {
    return customs;
  }

  public void setCustoms(Boolean customs) {
    this.customs = customs;
  }

  public Boolean getStoring() {
    return storing;
  }

  public void setStoring(Boolean storing) {
    this.storing = storing;
  }

  public InsuranceEntity getInsurance() {
    return insurance;
  }

  public void setInsurance(InsuranceEntity insurance) {
    this.insurance = insurance;
  }

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  public Boolean getCostReclaim() {
    return costReclaim;
  }

  public void setCostReclaim(Boolean costReclaim) {
    this.costReclaim = costReclaim;
  }

  public LogisticsOrderViewEntity getView() {
    return view;
  }

  public void setView(LogisticsOrderViewEntity view) {
    this.view = view;
  }

  public boolean getIsChanged() {
    return isChanged;
  }

  public void setIsChanged(boolean isChanged) {
    this.isChanged = isChanged;
  }

  public Set<GovernmentContractEntity> getGovernmentContracts() {
    return governmentContracts;
  }

  public void setGovernmentContracts(Set<GovernmentContractEntity> governmentContracts) {
    this.governmentContracts = governmentContracts;
  }

  public EmployeeEntity getCustomerContact() {
    return customerContact;
  }

  public void setCustomerContact(EmployeeEntity customerContact) {
    this.customerContact = customerContact;
  }

  public UserEntityBase getLeader() {
    return leader;
  }

  public void setLeader(UserEntityBase leader) {
    this.leader = leader;
  }

  public UserEntityBase getEconomist() {
    return economist;
  }

  public void setEconomist(UserEntityBase economist) {
    this.economist = economist;
  }

  public boolean getIsArchive() {
    return isArchive;
  }

  public void setIsArchive(boolean isArchive) {
    this.isArchive = isArchive;
  }

  public Boolean getDeliveryBySupplier() {
    return deliveryBySupplier;
  }

  public void setDeliveryBySupplier(Boolean deliveryBySupplier) {
    this.deliveryBySupplier = deliveryBySupplier;
  }

  public Boolean getShipmentBySupplier() {
    return shipmentBySupplier;
  }

  public void setShipmentBySupplier(Boolean shipmentBySupplier) {
    this.shipmentBySupplier = shipmentBySupplier;
  }

  public Set<LogisticsOrderInvoiceEntity> getLogOrderInvoiceList() {
    return logOrderInvoiceList;
  }

  public void setLogOrderInvoiceList(Set<LogisticsOrderInvoiceEntity> logOrderInvoiceList) {
    this.logOrderInvoiceList = logOrderInvoiceList;
  }

  public List<LogisticsOrderPackagesEntity> getLogOrderPackageList() {
    return logOrderPackageList;
  }

  public void setLogOrderPackageList(List<LogisticsOrderPackagesEntity> logOrderPackageList) {
    this.logOrderPackageList = logOrderPackageList;
  }

  public List<JobComponentLogisticViewEntity> getJcLogViews() {
    return jcLogViews;
  }

  public void setJcLogViews(List<JobComponentLogisticViewEntity> jcLogViews) {
    this.jcLogViews = jcLogViews;
  }

  public List<JobComponentEntity> getJc() {
    return jc;
  }

  public void setJc(List<JobComponentEntity> jc) {
    this.jc = jc;
  }

  public List<LogisticsOrderEntity> getChildPrimaryDemands() {
    return childPrimaryDemands;
  }

  public void setChildPrimaryDemands(List<LogisticsOrderEntity> childPrimaryDemands) {
    this.childPrimaryDemands = childPrimaryDemands;
  }

}
