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
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusService;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Objects;
import java.util.Set;

/** Действие "Перевод Пакета в статус Аннулирован" */
@Service(ObsoleteBundleActionImpl.NAME)
public class ObsoleteBundleActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ObsoleteBundleActionImpl";

  @Autowired
  private StatusService statusService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Перевести Пакет в статус Аннулирован", "Set Bundle status to Obsolete");
    LangRU.put(NAME + ".description", "Перевести Пакет в статус Аннулирован", "Set Bundle status to Obsolete");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(ObsoleteBundleActionImpl.class.getSimpleName());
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
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null || document.getBundle() == null) {
      return;
    }
    BundleEntity bundleEn = document.getBundle();
    Set<LeverageDocumentEntity> documents = bundleEn.getDocuments();
    if (documents != null && documents.size() > 1) {
      boolean cantObsolete = documents.stream()
        .anyMatch(doc -> !objectId.equals(doc.getId()) && doc.getStatus() != null && !doc.getStatus().getIsObsolete());
      if (cantObsolete) {
        return;
      }
    }
    Bundle bundle = StormEntity.findByID(Bundle.class, bundleEn.getId());
    if (bundle != null) {
      Long obsoleteStatusId = statusService.getObsoleteStatusId();
      if (Objects.equals(bundle.status_id, obsoleteStatusId)) {
        return;
      }
      bundle.status_id = obsoleteStatusId;
      bundle.updateDocuments = false;
      StormResult res = bundle.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
