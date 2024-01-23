package ru.rightstep.logistic.models.scmo_rpt.service.models;

public class InstructionsToForwarderTableModel {

  private String containerSSS;
  private String qtyPackages;
  private String dimensions;
  private String grossWeight;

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

  public String getDimensions() {
    return dimensions;
  }

  public void setDimensions(String dimensions) {
    this.dimensions = dimensions;
  }

  public String getGrossWeight() {
    return grossWeight;
  }

  public void setGrossWeight(String grossWeight) {
    this.grossWeight = grossWeight;
  }
}
