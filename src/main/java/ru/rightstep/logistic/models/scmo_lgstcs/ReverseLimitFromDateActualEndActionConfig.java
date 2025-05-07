package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.ReverseLimitFromDateActualEndActionConfigEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.storm.annotation.*;

@StormLang(ru = "Конфигурация действия Ограничение отката дней от фактической даты завершения", en = "Limit days to revert document from actual end date action configuration")
public class ReverseLimitFromDateActualEndActionConfig extends ActionAbstract<ReverseLimitFromDateActualEndActionConfigEntity> {

  @StormColumn(orderNum = 10, useOnCreate = true)
  @StormLang(ru = "Ограничение отката, дней", en = "Reverse Limit, days")
  public Integer reverseLimit;

}
