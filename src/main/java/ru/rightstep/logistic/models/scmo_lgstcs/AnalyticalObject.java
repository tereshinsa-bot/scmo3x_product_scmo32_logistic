package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.AnalyticalObjectEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Коды ОАУ", en = "Analytical objects")
public class AnalyticalObject extends StormEntityJPADict<AnalyticalObjectEntity> {

  @StormColumn(orderNum = 30, showOnTable = false)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
