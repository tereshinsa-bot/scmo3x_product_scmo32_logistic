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

import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_log.LogObjectFields;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru = "Изменение полей логистической заявки", en = "Log Logistics Order Fields")
public class LogisticsOrderHistory extends LogObjectFields {

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Код типа события", en = "Log event type code")
  @StormJPA("logObject_logEventType_code")
  public String logeventtype_code;

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "log_time":
      case "user_id":
      case "fieldName":
      case "oldValue":
      case "newValue":
        mef.use_on_table = true;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

}
