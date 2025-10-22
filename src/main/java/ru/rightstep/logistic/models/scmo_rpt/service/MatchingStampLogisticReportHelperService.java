package ru.rightstep.logistic.models.scmo_rpt.service;

import ru.rightstep.scmo.models.scmo_mdm.FundingSource;
import ru.rightstep.scmo.models.scmo_mdm.GovernmentContract;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;

/**
 * Вспомогательный интерфейс для отчета MatchingStamp
 */

public interface MatchingStampLogisticReportHelperService {

  FundingSource getFundingSource(Voucher voucher);

  GovernmentContract getGovernmentContract(Voucher voucher);

  String getProjectClassificationCode(Voucher voucher);

  String getCode(Long id);

}

