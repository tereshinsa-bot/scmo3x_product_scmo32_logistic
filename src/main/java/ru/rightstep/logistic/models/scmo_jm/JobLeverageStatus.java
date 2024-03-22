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
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.math.RoundingMode;

@StormLang(ru = "Статусы плеч заявки", en = "Order leverages statuses")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true,
  defaultOrder = {
    @StormDefaultOrder(column = "bomLevel", isDesc = true),
    @StormDefaultOrder(column = "number", isDesc = true)
  })
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class JobLeverageStatus extends StormEntityJPA<TransportationLogViewEntity> {

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Тип", en = "Resource group type")
  @StormEntityRef(lazyLinkTo = ServiceType.class)
  @StormJPA("itemLogistic_serviceType_id")
  public Long serviceType_id;

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Production time")
  @StormJPA("firstJobstep_productionTime")
  public BigDecimal productionTime;

  @StormColumn(orderNum = 20, isPersisted = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Production time")
  @StormValidator(screenRequired = true, valGE = 0)
  public BigDecimal productionTimeVisible;

  public BigDecimal getProductionTimeVisible() {
    return this.productionTime != null ? this.productionTime.divide(BigDecimal.valueOf(24), 8, RoundingMode.HALF_UP) : null;
  }

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Город/населенный пункт грузоотправителя", en = "Shipper city")
  @StormJPA("itemLogistic_shipperAddress_address_city")
  public String shipperCity;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Город/населенный пункт грузополучателя", en = "Receiver city")
  @StormJPA("itemLogistic_receiverAddress_address_city")
  public String receiverCity;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Статус плеча", en = "Status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("firstJobstep_status_id")
  public Long status_id;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Документ исполнения", en = "Document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  public Long document_id;


  @StormColumn(useOnTable = false)
  public Long logisticsorder_id;

  @StormColumn(useOnTable = false)
  public Integer bomLevel;

  @StormColumn(useOnTable = false)
  @StormJPA("jobComponentLogistic_extensionType")
  public String extensionType;

  @StormColumn(useOnTable = false)
  @StormJPA("jobComponentLogistic_jobcomponent_number")
  public Integer number;


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;
    colSearch
      .gt("bomLevel", "1")
      .eqQuoted("extensionType", "LEVERAGE");
    return colSearch;
  }

}
