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

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticDocViewEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_mdm.Contract;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@StormLang(ru = "Логистические заявки", en = "Logistics orders")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true,
  defaultOrder = @StormDefaultOrder(column = "logisticsorder_id"))
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class JobLeverageOrder extends StormEntityJPA<TransportationLogViewEntity> implements IOverrideMetaEntityRefs {

  public static final String CRUD_LOOKUP_SHOW_COLUMNS = "CrudLookupShowColumns";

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

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormJPA("logisticsorder_shipmentName")
  public String shipmentName;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("logisticsorder_supplier_id")
  public Long supplier_id;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormEntityRef(lazyLinkTo = Contract.class)
  @StormJPA("logisticsorder_supplierContract_id")
  public Long supplierContract_id;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "ДИ предыдущего плеча", en = "Previous leverage document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  @StormJPA(value = "prevJobComponentLogistic_lastDocument_id", queryField = "prevDocView_lastDocument_id")
  public Long prevDocument_id;

  @StormColumn(orderNum = 80)
  @StormLang(ru = "Шаг ДИ предыдущего плеча", en = "Previous leverage document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "prevJobComponentLogistic_lastDocument_workflowStep_id", queryField = "prevDocView_lastDocument_workflowStep_id")
  public Long prevDocument_workflowStep_id;

  @StormColumn(orderNum = 90)
  @StormLang(ru = "ДИ следующего плеча", en = "Next leverage document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  @StormJPA(value = "nextJobComponentLogistic_firstDocument_id", queryField = "nextDocView_firstDocument_id")
  public Long nextDocument_id;

  @StormColumn(orderNum = 100)
  @StormLang(ru = "Шаг ДИ следующего плеча", en = "Next leverage document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "nextJobComponentLogistic_firstDocument_workflowStep_id", queryField = "nextDocView_firstDocument_workflowStep_id")
  public Long nextDocument_workflowStep_id;

  @StormColumn(orderNum = 110)
  @StormLang(ru = "Статус следующего плеча", en = "Status of next leverage")
  @StormEntityRef(lazyLinkTo = Status.class)
  public Long nextStatus_id;


  @StormColumn(useOnTable = false)
  public Integer bomLevel;

  @StormColumn(useOnTable = false)
  @StormJPA("jobComponentLogistic_extensionType")
  public String extensionType;

//  @StormColumn(useOnTable = false)
//  @StormJPA("prevJobComponentLogistic_jobcomponent_id")
//  public String prevJobComponent_id;
//
//  /** для создания динамических полей */
//  @StormColumn(useOnTable = false)
//  @StormJPA("prevDocView_id")
//  public Long prevDocView_id;


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;
    colSearch
      .gt("bomLevel", "1")
      .eqQuoted("extensionType", "LEVERAGE");
    return colSearch;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    cols = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (contextWp != null) {
      String crudColsStr = contextWp.getString(CRUD_LOOKUP_SHOW_COLUMNS);
      if (StringUtils.isNotBlank(crudColsStr)) {
        List<String> crudCols = Stream.of(crudColsStr.split(StormEntity.STR_COMMA)).collect(Collectors.toList());
        cols.forEach(mef -> {
          if (!crudCols.contains(mef.field_name)) {
            mef.use_on_table = false;
          }
        });
      }
    }
    return cols;
  }

/*
  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);

    List<Long> prevIds = entities.stream()
      .map(TransportationLogViewEntity::getPrevJobComponentLogistic).filter(Objects::nonNull)
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(EntityBase::getId)
      .collect(Collectors.toList());
    Map<Long, Long> mapPrevDocView = em
      .createQuery("select e from JobComponentLogisticDocViewEntity e where e.jobcomponent.id in (:ids)",
        JobComponentLogisticDocViewEntity.class)
      .setParameter("ids", prevIds)
      .getResultStream()
      .collect(Collectors.toMap((e) -> e.getJobcomponent().getId(), EntityBase::getId));

    for (StormEntity model : models) {
      JobLeverageOrder m = (JobLeverageOrder) model;
      m.prevDocView_id = mapPrevDocView.get(m.prevJobComponent_id);
    }
  }
*/

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "prevDocView",
      new FieldExpression("prevDocView.jobcomponent.id = {0}", "prevJobComponentLogistic_jobcomponent_id"),
      "LEFT");
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "nextDocView",
      new FieldExpression("nextDocView.jobcomponent.id = {0}", "nextJobComponentLogistic_jobcomponent_id"),
      "LEFT");
    if (Search.isNotEmpty(colSearch)) {
      Long docId = colSearch.getSearchElementLongValue("!document_id");
      if (docId != null) {
        FilterExpression filter = FilterExpression.free(new FieldExpression(
          "exists (select 1 from LeverageDocumentLineEntity line where line.document.id = :docId and line.jobComponentLogistic.id = {0})",
          "jobComponentLogistic_id"));
        meta.attachFilterAnd(filter);
        meta.putBindingParms("docId", docId);
      }
    }
    return meta;
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    if (mef == null || mef.field_name == null) {
      return false;
    }
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    switch (mef.field_name) {
      case "prevDocument_id":
        documentService.findAndAddMetaEntityRef(this.prevDocument_id, null, refs);
        return true;
      case "nextDocument_id":
        documentService.findAndAddMetaEntityRef(this.nextDocument_id, null, refs);
        return true;
    }
    return false;
  }

}
