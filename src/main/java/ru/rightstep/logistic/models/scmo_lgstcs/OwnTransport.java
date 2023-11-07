package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.OwnTransportEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Транспорт собственный", en = "Own transport")
public class OwnTransport extends StormEntityJPA<OwnTransportEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Обозначение", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String description;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 30, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Гос. номер", en = "State number")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  @StormJPA("code")
  public String stateNumber;

  @StormColumn(orderNum = 30, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "СТС", en = "Vehicle registration certificate")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String vrc;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
