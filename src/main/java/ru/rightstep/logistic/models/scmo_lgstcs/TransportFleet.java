package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.TransportFleetEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import java.util.List;

@StormLang(ru = "Транспорт", en = "Transport fleet")
public class TransportFleet extends StormEntityJPADict<TransportFleetEntity> {

  public final static String DEFAULT_BACK_FILTER_JS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf";

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Обозначение", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String description;

  @StormColumn(orderNum = 30, useOnLookup = true, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Гос. номер", en = "State number")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  @StormJPA("code")
  public String stateNumber;

  @StormColumn(orderNum = 40, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "СТС", en = "Vehicle registration certificate")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName)
  public String vrc;

  @StormColumn(orderNum = 60, useOnCreate = true)
  @StormLang(ru = "Контрагент", en = "Contractor")
  @StormEntityRef(lazyLinkTo = Contractor.class, forceShortPack = true, backFilterJS = Contractor.BACK_FILTER_JS_ACTIVE)
  @StormValidator(screenRequired = true)
  public Long contractor_id;


  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    boolean isLookupContext = contextWp != null && contextWp.getLookupMef() != null;

    for (MetaEntityField mef:mefs) {
      switch(mef.field_name) {
        case "contractor_id":
          mef.use_on_create = mef.use_on_create && !isLookupContext;
          break;
      }
    }
    return mefs;
  }

}
