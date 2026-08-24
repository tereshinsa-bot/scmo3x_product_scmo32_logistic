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

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;

@Service(CheckNextLeverageActionImpl.NAME)
public class CheckNextLeverageActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckNextLeverageActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка статуса последующего плеча", "Check next leverage status");
    LangRU.put(NAME + ".description", "Проверка статуса последующего плеча при откате документа исполнения", "Check next leverage status when revert document");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckNextLeverageActionImpl.class.getSimpleName());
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
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    boolean cantRevert = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "join e.parentJobComponent pjc " +
        "join pjc.jobSteps jss " +
        "join jss.status s " +
        "join LeverageDocumentLineEntity line on line.jobComponentLogistic = e.jobComponentLogistic " +
        "where line.document.id = :docId " +
        "  and e.jobComponentLogistic.extensionType = :type " +
        "  and true in (s.isProcessing, s.isCompleted, s.isClosed)", TransportationLogViewEntity.class)
      .setParameter("docId", objectId)
      .setParameter("type", LEVERAGE)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    if (cantRevert) {
      throw new ApplicationException("Переход не выполнен, так как последующее плечо в статусе Выполняется или больше.");
    }
  }

}
