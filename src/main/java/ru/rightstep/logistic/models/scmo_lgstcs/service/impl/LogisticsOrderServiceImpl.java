package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

@Service(LogisticsOrderService.NAME)
public class LogisticsOrderServiceImpl extends ServiceCommon implements LogisticsOrderService {

  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  @Override
  public void updateRouteRevision(Long logisticsorderId, Long routerevisionId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrder logisticsOrder = StormEntity.findByID(LogisticsOrder.class, logisticsorderId);
    if (logisticsOrder == null) {
      return;
    }
    logisticsOrder.routerevision_id = routerevisionId;
    StormResult res = logisticsOrder.save(usr, true, true, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getMessage());
    }
  }

}
