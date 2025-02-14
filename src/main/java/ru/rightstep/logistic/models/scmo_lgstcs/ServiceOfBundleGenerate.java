package ru.rightstep.logistic.models.scmo_lgstcs;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Service2Contract;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@StormLang(ru = "Услуги Пакета", en = "Bundle services")
public class ServiceOfBundleGenerate extends ServiceOfBundle {

  public final static String ERR_EMPTY_CONTRACT_SERVICE = "Contract service is not selected.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_EMPTY_CONTRACT_SERVICE, "Не выбраны строки спецификации.");
  }

  @StormColumn(useOnTable = false, useOnEdit = false, useOnCreate = true)
  @StormLang(ru = "Строка спецификации", en = "Contract service")
  @StormEntityRef(lazyLinkTo = Service2Contract.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!rootContract_id', O.rootContract_id).endBf")
  @StormValidator(required = true, screenRequired = true)
  public String service2Contract_ids;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String createdIds = ""; //нужен для front'а, чтобы сразу отобразить созданные СН, см. #14805#note-11


  @Override
  public List<Long> getCreatedIDs() {
    return ScmoTools.StringToIds(this.createdIds);
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "service2Contract_id":
        mef.use_on_create = false;
        break;
      case "qty":
        mef.use_on_create = false;
        mef.use_on_copy = false;
        mef.vld_ge = 0;
        break;
    }
  }

  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {
    if (!this.isJustCreated) {
      return super.save(usr, isSilent, disableSec, contextWp);
    }
    if (StringUtils.isBlank(this.service2Contract_ids)) {
      return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent, ERR_EMPTY_CONTRACT_SERVICE, null);
    }
    List<ServiceOfBundle> bundleServices = new ArrayList<>();
    for (Long service2ContractId : ScmoTools.StringToIds(this.service2Contract_ids)) {
      ServiceOfBundle service = new ServiceOfBundle();
      service.bundle_id = this.bundle_id;
      service.service2Contract_id = service2ContractId;
      service.qty = BigDecimal.ONE;
      StormResult res = service.save(usr, isSilent, disableSec, contextWp);
      if (!res.wasSuccessful()) {
        return res;
      }
      bundleServices.add(service);
    }
    this.createdIds = bundleServices.stream().map(StormEntity::idStr).collect(Collectors.joining(STR_COMMA)); //чтобы сразу отобразить созданные записи
    return StormResult.emptySuccess();
  }

}
