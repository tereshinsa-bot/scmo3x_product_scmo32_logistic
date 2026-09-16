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
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Collection;
import java.util.Objects;

@Service(CheckParentOrderLeveragesStatusActionImpl.NAME)
public class CheckParentOrderLeveragesStatusActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckParentOrderLeveragesStatusActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка статуса плеч в родительских заявках",
      "Checking the status of leverages in parent logistics order");
    LangRU.put(NAME + ".description", "Запрет перевода шага ДИ, относящихся к дочерним заявкам, если есть плечи в родительских заявках не в статусе Выполнен и Остановлен",
      "Prohibit change of document step, if there are leverages in parent logistics order not in the Processing and Stopped statuses");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckParentOrderLeveragesStatusActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null || document.getLogisticsOrders().isEmpty()) {
      return;
    }

    document.getLogisticsOrders().stream()
      .map(LogisticsOrderEntity::getParentPrimaryDemand).filter(Objects::nonNull)
      .map(LogisticsOrderEntity::getJcLogViews).filter(Objects::nonNull)
      .flatMap(Collection::stream)
      .map(JobComponentLogisticViewEntity::getStatus)
      .filter(s -> s == null || (!s.getIsCompleted() && !s.getIsStopped()))
      .findAny().ifPresent(s -> {
        throw new ApplicationException("В родительской заявке есть плечи в статусе не Выполнен и не Остановлен.");
      });
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
