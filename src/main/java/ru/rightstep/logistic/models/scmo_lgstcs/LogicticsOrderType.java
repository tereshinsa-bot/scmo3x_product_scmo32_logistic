package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.LogicticsOrderTypeEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Виды логистической заявки", en = "Logictics order types")
public class LogicticsOrderType extends StormEntityJPA<LogicticsOrderTypeEntity> {

  @StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;
}
