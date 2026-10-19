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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.StoringDocumentEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Locale;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.TRANSPORT;

/** Действие "Сменить статус плеч" */
@Service(CompleteStoringJobLeverageActionImpl.NAME)
public class CompleteStoringJobLeverageActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CompleteStoringJobLeverageActionImpl";

  @Autowired
  private IWorkflowService workflowService;

  @Autowired
  private StatusTransitionService stService;

  @Autowired
  private LogisticsOrderService logisticsOrderService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Сменить статус плеч на Выполнен в разделенных заявках", "Change logistic leverages status to Completed in split logistics orders");
    LangRU.put(NAME + ".description", "Сменить статус плеч на Выполнен в разделенных заявках", "Change logistic leverages status to Completed in split logistics orders");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CompleteStoringJobLeverageActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return StoringDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    StoringDocumentEntity document = entityManager.find(StoringDocumentEntity.class, objectId);
    if (document == null || document.getLeverages().isEmpty()) {
      return;
    }

    Long statusCompletedId = stService.getCompletedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (statusCompletedId == null) {
      throw new ApplicationException(StatusTransition.ERR_STATUS_COMPLETED);
    }

    Locale locale = HttpRequestHelper.getCurrentLocale();
    Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();

    for (JobComponentLogisticEntity jcl : document.getLeverages()) {
      if (jcl.getStatus() != null && jcl.getStatus().getIsCompleted()) {
        continue;
      }
      JobComponentLogisticEntity nextJcl = jcl.getNextJobComponentLogistic();
      if (nextJcl != null && TRANSPORT.equals(nextJcl.getLeverageType())) {
        if (StatusEntity.Codes.STOPPED.equals(nextJcl.getStatus().getCode()) && //сравниваем по коду статуса, т.к. нужен именно этот статус, а у REJECTED те же флаги
          (nextJcl.getDocumentLines() == null || nextJcl.getDocumentLines().isEmpty())) {
          JobLeverage leverage = StormEntity.findByID(JobLeverage.class, jcl.getJobcomponent().getId());
          assert leverage != null;
          leverage.status_id = statusCompletedId;
          StormResult res = leverage.save(usr, isSilent, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
          Long newStepId = getWfStepId(leverage.logisticsorder_id, statusProcessingId, true);
          workflowService.changeStep(LogisticsOrderEntity.class, leverage.logisticsorder_id, newStepId, null, null, false, locale);
        }
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    StoringDocumentEntity document = entityManager.find(StoringDocumentEntity.class, objectId);
    if (document == null || document.getLeverages().isEmpty()) {
      return;
    }

    Long statusProcessingId = stService.getProcessingStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (statusProcessingId == null) {
      throw new ApplicationException(StatusTransition.ERR_STATUS_PROCESSING);
    }

    Locale locale = HttpRequestHelper.getCurrentLocale();
    Long loStatusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();

    for (JobComponentLogisticEntity jcl : document.getLeverages()) {
      if (jcl.getStatus() != null && jcl.getStatus().getIsCompleted()) {
        continue; 
      }
      JobComponentLogisticEntity nextJcl = jcl.getNextJobComponentLogistic();
      if (nextJcl != null && TRANSPORT.equals(nextJcl.getLeverageType())) {
        if (StatusEntity.Codes.STOPPED.equals(nextJcl.getStatus().getCode()) && //сравниваем по коду статуса, т.к. нужен именно этот статус, а у REJECTED те же флаги
          (nextJcl.getDocumentLines() == null || nextJcl.getDocumentLines().isEmpty())) {
          JobLeverage leverage = StormEntity.findByID(JobLeverage.class, jcl.getJobcomponent().getId());
          assert leverage != null;
          leverage.status_id = statusProcessingId;
          StormResult res = leverage.save(usr, isSilent, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
          Long newStepId = getRevertWfStepId(leverage.logisticsorder_id, loStatusProcessingId, false);
          workflowService.changeStep(LogisticsOrderEntity.class, leverage.logisticsorder_id, newStepId, null, null, false, locale);
        }
      }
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
