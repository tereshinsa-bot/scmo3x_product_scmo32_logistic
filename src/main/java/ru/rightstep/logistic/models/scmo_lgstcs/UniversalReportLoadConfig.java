package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.models.scmo_lgstcs.bgtasks.UniversalReportLoad;
import ru.rightstep.scmo.models.scmo_sys.BGProcEditConfigModal;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;

public class UniversalReportLoadConfig extends BGProcEditConfigModal<UniversalReportLoad.UniversalReportLoadConf> {

  @StormColumn(orderNum=10)
  @StormLang(ru="Период (дней)", en="Period (days)")
  @StormValidator(valGT = 0)
  public Integer periodDays = 1;

  @Override
  protected void config2Modal(UniversalReportLoad.UniversalReportLoadConf config) {
    this.periodDays = config.getPeriodDays();
  }

  @Override
  protected UniversalReportLoad.UniversalReportLoadConf modal2Config() {
    UniversalReportLoad.UniversalReportLoadConf conf = new UniversalReportLoad.UniversalReportLoadConf();
    conf.setPeriodDays(this.periodDays);
    return conf;
  }
}
