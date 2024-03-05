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

import ru.rightstep.logistic.domain.entity.jm.ChangeJobLeverageStatusActionCfgEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;

import static ru.rightstep.scmo.models.scmo_mdm.StatusTransition.ENTITIES.JOBSTEPLOG;

/** Конфигурация действия "Сменить статус плеч" */
@StormLang(ru = "Конфигурация действия смены статуса плеч", en = "Change leverages status action config")
public class ChangeJobLeverageStatusActionCfg extends ActionAbstract<ChangeJobLeverageStatusActionCfgEntity> {

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Переход статуса", en = "Status Transition")
  @StormEntityRef(lazyLinkTo = StatusTransition.class)
  @StormValidator(required = true, screenRequired = true)
  public Long statusTransition_id;

  @StormColumn(orderNum = 20)
  @StormLang(ru = "Закрывать логистическую заявку", en = "Complete logistics order")
  @StormValidator(screenRequired = true)
  @StormJPA("completeLogisticsorder")
  public Boolean complete_logisticsorder = false;





  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    // TODO Почему бекфильтр сразу не прописать? Зачем через overrideColEach? 
    if (mef.field_name.equals("statusTransition_id")) {
      mef.back_filter_js = "bf().eq('!entity_name', '" + JOBSTEPLOG.name() + "').endBf";
    }
  }
}
