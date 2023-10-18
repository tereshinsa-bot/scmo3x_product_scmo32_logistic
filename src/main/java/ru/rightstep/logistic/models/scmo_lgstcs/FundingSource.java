package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.FundingSourceEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Источники финансирования", en = "Funding sources")
public class FundingSource extends StormEntityJPADict<FundingSourceEntity> {

  @StormColumn(orderNum = 30, showOnTable = false)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
