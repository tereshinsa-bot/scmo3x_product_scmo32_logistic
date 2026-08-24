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
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentPackage;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.scmo.storm.base.StormEntity.EMPTY_ID;

@Service(ObsoleteLogisticObjectsActionImpl.NAME)
public class ObsoleteLogisticObjectsActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ObsoleteLogisticObjectsActionImpl";

  @Autowired
  private StatusTransitionService stService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Перевод логистических объектов в статус Аннулирован", "Setting the Obsolete status for logistic objects");
    LangRU.put(NAME + ".description", "Перевод логистических объектов в статус Аннулирован", "Setting the Obsolete status for logistic objects");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(ObsoleteLogisticObjectsActionImpl.class.getSimpleName());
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
    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "where e.logisticsorder.id = :loId " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("loId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    boolean disallow = leverages.parallelStream()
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
    Set<LeverageDocumentEntity> docs = obsoleteLeverages.parallelStream()
      .map(TransportationLogViewEntity::getDocuments).flatMap(Set::stream).collect(Collectors.toSet());
    for (LeverageDocumentEntity doc : docs) {
      if (doc.getLines() == null) {
        continue;
      }
      boolean obsoleteDoc = doc.getLeverages().stream()
        .filter(l -> l.getFirstJobstep() != null && l.getFirstJobstep().getStatus() != null)
        .allMatch(l -> l.getFirstJobstep().getStatus().getIsObsolete());
      StormResult res;
      if (obsoleteDoc) {
        LeverageDocument document = StormEntity.findByID(LeverageDocument.class, doc.getId());
        if (document != null) {
          res = document.delete(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      } else {
        for (LeverageDocumentLineEntity line : doc.getLines()) {
          JobStepEntity js = line.getFirstJobstep();
          if (js != null && js.getStatus() != null && js.getStatus().getIsObsolete()) {
            js.setDatePromisedEnd(null); //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
            js.setDateActualStart(null); //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
            js.setDateActualEnd(null); //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
          }
          // Почистить тарные места в документе
          Search search = new Search()
            .eqUnquoted("document_id", doc.getId())
            .eqUnquoted("logisticsorder_id", line.getLogisticsOrder() != null ? line.getLogisticsOrder().getId() : EMPTY_ID);
          List<LeverageDocumentPackage> listDocPck = StormEntity.asList(LeverageDocumentPackage.class, usr, null, search);
          for (LeverageDocumentPackage docPck : listDocPck) {
            res = docPck.delete(usr, true, false, null);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res.getLastMessage());
            }
          }
          entityManager.remove(line);
        }
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    List<TransportationLogViewEntity> leverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "where e.logisticsorder.id = :loId " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("loId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    if (leverages.isEmpty()) {
      return;
    }
    StatusEntity toStatus = null;
    Long toStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (toStatusId != null) {
      toStatus = entityManager.getReference(StatusEntity.class, toStatusId);
    }
    if (toStatus == null) {
      return;
    }
    for (TransportationLogViewEntity leverage : leverages) {
      if (leverage.getFirstJobstep() == null && leverage.getFirstJobstep().getStatus() == null ||
        !leverage.getFirstJobstep().getStatus().getIsObsolete()) {
        continue;
      }
      leverage.getFirstJobstep().setStatus(toStatus);
    }
  }

}
