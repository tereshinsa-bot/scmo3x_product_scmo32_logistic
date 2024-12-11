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

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_jm.ChangeJobLeverageStatusActionCfg;
import ru.rightstep.logistic.models.scmo_jm.JobStepLog;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusTransitionEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA_SPACE;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_EMPTY;

/** Действие "Сменить статус плеч" */
@Service(ChangeJobLeverageStatusActionImpl.NAME)
public class ChangeJobLeverageStatusActionImpl extends ServiceCommon implements IWorkflowAction<ChangeJobLeverageStatusActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "ChangeJobLeverageStatusActionImpl";

  @Autowired
  private StatusTransitionService stService;

//  @Autowired
//  private StatusService statusService;
  
  @Autowired
  private IWorkflowService workflowService;

  @Autowired
  private LogisticsOrderService logisticsOrderService;





  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Сменить статус плеч", "Change logistic leverages status");
    LangRU.put(NAME + ".description", "Сменить статус плеч", "Change logistic leverages status");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(ChangeJobLeverageStatusActionImpl.class.getSimpleName().hashCode()).longValue();
  }

  @Override
  public Class<ChangeJobLeverageStatusActionCfg> getActionClass() {
    return ChangeJobLeverageStatusActionCfg.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

    EntityManager em = entityManager;
    ChangeJobLeverageStatusActionCfg cfg = (ChangeJobLeverageStatusActionCfg) action;

    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null) {
      return;
    }
    List<JobStepEntity> lineSteps = document.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    if (lineSteps.isEmpty()) {
      return;
    }

    if (ScmoTools.isEmptyId(cfg.statusTransition_id)) {
      throw new ApplicationException(String.format("В настройках действия %s не задан переход статуса для строк документа исполнения.", NAME));
    }

    StatusTransitionEntity statusTransition = em.find(StatusTransitionEntity.class, cfg.statusTransition_id);
    Set<JobStepEntity> wrongStatusJsList = lineSteps.stream()
      .filter(s -> !Objects.equals(s.getStatus(), statusTransition.getStatusFrom()))
      .collect(Collectors.toSet());
    if (!wrongStatusJsList.isEmpty()) {
      String rStatus = statusTransition.getStatusFrom() != null ? statusTransition.getStatusFrom().getName() : STR_EMPTY;
      String wStatus = wrongStatusJsList.stream()
        .map(JobStepEntity::getStatus).filter(Objects::nonNull)
        .map(StatusEntity::getName).filter(StringUtils::isNotBlank).distinct()
        .collect(Collectors.joining(STR_COMMA_SPACE));
      throw new ApplicationException(String.format("Плечо имеет неправильный статус для перехода: %s вместо %s.", wStatus, rStatus));
    }

    for (JobStepEntity jsE : lineSteps) {
      JobStepLog js = StormEntity.findByID(JobStepLog.class, jsE.getId());
      js.status_id = statusTransition.getStatusTo().getId();
      StormResult res = js.save(usr, isSilent, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Закрывать логистические заявки
    if (cfg.complete_logisticsorder) {
      Map<Long,List<Long>> mapJobLeverageIds = logisticsOrderService.getMapJobLeverageIdsByLeverageDocumentId(objectId);
      if (!mapJobLeverageIds.isEmpty()) {
//        String workflowStepName = "Исполнена";
        Long statusCompletedId = StormCache.findIDByStr(Status.class, Status.COMPLETED); //statusService.getCompletedStatusId();
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE); //statusService.getObsoleteStatusId();
        Locale locale = HttpRequestHelper.getCurrentLocale();
        for (Long logisticsOrderId : mapJobLeverageIds.keySet()) {
          List<JobComponentLogisticEntity> listJobLeverage = entityManager
              .createQuery("select e from JobComponentLogisticEntity e where e.id in (:pListIds)", JobComponentLogisticEntity.class)
              .setParameter("pListIds", mapJobLeverageIds.get(logisticsOrderId))
              .getResultList()
              ;
          if (!listJobLeverage.isEmpty()) {
            // Флаг, что есть незакрытые плечи
            boolean notComplete = listJobLeverage
              .parallelStream()
              // Проверяем только плечи заявки без документов или плечи, которые относятся к другим документам исполнения
              .filter((e)
                -> e.getDocuments() == null || e.getDocuments().isEmpty()
                || e.getDocuments().stream().anyMatch(doc -> !Objects.equals(doc.getId(), objectId)))
              // Плечи не в статусе "Выполнен"
              .anyMatch((e)
                -> e.getFirstJobstep() == null || e.getFirstJobstep().getStatus() == null
                || !e.getFirstJobstep().getStatus().getIsCompleted());
//                /**
//                 * Если есть плечи без документов
//                 * Или если есть плечи не в статусе "Выполнен", которые относятся к другим документам исполнения
//                 * */
//                .anyMatch((e)
//                  -> e.getDocuments() == null || e.getDocuments().isEmpty()
//                  || e.getDocuments().stream().anyMatch(doc -> !Objects.equals(doc.getId(), objectId) && !doc.getStatus().getIsCompleted()))
//                ;
            if (!notComplete) {
              // Все плечи закрыты - закрываем заявку
              Long newStepId = logisticsOrderService.getWorkflowStepId(logisticsOrderId,statusCompletedId);
              if (newStepId == null) {
                StatusEntity enStatus = entityManager.find(StatusEntity.class, statusCompletedId);
                String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", enStatus.getName());
                throw new ApplicationException(msg);
              }
              workflowService.changeStep(LogisticsOrderEntity.class, logisticsOrderId, newStepId, null /*usr*/, null /*rfid*/, false /*isSilent*/, locale);
            } else {
              // Если все плечи закрыты или аннулированы - аннулируем заявку
              List<StatusEntity> lvStatuses = listJobLeverage.parallelStream()
                .map(JobComponentLogisticEntity::getJobcomponent)
                .filter(jc -> jc.getJobSteps() != null && !jc.getJobSteps().isEmpty())
                .map(jc -> jc.getJobSteps().get(0))
                .map(JobStepEntity::getStatus).filter(Objects::nonNull)
                .collect(Collectors.toList());
              boolean obsoleteOrder = lvStatuses.parallelStream().allMatch(s -> s.getIsCompleted() || s.getIsObsolete());
              obsoleteOrder = obsoleteOrder && lvStatuses.parallelStream().anyMatch(StatusEntity::getIsObsolete);
              if (obsoleteOrder) {
                Long newStepId = logisticsOrderService.getWorkflowStepId(logisticsOrderId,statusObsoleteId);
                if (newStepId == null) {
                  StatusEntity enStatus = entityManager.find(StatusEntity.class, statusCompletedId);
                  String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", enStatus.getName());
                  throw new ApplicationException(msg);
                }
                workflowService.changeStep(LogisticsOrderEntity.class, logisticsOrderId, newStepId, null /*usr*/, null /*rfid*/, false /*isSilent*/, locale);
              }
            }
          }
        }
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

    EntityManager em = entityManager;
    ChangeJobLeverageStatusActionCfg cfg = (ChangeJobLeverageStatusActionCfg) action;

    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null) {
      return;
    }
    List<JobStepEntity> lineSteps = document.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    if (lineSteps.isEmpty()) {
      return;
    }

    if (ScmoTools.isEmptyId(cfg.statusTransition_id)) {
      throw new ApplicationException(String.format("В настройках действия %s не задан переход статуса для строк документа исполнения.", NAME));
    }

    StatusTransitionEntity statusTransition = em.find(StatusTransitionEntity.class, cfg.statusTransition_id);
    Long fromStatusId = statusTransition.getStatusFrom() != null
      ? statusTransition.getStatusFrom().getId() : stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (fromStatusId != null) {
      for (JobStepEntity jsE : lineSteps) {
        JobStepLog js = StormEntity.findByID(JobStepLog.class, jsE.getId());
        js.status_id = fromStatusId;
        StormResult res = js.save(usr, isSilent, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    // Закрывать логистические заявки
    if (cfg.complete_logisticsorder) {
      // Откат изменяет статус Заявки только, если Заявка в статусе Выполнен.
      // Статус Заявки Выполнен определяется наличием статуса Выполнен во всех плечах.
      List<Long> listLogisticsOrderIds = logisticsOrderService.getListLogisticsOrderIdsByLeverageDocumentId(objectId);
      if (!listLogisticsOrderIds.isEmpty()) {
        for (Long logisticsOrderId : listLogisticsOrderIds) {
          LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, logisticsOrderId);
          boolean notComplete = false; //флаг, что есть незакрытые плечи
          if (lo != null && lo.getJcLogViews() != null) {
            Set<Long> leverageIds = document.getLeverages().parallelStream().map(EntityBase::getId).collect(Collectors.toSet());
            notComplete = lo.getJcLogViews().stream()
              .filter(v -> !leverageIds.contains(v.getId())) //плечи из ДИ не учитываем, т.к. их статус уже изменен
              .anyMatch(v
              -> v.getFirstJobstep() == null
              || v.getFirstJobstep().getStatus() == null
              || !v.getFirstJobstep().getStatus().getIsCompleted());
          }
          if (!notComplete) {
            Locale locale = HttpRequestHelper.getCurrentLocale();
            Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();
            Long newStepId = logisticsOrderService.getWorkflowStepId(logisticsOrderId, statusProcessingId);
            if (newStepId == null) {
              StatusEntity enStatus = entityManager.find(StatusEntity.class, statusProcessingId);
              String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", enStatus.getName());
              throw new ApplicationException(msg);
            }
            workflowService.changeStep(LogisticsOrderEntity.class, logisticsOrderId, newStepId, null /*usr*/, null /*rfid*/, false /*isSilent*/, locale);
          }
        }
      }
    }
  }

}
