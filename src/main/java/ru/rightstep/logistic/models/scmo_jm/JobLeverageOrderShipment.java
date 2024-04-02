package ru.rightstep.logistic.models.scmo_jm;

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
import ru.rightstep.scmo.storm.annotation.*;

@StormLang(ru = "Логистические заявки", en = "Logistics orders")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true,
  defaultOrder = @StormDefaultOrder(column = "logisticsorder_id"))
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class JobLeverageOrderShipment extends JobLeverageOrder {

  @StormColumn(orderNum = 20)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormJPA("logisticsorder_shipmentName")
  public String shipmentName;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "logisticsorder_id":
      case "shipmentName":
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

}
