package ru.rightstep.logistic.models.scmo_rpt.service.models;

import java.math.BigDecimal;

public class InstructionsToForwarderTableModel {

  private String containerSSS;
  private String qtyPackages;
  private String containerIdentifier;
  private BigDecimal length;
  private BigDecimal width;
  private BigDecimal height;
  private BigDecimal grossWeight;
  private Integer numberOfLine;
  private String note;

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  public Integer getNumberOfLine() {
    return numberOfLine;
  }

  public void setNumberOfLine(Integer numberOfLine) {
    this.numberOfLine = numberOfLine;
  }

  public String getContainerSSS() {
    return containerSSS;
  }

  public void setContainerSSS(String containerSSS) {
    this.containerSSS = containerSSS;
  }

  public String getQtyPackages() {
    return qtyPackages;
  }

  public void setQtyPackages(String qtyPackages) {
    this.qtyPackages = qtyPackages;
  }

  public String getContainerIdentifier() {
    return containerIdentifier;
  }

  public void setContainerIdentifier(String containerIdentifier) {
    this.containerIdentifier = containerIdentifier;
  }

  public BigDecimal getLength() {
    return length;
  }

  public void setLength(BigDecimal length) {
    this.length = length;
  }

  public BigDecimal getWidth() {
    return width;
  }

  public void setWidth(BigDecimal width) {
    this.width = width;
  }

  public BigDecimal getHeight() {
    return height;
  }

  public void setHeight(BigDecimal height) {
    this.height = height;
  }

  public BigDecimal getGrossWeight() {
    return grossWeight;
  }

  public void setGrossWeight(BigDecimal grossWeight) {
    this.grossWeight = grossWeight;
  }
}
