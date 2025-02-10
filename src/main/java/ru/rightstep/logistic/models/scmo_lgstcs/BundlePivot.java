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
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.scmo.components.scmo.model.TreeModel;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.ITreeTable;
import ru.rightstep.scmo.storm.meta.StormEntityRefMeta;
import ru.rightstep.scmo.storm.meta.StormTreeTableMeta;

import javax.persistence.EntityManager;
import java.util.List;

public class BundlePivot extends Bundle implements ITreeTable {

  @StormColumn(orderNum = 5, useOnEdit = false)
  @StormLang(ru = "Номер пакета", en = "Bundle number")
  @StormEntityRef(lazyLinkTo = Bundle.class)
  @StormJPA("id")
  public Long bundle_id;

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "Статус пакета", en = "Bundle status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("status_id")
  public Long bundleStatus_id;

  @StormColumn(orderNum = 20, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Номер ДИ в пакете", en = "Bundle sequence")
  public Integer bundleSequence;

  @StormColumn(orderNum = 21, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Документ исполнения", en = "Document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 22, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Статус ДИ", en = "Document status")
  @StormEntityRef(lazyLinkTo = Status.class)
  public Long documentStatus_id;

  @StormColumn(orderNum = 23, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Город/населенный пункт грузоотправителя", en = "Shipper city")
  public String shipperCity;

  @StormColumn(orderNum = 24, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Город/населенный пункт грузополучателя", en = "Receiver city")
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
    String bf = "bf().eqUnq('!bundle_id', O.id).endBf";

    StormEntityRefMeta ref = new StormEntityRefMeta();
    ref
      .assignLazyLink(TransportationDocumentPivot.class)
      .assignFilter(bf);
    return new StormTreeTableMeta(ref);
  }

  @Override
  public TreeModel getTreeRowInfo() {
    return treeModel;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    mef.disable_sort = true;
    switch (mef.field_name) {
      case "str_code":
      case "status_id":
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends BundleEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    for (StormEntity model : models) {
      BundlePivot m = (BundlePivot) model;
      TreeModel tree = new TreeModel();
      tree.setParentId(null);
      tree.setHasChildren(true);
      tree.set_leafNode(false);
      m.setTreeModel(tree);
    }
  }

}
