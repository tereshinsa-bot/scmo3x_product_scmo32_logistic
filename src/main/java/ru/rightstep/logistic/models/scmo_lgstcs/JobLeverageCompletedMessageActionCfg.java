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

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import ru.rightstep.logistic.domain.entity.lgstcs.JobLeverageCompletedMessageActionCfgEntity;
import ru.rightstep.scmo.exceptions.FieldValidationException;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.annotation.StormFieldGroupDef.GroupType;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@StormLang(ru = "Конфигурация действия отправки уведомления о выполнении плеча заявки", en = "Configuration of the action of sending a notification of the completion of the order leverage")
@StormFieldGroupDef(orderNum = 20, fieldGroupName = JobLeverageCompletedMessageActionCfg.GRP_SENDTO_HDR, ru = "Адресаты", type = GroupType.HEADER)
public class JobLeverageCompletedMessageActionCfg extends ActionAbstract<JobLeverageCompletedMessageActionCfgEntity> {

  public static final String GRP_SENDTO_HDR = "sendToHdr";

  @StormColumn(orderNum = 20)
  @StormEntityRef(lazyLinkTo = UserBase.class, isMultiple = true)
  @StormLang(ru = "Пользователи", en = "Users")
  @StormFieldGroup(headerName = GRP_SENDTO_HDR)
  public String sendTo_ids;

  @StormColumn(orderNum = 30, disableFilter = true, disableSort = true)
  @StormFixedSelect(isMultiple = true)
  @StormLang(ru = "Группы", en = "Groups")
  @StormFieldGroup(headerName = GRP_SENDTO_HDR)
  public String sendToBeans;


  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    List<UserGroupComplex> lst = new ArrayList<>();

    IObjectMessageService objectMessageService = Storm.getBean(IObjectMessageService.class);
    IObjectMessageOverride bean = objectMessageService.getObjectMessageOverride(LogisticsOrder.class);
    if (bean != null) {
      lst = bean.getUserGroups();
    }

    for (MetaEntityField mef : mefs) {
      switch (mef.field_name) {
        case "sendToBeans":
          if (lst.isEmpty()) {
            mef.use_on_table = false;
          } else {
            mef.setFixedSelectList(lst.stream()
              .map(u -> u.code)
              .collect(Collectors.toList()));
          }
          break;
        case "sendTo_ids":
          mef.is_screen_required = lst.isEmpty();
          break;
        default:
          break;
      }
    }
    return mefs;
  }

  @Override
  public void validateBeforeSave(JobLeverageCompletedMessageActionCfgEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (StringUtils.isBlank(this.sendTo_ids) && StringUtils.isBlank(this.sendToBeans)) {
      throw new FieldValidationException(Arrays.asList("sendTo_ids", "sendToBeans"), "Укажите адресатов для отправки уведомления");
    }
  }

}
