package ru.rightstep.logistic.models.scmo_bpm;

import ru.rightstep.logistic.domain.entity.bpm.ReverseLimitActionCfgEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru = "Настройка ограничение отката", en ="Configuration reverse limit")
public class ReverseLimitActionCfg extends ActionAbstract<ReverseLimitActionCfgEntity> {
  @StormLang(ru = "Ограничение отката, дней", en = "Reverse Limit, days")
  @StormColumn(orderNum = 10)
  public Integer reverseLimit;
}
