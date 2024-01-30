package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;

@Service(LoadingNotificationReportService.RPT_CODE)
public class LoadingNotificationReportService extends UnloadingNotificationReportService {

  public static final String RPT_CODE = "LoadingNotification";
}
