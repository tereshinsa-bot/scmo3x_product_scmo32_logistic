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

import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.time.LocalDateTime;

@StormLang(ru = "Логистические заявки", en = "Logistics orders")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true,
  defaultOrder = @StormDefaultOrder(column = "logisticsorder_id"))
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class JobLeverageOrder extends StormEntityJPA<TransportationLogViewEntity> {

  @StormColumn(orderNum = 10)
  @StormLang(ru = "№ Заявки", en = "#")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  public Long logisticsorder_id;

  @StormColumn(orderNum = 20)
  @StormLang(ru = "Статус", en = "Status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("logisticsorder_status_id")
  public Long status_id;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("logisticsorder_dateReceive")
  public LocalDateTime dateReceive;

  @StormColumn(useOnTable = false)
  public Long document_id;

  @StormColumn(useOnTable = false)
  public Integer bomLevel;

  @StormColumn(useOnTable = false)
  @StormJPA("jobComponentLogistic_extensionType")
  public String extensionType;


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;
    colSearch
      .gt("bomLevel", "1")
      .eqQuoted("extensionType", "LEVERAGE");
    return colSearch;
  }

}
