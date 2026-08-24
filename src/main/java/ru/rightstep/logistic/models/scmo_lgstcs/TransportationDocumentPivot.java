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

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.scmo.components.controllers.model.TreeModel;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.ITreeTable;
import ru.rightstep.scmo.storm.meta.StormTreeTableMeta;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

public class TransportationDocumentPivot extends TransportationDocument implements ITreeTable {

  @Override
  protected boolean useInLeverageDocumentStreamChildren() {
    return false;
  }

  @StormColumn(orderNum = 22, useOnEdit = false)
  @StormLang(ru = "Статус ДИ", en = "Document status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("status_id")
  public Long documentStatus_id;

  @StormColumn(orderNum = 23, useOnEdit = false)
  @StormLang(ru = "Шаг", en = "Step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA("workflowStep_id")
  public Long documentWorkflowStep_id;

  @StormColumn(orderNum = 24, useOnEdit = false)
  @StormLang(ru = "Город/населенный пункт грузоотправителя", en = "Shipper city")
  @StormJPA(value = "shipperCity",
    fieldExpression = @StormJPAFunction(
      expression = "coalesce({0}, {1})",
      fields = {"shipperAddress_address_city", "shipperAddress_address_region"}))
  public String shipperCity;

  @StormColumn(orderNum = 25, useOnEdit = false)
  @StormLang(ru = "Город/населенный пункт грузополучателя", en = "Receiver city")
  @StormJPA(value = "receiverCity",
    fieldExpression = @StormJPAFunction(
      expression = "coalesce({0}, {1})",
      fields = {"receiverAddress_address_city", "receiverAddress_address_region"}))
  public String receiverCity;


  @JsonIgnore
  private TreeModel treeModel;

  public TreeModel getTreeModel() {
    return treeModel;
  }

  public void setTreeModel(TreeModel treeModel) {
    this.treeModel = treeModel;
  }

  @Override
  public StormTreeTableMeta expandRowMeta() {
    return null;
  }

  @Override
  public TreeModel getTreeRowInfo() {
    return treeModel;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "document_id":
        mef.order_num = 21;
        mef.use_on_table = true;
        mef.ref_entity = Optional.ofNullable(MetaEntity.getForEntityClass(TransportationDocument.class)).map(StormEntity::getId).orElse(null);
        break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    for (StormEntity model : models) {
      TransportationDocumentPivot m = (TransportationDocumentPivot) model;
      TreeModel tree = new TreeModel();
      tree.setParentId(m.bundle_id);
      tree.setHasChildren(false);
      tree.set_leafNode(true);
      m.setTreeModel(tree);
    }
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    // StormEntityConfigMeta.defaultOrder не работает. Сортировка берется из головы дерева (Bundle)
    // Поэтому сортируем так.
    orderBy = "bundle_id desc, bundleSequence";
    return super.createJPAQueryMeta(colSearch, orderBy);
  }

}
