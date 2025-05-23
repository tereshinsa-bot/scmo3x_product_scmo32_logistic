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

import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageTemplateEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageType;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessageTemplate;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessageTypeParams;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;
import java.util.stream.Collectors;

@StormLang(ru = "Выборочные комментарии", en = "Selected comments")
public class BundleMessageModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Сохранить", "Save");
  }


  @StormColumn(orderNum = 10)
  @StormLang(ru = "Тип", en = "Type")
  @StormFixedSelect(enumClass = ObjectMessageType.class)
  @StormValidator(screenRequired = true)
  public String messageType = ObjectMessageType.MESSAGE.name();

  @StormColumn(orderNum = 20)
  @StormEntityRef(
    lazyLinkTo = UserGroupComplex.class,
    backFilterJS = "bf().eqUnq('!me_id', O.me_id).endBf",
    isMultiple = true)
  @StormValidator(screenRequired = true)
  @StormLang(ru = "Адресаты", en = "Recipients")
  public String recipients_ids;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Заголовок", en = "Subject")
  public String subject; //Тема

  @StormColumn(orderNum = 40, widgetType = StormColumn.widget.textArea)
  @StormLang(ru = "Текст сообщения", en = "Text")
  @StormValidator(screenRequired = true)
  public String body;

  @StormColumn(orderNum = 50, refreshFormOnChange = true)
  @StormLang(ru = "Шаблон", en = "Template")
  @StormEntityRef(lazyLinkTo = ObjectMessageTemplate.class)
  public Long template_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long bundleMe_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long me_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String objectIds;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String loIds;


  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);
    switch (fieldName) {
      case "template_id":
        if (this.template_id != null) {
          this.body = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(ObjectMessageTemplateEntity.class, this.template_id))
            .map(ObjectMessageTemplateEntity::getBody).orElse(null), null);
        }
        break;
    }
    return cols;
  }

  @Override
  protected Long convertParentData(StormEntity parentRec) {
    return parentRec.id;
  }

  @Override
  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
    BundleMessageModal model = (BundleMessageModal) super.initModalRecord(parentRecords, usr, locale);

    IObjectMessageService objectMessageService = Storm.getBean(IObjectMessageService.class);

    List<Long> bundleIds;
    List<Long> logisticsOrderIds;
    boolean fromDoc = parentRecords.get(0) instanceof LeverageDocument;
    MetaEntity bundleMe = MetaEntity.getForEntityClass(Bundle.class);
    if (bundleMe != null) {
      model.bundleMe_id = bundleMe.id;
    }
    MetaEntity me = bundleMe;
    if (fromDoc) {
      me = MetaEntity.getForEntityClass(TransportationDocument.class);
      bundleIds = parentRecords.stream()
        .map(rec -> ((LeverageDocument) rec).bundle_id).filter(Objects::nonNull)
        .distinct().collect(Collectors.toList());
      logisticsOrderIds = parentRecords.stream()
        .map(rec -> ScmoTools.StringToIds(((LeverageDocument) rec).logisticsOrders_ids))
        .flatMap(Collection::stream)
        .distinct().collect(Collectors.toList());
      model.objectIds = parentRecords.stream().map(StormEntity::idStr).distinct().collect(Collectors.joining(LINKED_DELIM));
    } else {
      bundleIds = parentRecords.stream()
        .map(rec -> ((AbstractLeverageDocumentLine) rec).bundle_id).filter(Objects::nonNull)
        .distinct().collect(Collectors.toList());
      logisticsOrderIds = parentRecords.stream()
        .map(rec -> ((AbstractLeverageDocumentLine) rec).logisticsorder_id)
        .distinct().collect(Collectors.toList());
      model.objectIds = ScmoTools.IdsToString(bundleIds);
    }
    if (bundleIds.size() != 1) {
      throw new ApplicationException("Для создания выборочного комментария выбранные документы исполнения должны находиться в одном Пакете .");
    }
    if (StringUtils.isNotBlank(model.objectIds) && me != null) {
      model.me_id = me.id;
    }
    model.loIds = ScmoTools.IdsToString(logisticsOrderIds);
    model.messageType = ObjectMessageType.MESSAGE.name();
    ObjectMessageTypeParams messageParams = objectMessageService.getMessageTypeParams(model.messageType, model.bundleMe_id);
    if (messageParams != null) {
      model.template_id = messageParams.template_id;
    }
    if (model.template_id != null) {
      ObjectMessageTemplate tmpl = StormEntity.findByIDRO(ObjectMessageTemplate.class, model.template_id);
      if (tmpl != null) {
        model.subject = tmpl.subject;
        model.body = tmpl.body;
      }
    }
    Search grpSearch = new Search().eqUnquoted("!isBean", true).eqUnquoted("!me_id", model.bundleMe_id);
    UserGroupComplex defaultGroup = StormEntity.asStream(UserGroupComplex.class, usr, "", grpSearch).findAny().orElse(null);
    if (defaultGroup != null) {
      model.recipients_ids = defaultGroup.idStr();
    }

    return model;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long
    entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    for (MetaEntityField mef : mefs) {
      switch (mef.field_name) {
        case "recipients_ids":
          if (this.bundleMe_id != null) {
            Search grpSearch = new Search().eqUnquoted("!isGroup", true).eqUnquoted("!me_id", this.bundleMe_id);
            List<UserGroupComplex> groups = StormEntity.asList(UserGroupComplex.class, usr, "", grpSearch);
            if (groups.size() > 0) {
              StormWidgetParamsMeta parmMeta = new StormWidgetParamsMeta();
              parmMeta.assignCreate(true);
              for (UserGroupComplex grp : groups) {
                String bf = "bf().eqUnq('!userGroup_id', " + grp.idStr() + ")"
                  + ".eqUnq('!me_id', " + this.bundleMe_id + ")"
                  + ".eqUnq('!objectId', " + this.objectIds + ")"
                  + ".in('!controlIds', '" + this.loIds + "')"
                  + ".endBf";
                parmMeta.addBfPreset(new StormWidgetParamsMeta.FilterPreset(grp.name, bf));
              }
              mef.wdg_pars = parmMeta.toJson();
            }
          }
          break;
      }
    }
    return mefs;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<BundleMessageModal>(EXECUTE_ACTION, new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(BundleMessageModal model, UserBase usr) {
          try {
            List<Long> logisticsOrderIds = ScmoTools.StringToIds(model.loIds);
            for (Long objId : ScmoTools.StringToIds(model.objectIds)) {
              createMessage(model, objId, usr, logisticsOrderIds, model.me_id);
            }
            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }
    );
  }

  private static void createMessage(BundleMessageModal model, Long objId, UserBase usr, List<Long> logisticsOrderIds, Long meId) {
    IObjectMessageService objectMessageService = Storm.getBean(IObjectMessageService.class);
    ObjectMessageTemplate tmpl = StormEntity.findByIDRO(ObjectMessageTemplate.class, model.template_id);

    ObjectMessage msg = new ObjectMessage();
    msg.objectId = objId;
    msg.me_id = meId;
    msg.messageType = tmpl != null ? tmpl.messageType : ObjectMessageType.NOTIFICATION.name();
    msg.subject = model.subject;
    msg.template_id = model.template_id;
    objectMessageService.applyTemplate(model.template_id, msg);
    if (model.body != null) {
      msg.body = model.body;
    }
    StormResult res = msg.save(usr, false, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    if (StringUtils.isNotBlank(model.recipients_ids)) {
      List<Long> grpIdList = ScmoTools.StringToIds(model.recipients_ids);
      objectMessageService.saveRecipients(grpIdList, msg.id, usr.id, logisticsOrderIds);
    }
  }

}
