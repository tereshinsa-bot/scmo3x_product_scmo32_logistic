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

import ru.rightstep.logistic.domain.entity.lgstcs.TransportationTypeEntity;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Вид транспорта", en = "Transportation type")
@StormCachedEntity
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "name")})
public class TransportationType extends StormEntityJPADict<TransportationTypeEntity> {

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Заполнять реквизиты авто", en = "Required auto data")
  @StormJPA("requiredAutoData")
  public Boolean required_auto_data = false;

}
