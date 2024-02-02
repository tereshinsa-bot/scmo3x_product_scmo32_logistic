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

import org.springframework.context.ApplicationContext;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.MultipurposeHaulDocumentEntity;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.ClassifierAttrEntityValueComplex;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.LINES;
import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.PACKAGES;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormLang(ru = "Документы исполнения универсального плеча", en = "Multipurpose haul documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
public class MultipurposeHaulDocument extends LeverageDocument implements ITreeView {

  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";

  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = {
        @StormEntityRef(
          lazyLinkTo = MultipurposeHaulDocumentLine.class,
          backFilterJS = "bf().eqUnq('!document_id', O.id).endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = LINES)
  @StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
  public String lines;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(
        context = @StormContextItem(
          key = ClassifierAttrEntityValueComplex.CONTEXT_MODE, value = ClassifierAttrEntityValueComplex.DISABLE_EDIT)),
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderPackages.class,
        backFilterJS = "bf().in('!logisticsorder_id', O.logisticsOrders_ids).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
      case "services":
      case "lines":
      case "packages":
      case "str_code":
        break;
      case "workflowStep_id":
        mef.show_on_detail = false;
        break;
      case "created_at":
        mef.order_num = 20;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.columnNameRU = "Дата ДИ";
        break;
      case "shipper_id":
        mef.order_num = 30;
        mef.show_on_table = true;
        break;
      case "shipperAddress_id":
        mef.order_num = 40;
        mef.use_on_table = true;
        break;
      case "receiver_id":
        mef.order_num = 50;
        mef.show_on_table = true;
        break;
      case "receiverAddress_id":
        mef.order_num = 60;
        mef.show_on_table = true;
        break;
      case "documentsReceived":
        mef.order_num = 70;
        break;
      case "contractor_id":
        mef.order_num = 80;
        mef.columnNameRU = "Исполнитель";
        break;
      case "contract_id":
        mef.order_num = 90;
        break;
      case "contractorContact_id":
        mef.order_num = 100;
        mef.show_on_table = false;
        mef.columnNameRU = "Контакт";
        break;
      case "contractorEmail":
        mef.order_num = 110;
        break;
      case "contractorPhone":
        mef.order_num = 120;
        break;
      case "status_id":
        mef.order_num = 130;
        break;
      case "dateStart":
        mef.order_num = 140;
        mef.columnNameRU = "ПД начала";
        break;
      case "dateCalcStart":
        mef.order_num = 150;
        mef.columnNameRU = "РД начала";
        break;
      case "dateActualStart":
        mef.order_num = 160;
        mef.columnNameRU = "ФД начала";
        break;
      case "dateDue":
        mef.order_num = 170;
        mef.columnNameRU = "ПД завершения";
        break;
      case "dateCalcEnd":
        mef.order_num = 180;
        mef.columnNameRU = "РД завершения";
        break;
      case "dateActualEnd":
        mef.order_num = 190;
        mef.columnNameRU = "ФД завершения";
        break;
      case "foreman_id":
        mef.order_num = 200;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 210;
        break;
      case "foremanEmail":
        mef.order_num = 220;
        break;
      case "foremanPhone":
        mef.order_num = 230;
        break;
      case "amount":
        mef.order_num = 240;
        break;
      case "currency_id":
        mef.order_num = 250;
        break;
      case "paidWeight":
        mef.order_num = 260;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  public List<MultipurposeHaulDocumentLine> lstMultipurposeHaulDocumentLine() {
    return StormEntity.asList(MultipurposeHaulDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", this.id));
  }

  @Override
  public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    this.documentType = DOCUMENT_TYPE.MH.name();
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstMultipurposeHaulDocumentLine()
      .stream()
      .map(line -> line);
    return res; //TODO Stream.concat(res, <прочие подколлекции>)
  }

  @Override
  public boolean getParentContext() {
    return false;
  }

  @Override
  public Class<? extends LeverageDocumentEntity> getJPAEntityClass() {
    return MultipurposeHaulDocumentEntity.class;
  }

}
