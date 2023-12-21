package ru.rightstep.logistic.models.scmo_mdm;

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

import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.storm.annotation.StormCachedEntity;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru = "Статусы логистической ревизии маршрута ТМЦ", en = "Logistic route revision statuses")
@StormCachedEntity
public class StatusAllowedRouteRevisionLog extends StatusAllowed {

  @Override
  public StatusTransition.ENTITIES allowedFor() {
    return StatusTransition.ENTITIES.ROUTEREVISIONLOG;
  }

}
