package ru.rightstep.logistic.models.scmo_rpt.service.models;

import ru.rightstep.scmo.models.scmo_rpt.service.models.MatchingStampModel;

import java.util.List;

public class MatchingStampLogisticModel extends MatchingStampModel {

  private String propertyCode;
  private List<MatchingStampLogisticApprovalModel> approval;

  public String getPropertyCode() {
    return propertyCode;
  }

  public void setPropertyCode(String propertyCode) {
    this.propertyCode = propertyCode;
  }

  public List<MatchingStampLogisticApprovalModel> getApproval() {
    return approval;
  }

  public void setApproval(List<MatchingStampLogisticApprovalModel> approval) {
    this.approval = approval;
  }
}
