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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Objects;

@Service(CheckNextLeverageStatusOnRevertActionImpl.NAME)
public class CheckNextLeverageStatusOnRevertActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckNextLeverageStatusOnRevertActionImpl";


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка статуса следующего плеча при откате документа исполнения", "Check next leverage status on document revert");
    LangRU.put(NAME + ".description", "Проверка статуса следующего плеча при откате документа исполнения", "Check next leverage status on document revert");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckNextLeverageStatusOnRevertActionImpl.class.getSimpleName());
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
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null ||
      document.getStatus() == null || !document.getStatus().getIsCompleted() ||
      document.getLeverages() == null || document.getLeverages().isEmpty()) {
      return;
    }
    document.getLeverages().stream()
      .map(JobComponentLogisticEntity::getNextJobComponentLogistic).filter(Objects::nonNull)
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .map(JobStepEntity::getStatus)
      .filter(s -> s != null && s.getIsCompleted())
      .findAny().ifPresent(s -> {
        throw new ApplicationException("Для отката плеча с последнего шага необходимо сначала откатить с последнего шага следующее в маршруте плечо.");
      });
  }

}
