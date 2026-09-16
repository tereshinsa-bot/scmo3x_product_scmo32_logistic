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
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.models.scmo_jm.  ChangeOrderLeverageStatusActionCfg;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentPackage;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusTransitionEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;

@Service(ChangeOrderLeverageStatusActionImpl.NAME)
public class ChangeOrderLeverageStatusActionImpl extends ServiceCommon implements IWorkflowAction<ChangeOrderLeverageStatusActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "ChangeOrderLeverageStatusActionImpl";

  @Autowired
  private StatusTransitionService stService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Сменить статус плеч логистической заявки", "Change order leverages status");
    LangRU.put(NAME + ".description", "Сменить статус плеч логистической заявки", "Change order leverages status");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(ChangeOrderLeverageStatusActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ChangeOrderLeverageStatusActionCfg> getActionClass() {
    return ChangeOrderLeverageStatusActionCfg.class;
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

    ChangeOrderLeverageStatusActionCfg cfg = (ChangeOrderLeverageStatusActionCfg) action;

    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "left join e.firstJobstep.status s " +
        "where e.bomLevel > 1 and e.logisticsorder.id = :id " +
        "  and (s is null or (s.isProcessing = false and s.isCompleted = false and s.isStopped = false)) " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("id", objectId)
      .setParameter("type", LEVERAGE)
      .setParameter("id", objectId)
      .getResultList();
    if (leverages.isEmpty()) {
      return;
    }

    if (ScmoTools.isEmptyId(cfg.statusTransition_id)) {
      throw new ApplicationException(String.format("В настройках действия %s не задан переход статуса для строк документа исполнения.", NAME));
    }

    StatusTransitionEntity statusTransition = entityManager.find(StatusTransitionEntity.class, cfg.statusTransition_id);
    Set<TransportationLogViewEntity> wrongStatusLines = leverages.stream()
      .filter(l -> l.getFirstJobstep() == null || !Objects.equals(l.getFirstJobstep().getStatus(), statusTransition.getStatusFrom()))
      .collect(Collectors.toSet());
    if (!wrongStatusLines.isEmpty()) {
      String wrongStatusLinesSS = wrongStatusLines.stream().map(EntityBase::getStormSingleString).collect(Collectors.joining(StormEntity.STR_COMMA_SPACE));
      throw new ApplicationException(String.format("Плечи %s имеют неправильный статус для перехода.", wrongStatusLinesSS));
    }

    for (TransportationLogViewEntity leverage : leverages) {
      if (leverage.getFirstJobstep() != null) {
        leverage.getFirstJobstep().setStatus(statusTransition.getStatusTo());
      }
      if (cfg.changeDateApprovalStart) {
        JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
        if (jcl != null) {
          jcl.setDateApprovalStart(LocalDateTime.now());
        }
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }

    StormResult res;
    ChangeOrderLeverageStatusActionCfg cfg = (ChangeOrderLeverageStatusActionCfg) action;

    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "left join e.firstJobstep.status s " +
        "where e.bomLevel > 1 and e.logisticsorder.id = :id " +
        "  and (s is null or s.code = :stCode or (s.isProcessing = false and s.isCompleted = false and s.isStopped = false)) " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("id", objectId)
      .setParameter("type", LEVERAGE)
      .setParameter("stCode", StatusEntity.Codes.REJECTED)
      .getResultList();
    if (leverages.isEmpty()) {
      return;
    }

    if (ScmoTools.isEmptyId(cfg.statusTransition_id)) {
      throw new ApplicationException(String.format("В настройках действия %s не задан переход статуса для строк документа исполнения.", NAME));
    }

    StatusTransitionEntity statusTransition = entityManager.find(StatusTransitionEntity.class, cfg.statusTransition_id);
    StatusEntity fromStatus = statusTransition.getStatusFrom();
    if (fromStatus == null) {
      Long fromStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
      if (fromStatusId != null) {
        fromStatus = entityManager.find(StatusEntity.class, fromStatusId);
      }
    }
    for (TransportationLogViewEntity leverage : leverages) {
      if (leverage.getFirstJobstep() != null && fromStatus != null) {
        leverage.getFirstJobstep().setStatus(fromStatus);
      }
      if (cfg.changeDateApprovalStart) {
        JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
        if (jcl != null) {
          jcl.setDateApprovalStart(null);
        }
      }
      if (cfg.removeDocLinesOnRevert && leverage.getDocumentLines() != null && !leverage.getDocumentLines().isEmpty()) {
        ArrayList<Long> docIds = new ArrayList<>();
        for (LeverageDocumentLineEntity line : leverage.getDocumentLines()) {
          if (line.getDocument().getStatus() != null && line.getDocument().getStatus().getIsApproved()) {
            docIds.add(line.getDocument().getId());
            JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
            if (jcl != null) {
              if (leverage.getFirstJobstep() != null) {
                leverage.getFirstJobstep().setDatePromisedEnd(null); //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
                leverage.getFirstJobstep().setDateActualStart(null); //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
                leverage.getFirstJobstep().setDateActualEnd(null); //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
              }
              // Почистить тарные места в документе
              Search search = new Search()
                .eqUnquoted("document_id", line.getDocument().getId())
                .eqUnquoted("logisticsorder_id", leverage.getLogisticsorder().getId());
              List<LeverageDocumentPackage> listDocPck = StormEntity.asList(LeverageDocumentPackage.class, usr, null, search);
              if (!listDocPck.isEmpty()) {
                for (LeverageDocumentPackage docPck : listDocPck) {
                  res = docPck.delete(usr, true, false, null);
                  if (!res.wasSuccessful()) {
                    throw new ApplicationException(res.getLastMessage());
                  }
                }
              }
            }
            entityManager.remove(line);
          }
        }
        for (Long docId : docIds) {
          boolean docHasLines = entityManager
            .createQuery("select e.id from LeverageDocumentLineEntity e where e.document.id = :id", Long.class)
            .setParameter("id", docId)
            .getResultStream().findAny().isPresent();
          if (!docHasLines) {
            LeverageDocument doc = StormEntity.findByID(LeverageDocument.class, docId);
            assert doc != null;
            res = doc.delete(usr, true, false, null);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res.getLastMessage());
            }
          }
        }
      }
    }
  }

}
