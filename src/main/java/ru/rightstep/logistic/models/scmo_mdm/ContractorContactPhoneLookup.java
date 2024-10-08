package ru.rightstep.logistic.models.scmo_mdm;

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

import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.ContractorContactPhone;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.util.Locale;

/** Модель для использования в LookUp с create=TRUE */
public class ContractorContactPhoneLookup extends ContractorContactPhone {

  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    ContractorContactPhoneLookup model = (ContractorContactPhoneLookup) super.initRecord(copyFromId, usr, locale);
    model.default_value = true;
    return model;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "phone":
      case "extention":
      case "default_value":
        mef.use_on_create = true;
        break;
      default:
        mef.use_on_create = false;
        break;
    }
  }

}
