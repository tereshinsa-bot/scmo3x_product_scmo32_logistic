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
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ILogisticsMessageOverride;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageTemplateEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageType;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessageTemplate;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;

@StormLang(ru = "Отклонить плечи заявки", en = "Reject logistics order leverages")
public class RejectJobLeverageModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Отклонить", "Reject");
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
    RejectJobLeverageModal model = (RejectJobLeverageModal) super.initModalRecord(parentRecords, usr, locale);
    if (parentRecords.size() > 1) {
      throw new ApplicationException("Выберите одну запись для отклонения согласования.");
    }
    parentRecords.stream()
      .map(l -> StormEntity.findByID(JobLeverage.class, l.id))
      .filter(l -> {
        if (l != null) {
          Status status = StormEntity.findByIDRO(Status.class, l.status_id);
          return status == null || (!status.is_approving && !status.is_stopped);
        } else {
          return true;
        }
      })
      .findAny().ifPresent(l -> {
        throw new ApplicationException(LangRU.get(AbstractLeverageLog.ERR_LEVERAGE_STATUS));
      });
    this.objectId = parentRecords.get(0).id;
    JobLeverage leverage = StormEntity.findByID(JobLeverage.class, this.objectId);
    MetaEntity me = getMetaEntity(leverage);
    if (me != null) {
      model.me_id = me.id;
      Search grpSearch = new Search()
        .eqUnquoted("!isBean", true)
        .eqUnquoted("!me_id", me.id)
        .eqUnquoted("!code", ILogisticsMessageOverride.GRP_LOGISTICSORDERPLANNER);
      StormEntity.asStream(UserGroupComplex.class, usr, "", grpSearch).findAny()
        .ifPresent(defaultGroup -> model.recipients_ids = defaultGroup.idStr());
    }
    return model;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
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
      new StormAction<RejectJobLeverageModal>(EXECUTE_ACTION, new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(RejectJobLeverageModal model, UserBase usr) {
          JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
          Long statusId = StormCache.findIDByStr(Status.class, Status.REJECTED);
          User user = StormEntity.findByIDRO(User.class, usr.id);
          try {
            List<Long> leverageIds = obtainParentData(model._parentData, Long.class, usr);
            for (Long leverageId : leverageIds) {
              JobLeverage leverage = StormEntity.findByID(JobLeverage.class, leverageId);
              if (leverage != null) {
                Status status = StormEntity.findByIDRO(Status.class, leverage.status_id);
                if (status != null && (status.is_approving || status.is_stopped)) {
                  leverage.status_id = statusId;
                  if (ServiceType.LEVERAGE_TYPE.STORING.name().equals(leverage.leverageType)) {
                    leverage.foreman_id = user.employee_id;
                  }
                  jobLeverageService.updateLeverage(leverage, usr);

                  createMessage(model, leverage, usr);
                } else {
                  throw new ApplicationException(LangRU.get(AbstractLeverageLog.ERR_LEVERAGE_STATUS));
                }
              }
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

  private static void createMessage(RejectJobLeverageModal model, JobLeverage leverage, UserBase usr) {
    IObjectMessageService objectMessageService = Storm.getBean(IObjectMessageService.class);

    MetaEntity me = getMetaEntity(leverage);
    if (me == null) {
      return;
    }
    ObjectMessageTemplate tmpl = StormEntity.findByIDRO(ObjectMessageTemplate.class, model.template_id);

    ObjectMessage msg = new ObjectMessage();
    msg.objectId = leverage.id;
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

  private static MetaEntity getMetaEntity(JobLeverage leverage) {
    Class<? extends StormEntity> pubClass = getLeverageClass(leverage);
    if (pubClass == null) {
      return null;
    }
    return MetaEntity.getForEntityClass(pubClass);
  }

  //TODO прочие типы плечей надо тоже добавить, когда будут для них экраны
  private static Class<? extends StormEntity> getLeverageClass(JobLeverage leverage) {
    Class<? extends StormEntity> pubClass = null;
    if (ServiceType.LEVERAGE_TYPE.TRANSPORT.name().equals(leverage.leverageType)) {
      pubClass = TransportationLog.class;
    } else if (ServiceType.LEVERAGE_TYPE.MULTIPURPOSE.name().equals(leverage.leverageType)) {
      pubClass = MultipurposeHaulLog.class;
    } else if (ServiceType.LEVERAGE_TYPE.STORING.name().equals(leverage.leverageType)) {
      pubClass = StoringLog.class;
    }
    return pubClass;
  }

}
