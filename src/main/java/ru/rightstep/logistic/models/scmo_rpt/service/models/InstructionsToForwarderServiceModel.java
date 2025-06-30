package ru.rightstep.logistic.models.scmo_rpt.service.models;

import java.math.BigDecimal;

public class InstructionsToForwarderServiceModel {

  private String number;
  private String serviceName;
  private String unitmeasure;
  private BigDecimal qty;
  private String currencyCode;
  private BigDecimal cost;
  private String tax;
  private BigDecimal totalAmount;
  private Boolean bold = false;

  private BigDecimal amount;
  private String amountNotInsurance;

  public String getAmountNotInsurance() {
    return amountNotInsurance;
  }

  public void setAmountNotInsurance(String amountNotInsurance) {
    this.amountNotInsurance = amountNotInsurance;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public Boolean getBold() {
    return bold;
  }

  public void setBold(Boolean bold) {
    this.bold = bold;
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

  public BigDecimal getQty() {
    return qty;
  }

  public void setQty(BigDecimal qty) {
    this.qty = qty;
  }

  public String getCurrencyCode() {
    return currencyCode;
  }

  public void setCurrencyCode(String currencyCode) {
    this.currencyCode = currencyCode;
  }

  public BigDecimal getCost() {
    return cost;
  }

  public void setCost(BigDecimal cost) {
    this.cost = cost;
  }

  public String getTax() {
    return tax;
  }

  public void setTax(String tax) {
    this.tax = tax;
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public void setTotalAmount(BigDecimal totalAmount) {
    this.totalAmount = totalAmount;
  }
}
