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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Objects;
import java.util.Set;

import static java.lang.Boolean.TRUE;

@Service(RevertCheckOrderLeverageStatusActionImpl.NAME)
public class RevertCheckOrderLeverageStatusActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "RevertCheckOrderLeverageStatusActionImpl";

  @Autowired
  private LogisticsOrderService logisticsOrderService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка статуса плеч при откате логистической заявки", "Check the logistics order leverages status when revert");
    LangRU.put(NAME + ".description", "Проверка статуса плеч при откате логистической заявки", "Check the logistics order leverages status when revert");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(RevertCheckOrderLeverageStatusActionImpl.class.getSimpleName());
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
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, objectId);
    if (logisticsOrder == null || logisticsOrder.getJcLogViews() == null) {
      return;
    }
    logisticsOrder.getJcLogViews().stream()
      .filter(v
        -> v.getItemLogistic() != null && v.getItemLogistic().getServiceType() != null
        && ServiceType.LEVERAGE_TYPE.STORING.equals(v.getItemLogistic().getServiceType().getLeverageType()))
      .filter(v
        -> v.getFirstJobstep() != null && v.getFirstJobstep().getStatus() != null
        && !TRUE.equals(v.getFirstJobstep().getStatus().getIsCompleted())
        && !TRUE.equals(v.getFirstJobstep().getStatus().getIsClosed()))
      .map(JobComponentLogisticViewEntity::getJobComponentLogistic)
      .map(JobComponentLogisticEntity::getDocuments).filter(Objects::nonNull).flatMap(Set::stream)
      .filter(doc
        -> doc.getStatus() != null
        && (TRUE.equals(doc.getStatus().getIsCompleted()) || TRUE.equals(doc.getStatus().getIsClosed())))
      .findAny().ifPresent(o -> {
        throw new ApplicationException(
          "Откат логистической заявки на шаг Выбор маршрута невозможен из-за незакрытых Документов исполнения хранения. " +
          "Отмените ДИ хранения через откат шагов Документов исполнения транспортировки.");
      });
  }

}
