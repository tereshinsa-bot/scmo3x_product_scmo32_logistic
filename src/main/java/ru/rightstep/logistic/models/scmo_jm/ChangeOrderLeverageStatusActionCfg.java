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

import ru.rightstep.logistic.domain.entity.jm.ChangeOrderLeverageStatusActionCfgEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.storm.annotation.*;

import static ru.rightstep.scmo.models.scmo_mdm.StatusTransition.ENTITIES.JOBSTEPLOG;

/** Конфигурация действия "Сменить статус плеч логистической заявки" */
@StormLang(ru = "Конфигурация действия смены статуса плеч логистической заявки", en = "Change order leverages status action config")
public class ChangeOrderLeverageStatusActionCfg extends ActionAbstract<ChangeOrderLeverageStatusActionCfgEntity> {

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Переход статуса", en = "Status Transition")
  @StormEntityRef(lazyLinkTo = StatusTransition.class)
  @StormValidator(required = true, screenRequired = true)
  public Long statusTransition_id;

  @StormColumn(orderNum = 20)
  @StormLang(ru = "Установить дату начала согласования", en = "Set date approval start")
  @StormValidator(screenRequired = true)
  public Boolean changeDateApprovalStart = false;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Удалить плечи заявки из ДИ при откате", en = "Remove leverages from documents on revert")
  @StormValidator(screenRequired = true)
  public Boolean removeDocLinesOnRevert = false;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    if (mef.field_name.equals("statusTransition_id")) {
      mef.back_filter_js = "bf().eq('!entity_name', '" + JOBSTEPLOG.name() + "').endBf";
    }
  }
}
