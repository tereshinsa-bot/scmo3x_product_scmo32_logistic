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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Locale;

import static java.lang.Boolean.TRUE;

@Service(CompleteParentOrderActionImpl.NAME)
public class CompleteParentOrderActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  public static final String NAME = "CompleteParentOrderActionImpl";

  @Autowired
  private IWorkflowService workflowService;

  @Autowired
  private LogisticsOrderService logisticsOrderService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Перевести исходную заявку на шаг в статусе Выполнен", "Complete parent logistics order");
    LangRU.put(NAME + ".description", "Перевести исходную заявку на шаг в статусе Выполнен", "Complete parent logistics order");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CompleteParentOrderActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, objectId);
    if (logisticsOrder == null || logisticsOrder.getParentPrimaryDemand() == null) {
      return;
    }
    LogisticsOrderEntity parent = logisticsOrder.getParentPrimaryDemand();
    boolean childUnCompleted = parent.getChildPrimaryDemands().stream()
      .anyMatch(lo
        -> !objectId.equals(lo.getId()) && !TRUE.equals(lo.getIsArchive())
        && (lo.getStatus() == null || !lo.getStatus().getIsCompleted()));
    if (!childUnCompleted) {
      Locale locale = HttpRequestHelper.getCurrentLocale();
      Long statusCompletedId = StormCache.findIDByStr(Status.class, Status.COMPLETED); //statusService.getCompletedStatusId();
      Long newStepId = getWfStepId(parent.getId(), statusCompletedId, false);
      workflowService.changeStep(LogisticsOrderEntity.class, parent.getId(), newStepId, null, null, false, locale);

    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, objectId);
    if (logisticsOrder == null || logisticsOrder.getParentPrimaryDemand() == null) {
      return;
    }
    LogisticsOrderEntity parent = logisticsOrder.getParentPrimaryDemand();
    if (parent.getStatus() != null && parent.getStatus().getIsCompleted()) {
      Locale locale = HttpRequestHelper.getCurrentLocale();
      Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();
      Long newStepId = getRevertWfStepId(parent.getId(), statusProcessingId, true);
      workflowService.changeStep(LogisticsOrderEntity.class, parent.getId(), newStepId, null, null, false, locale);
    }
  }

  /** Шаг для отката: пройденный заявкой шаг из истории переходов, иначе - по настройке процесса. */
  private Long getRevertWfStepId(Long logisticsOrderId, Long statusId, boolean getLast) {
    Long newStepId = logisticsOrderService.getVisitedWorkflowStepId(logisticsOrderId, statusId);
    return newStepId != null ? newStepId : getWfStepId(logisticsOrderId, statusId, getLast);
  }

  private Long getWfStepId(Long logisticsOrderId, Long statusId, boolean getLast) {
    Long newStepId = getLast
      ? logisticsOrderService.getLastWorkflowStepId(logisticsOrderId, statusId)
      : logisticsOrderService.getWorkflowStepId(logisticsOrderId, statusId);
    if (newStepId == null) {
      StatusEntity enStatus = entityManager.find(StatusEntity.class, statusId);
      String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", enStatus.getName());
      throw new ApplicationException(msg);
    }
    return newStepId;
  }

}
