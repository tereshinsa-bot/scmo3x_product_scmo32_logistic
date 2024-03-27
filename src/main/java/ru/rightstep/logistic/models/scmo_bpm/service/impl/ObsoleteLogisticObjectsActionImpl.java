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
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentPackage;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;

@Service(ObsoleteLogisticObjectsActionImpl.NAME)
public class ObsoleteLogisticObjectsActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ObsoleteLogisticObjectsActionImpl";

  @Autowired
  private IWorkflowService workflowService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Перевод логистических объектов в статус Аннулирован", "Setting the Obsolete status for logistic objects");
    LangRU.put(NAME + ".description", "Перевод логистических объектов в статус Аннулирован", "Setting the Obsolete status for logistic objects");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(ObsoleteLogisticObjectsActionImpl.class.getSimpleName().hashCode()).longValue();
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
    Locale locale = HttpRequestHelper.getCurrentLocale();
    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "where e.logisticsorder.id = :loId " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("loId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    boolean disallow = leverages.stream()
      .filter(l -> l.getItemLogistic() != null && l.getItemLogistic().getServiceType() != null &&
        ServiceType.LEVERAGE_TYPE.TRANSPORT.equals(l.getItemLogistic().getServiceType().getLeverageType()))
      .filter(l -> l.getFirstJobstep() != null && l.getFirstJobstep().getStatus() != null)
      .anyMatch(l -> l.getFirstJobstep().getStatus().getIsProcessing() || l.getFirstJobstep().getStatus().getIsCompleted());
    if (disallow) {
      throw new ApplicationException("Перевод на аннулирование невозможен, есть плечи в статусе Выполняется или Выполнен");
    }
    Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE); //statusService.getObsoleteStatusId();
    StatusEntity statusObsolete = entityManager.find(StatusEntity.class, statusObsoleteId);
    List<TransportationLogViewEntity> obsoleteLeverages = new ArrayList<>();
    for (TransportationLogViewEntity leverage : leverages) {
      if (leverage.getFirstJobstep() == null && leverage.getFirstJobstep().getStatus() == null ||
        leverage.getFirstJobstep().getStatus().getIsProcessing() || leverage.getFirstJobstep().getStatus().getIsCompleted()) {
        continue;
      }
      leverage.getFirstJobstep().setStatus(statusObsolete);
      obsoleteLeverages.add(leverage);
    }
    Set<LeverageDocumentEntity> docs = obsoleteLeverages.stream()
      .map(TransportationLogViewEntity::getDocument).filter(Objects::nonNull).collect(Collectors.toSet());
    for (LeverageDocumentEntity doc : docs) {
      if (doc.getLines() == null) {
        continue;
      }
      boolean obsoleteDoc = doc.getLines().stream()
        .filter(l -> l.getFirstJobstep() != null && l.getFirstJobstep().getStatus() != null)
        .allMatch(l -> l.getFirstJobstep().getStatus().getIsObsolete());
      if (obsoleteDoc) {
        Long toStepId = getWorkflowStepId(doc, statusObsolete);
        if (toStepId == null) {
          String msg = String.format("Не удалось определить шаг документа исполнения с изменением статуса на \"%s\".", statusObsolete.getName());
          throw new ApplicationException(msg);
        }
        appContext.publishEvent(new TransactionAfterCommitEvent(() ->
          workflowService.changeStep(LeverageDocumentEntity.class, doc.getId(), toStepId, null, null, false, locale)
        ));
      } else {
        for (TransportationLogViewEntity leverage : doc.getLines()) {
          if (leverage.getFirstJobstep() != null && leverage.getFirstJobstep().getStatus() != null &&
            leverage.getFirstJobstep().getStatus().getIsObsolete()) {
            JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
            if (jcl != null) {
              jcl.setDocument(null);
              if (leverage.getFirstJobstep() != null) {
                leverage.getFirstJobstep().setDatePromisedEnd(null);
              }
              // Почистить тарные места в документе
              Search search = new Search()
                .eqUnquoted("document_id", doc.getId())
                .eqUnquoted("logisticsorder_id", leverage.getLogisticsorder().getId());
              List<LeverageDocumentPackage> listDocPck = StormEntity.asList(LeverageDocumentPackage.class, usr, null, search);
              for (LeverageDocumentPackage docPck : listDocPck) {
                StormResult res = docPck.delete(usr, true, false, null);
                if (!res.wasSuccessful()) {
                  throw new ApplicationException(res.getLastMessage());
                }
              }
            }
          }
        }
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

  private Long getWorkflowStepId(LeverageDocumentEntity doc, StatusEntity toStatus) {
    Long ret = null;
    WorkflowStepEntity workflowStep = doc.getWorkflowStep();
    if (workflowStep == null) {
      return ret;
    }
    AbstractWorkflowEntity workflow = workflowStep.getWorkflow();
    if (workflow == null) {
      return ret;
    }
    List<WorkflowStepEntity> wfSteps = workflow.getSteps();
    if (wfSteps == null || wfSteps.isEmpty()) {
      return ret;
    }
    WorkflowStepEntity toWorkflowStep = wfSteps.stream()
      .filter((e) -> e.getChangeStatusTo() != null && Objects.equals(e.getChangeStatusTo().getId(), toStatus.getId()))
      .findAny().orElse(null);
    if (toWorkflowStep == null) {
      String msg = String.format("Шаг с переходом на статус \"%s\" не найден в рабочем процессе \"%s\".", toStatus.getName(), workflow.getName());
      throw new ApplicationException(msg);
    }
    ret = toWorkflowStep.getId();
    return ret;
  }

}
