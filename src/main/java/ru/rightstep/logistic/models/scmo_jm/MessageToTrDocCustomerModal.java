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

import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.data.util.Pair;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ILogisticsMessageOverride;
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
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

@StormLang(ru = "Уведомление заказчика", en = "Customer notification")
public class MessageToTrDocCustomerModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Сохранить", "Save");
  }

  @StormColumn(orderNum = 10, refreshFormOnChange = true)
  @StormLang(ru = "Шаблон", en = "Template")
  @StormEntityRef(lazyLinkTo = ObjectMessageTemplate.class)
  public Long template_id;

  @StormColumn(orderNum = 20)
  @StormEntityRef(
    lazyLinkTo = UserGroupComplex.class,
    backFilterJS = "bf().eqUnq('!me_id', O.me_id).endBf",
    isMultiple = true)
  @StormValidator(screenRequired = true)
  @StormLang(ru = "Адресаты", en = "Recipients")
  public String recipients_ids;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Заголовок", en = "Subject")
  public String subject; //Тема

  @StormColumn(orderNum = 40, useOnCreate = true, widgetType = StormColumn.widget.textArea)
  @StormLang(ru = "Текст сообщения", en = "Text")
  @StormValidator(screenRequired = true)
  public String body;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long me_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long objectId;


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
    MessageToTrDocCustomerModal model = (MessageToTrDocCustomerModal) super.initModalRecord(parentRecords, usr, locale);
    if (parentRecords.size() > 1) {
      throw new ApplicationException("Выберите одну запись для отправки уведомления.");
    }
    model.objectId = parentRecords.get(0).id;
    MetaEntity me = MetaEntity.getForEntityClass(TransportationDocument.class);
    if (model.objectId != null && me != null) {
      model.me_id = me.id;
      Pair<String, String> pair = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> {
        TransportationDocumentEntity document = em.find(TransportationDocumentEntity.class, this.objectId);
        if (document != null) {
          String str1 = String.format("Ожидаемая отгрузка на %s по заявкам №%s",
            document.getDatePromisedEnd().toLocalDate().format(DateTimeFormatter.ofPattern("dd.MM.uuuu")),
            document.getLogisticsOrders().stream()
              .map(LogisticsOrderEntity::getCode).filter(StringUtils::isNotBlank)
              .distinct().sorted().collect(Collectors.joining(STR_COMMA_SPACE)));
          String str2 = String.format("Перевозка %s экспедитором %s, транспортное средство %s %s, водитель %s %s",
            ScmoTools.coalesce(document.getLogisticsOrders().stream()
              .map(LogisticsOrderEntity::getShipmentName).filter(StringUtils::isNotBlank)
              .distinct().sorted().collect(Collectors.joining(STR_COMMA_SPACE)), STR_EMPTY),
            document.getContractor() != null ? document.getContractor().getStormSingleString() : STR_EMPTY,
            ScmoTools.coalesce(document.getVehicleMake(), STR_EMPTY),
//          StringUtils.isNotBlank(document.getVehicleNo()) ? STR_COMMA_SPACE + document.getVehicleNo() : STR_EMPTY,
            document.getTransportfleet() != null ? ", " + document.getTransportfleet().getFillVehicleNo() : STR_EMPTY,
//          ScmoTools.coalesce(document.getDriverFullName(), STR_EMPTY),
            document.getDriverContact() == null ? STR_EMPTY : document.getDriverContact().getFillDriverContact(),
            StringUtils.isNotBlank(document.getDriverPhone()) ? STR_COMMA_SPACE + document.getDriverPhone() : STR_EMPTY
          );
          return Pair.of(str1, str2);
        }
        return null;
      }, null);
      if (pair != null) {
        model.subject = pair.getFirst();
        model.body = pair.getSecond();
      }
      Search grpSearch = new Search()
        .eqUnquoted("!isBean", true)
        .eqUnquoted("!me_id", me.id)
        .eqUnquoted("!code", ILogisticsMessageOverride.GRP_LOGISTICSORDERCUSTOMER);
      StormEntity.asStream(UserGroupComplex.class, usr, "", grpSearch).findAny()
        .ifPresent(defaultGroup -> model.recipients_ids = defaultGroup.idStr());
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
          if (this.me_id != null) {
            Search grpSearch = new Search().eqUnquoted("!isGroup", true).eqUnquoted("!me_id", this.me_id);
            List<UserGroupComplex> groups = StormEntity.asList(UserGroupComplex.class, usr, "", grpSearch);
            if (groups.size() > 0) {
              StormWidgetParamsMeta parmMeta = new StormWidgetParamsMeta();
              for (UserGroupComplex grp : groups) {
                String bf = "bf().eqUnq('!userGroup_id', " + grp.idStr() + ")"
                  + ".eqUnq('!me_id', " + this.me_id + ")"
                  + ".eqUnq('!objectId', " + this.objectId + ")"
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
      new StormAction<MessageToTrDocCustomerModal>(EXECUTE_ACTION, new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(MessageToTrDocCustomerModal model, UserBase usr) {
          try {
            createMessage(model, model.objectId, usr);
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

  private static void createMessage(MessageToTrDocCustomerModal model, Long objId, UserBase usr) {
    IObjectMessageService objectMessageService = Storm.getBean(IObjectMessageService.class);

    MetaEntity me = MetaEntity.getForEntityClass(TransportationDocument.class);
    if (me == null) {
      return;
    }
    ObjectMessageTemplate tmpl = StormEntity.findByIDRO(ObjectMessageTemplate.class, model.template_id);

    ObjectMessage msg = new ObjectMessage();
    msg.objectId = objId;
    msg.me_id = me.id;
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
      objectMessageService.saveRecipients(grpIdList, msg.id, usr.id);
    }
  }

}
