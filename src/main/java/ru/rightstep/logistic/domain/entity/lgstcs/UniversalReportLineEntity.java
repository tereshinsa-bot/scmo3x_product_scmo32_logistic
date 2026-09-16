package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.UniversalReportLine;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.WarehouseEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Строка универсального отчета */
@Entity
@Table(name="lgstcs_universal_report_line")
public class UniversalReportLineEntity extends DictEntityBase {

  @Column(name = "lo_object_type")
  @Enumerated(EnumType.STRING)
  private UniversalReportLine.OBJECT_TYPE loObjectType; //Тип объекта

  private Integer number; // № п/п

  @ManyToOne(fetch = FetchType.LAZY)
  private LogisticsOrderEntity logisticsorder; //Логистическая заявка

  @Column(name = "date_receive")
  private LocalDateTime dateReceive; // Дата заявки

  @ManyToOne(fetch = FetchType.LAZY)
  private LogisticsOrderTypeEntity logisticsorderType; //Вид заявки

  private String orderRoute;

  @ManyToOne(fetch = FetchType.LAZY)
  private InsuranceEntity insurance;

  @Column(name="completion_rate", length=22, precision=20, scale=8)
  private BigDecimal completionRate;

  private LocalDateTime dateReadyToShip;

  private LocalDateTime requestedDate;

  private LocalDateTime dateApprovalStart;

  private LocalDateTime dateStart;

  private LocalDateTime dateCalcStart;

  private LocalDateTime dateActualEnd;
  private LocalDateTime dateActualEndLO;
  private LocalDateTime dateActualEndNotLO;

  private LocalDateTime dateDue;

  private LocalDateTime dateActualEndMan;

  private LocalDateTime dateActualStart;
  private LocalDateTime dateActualStartLO;

  private LocalDateTime dateActualStartNotLO;

  private Integer executionTime;

  private Integer executionTimeFact;

  @ManyToOne(fetch = FetchType.LAZY)
  private WorkflowStepEntity orderStep;

  @ManyToOne(fetch = FetchType.LAZY)
  private WorkflowStepEntity leverageStep;

  @ManyToOne(fetch = FetchType.LAZY)
  private StatusEntity docStatus;

  private Boolean shipmentRF;

  private Boolean shipmentAbroad;

  private Boolean customs;

  private Boolean isChanged;

  private Boolean deliveryBySupplier;

  private Boolean shipmentBySupplier;

  private Boolean storing;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity supplier;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity supplierContract;

  @ManyToOne(fetch = FetchType.LAZY)
  private IncotermEntity incoterm;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity shipper;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorAddressEntity shipperAddress;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorAddressEntity receiverAddress;

  private Integer qty;

  public LocalDateTime getDateActualEndNotLO() {
    return dateActualEndNotLO;
  }

  public void setDateActualEndNotLO(LocalDateTime dateActualEndNotLO) {
    this.dateActualEndNotLO = dateActualEndNotLO;
  }

  public LocalDateTime getDateActualStartNotLO() {
    return dateActualStartNotLO;
  }

  public void setDateActualStartNotLO(LocalDateTime dateActualStartNotLO) {
    this.dateActualStartNotLO = dateActualStartNotLO;
  }

  public LocalDateTime getDateActualEndLO() {
    return dateActualEndLO;
  }

  public void setDateActualEndLO(LocalDateTime dateActualEndLO) {
    this.dateActualEndLO = dateActualEndLO;
  }

  public LocalDateTime getDateActualStartLO() {
    return dateActualStartLO;
  }

  public void setDateActualStartLO(LocalDateTime dateActualStartLO) {
    this.dateActualStartLO = dateActualStartLO;
  }

  @Column(name="total_Net_Weight", length=22, precision=20, scale=8)
  private BigDecimal totalNetWeight;

  @Column(name="total_Gross_Weight", length=22, precision=20, scale=8)
  private BigDecimal totalGrossWeight;

  @Column(name="volume", length=22, precision=20, scale=8)
  private BigDecimal volume;

  @Column(name="paid_Weight", length=22, precision=20, scale=8)
  private BigDecimal paidWeight;

  @Column(name="storing_Area", length=22, precision=20, scale=8)
  private BigDecimal storingArea;

  private Boolean fragile;

  private Boolean proneToBroke;

  private Boolean doNotTilt;

  @ManyToOne(fetch = FetchType.LAZY)
  private DangerClassesEntity hazardClass;

  private Integer numberStackingTiers;

  @Column(name="temperature_Min", length=22, precision=20, scale=8)
  private BigDecimal temperatureMin;

