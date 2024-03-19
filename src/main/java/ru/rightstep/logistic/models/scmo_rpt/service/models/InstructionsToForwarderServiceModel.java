package ru.rightstep.logistic.models.scmo_rpt.service.models;

public class InstructionsToForwarderServiceModel {

  private String number;
  private String serviceName;
  private String unitmeasure;
  private String qty;
  private String currencyCode;
  private String amount;
  private String tax;
  private String totalAmount;
  private String amountNotInsurance;

  public String getAmountNotInsurance() {
    return amountNotInsurance;
  }

  public void setAmountNotInsurance(String amountNotInsurance) {
    this.amountNotInsurance = amountNotInsurance;
  }

  public String getNumber() {
    return number;
  }

  public void setNumber(String number) {
    this.number = number;
  }

  public String getServiceName() {
    return serviceName;
  }

  public void setServiceName(String serviceName) {
    this.serviceName = serviceName;
  }

  public String getUnitmeasure() {
    return unitmeasure;
  }

  public void setUnitmeasure(String unitmeasure) {
    this.unitmeasure = unitmeasure;
  }

  public String getQty() {
    return qty;
  }

  public void setQty(String qty) {
    this.qty = qty;
  }

  public String getCurrencyCode() {
    return currencyCode;
  }

  public void setCurrencyCode(String currencyCode) {
    this.currencyCode = currencyCode;
  }

  public String getAmount() {
    return amount;
  }

  public void setAmount(String amount) {
    this.amount = amount;
  }

  public String getTax() {
    return tax;
  }

  public void setTax(String tax) {
    this.tax = tax;
  }

  public String getTotalAmount() {
    return totalAmount;
  }

  public void setTotalAmount(String totalAmount) {
    this.totalAmount = totalAmount;
  }
}
