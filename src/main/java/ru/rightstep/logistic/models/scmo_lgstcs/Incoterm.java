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

import ru.rightstep.logistic.domain.entity.lgstcs.IncotermEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Условия поставки", en = "Delivery terms")
public class Incoterm extends StormEntityJPADict<IncotermEntity> {

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Описание (en)", en = "Description (en)")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription, screenRequired = true,
    js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"description_en\", \"^[^а-яА-ЯёЁ]*$\", false, scrvName, null, null, null, null, null, null, null, null, null);}")
  @StormJPA("descriptionEn")
  public String description_en;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Описание", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription, screenRequired = true)
  public String description;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "str_code":
        mef.use_on_table = false;
        break;
      case "name":
        mef.order_num = 10;
        break;
    }
  }

}
