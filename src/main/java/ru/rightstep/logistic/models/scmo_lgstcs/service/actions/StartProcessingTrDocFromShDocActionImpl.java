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
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ShipmentDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Locale;

@Service(StartProcessingTrDocFromShDocActionImpl.NAME)
public class StartProcessingTrDocFromShDocActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "StartProcessingTrDocFromShDocActionImpl";

  @Autowired
  protected ApplicationContext appContext;

  @Autowired
  private IWorkflowService workflowService;

  @Autowired
  private ServiceLeverageDocument serviceLeverageDocument;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Перевод ДИ транспортировки в статус \"Выполняется\"", "Change transportation document status to \"Is processing\"");
    LangRU.put(NAME + ".description", "Перевод ДИ транспортировки в статус \"Выполняется\"", "Change transportation document status to \"Is processing\"");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(StartProcessingTrDocFromShDocActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return ShipmentDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null || document.getParentDocument() == null) {
      return;
    }

    document.getParentDocument().setDateActualStart(document.getDateActualEnd());

    Long parentId = document.getParentDocument().getId();
    Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING);
    Long toStepId = serviceLeverageDocument.getWorkflowStepId(parentId, statusProcessingId);
    if (toStepId == null) {
      return;
    }
    Locale locale = HttpRequestHelper.getCurrentLocale();
    appContext.publishEvent(new TransactionAfterCommitEvent(()->
      workflowService.changeStep(TransportationDocumentEntity.class, parentId, toStepId, null, null, false, locale)));
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
