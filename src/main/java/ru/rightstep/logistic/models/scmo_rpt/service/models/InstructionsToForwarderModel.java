package ru.rightstep.logistic.models.scmo_rpt.service.models;

import java.util.List;

public class InstructionsToForwarderModel {

  private String contractName;
  private String contractDate;
  private String contractorName;
  private String shipperNameAndTaxpayerNumber;
  private String contractSiteName;
  private String docDate;
  private String docNumber;
  private String shipperLegalAddress;
  private String shipperFullName;
  private String shipperPosition;
  private String shipperPhone;
  private String shipperEmail;
  private String shipperAddress;
  private String dateCalcStart;
  private String dateCalcEnd;
  private String shipmentName;
  private String currencyNames;
  private String currencyName;
  private String qtyPackages;
  private String note;
  private String noteDefault;
  private String reportWorkDone;
  private String totalGrossWeight;
  private String totalGrossAmount;
  private String receiverName;
  private String receiverNameAndTaxpayerNumber;
  private String receiverLegalAddress;
  private String receiverFullName;
  private String receiverPosition;
  private String receiverPhone;
  private String receiverEmail;
  private String receiverAddress;
  private String invoicesName;
  private String transportationType;
  private String deliveryTime;
  private String foremanFullName;
  private String foremanPhone;
  private String foremanEmail;
  private String foremanPosition;
  private String governmentContractNames;
  private String contractorSignatory;
  private String foremanSignatory;
  private String contractorMandate;
  private String foremanMandate;
  private String insuranceAmount;
  private String notInsuranceAmount;
  private String comment;
  private String routs;
  private String contractorFullName;
  private String contractorPhone;
  private String contractorEmail;
  private String contractorPosition;
  private String contractorSignatoryPosition;
  private String foremanSignatoryPosition;
  private String logisticOrdersAndProjects;
  private String transportationTypes;

  private List<InstructionsToForwarderTableModel> table;
  private List<InstructionsToForwarderServiceModel> services;

  public String getTransportationTypes() {
    return transportationTypes;
  }

  public void setTransportationTypes(String transportationTypes) {
    this.transportationTypes = transportationTypes;
  }

  public List<InstructionsToForwarderServiceModel> getServices() {
    return services;
  }

  public String getContractorName() {
    return contractorName;
  }

  public void setContractorName(String contractorName) {
    this.contractorName = contractorName;
  }

  public void setServices(List<InstructionsToForwarderServiceModel> services) {
    this.services = services;
  }

  public String getContractorEmail() {
    return contractorEmail;
  }

  public void setContractorEmail(String contractorEmail) {
    this.contractorEmail = contractorEmail;
  }

  public String getContractorFullName() {
    return contractorFullName;
  }

  public void setContractorFullName(String contractorFullName) {
    this.contractorFullName = contractorFullName;
  }

  public String getContractorPhone() {
    return contractorPhone;
  }

  public void setContractorPhone(String contractorPhone) {
    this.contractorPhone = contractorPhone;
  }

  public String getRouts() {
    return routs;
  }

  public void setRouts(String routs) {
    this.routs = routs;
  }

  public List<InstructionsToForwarderTableModel> getTable() {
    return table;
  }

  public void setTable(List<InstructionsToForwarderTableModel> table) {
    this.table = table;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }

  public String getInsuranceAmount() {
    return insuranceAmount;
  }

  public void setInsuranceAmount(String insuranceAmount) {
    this.insuranceAmount = insuranceAmount;
  }

  public String getNotInsuranceAmount() {
    return notInsuranceAmount;
  }

  public void setNotInsuranceAmount(String notInsuranceAmount) {
    this.notInsuranceAmount = notInsuranceAmount;
  }

  public String getTotalGrossAmount() {
    return totalGrossAmount;
  }

  public void setTotalGrossAmount(String totalGrossAmount) {
    this.totalGrossAmount = totalGrossAmount;
  }

  public String getContractorMandate() {
    return contractorMandate;
  }

  public void setContractorMandate(String contractorMandate) {
    this.contractorMandate = contractorMandate;
  }

  public String getForemanMandate() {
    return foremanMandate;
  }

