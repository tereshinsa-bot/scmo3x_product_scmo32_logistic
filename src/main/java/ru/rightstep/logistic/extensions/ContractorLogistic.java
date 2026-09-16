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
import ru.rightstep.logistic.domain.entity.mdm.ContractorLogisticEntity;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.models.scmo_mdm.Contractor.FIELD_GROUP_NAME_PROPS;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA;

public class ContractorLogistic extends AbstractStormExtension<ContractorLog> {

  @StormColumn(orderNum = 75, useOnEdit = false)
  @StormLang(ru = "Дата снятия с учета", en = "Date off")
  @StormJPA("dateOff")
  public LocalDateTime date_off;

  @StormColumn(orderNum = 171)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Ответственный от Корпорации", en = "Responsible from FRC")
  @StormEntityRef(lazyLinkTo = Employee.class/*TODO, backFilterJS = "bf().eq('!frc_id', O.frc_id).endBf"*/)
  public Long responsible_id;

  @StormColumn(orderNum = 172)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Холдинг", en = "Holding")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long holding_id;

  @StormColumn(orderNum = 173)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Идентификационный код поставщика", en = "Supplier Identification Code")
  @StormJPA("supplierCode")
  public String supplier_code;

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
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "active":
        mef.use_on_edit = true;
        break;
      case "description":
        mef.columnNameRU = "Наименование полное";
        break;
      case "is_customer":
        mef.columnNameRU = "Покупатель";
        break;
      case "str_code":
        mef.use_on_edit = false;
        break;
      case "iec":
      case "taxpayer_number":
        mef.is_screen_required = true;
        break;
    }
  }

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

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return ContractorLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "contractor";
  }

}
