package ru.rightstep.logistic.models.scmo_bpm.service.impl;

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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;

@Service(StopLogisticsOrderActionImpl.NAME)
public class StopLogisticsOrderActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "StopLogisticsOrderActionImpl";

  @Autowired
  private LogisticsOrderService logisticsOrderService;

  @Autowired
  private IWorkflowService workflowService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Остановить логистическую заявку", "Stop logistics order");
    LangRU.put(NAME + ".description", "Перевод логистической заявки на шаг Остановлена (соответствующего статусу Остановлен)", "Change logistics order step to stopped");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(StopLogisticsOrderActionImpl.class.getSimpleName().hashCode()).longValue();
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
    Locale locale = HttpRequestHelper.getCurrentLocale();
    Long statusStoppedId = StormCache.findIDByStr(Status.class, Status.STOPPED); //statusService.getStoppedStatusId();
    List<LogisticsOrderEntity> orders = entityManager
      .createQuery("select lo from TransportationLogViewEntity e " +
        "join e.logisticsorder lo " +
        "where e.document.id = :docId " +
        "  and e.jobComponentLogistic.extensionType = :type", LogisticsOrderEntity.class)
      .setParameter("docId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    for (LogisticsOrderEntity logisticsOrder : orders) {
      Long toStepId = logisticsOrderService.getWorkflowStepId(logisticsOrder.getId(), statusStoppedId);
      if (toStepId == null) {
        StatusEntity status = entityManager.find(StatusEntity.class, statusStoppedId);
        String msg = String.format("Не удалось определить шаг заявки с изменением статуса на \"%s\".", status.getName());
        throw new ApplicationException(msg);
      }
      workflowService.changeStep(LogisticsOrderEntity.class, logisticsOrder.getId(), toStepId, null, null, false, locale);
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "join e.logisticsorder lo " +
        "where e.document.id = :docId " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("docId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    if (leverages.isEmpty()) {
      return;
    }
    List<Long> docLeverageIds = leverages.parallelStream().map(EntityBase::getId).collect(Collectors.toList());
    List<Long> loIds = leverages.parallelStream()
      .map(TransportationLogViewEntity::getLogisticsorder).map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<JobComponentLogisticEntity>> leverageMap = entityManager
      .createQuery("select e from JobComponentLogisticEntity e " +
        "where e.jobcomponent.primarydemand.id in (:loIds) " +
        "  and e.extensionType = :type", JobComponentLogisticEntity.class)
      .setParameter("loIds", loIds)
      .setParameter("type", LEVERAGE)
      .getResultStream().collect(Collectors.groupingBy(jcl -> jcl.getJobcomponent().getPrimarydemand().getId()));
    Locale locale = HttpRequestHelper.getCurrentLocale();
    Long statusApprovingId = StormCache.findIDByStr(Status.class, Status.APPROVING); //statusService.getApprovingStatusId();
    Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();
    for (Long logisticsOrderId : loIds) {
      if (!leverageMap.containsKey(logisticsOrderId)) {
        continue;
      }
      List<JobStepEntity> jsList = leverageMap.get(logisticsOrderId).parallelStream()
        .filter(jcl -> jcl.getJobcomponent().getJobSteps() != null && !jcl.getJobcomponent().getJobSteps().isEmpty())
        .map(jcl -> jcl.getJobcomponent().getJobSteps().get(0))
        .collect(Collectors.toList());
      boolean hasStopped = jsList.parallelStream()
        .filter(js -> !docLeverageIds.contains(js.getJobcomponent().getId())) //плечи этого ДИ не учитываем, их статус м.б. еще не изменен
        .anyMatch(js -> js.getStatus() != null && js.getStatus().getIsStopped());
      if (hasStopped) {
        // В заявке есть другие остановленные плечи. Статус заявки не меняем.
        continue;
      }
      boolean hasApproving = jsList.parallelStream().anyMatch(js -> js.getStatus() != null && js.getStatus().getIsApproving());
      Long toStatusId = hasApproving ? statusApprovingId : statusProcessingId;
      Long toStepId = logisticsOrderService.getWorkflowStepId(logisticsOrderId, toStatusId);
      if (toStepId == null) {
        StatusEntity status = entityManager.find(StatusEntity.class, toStatusId);
        String msg = String.format("Не удалось определить шаг заявки для отката на статус \"%s\".", status.getName());
        throw new ApplicationException(msg);
      }
      workflowService.changeStep(LogisticsOrderEntity.class, logisticsOrderId, toStepId, null, null, false, locale);
    }
  }

}
