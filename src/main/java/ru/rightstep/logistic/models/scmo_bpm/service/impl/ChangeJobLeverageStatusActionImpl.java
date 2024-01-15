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
import ru.rightstep.logistic.models.scmo_jm.ChangeJobLeverageStatusActionCfg;
import ru.rightstep.logistic.models.scmo_jm.JobStepLog;
import ru.rightstep.logistic.models.scmo_jm.StatusAllowedJobStepLog;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusTransitionEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_jm.JobStep;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service(ChangeJobLeverageStatusActionImpl.NAME)
public class ChangeJobLeverageStatusActionImpl extends ServiceCommon implements IWorkflowAction<ChangeJobLeverageStatusActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "ChangeJobLeverageStatusActionImpl";

  @Autowired
  private StatusTransitionService stService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Сменить статус плеч", "Change logistic leverages status");
    LangRU.put(NAME + ".description", "Сменить статус плеч", "Change logistic leverages status");
  }

  @Override
  public Long getActionClassId() {
    return new Integer(ChangeJobLeverageStatusActionImpl.class.getSimpleName().hashCode()).longValue();
  }

  @Override
  public Class<ChangeJobLeverageStatusActionCfg> getActionClass() {
    return ChangeJobLeverageStatusActionCfg.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return TransportationDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

    EntityManager em = entityManager;
    ChangeJobLeverageStatusActionCfg cfg = (ChangeJobLeverageStatusActionCfg) action;

    List<JobStepEntity> lineSteps = em
      .createQuery("select e.firstJobstep from TransportationLogViewEntity e " +
        "where e.document.id = :docId", JobStepEntity.class)
      .setParameter("docId", objectId)
      .getResultList();
    if (lineSteps.isEmpty()) {
      return;
    }

    if (ScmoTools.isEmptyId(cfg.statusTransition_id)) {
      throw new ApplicationException(String.format("В настройках действия %s не задан переход статуса для строк документа исполнения.", NAME));
    }

    StatusTransitionEntity statusTransition = em.find(StatusTransitionEntity.class, cfg.statusTransition_id);
    Set<JobComponentEntity> wrongStatusLines = lineSteps.stream()
      .filter(s -> !Objects.equals(s.getStatus(), statusTransition.getStatusFrom()))
      .map(s -> s.getJobcomponent()).filter(Objects::nonNull)
      .collect(Collectors.toSet());
    if (!wrongStatusLines.isEmpty()) {
      String wrongStatusLinesSS = wrongStatusLines.stream().map(jc -> jc.getStormSingleString()).collect(Collectors.joining(StormEntity.STR_COMMA_SPACE));
      throw new ApplicationException(String.format("Плечи %s имеют неправильный статус для перехода.", wrongStatusLinesSS));
    }

    for (JobStepEntity jsE : lineSteps) {
      JobStepLog js = StormEntity.findByID(JobStepLog.class, jsE.getId());
      js.status_id = statusTransition.getStatusTo().getId();
      StormResult res = js.save(usr, isSilent, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

    EntityManager em = entityManager;
    ChangeJobLeverageStatusActionCfg cfg = (ChangeJobLeverageStatusActionCfg) action;

    List<JobStepEntity> lineSteps = em
      .createQuery("select e.firstJobstep from TransportationLogViewEntity e " +
        "where e.document.id = :docId", JobStepEntity.class)
      .setParameter("docId", objectId)
      .getResultList();
    if (lineSteps.isEmpty()) {
      return;
    }

    if (ScmoTools.isEmptyId(cfg.statusTransition_id)) {
      throw new ApplicationException(String.format("В настройках действия %s не задан переход статуса для строк документа исполнения.", NAME));
    }

    StatusTransitionEntity statusTransition = em.find(StatusTransitionEntity.class, cfg.statusTransition_id);
    Long fromStatusId = statusTransition.getStatusFrom() != null
      ? statusTransition.getStatusFrom().getId() : stService.getInitStatusId(StatusAllowedJobStepLog.class, usr);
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
  }

}
