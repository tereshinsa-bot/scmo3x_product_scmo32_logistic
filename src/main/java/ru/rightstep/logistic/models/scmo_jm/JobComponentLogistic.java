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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_jm.JobComponent;
import ru.rightstep.scmo.models.scmo_mdm.Contract;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorAddress;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormDefaultOrderMeta;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_SHIPPER;

public class JobComponentLogistic extends AbstractStormExtension<JobComponent> {

  @StormColumn(orderNum = 5, useOnTable = false, isPersisted = false)
  @StormLang(ru = "№ п/п", en = "#")
  @StormValidator(screenRequired = true, valGT = 0)
  public Integer num;

  @StormColumn(orderNum = 10, useOnTable = false)
  @StormLang(ru = "Тип", en = "Resource group type")
  @StormEntityRef(lazyLinkTo = ServiceType.class)
  public Long serviceType_id;

  @StormColumn(orderNum = 20, useOnTable = false)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormValidator(screenRequired = true)
  public Long shipper_id;

  @StormColumn(orderNum = 30, useOnTable = false)
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_SHIPPER)
  public Long shipperAddress_id;

  @StormColumn(orderNum = 40, useOnTable = false)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormValidator(screenRequired = true)
  public Long receiver_id;

  @StormColumn(orderNum = 50, useOnTable = false)
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  public Long receiverAddress_id;

  @StormColumn(orderNum = 60, useOnTable = false)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long foreman_id;

  @StormColumn(orderNum = 70, useOnTable = false)
  @StormLang(ru = "Исполнитель", en = "Contractor")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long contractor_id;

  @StormColumn(orderNum = 80, useOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  public Long contract_id;

  @StormColumn(orderNum = 110, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "ФД начала", en = "Actual start date")
  public LocalDateTime date_actual_start;

  @StormColumn(orderNum = 140, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "ФД завершения", en = "Actual end date")
  public LocalDateTime date_actual_end;

  @StormColumn(orderNum = 150, useOnTable = false, useOnEdit = false, isPersisted = false)
  @StormEntityRef(lazyLinkTo = JobComponent.class)
  @StormLang(ru = "Следующее плечо", en = "Parent component")
  public Long next_jobcomponent_id;


  @Override
  public List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, StormEntity model, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideCols(usr, cols, colSearch, model, contextWp);

    JobComponent jc = (JobComponent) model;
    Long pdId = jc.primarydemand_id;
    if (ScmoTools.isEmptyId(pdId) && colSearch != null) {
      pdId = colSearch.getSearchElementLongValue("primarydemand_id");
    }
    PrimaryDemand pd = StormEntity.findByIDRO(PrimaryDemand.class, pdId);
    if (pd != null && PrimaryDemand.DEMAND_TYPE.LOG.name().equals(pd.demand_type)) {
      cols.forEach(mef -> {
        switch (mef.field_name) {
          case "num":
            mef.use_on_table = true;
            mef.use_on_edit = true;
            break;
          case "serviceType_id":
          case "shipper_id":
          case "shipperAddress_id":
          case "receiver_id":
          case "receiverAddress_id":
          case "foreman_id":
          case "contractor_id":
          case "contract_id":
            mef.use_on_table = true;
            mef.use_on_edit = true;
            mef.use_on_create = true;
            break;
          case "date_start":
            mef.order_num = 90;
            break;
          case "date_calc_start":
            mef.order_num = 100;
            break;
          case "date_due":
            mef.order_num = 120;
            mef.columnNameRU = "Дата завершения";
            break;
          case "date_calc_end":
            mef.order_num = 130;
            break;
          case "item_id": //TODO убрать с формы
            mef.order_num = 145;
            mef.show_on_table = false;
            break;
          case "date_actual_start":
          case "date_actual_end":
          case "next_jobcomponent_id":
            mef.use_on_table = true;
            break;
          default:
            mef.use_on_table = false;
            break;
        }
      });
    }
    return cols;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);
    if (colSearch != null && colSearch.hasElements()) {
      Long pdId = colSearch.getSearchElementLongValue("primarydemand_id");
      PrimaryDemand pd = StormEntity.findByIDRO(PrimaryDemand.class, pdId);
      if (pd != null && PrimaryDemand.DEMAND_TYPE.LOG.name().equals(pd.demand_type)) {
        entityConfigMeta.setDefaultOrder(Arrays.asList(
          new StormDefaultOrderMeta("bom_level", true),
          new StormDefaultOrderMeta("number", true)
        ));
      }
      entityConfigMeta.setDisableCopy(true); //TODO удалить
      entityConfigMeta.setDisableCreate(true); //TODO удалить
      entityConfigMeta.setDisableEdit(true); //TODO удалить
      entityConfigMeta.setDisableSave(true); //TODO удалить
    }
  }

  @Override
  public void afterFillModelList(EntityManager em, List<? extends EntityBase> entities, List<?> models, StormWidgetParamsMeta.Contexts context) {
    super.afterFillModelList(em, entities, models, context);
    if (models == null || models.isEmpty()) {
      return;
    }

    Integer maxLevel = models.stream().map(m -> ((JobComponent) m).bom_level).filter(Objects::nonNull).max(Integer::compareTo).orElse(null);
    for (Object model : models) {
      JobComponent m = (JobComponent) model;
      if (maxLevel != null && m.bom_level != null) {
        m.externalCols.merge("num", maxLevel - m.bom_level + 1, (o, n) -> n);
      }
      Long nextJobcomponentId = m.bom_level > 2 ? m.parent_jobcomponent_id : null;
      if (nextJobcomponentId != null) {
        m.externalCols.merge("next_jobcomponent_id", nextJobcomponentId, (o, n) -> n);
      }
    }
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return JobComponentLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "jobcomponent";
  }

}
