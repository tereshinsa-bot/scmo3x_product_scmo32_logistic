package ru.rightstep.logistic.extensions;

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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA;

public class ContractorLogistic extends AbstractStormExtension<ContractorLog> {

  @StormColumn(orderNum = 700, useOnEdit = false, isPersisted = false)
  @StormCrudLookup(
      //hasRecordGetter = "hasRecordWarehouse",
      links = @StormEntityRef(
          lazyLinkTo = WarehouseLog.class,
          tabLang=@StormLang(ru="Склад", en = "Warehouse"),
          backFilterJS = "bf().inOrNull('id', O.warehouse_ids).endBf"
      )
  )
  @StormLang(ru = "Склад", en = "Warehouse")
  public String warehouse;

  @StormColumn(useOnTable = false, isPersisted = false)
  public String warehouse_ids;

  @Override
  public void afterFillModelList(EntityManager em, List<? extends EntityBase> entities, List<?> models, StormWidgetParamsMeta.Contexts context) {
    if (models == null || models.isEmpty()) return;

    List<Long> ids = entities.stream().map(e -> e.getId()).collect(Collectors.toList());
    if (ids.isEmpty()) return;

    Map<Long, String> warehouseMap = em
        .createQuery(
            "select ca.contractor.id, w.warehouse.id" +
               " from ContractorAddressEntity ca" +
               " join WarehouseLogisticEntity w on w.contractorAddress.id = ca.id" +
               " where ca.contractor.id in (:pIds)"
            , Object[].class)
        .setParameter("pIds", ids)
        .getResultStream()
        .collect(Collectors.groupingBy(g -> (long) g[0], // Группируем строки
                Collectors.mapping(g -> String.valueOf((long) g[1]), Collectors.joining(STR_COMMA))) // Собираем значения в строку
            );

    for (Object m : models) {
      Contractor model = (Contractor) m;
      model.externalCols.put("warehouse_ids", warehouseMap.get(model.getId()));
      if (warehouseMap.containsKey(model.getId())) {
        model.externalCols.put("warehouse", "*"); //что это означает?

      }
    }
  }
}
