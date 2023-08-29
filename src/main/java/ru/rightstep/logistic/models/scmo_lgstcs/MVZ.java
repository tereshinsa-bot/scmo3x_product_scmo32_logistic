package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.MVZEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "МВЗ", en = "MVZ")
public class MVZ extends StormEntityJPA<MVZEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код", en = "Code")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvCode)
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;
}
