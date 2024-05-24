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

import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Stream;

@StormLang(ru = "Документы исполнения логистического плеча", en = "Documents of leverage")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true)
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class DocumentsOfLeverage extends LeverageDocument implements IOverrideMetaEntityRefs {

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef()
  @StormJPA("id")
  public Long document_id;

  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "document_id":
        break;
//      case "str_code":
//        mef.order_num = 10;
//        mef.use_on_table = true;
//        mef.show_on_table = true;
//        mef.use_on_edit = false;
//        break;
      case "workflowStep_id":
        mef.order_num = 20;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.use_on_edit = false;
        break;
      case "dateActualStart":
        mef.order_num = 30;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.use_on_edit = false;
        break;
      case "dateActualEnd":
        mef.order_num = 40;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.use_on_edit = false;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends LeverageDocumentEntity> entities, Search search) {
    // Для производительности глушим родительские обработки
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    // Для производительности глушим родительские обработки
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return Stream.empty();
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
    if (Search.isNotEmpty(colSearch)) {
      Long jclId = colSearch.getSearchElementLongValue("!jobComponentLogistic_id");
      if (jclId != null) {
        FilterExpression filter = FilterExpression.free(new FieldExpression(
          "exists (select 1 from LeverageDocumentLineEntity line where line.document.id = {0} and line.jobComponentLogistic.id = :jclId)",
          "id"));
        meta.attachFilterAnd(filter);
        meta.putBindingParms("jclId", jclId);
      }
    }
    return meta;
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      documentService.findAndAddMetaEntityRef(this.id, this.documentType, refs);
      return true;
    }
    return false;
  }

}
