package ru.rightstep.logistic.models.scmo_lgstcs.service;

import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;

public interface ILogisticsMessageOverride extends IObjectMessageOverride {

  String GRP_LOGISTICSORDERALLMEMBERS = "LogisticsOrderAllMembers";
  String GRP_LOGISTICSORDEREXECUTORS = "LogisticsOrderExecutors";
  String GRP_LOGISTICSORDERCUSTOMER = "LogisticsOrderCustomer";
  String GRP_LOGISTICSORDERPLANNER = "LogisticsOrderPlanner";
  String GRP_LOGISTICSORDERLEADERS = "LogisticsOrderLeaders";
  String GRP_LOGISTICSORDERCONTROLLERS = "LogisticsOrderControllers";
  String GRP_CUSTOMERLEADERS = "CustomerLeaders";
  String GRP_CUSTOMERCONTROLLERS = "CustomerControllers";
}
