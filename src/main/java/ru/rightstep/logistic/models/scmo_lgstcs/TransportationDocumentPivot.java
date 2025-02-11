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
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.scmo.model.TreeModel;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.storm.iface.ITreeTable;
import ru.rightstep.scmo.storm.meta.StormTreeTableMeta;

import javax.persistence.EntityManager;
import java.util.List;

public class TransportationDocumentPivot extends TransportationDocument implements ITreeTable, IOverrideMetaEntityRefs {

  @Override
  protected boolean useInLeverageDocumentStreamChildren() {
    return false;
  }

  @StormColumn(orderNum = 21, useOnEdit = false)
  @StormLang(ru = "Документ исполнения", en = "Document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class)
  @StormJPA("id")
  public Long document_id;

  @StormColumn(orderNum = 22, useOnEdit = false)
  @StormLang(ru = "Статус ДИ", en = "Document status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("status_id")
  public Long documentStatus_id;

  @StormColumn(orderNum = 23, useOnEdit = false)
  @StormLang(ru = "Город/населенный пункт грузоотправителя", en = "Shipper city")
  @StormJPA(value = "shipperCity",
    fieldExpression = @StormJPAFunction(
      expression = "coalesce({0}, {1})",
      fields = {"shipperAddress_address_city", "shipperAddress_address_region"}))
  public String shipperCity;

  @StormColumn(orderNum = 24, useOnEdit = false)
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

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
      documentService.findAndAddMetaEntityRef(this.document_id, this.documentType, refs);
      return true;
    }
    return false;
  }

}
