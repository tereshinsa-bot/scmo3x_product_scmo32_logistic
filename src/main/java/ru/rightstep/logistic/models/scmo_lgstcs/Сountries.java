package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.СountriesEntity;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Страны", en = "Сountries")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "name")})
public class Сountries extends StormEntityJPA<СountriesEntity> {

  @StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код страны", en = "Сountry code")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"codeСountry\", \"^[0-9]{3}\", false, scrvNone, null, null, null, null, null, null, null, null, null);}", required = true, screenRequired = true)
  public Integer codeСountry;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvHelp, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Наименование полное", en = "Full name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvHelp)
  public String fullName;

  @StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Наименование (en)", en = "English name")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"alpha2Code\", \"^[A-Za-z]\", false, scrvNone, null, null, null, null, null, null, null, null, null);}")
  public String enName;

  @StormColumn(orderNum = 50, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код Альфа-2", en = "Alpha-2 code")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"alpha2Code\", \"^[A-Za-z]{2}\", false, scrvNone, null, null, null, null, null, null, null, null, null);}", required = true, screenRequired = true)
  public String alpha2Code;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код Альфа-3", en = "Alpha-3 code")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"alpha3Code\", \"^[A-Za-z]{3}\", false, scrvNone, null, null, null, null, null, null, null, null, null);}", required = true, screenRequired = true)
  public String alpha3Code;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = true;
}
