package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.CompanyCodesEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Коды компаний", en = "Company codes")
public class CompanyCodes extends StormEntityJPA<CompanyCodesEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код", en = "Code")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"companyCode\", \"^\\\\d{3}$\", false, scrvNone, null, null, null, null, null, null, null, null, null);}", required = true, screenRequired = true)
  @StormJPA("companyCode")
  public Integer companyCode;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;
}
