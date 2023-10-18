package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Собственник имущества", en = "Goods owner")
public class GoodsOwner extends StormEntityJPADict<GoodsOwnerEntity> {

  @StormColumn(orderNum = 30, showOnTable = false)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