  @Column(name="temperature_Max", length=22, precision=20, scale=8)
  private BigDecimal temperatureMax;

  private String shipmentName;

  @Column(name="cost_of_goods", length=22, precision=20, scale=8)
  private BigDecimal costOfGoods;

  @ManyToOne(fetch = FetchType.LAZY)
  private CurrencyEntity currency;

  @Lob
  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  private String note;

  @ManyToOne(fetch = FetchType.LAZY)
  private CostCenterEntity costcenter;

  @ManyToOne(fetch = FetchType.LAZY)
  private AnalyticalObjectEntity analyticalObject;

  @ManyToOne(fetch = FetchType.LAZY)
  private CashFlowBidgetItemEntity cashflowbidgetitem;

  @ManyToOne(fetch = FetchType.LAZY)
  private FundingSourceEntity fundingSource;

  private String governmentContracts;

  @ManyToOne(fetch = FetchType.LAZY)
  private DeliveryObjectiveEntity deliveryObjective;

  @ManyToOne(fetch = FetchType.LAZY)
  private GoodsOwnerEntity goodsOwner;

  private String companyCode;

  @ManyToOne(fetch = FetchType.LAZY)
  private ClassifierEntity programClassification;

  @ManyToOne(fetch = FetchType.LAZY)
  private ClassifierEntity projectClassification;

  private String customerorderDesc;

  private String colLists;

  private Boolean costReclaim;

  @ManyToOne(fetch = FetchType.LAZY)
  private MlmNodeEntity customerMlmnode;

  @ManyToOne(fetch = FetchType.LAZY)
  private EmployeeEntity customerContact;

  @ManyToOne(fetch = FetchType.LAZY)
  private MlmNodeEntity plannerMlmnode;

  @ManyToOne(fetch = FetchType.LAZY)
  private EmployeeEntity plannerContact;

  @ManyToOne(fetch = FetchType.LAZY)
  private MlmNodeEntity economistMlmnode;

  private String economist;

  @ManyToOne(fetch = FetchType.LAZY)
  private MlmNodeEntity foremanMlmnode;

  private String foremanContact;

  private String documentType;

  @ManyToOne(fetch = FetchType.LAZY)
  private CurrencyEntity servicesCurrency;

  private String docCode;

  @ManyToOne(fetch = FetchType.LAZY)
  private LeverageDocumentEntity document;

  private LocalDateTime docDate;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity contractor;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity contract;

  private String contractorOrderNumber;

  private String waybill;

  private LocalDateTime dateWaybill;

  @ManyToOne(fetch = FetchType.LAZY)
  private TransportationTypeEntity transportationType;

  private Boolean contractorNotification;

  private Boolean inHouseExecution;

  private Boolean documentsReceived;

  private Boolean isClosed;

  @ManyToOne(fetch = FetchType.LAZY)
  private WarehouseEntity shippingStockNode;

  @ManyToOne(fetch = FetchType.LAZY)
  private WarehouseEntity storingStockNode;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity keeper;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorAddressEntity keeperAddress;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity keeperContract;

  private String documentReceipt;

  private LocalDateTime dateDocumentReceipt;

  private String description;

  @Column(name="total_Amount_Basic_Currency", length=22, precision=20, scale=8)
  private BigDecimal totalAmountBasicCurrency;

  @Column(name="cost_of_goods_without_vat", length=22, precision=20, scale=8)
  private BigDecimal costOfGoodsWithoutVAT;

  private LocalDateTime contractorNotificationDate;

  public BigDecimal getCostOfGoodsWithoutVAT() {
    return costOfGoodsWithoutVAT;
  }

  public void setCostOfGoodsWithoutVAT(BigDecimal costOfGoodsWithoutVAT) {
    this.costOfGoodsWithoutVAT = costOfGoodsWithoutVAT;
  }

  public LocalDateTime getContractorNotificationDate() {
    return contractorNotificationDate;
  }

  public void setContractorNotificationDate(LocalDateTime contractorNotificationDate) {
    this.contractorNotificationDate = contractorNotificationDate;
  }

  public String getCompanyCode() {
    return companyCode;
  }

  public void setCompanyCode(String companyCode) {
    this.companyCode = companyCode;
  }

  public LeverageDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(LeverageDocumentEntity document) {
    this.document = document;
  }

  public BigDecimal getTotalAmountBasicCurrency() {
    return totalAmountBasicCurrency;
  }

  public void setTotalAmountBasicCurrency(BigDecimal totalAmountBasicCurrency) {
    this.totalAmountBasicCurrency = totalAmountBasicCurrency;
  }

