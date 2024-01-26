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

import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.columnsearch.Search;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@StormLang(ru = "Журнал универсальных плеч", en = "Multipurpose haul log")
public class MultipurposeHaulLog extends TransportationLog {

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);
    if (Search.isNotEmpty(colSearch)) {
      colSearch.deleteSearchElement("serviceType_id");
    }
    Long serviceTypeId = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
        .createQuery("select e.id from ServiceTypeEntity e where e.code = :code", Long.class)
        .setParameter("code", ServiceTypeEntity.Codes.MULTIPURPOSE_HAUL_ROUTE)
        .getResultStream().findAny().orElse(null), null);
    colSearch.eqUnquoted("serviceType_id", serviceTypeId);
    return colSearch;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return new ArrayList<>();
  }

}
