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
import ru.rightstep.core.utils.TimeHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@StormLang(ru = "Статусы плеч заявки", en = "Order leverages statuses")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true,
  defaultOrder = @StormDefaultOrder(column = "index"))
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class JobLeverageStatus extends StormEntityJPA<TransportationLogViewEntity> implements IOverrideMetaEntityRefs {

  @StormColumn(orderNum = 5, isPersisted = false)
  @StormLang(ru = "№ п/п", en = "#")
  public Integer index;

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Тип", en = "Service type")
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
    return this.productionTime != null ? this.productionTime.divide(TimeHelper.HOURS_IN_DAY, 8, RoundingMode.HALF_UP) : null;
  }

  @StormColumn(orderNum = 30, isPersisted = false)
  @StormLang(ru = "Город/населенный пункт грузоотправителя", en = "Shipper city")
  @StormJPA(value = "shipperCity",
    fieldExpression = @StormJPAFunction(expression = "coalesce({0}, {1})", fields = {"itemLogistic_shipperAddress_address_city", "itemLogistic_shipperAddress_address_region"}))
  public String shipperCity;

  @StormColumn(orderNum = 40, isPersisted = false)
  @StormLang(ru = "Город/населенный пункт грузополучателя", en = "Receiver city")
  @StormJPA(value = "receiverCity",
    fieldExpression = @StormJPAFunction(expression = "coalesce({0}, {1})", fields = {"itemLogistic_receiverAddress_address_city", "itemLogistic_receiverAddress_address_region"}))
  public String receiverCity;

  @StormColumn(orderNum = 50, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "document_workflowStep_colorClass_code")
    )
  )
  @StormLang(ru = "Шаг документа исполнения", en = "Transportation document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long document_workflowStep_id;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Документ исполнения", en = "Document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 70, useOnCreate = true)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("jobComponentLogistic_foreman_id")
  public Long foreman_id;


  /** Служебные поля */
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

  @StormColumn(useOnTable = false)
  @StormJPA("itemLogistic_serviceType_leverageType")
  public String leverageType;

  @StormColumn(useOnTable = false)
  public String document_workflowStep_colorClass_code;


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;
    colSearch
      .gt("bomLevel", "1")
      .eqQuoted("extensionType", "LEVERAGE");
    return colSearch;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }
    Map<Long, String> shipperAddressMap = entities.parallelStream()
      .filter(l -> l.getItemLogistic() != null)
      .filter(l -> l.getItemLogistic().getShipperAddress() != null)
      .filter(l -> l.getItemLogistic().getShipperAddress().getAddress() != null)
      .filter(l
        -> l.getItemLogistic().getShipperAddress().getAddress().getCity() != null
        || l.getItemLogistic().getShipperAddress().getAddress().getRegion() != null)
      .collect(Collectors.toMap(EntityBase::getId,
        l -> ScmoTools.coalesce(
          l.getItemLogistic().getShipperAddress().getAddress().getCity(),
          l.getItemLogistic().getShipperAddress().getAddress().getRegion()
        ),
        (f, s) -> f));

    Map<Long, String> receiverAddressMap = entities.parallelStream()
      .filter(l -> l.getItemLogistic() != null)
      .filter(l -> l.getItemLogistic().getReceiverAddress() != null)
      .filter(l -> l.getItemLogistic().getReceiverAddress().getAddress() != null)
      .filter(l
        -> l.getItemLogistic().getReceiverAddress().getAddress().getCity() != null
        || l.getItemLogistic().getReceiverAddress().getAddress().getRegion() != null)
      .collect(Collectors.toMap(EntityBase::getId,
        l -> ScmoTools.coalesce(
          l.getItemLogistic().getReceiverAddress().getAddress().getCity(),
          l.getItemLogistic().getReceiverAddress().getAddress().getRegion()
        ),
        (f, s) -> f));

    List<Long> pdIds = models.parallelStream().map(m -> ((JobLeverageStatus) m).logisticsorder_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
    Map<Long, Integer> maxLevelMap = em
      .createQuery("select jc.primarydemand.id, max(jc.bomLevel) from JobComponentLogisticEntity e " +
        "join e.jobcomponent jc " +
        "where jc.primarydemand.id in (:pdIds) and jc.bomLevel is not null " +
        "  and e.extensionType = :extType " +
        "group by jc.primarydemand.id", Object[].class)
      .setParameter("pdIds", pdIds)
      .setParameter("extType", JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE)
      .getResultStream().parallel()
      .collect(Collectors.toMap(o -> (Long) o[0], o -> (Integer) o[1]));

    for (StormEntity model : models) {
      JobLeverageStatus m = (JobLeverageStatus) model;
      if (shipperAddressMap.containsKey(m.id)) {
        m.shipperCity = shipperAddressMap.get(m.id);
      }
      if (receiverAddressMap.containsKey(m.id)) {
        m.receiverCity = receiverAddressMap.get(m.id);
      }
      if (m.bomLevel != null && maxLevelMap.containsKey(m.logisticsorder_id)) {
        m.index = maxLevelMap.get(m.logisticsorder_id) - m.bomLevel + 1;
      }
    }
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      documentService.findAndAddMetaEntityRefByLeverage(this.id, refs);
      return true;
    }
    return false;
  }

}
