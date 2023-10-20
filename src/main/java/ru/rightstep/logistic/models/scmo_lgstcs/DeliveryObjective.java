package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.DeliveryObjectiveEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Цели перевозок", en = "Delivery objectives")
public class DeliveryObjective extends StormEntityJPADict<DeliveryObjectiveEntity> {

  @StormColumn(orderNum = 30, showOnTable = false)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
