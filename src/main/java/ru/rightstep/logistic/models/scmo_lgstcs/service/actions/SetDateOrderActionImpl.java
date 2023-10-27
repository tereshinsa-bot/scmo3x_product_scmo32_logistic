package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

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
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IBPAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;

import java.time.LocalDateTime;

/** Действие установки даты заявки */
@Service(SetDateOrderActionImpl.SERVICE_CODE)
public class SetDateOrderActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, LogisticsOrder> {

  public static final String SERVICE_CODE = "SetDateOrderAction";

  @Override
  public Long getActionClassId() {
    return IBPAction.CODES.SET_DATE_ORDER_ACTION_ID;
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    LogisticsOrderEntity logisticsOrder = null;
    if (objectId != null) {
      logisticsOrder = entityManager.find(LogisticsOrderEntity.class, objectId);
    }
    if (logisticsOrder == null) {
      throw new ApplicationException("Action SetDateOrderActionImpl: logistics order not found!");
    }
    log.debug(String.format("Set order date action perform start. Logistics order \"%s\".", logisticsOrder.getStormSingleString()));
    if (logisticsOrder.getDateReceive() == null) {
      logisticsOrder.setDateReceive(LocalDateTime.now());
    }
    log.debug(String.format("Set order date action perform end. Logistics order \"%s\".", logisticsOrder.getStormSingleString()));
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.equals(c);
  }

}
