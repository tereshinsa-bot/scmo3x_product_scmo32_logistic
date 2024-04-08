package ru.rightstep.logistic.models.scmo_rpt.service.models;

public class ForwardingReceiptModel {

  private String contractCode;
  private String contractDate;
  private String docDate;
  private String docNumber;
  private String shipperRequisites;
  private String foremanRequisites;
  private String contractorRequisites;
  private String containerPlaceTypeQtyPackages;
  private String totalGrossWeight;
  private String totalVolume;
  private String cargoAmountAndCurrency;
  private String route;
  private String comment;
  private String fullContractorRequisites;

  public String getContractCode() {
    return contractCode;
  }

  public void setContractCode(String contractCode) {
    this.contractCode = contractCode;
  }

  public String getContractDate() {
    return contractDate;
  }

  public void setContractDate(String contractDate) {
    this.contractDate = contractDate;
  }

  public String getDocDate() {
    return docDate;
  }

  public void setDocDate(String docDate) {
    this.docDate = docDate;
  }

  public String getDocNumber() {
    return docNumber;
  }

  public void setDocNumber(String docNumber) {
    this.docNumber = docNumber;
  }

  public String getShipperRequisites() {
    return shipperRequisites;
  }

  public void setShipperRequisites(String shipperRequisites) {
    this.shipperRequisites = shipperRequisites;
  }

  public String getForemanRequisites() {
    return foremanRequisites;
  }

  public void setForemanRequisites(String foremanRequisites) {
    this.foremanRequisites = foremanRequisites;
  }

  public String getContractorRequisites() {
    return contractorRequisites;
  }

  public void setContractorRequisites(String contractorRequisites) {
    this.contractorRequisites = contractorRequisites;
  }

  public String getContainerPlaceTypeQtyPackages() {
    return containerPlaceTypeQtyPackages;
  }

  public void setContainerPlaceTypeQtyPackages(String containerPlaceTypeQtyPackages) {
    this.containerPlaceTypeQtyPackages = containerPlaceTypeQtyPackages;
  }

  public String getTotalGrossWeight() {
    return totalGrossWeight;
  }

  public void setTotalGrossWeight(String totalGrossWeight) {
    this.totalGrossWeight = totalGrossWeight;
  }

  public String getTotalVolume() {
    return totalVolume;
  }

  public void setTotalVolume(String totalVolume) {
    this.totalVolume = totalVolume;
  }

  public String getCargoAmountAndCurrency() {
    return cargoAmountAndCurrency;
  }

  public void setCargoAmountAndCurrency(String cargoAmountAndCurrency) {
    this.cargoAmountAndCurrency = cargoAmountAndCurrency;
  }

  public String getRoute() {
    return route;
  }

  public void setRoute(String route) {
    this.route = route;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }

  public String getFullContractorRequisites() {
    return fullContractorRequisites;
  }

  public void setFullContractorRequisites(String fullContractorRequisites) {
    this.fullContractorRequisites = fullContractorRequisites;
  }
}