  public void setForemanMandate(String foremanMandate) {
    this.foremanMandate = foremanMandate;
  }

  private Boolean hasInsurance;

  public String getContractorSignatory() {
    return contractorSignatory;
  }

  public void setContractorSignatory(String contractorSignatory) {
    this.contractorSignatory = contractorSignatory;
  }

  public String getForemanSignatory() {
    return foremanSignatory;
  }

  public void setForemanSignatory(String foremanSignatory) {
    this.foremanSignatory = foremanSignatory;
  }

  public Boolean getHasInsurance() {
    return hasInsurance;
  }

  public void setHasInsurance(Boolean hasInsurance) {
    this.hasInsurance = hasInsurance;
  }

  public String getGovernmentContractNames() {
    return governmentContractNames;
  }

  public void setGovernmentContractNames(String governmentContractNames) {
    this.governmentContractNames = governmentContractNames;
  }

  public String getForemanFullName() {
    return foremanFullName;
  }

  public void setForemanFullName(String foremanFullName) {
    this.foremanFullName = foremanFullName;
  }

  public String getForemanPhone() {
    return foremanPhone;
  }

  public void setForemanPhone(String foremanPhone) {
    this.foremanPhone = foremanPhone;
  }

  public String getForemanEmail() {
    return foremanEmail;
  }

  public void setForemanEmail(String foremanEmail) {
    this.foremanEmail = foremanEmail;
  }

  public String getDeliveryTime() {
    return deliveryTime;
  }

  public void setDeliveryTime(String deliveryTime) {
    this.deliveryTime = deliveryTime;
  }

  public String getTransportationType() {
    return transportationType;
  }

  public void setTransportationType(String transportationType) {
    this.transportationType = transportationType;
  }

  public String getInvoicesName() {
    return invoicesName;
  }

  public void setInvoicesName(String invoicesName) {
    this.invoicesName = invoicesName;
  }

  public String getReceiverName() {
    return receiverName;
  }

  public void setReceiverName(String receiverName) {
    this.receiverName = receiverName;
  }

  public String getReceiverLegalAddress() {
    return receiverLegalAddress;
  }

  public void setReceiverLegalAddress(String receiverLegalAddress) {
    this.receiverLegalAddress = receiverLegalAddress;
  }

  public String getReceiverFullName() {
    return receiverFullName;
  }

  public void setReceiverFullName(String receiverFullName) {
    this.receiverFullName = receiverFullName;
  }

  public String getReceiverPosition() {
    return receiverPosition;
  }

  public void setReceiverPosition(String receiverPosition) {
    this.receiverPosition = receiverPosition;
  }

  public String getReceiverPhone() {
    return receiverPhone;
  }

  public void setReceiverPhone(String receiverPhone) {
    this.receiverPhone = receiverPhone;
  }

  public String getReceiverEmail() {
    return receiverEmail;
  }

  public void setReceiverEmail(String receiverEmail) {
    this.receiverEmail = receiverEmail;
  }

  public String getReceiverAddress() {
    return receiverAddress;
  }

  public void setReceiverAddress(String receiverAddress) {
    this.receiverAddress = receiverAddress;
  }

  public String getTotalGrossWeight() {
    return totalGrossWeight;
  }

  public void setTotalGrossWeight(String totalGrossWeight) {
    this.totalGrossWeight = totalGrossWeight;
  }

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  public String getNoteDefault() {
    return noteDefault;
  }

  public void setNoteDefault(String noteDefault) {
    this.noteDefault = noteDefault;
  }

  public String getReportWorkDone() {
    return reportWorkDone;
  }

  public void setReportWorkDone(String reportWorkDone) {
    this.reportWorkDone = reportWorkDone;
  }

  public String getQtyPackages() {
    return qtyPackages;
  }

  public void setQtyPackages(String qtyPackages) {
    this.qtyPackages = qtyPackages;
  }

  public String getCurrencyNames() {
    return currencyNames;
  }

  public void setCurrencyNames(String currencyNames) {
    this.currencyNames = currencyNames;
  }

  public String getShipmentName() {
    return shipmentName;
  }

