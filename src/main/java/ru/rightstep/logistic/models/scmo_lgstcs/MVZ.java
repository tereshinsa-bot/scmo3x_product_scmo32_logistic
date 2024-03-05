package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.MVZEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@StormLang(ru = "МВЗ", en = "MVZ")
public class MVZ extends StormEntityJPA<MVZEntity> {

  public static final String MVZ_BACK_FILTER_JS = "bf().eqUnq('!obsoleted', false).endBf";

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Код", en = "Code")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvCode)
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @Override
  public Stream<? extends StormEntity> asStream(UserBase usr, String orderBy, Search colSearch) {
    Stream<? extends StormEntity> stream = super.asStream(usr, orderBy, colSearch);
    List<? extends StormEntity> lst = stream.collect(Collectors.toList());
    return lst.stream();
  }
}
