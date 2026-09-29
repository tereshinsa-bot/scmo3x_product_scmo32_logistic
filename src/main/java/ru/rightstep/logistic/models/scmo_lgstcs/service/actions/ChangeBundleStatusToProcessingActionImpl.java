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
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Objects;

/** Действие "Сменить статус пакета на Выполняется" */
@Service(ChangeBundleStatusToProcessingActionImpl.NAME)
public class ChangeBundleStatusToProcessingActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ChangeBundleStatusToProcessingActionImpl";


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Сменить статус пакета на Выполняется", "Change bundle status to Processing");
    LangRU.put(NAME + ".description", "Сменить статус пакета на Выполняется", "Change bundle status to Processing");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(ChangeBundleStatusToProcessingActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return TransportationDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, objectId);
    if (document == null || document.getBundle() == null) {
      return;
    }

    Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();

    Bundle bundle = StormEntity.findByID(Bundle.class, document.getBundle().getId());
    if (bundle == null || Objects.equals(bundle.status_id, statusProcessingId)) {
      return;
    }
    bundle.status_id = statusProcessingId;
    bundle.updateDocuments = false;
    StormResult res = bundle.save(usr, isSilent, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, objectId);
    if (document == null || document.getBundle() == null) {
      return;
    }

    Long initStatusId = StormCache.findIDByStr(Status.class, Status.NEW); //statusService.getProcessingStatusId();

    Bundle bundle = StormEntity.findByID(Bundle.class, document.getBundle().getId());
    if (bundle == null || Objects.equals(bundle.status_id, initStatusId)) {
      return;
    }
    boolean docsApproved = document.getBundle().getDocuments().stream()
      .filter(doc -> !objectId.equals(doc.getId()))
      .allMatch(doc -> doc.getStatus() != null && doc.getStatus().getIsApproved());
    if (docsApproved) {
      bundle.status_id = initStatusId;
      bundle.updateDocuments = false;
      StormResult res = bundle.save(usr, isSilent, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }
  }

}