  public void setShipmentName(String shipmentName) {
    this.shipmentName = shipmentName;
  }

  public String getDateCalcEnd() {
    return dateCalcEnd;
  }

  public void setDateCalcEnd(String dateCalcEnd) {
    this.dateCalcEnd = dateCalcEnd;
  }

  public String getDateCalcStart() {
    return dateCalcStart;
  }

  public void setDateCalcStart(String dateCalcStart) {
    this.dateCalcStart = dateCalcStart;
  }

  public String getDocNumber() {
    return docNumber;
  }

  public void setDocNumber(String docNumber) {
    this.docNumber = docNumber;
  }

  public String getShipperAddress() {
    return shipperAddress;
  }

  public void setShipperAddress(String shipperAddress) {
    this.shipperAddress = shipperAddress;
  }

  public String getShipperPosition() {
    return shipperPosition;
  }

  public void setShipperPosition(String shipperPosition) {
    this.shipperPosition = shipperPosition;
  }

  public String getShipperPhone() {
    return shipperPhone;
  }

  public void setShipperPhone(String shipperPhone) {
    this.shipperPhone = shipperPhone;
  }

  public String getShipperEmail() {
    return shipperEmail;
  }

  public void setShipperEmail(String shipperEmail) {
    this.shipperEmail = shipperEmail;
  }

  public String getShipperFullName() {
    return shipperFullName;
  }

  public void setShipperFullName(String shipperFullName) {
    this.shipperFullName = shipperFullName;
  }

  public String getDocDate() {
    return docDate;
  }

  public void setDocDate(String docDate) {
    this.docDate = docDate;
  }

  public String getShipperLegalAddress() {
    return shipperLegalAddress;
  }

  public void setShipperLegalAddress(String shipperLegalAddress) {
    this.shipperLegalAddress = shipperLegalAddress;
  }

  public String getContractName() {
    return contractName;
  }

  public void setContractName(String contractName) {
    this.contractName = contractName;
  }

  public String getContractDate() {
    return contractDate;
  }

  public void setContractDate(String contractDate) {
    this.contractDate = contractDate;
  }

  public String getShipperNameAndTaxpayerNumber() {
    return shipperNameAndTaxpayerNumber;
  }

  public void setShipperNameAndTaxpayerNumber(String shipperNameAndTaxpayerNumber) {
    this.shipperNameAndTaxpayerNumber = shipperNameAndTaxpayerNumber;
  }

  public String getContractSiteName() {
    return contractSiteName;
  }

  public void setContractSiteName(String contractSiteName) {
    this.contractSiteName = contractSiteName;
  }

  public String getReceiverNameAndTaxpayerNumber() {
    return receiverNameAndTaxpayerNumber;
  }

  public void setReceiverNameAndTaxpayerNumber(String receiverNameAndTaxpayerNumber) {
    this.receiverNameAndTaxpayerNumber = receiverNameAndTaxpayerNumber;
  }

  public String getLogisticOrdersAndProjects() {
    return logisticOrdersAndProjects;
  }

  public void setLogisticOrdersAndProjects(String logisticOrdersAndProjects) {
    this.logisticOrdersAndProjects = logisticOrdersAndProjects;
  }

  public String getForemanPosition() {
    return foremanPosition;
  }

  public void setForemanPosition(String foremanPosition) {
    this.foremanPosition = foremanPosition;
  }

  public String getContractorPosition() {
    return contractorPosition;
  }

  public void setContractorPosition(String contractorPosition) {
    this.contractorPosition = contractorPosition;
  }

  public String getContractorSignatoryPosition() {
    return contractorSignatoryPosition;
  }

  public void setContractorSignatoryPosition(String contractorSignatoryPosition) {
    this.contractorSignatoryPosition = contractorSignatoryPosition;
  }

  public String getForemanSignatoryPosition() {
    return foremanSignatoryPosition;
  }

  public void setForemanSignatoryPosition(String foremanSignatoryPosition) {
    this.foremanSignatoryPosition = foremanSignatoryPosition;
  }

  public String getCurrencyName() {
    return currencyName;
  }

  public void setCurrencyName(String currencyName) {
    this.currencyName = currencyName;
  }
}
