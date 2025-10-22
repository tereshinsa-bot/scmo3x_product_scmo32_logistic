package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.logistic.models.scmo_rpt.service.MatchingStampLogisticReportHelperService;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.FundingSource;
import ru.rightstep.scmo.models.scmo_mdm.GovernmentContract;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service(MatchingStampLogisticReportHelperServiceImpl.RPT_CODE)
public class MatchingStampLogisticReportHelperServiceImpl extends ServiceCommon implements MatchingStampLogisticReportHelperService {

  public static final String RPT_CODE = "MatchingStampLogisticReportHelper";


  @Override
  public FundingSource getFundingSource(Voucher voucher) {
    return StormEntity.findByID(FundingSource.class, voucher.fundingSource_id);
  }

  @Override
  public GovernmentContract getGovernmentContract(Voucher voucher) {
    return StormEntity.findByID(GovernmentContract.class, voucher.governmentContract_id);
  }

  @Override
  public String getProjectClassificationCode(Voucher voucher) {
    return StormEntity.byIDRO(Classifier.class, voucher.projectClassification_id).map(c -> c.code).orElse(null);
  }

  @Override
  public String getCode(Long id) {
    return null;
  }

}
