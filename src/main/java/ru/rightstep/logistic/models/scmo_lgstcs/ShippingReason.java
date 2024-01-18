package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.ShippingReasonEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Назначение груза", en = "Shipping reason")
public class ShippingReason extends StormEntityJPA<ShippingReasonEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true)
  @StormLang(ru = "Описание", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName)
  public String description;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
