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

import ru.rightstep.logistic.domain.entity.lgstcs.CheckLogisticsOrderRouteActionCfgEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;

/** Конфигурация действия "Проверка маршрута логистической заявки" */
@StormLang(ru = "Конфигурация действия \"Проверка маршрута логистической заявки\"", en = "\"Check logistics order route\" action config")
public class CheckLogisticsOrderRouteActionCfg extends ActionAbstract<CheckLogisticsOrderRouteActionCfgEntity> {

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Проверить значение атрибута Маршрут", en = "Check the value of Route revision")
  @StormValidator(screenRequired = true)
  public Boolean checkRouterevision = true;

  @StormColumn(orderNum = 20)
  @StormLang(ru = "Проверить плечи заявки", en = "Check leverages")
  @StormValidator(screenRequired = true)
  public Boolean checkLeverages = true;

}