  public UniversalReportLine.OBJECT_TYPE getLoObjectType() {
    return loObjectType;
  }

  public void setLoObjectType(UniversalReportLine.OBJECT_TYPE loObjectType) {
    this.loObjectType = loObjectType;
  }

  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }

  public LogisticsOrderEntity getLogisticsorder() {
    return logisticsorder;
  }

  public void setLogisticsorder(LogisticsOrderEntity logisticsorder) {
    this.logisticsorder = logisticsorder;
  }

  public LocalDateTime getDateReceive() {
    return dateReceive;
  }

  public void setDateReceive(LocalDateTime dateReceive) {
    this.dateReceive = dateReceive;
  }

  public LogisticsOrderTypeEntity getLogisticsorderType() {
    return logisticsorderType;
  }

  public void setLogisticsorderType(LogisticsOrderTypeEntity logisticsorderType) {
    this.logisticsorderType = logisticsorderType;
  }

  public String getOrderRoute() {
    return orderRoute;
  }

  public void setOrderRoute(String orderRoute) {
    this.orderRoute = orderRoute;
  }

  public InsuranceEntity getInsurance() {
    return insurance;
  }

  public void setInsurance(InsuranceEntity insurance) {
    this.insurance = insurance;
  }

  public BigDecimal getCompletionRate() {
    return completionRate;
  }

  public void setCompletionRate(BigDecimal completion_rate) {
    this.completionRate = completion_rate;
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

  public LocalDateTime getDateApprovalStart() {
    return dateApprovalStart;
  }

  public void setDateApprovalStart(LocalDateTime dateApprovalStart) {
    this.dateApprovalStart = dateApprovalStart;
  }

  public LocalDateTime getDateStart() {
    return dateStart;
  }

  public void setDateStart(LocalDateTime dateStart) {
    this.dateStart = dateStart;
  }

  public LocalDateTime getDateCalcStart() {
    return dateCalcStart;
  }

  public void setDateCalcStart(LocalDateTime dateCalcStart) {
    this.dateCalcStart = dateCalcStart;
  }

  public LocalDateTime getDateActualEnd() {
    return dateActualEnd;
  }

  public void setDateActualEnd(LocalDateTime dateActualEnd) {
    this.dateActualEnd = dateActualEnd;
  }

  public LocalDateTime getDateDue() {
    return dateDue;
  }

  public void setDateDue(LocalDateTime dateDue) {
    this.dateDue = dateDue;
  }

  public LocalDateTime getDateActualEndMan() {
    return dateActualEndMan;
  }

  public void setDateActualEndMan(LocalDateTime dateActualEndMan) {
    this.dateActualEndMan = dateActualEndMan;
  }

  public LocalDateTime getDateActualStart() {
    return dateActualStart;
  }

  public void setDateActualStart(LocalDateTime date_actual_start) {
    this.dateActualStart = date_actual_start;
  }

  public Integer getExecutionTime() {
    return executionTime;
  }

  public void setExecutionTime(Integer executionTime) {
    this.executionTime = executionTime;
  }

  public Integer getExecutionTimeFact() {
    return executionTimeFact;
  }

  public void setExecutionTimeFact(Integer executionTimeFact) {
    this.executionTimeFact = executionTimeFact;
  }

  public WorkflowStepEntity getOrderStep() {
    return orderStep;
  }

  public void setOrderStep(WorkflowStepEntity orderStep) {
    this.orderStep = orderStep;
  }

  public WorkflowStepEntity getLeverageStep() {
    return leverageStep;
  }

  public void setLeverageStep(WorkflowStepEntity leverageStep) {
    this.leverageStep = leverageStep;
  }

  public StatusEntity getDocStatus() {
    return docStatus;
  }

  public void setDocStatus(StatusEntity docStatus) {
    this.docStatus = docStatus;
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

  public Boolean getIsChanged() {
    return isChanged;
  }

  public void setIsChanged(Boolean changed) {
    isChanged = changed;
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

  public Boolean getStoring() {
    return storing;
  }

  public void setStoring(Boolean storing) {
    this.storing = storing;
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

  public Integer getQty() {
    return qty;
  }

  public void setQty(Integer qty) {
    this.qty = qty;
  }

  public BigDecimal getTotalNetWeight() {
    return totalNetWeight;
  }

  public void setTotalNetWeight(BigDecimal totalNetWeight) {
    this.totalNetWeight = totalNetWeight;
  }

  public BigDecimal getTotalGrossWeight() {
    return totalGrossWeight;
  }

  public void setTotalGrossWeight(BigDecimal totalGrossWeight) {
    this.totalGrossWeight = totalGrossWeight;
  }

  public BigDecimal getVolume() {
    return volume;
  }

  public void setVolume(BigDecimal volume) {
    this.volume = volume;
  }

  public BigDecimal getPaidWeight() {
    return paidWeight;
  }

  public void setPaidWeight(BigDecimal paidWeight) {
    this.paidWeight = paidWeight;
  }

  public BigDecimal getStoringArea() {
    return storingArea;
  }

  public void setStoringArea(BigDecimal storingArea) {
    this.storingArea = storingArea;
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

  public DangerClassesEntity getHazardClass() {
    return hazardClass;
  }

  public void setHazardClass(DangerClassesEntity hazardClass) {
    this.hazardClass = hazardClass;
  }

  public Integer getNumberStackingTiers() {
    return numberStackingTiers;
  }

  public void setNumberStackingTiers(Integer numberStackingTiers) {
    this.numberStackingTiers = numberStackingTiers;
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

  public String getShipmentName() {
    return shipmentName;
  }

  public void setShipmentName(String shipmentName) {
    this.shipmentName = shipmentName;
  }

  public BigDecimal getCostOfGoods() {
    return costOfGoods;
  }

  public void setCostOfGoods(BigDecimal cost_of_goods) {
    this.costOfGoods = cost_of_goods;
  }

  public CurrencyEntity getCurrency() {
    return currency;
  }

  public void setCurrency(CurrencyEntity currency) {
    this.currency = currency;
  }

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  public CostCenterEntity getCostcenter() {
    return costcenter;
  }

  public void setCostcenter(CostCenterEntity costcenter) {
    this.costcenter = costcenter;
  }

  public AnalyticalObjectEntity getAnalyticalObject() {
    return analyticalObject;
  }

  public void setAnalyticalObject(AnalyticalObjectEntity analyticalObject) {
    this.analyticalObject = analyticalObject;
  }

  public CashFlowBidgetItemEntity getCashflowbidgetitem() {
    return cashflowbidgetitem;
  }

  public void setCashflowbidgetitem(CashFlowBidgetItemEntity cashflowbidgetitem) {
    this.cashflowbidgetitem = cashflowbidgetitem;
  }

  public FundingSourceEntity getFundingSource() {
    return fundingSource;
  }

  public void setFundingSource(FundingSourceEntity fundingSource) {
    this.fundingSource = fundingSource;
  }

  public String getGovernmentContracts() {
    return governmentContracts;
  }

  public void setGovernmentContracts(String governmentContracts) {
    this.governmentContracts = governmentContracts;
  }

  public DeliveryObjectiveEntity getDeliveryObjective() {
    return deliveryObjective;
  }

  public void setDeliveryObjective(DeliveryObjectiveEntity deliveryObjective) {
    this.deliveryObjective = deliveryObjective;
  }

  public GoodsOwnerEntity getGoodsOwner() {
    return goodsOwner;
  }

  public void setGoodsOwner(GoodsOwnerEntity goodsOwner) {
    this.goodsOwner = goodsOwner;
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

  public String getCustomerorderDesc() {
    return customerorderDesc;
  }

  public void setCustomerorderDesc(String customerorderDesc) {
    this.customerorderDesc = customerorderDesc;
  }

  public String getColLists() {
    return colLists;
  }

  public void setColLists(String colLists) {
    this.colLists = colLists;
  }

  public Boolean getCostReclaim() {
    return costReclaim;
  }

  public void setCostReclaim(Boolean costReclaim) {
    this.costReclaim = costReclaim;
  }

  public MlmNodeEntity getCustomerMlmnode() {
    return customerMlmnode;
  }

  public void setCustomerMlmnode(MlmNodeEntity customerMlmnode) {
    this.customerMlmnode = customerMlmnode;
  }

  public EmployeeEntity getCustomerContact() {
    return customerContact;
  }

  public void setCustomerContact(EmployeeEntity customerContact) {
    this.customerContact = customerContact;
  }

  public MlmNodeEntity getPlannerMlmnode() {
    return plannerMlmnode;
  }

  public void setPlannerMlmnode(MlmNodeEntity plannerMlmnode) {
    this.plannerMlmnode = plannerMlmnode;
  }

  public EmployeeEntity getPlannerContact() {
    return plannerContact;
  }

  public void setPlannerContact(EmployeeEntity plannerContact) {
    this.plannerContact = plannerContact;
  }

  public MlmNodeEntity getEconomistMlmnode() {
    return economistMlmnode;
  }

  public void setEconomistMlmnode(MlmNodeEntity economistMlmnode) {
    this.economistMlmnode = economistMlmnode;
  }

  public String getEconomist() {
    return economist;
  }

  public void setEconomist(String economist) {
    this.economist = economist;
  }

  public MlmNodeEntity getForemanMlmnode() {
    return foremanMlmnode;
  }

  public void setForemanMlmnode(MlmNodeEntity foremanMlmnode) {
    this.foremanMlmnode = foremanMlmnode;
  }

  public String getForemanContact() {
    return foremanContact;
  }

  public void setForemanContact(String foremanContact) {
    this.foremanContact = foremanContact;
  }

  public String getDocumentType() {
    return documentType;
  }

  public void setDocumentType(String documentType) {
    this.documentType = documentType;
  }

  public CurrencyEntity getServicesCurrency() {
    return servicesCurrency;
  }

  public void setServicesCurrency(CurrencyEntity servicesCurrency) {
    this.servicesCurrency = servicesCurrency;
  }

  public String getDocCode() {
    return docCode;
  }

  public void setDocCode(String docCode) {
    this.docCode = docCode;
  }

  public LocalDateTime getDocDate() {
    return docDate;
  }

  public void setDocDate(LocalDateTime docDate) {
    this.docDate = docDate;
  }

  public ContractorEntity getContractor() {
    return contractor;
  }

  public void setContractor(ContractorEntity contractor) {
    this.contractor = contractor;
  }

  public ContractEntity getContract() {
    return contract;
  }

  public void setContract(ContractEntity contract) {
    this.contract = contract;
  }

  public String getContractorOrderNumber() {
    return contractorOrderNumber;
  }

  public void setContractorOrderNumber(String contractorOrderNumber) {
    this.contractorOrderNumber = contractorOrderNumber;
  }

  public String getWaybill() {
    return waybill;
  }

  public void setWaybill(String waybill) {
    this.waybill = waybill;
  }

  public LocalDateTime getDateWaybill() {
    return dateWaybill;
  }

  public void setDateWaybill(LocalDateTime dateWaybill) {
    this.dateWaybill = dateWaybill;
  }

  public TransportationTypeEntity getTransportationType() {
    return transportationType;
  }

  public void setTransportationType(TransportationTypeEntity transportationType) {
    this.transportationType = transportationType;
  }

  public Boolean getContractorNotification() {
    return contractorNotification;
  }

  public void setContractorNotification(Boolean contractorNotification) {
    this.contractorNotification = contractorNotification;
  }

  public Boolean getInHouseExecution() {
    return inHouseExecution;
  }

  public void setInHouseExecution(Boolean inHouseExecution) {
    this.inHouseExecution = inHouseExecution;
  }

  public Boolean getDocumentsReceived() {
    return documentsReceived;
  }

  public void setDocumentsReceived(Boolean documentsReceived) {
    this.documentsReceived = documentsReceived;
  }

  public Boolean getClosed() {
    return isClosed;
  }

  public void setClosed(Boolean closed) {
    isClosed = closed;
  }

  public WarehouseEntity getShippingStockNode() {
    return shippingStockNode;
  }

  public void setShippingStockNode(WarehouseEntity shippingStockNode) {
    this.shippingStockNode = shippingStockNode;
  }

  public WarehouseEntity getStoringStockNode() {
    return storingStockNode;
  }

  public void setStoringStockNode(WarehouseEntity storingStockNode) {
    this.storingStockNode = storingStockNode;
  }

  public ContractorEntity getKeeper() {
    return keeper;
  }

  public void setKeeper(ContractorEntity keeper) {
    this.keeper = keeper;
  }

  public ContractorAddressEntity getKeeperAddress() {
    return keeperAddress;
  }

  public void setKeeperAddress(ContractorAddressEntity keeperAddress) {
    this.keeperAddress = keeperAddress;
  }

  public ContractEntity getKeeperContract() {
    return keeperContract;
  }

  public void setKeeperContract(ContractEntity keeperContract) {
    this.keeperContract = keeperContract;
  }

  public String getDocumentReceipt() {
    return documentReceipt;
  }

  public void setDocumentReceipt(String documentReceipt) {
    this.documentReceipt = documentReceipt;
  }

  public LocalDateTime getDateDocumentReceipt() {
    return dateDocumentReceipt;
  }

  public void setDateDocumentReceipt(LocalDateTime dateDocumentReceipt) {
    this.dateDocumentReceipt = dateDocumentReceipt;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}
