package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.DangerClassesEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Классы опасности", en = "Danger classes")
public class DangerClasses extends StormEntityJPA<DangerClassesEntity> {

  @StormColumn(orderNum = 10,useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Класс опасности", en = "DangerClass")
  @StormValidator(required = true, screenRequired = true)
  public Integer dangerClass;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "UN номер", en = "UN number")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"unNumber\", \"^UN_[0-9]{4}\", false, scrvNone, null, null, null, null, null, null, null, null, null);}", required = true, screenRequired = true)
  public String unNumber;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Описание", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  public String description;
}
