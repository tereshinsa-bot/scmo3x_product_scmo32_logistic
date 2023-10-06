package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.CFOEntity;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Центры финансовой ответственности (ЦФО)", en = "CFO")
public class CFO extends StormEntityJPA<CFOEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormLang(ru = "Код", en = "Code")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvInteger, required = true, screenRequired = true)
  @StormJPA("cfoCode")
  public Integer cfoCode;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код компании", en = "Company code")
  @StormEntityRef(lazyLinkTo = CompanyCodes.class)
  public Long companyCode_id;

  @StormColumn(orderNum = 40, disableFilter = true, disableSort = true, useOnCopy = true)
  @StormEntityRef(lazyLinkTo = MlmNode.class, isMultiple = true)
  @StormLang(en = "Division", ru = "Подразделение")
  public String mlmNodes_ids;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
