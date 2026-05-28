package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.ContainerEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Тара", en = "Container")
public class Container extends StormEntityJPA<ContainerEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Тип тарного места", en = "Container place type")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String containerPlaceType;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Материал", en = "Material")
  @StormEntityRef(lazyLinkTo = Material.class, lookupShowColumns = {"name", "codeMaterial"})
  public Long material_id;

  @StormColumn(orderNum = 30, useOnCopy = true, useOnCreate = true)
  @StormLang(ru = "Многооборотная (да/нет)", en = "Reusable")
  public Boolean isReusable = false;

  @StormColumn(orderNum = 40, useOnCopy = true, useOnCreate = true)
  @StormLang(ru = "Складная (да/нет)", en = "Folding")
  public Boolean isFolding = false;

  @StormColumn(orderNum = 50, useOnCopy = true, useOnCreate = true)
  @StormLang(ru = "Особые отметки (Запрещено кантовать)", en = "Do not turn over")
  public Boolean isDoNotTurnOver = false;

  @StormColumn(orderNum = 60, useOnCopy = true, useOnCreate = true)
  @StormLang(ru = "Особые отметки (Запрещено штабелировать)", en = "Do not stack")
  public Boolean isDoNotStack  = false;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;
}
