package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.SectionBDREntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Статьи БДР", en = "Section BDR")
public class SectionBDR extends StormEntityJPA<SectionBDREntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код", en = "Code")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvInteger, required = true, screenRequired = true)
  @StormJPA("codeBDR")
  public Integer codeBDR;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;
}
