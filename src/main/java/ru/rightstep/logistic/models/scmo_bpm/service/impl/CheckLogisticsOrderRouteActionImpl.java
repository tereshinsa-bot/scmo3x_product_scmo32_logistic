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
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.CheckLogisticsOrderRouteActionCfg;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;

import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Objects;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity.Codes.INTERNATIONAL_TRANSPORTATION;

@Service(CheckLogisticsOrderRouteActionImpl.NAME)
public class CheckLogisticsOrderRouteActionImpl extends ServiceCommon implements IWorkflowAction<CheckLogisticsOrderRouteActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckLogisticsOrderRouteActionImpl";

  @Autowired
  private LogisticsOrderService loService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка маршрута логистической заявки", "Check logistics order route");
    LangRU.put(NAME + ".description", "Проверка маршрута логистической заявки", "Check logistics order route");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckLogisticsOrderRouteActionImpl.class.getSimpleName());
  }

  @Override
  public Class<CheckLogisticsOrderRouteActionCfg> getActionClass() {
    return CheckLogisticsOrderRouteActionCfg.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

    EntityManager em = entityManager;
    CheckLogisticsOrderRouteActionCfg cfg = (CheckLogisticsOrderRouteActionCfg) action;

    LogisticsOrderEntity lo = em.find(LogisticsOrderEntity.class, objectId);
    if (lo == null) {
      return;
    }

    if (cfg.checkRouterevision) {
      if (lo.getRouterevision() == null) {
        throw new ApplicationException("Не заполнен маршрут. Выберите эталонный маршрут или сохраните выбранный набор плеч как эталонный маршрут.");
      }
    }

    if (cfg.checkLeverages) {
      boolean hasJobLeverages = em
        .createQuery("select e.id from JobComponentLogisticEntity e " +
          "where e.jobcomponent.primarydemand.id = :pdId " +
          "  and e.extensionType = :type", Long.class)
        .setParameter("pdId", objectId)
        .setParameter("type", LEVERAGE)
        .getResultStream().findAny().isPresent();
      if (!hasJobLeverages) {
        throw new ApplicationException("В заявке отсутствуют плечи.");
      }

      StormResult res = loService.validateRoute(objectId, usr);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }

      boolean hasTIR = entityManager
        .createQuery("select e.id from TransportationLogViewEntity e " +
          "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
          "  and e.jobComponentLogistic.extensionType = :type " +
          "  and e.itemLogistic.serviceType.code = :serviceType", Long.class)
        .setParameter("pdId", objectId)
        .setParameter("type", LEVERAGE)
        .setParameter("serviceType", INTERNATIONAL_TRANSPORTATION)
        .getResultStream().findAny().isPresent();
      if (TRUE.equals(lo.getShipmentRF())) {
        if (hasTIR) {
          throw new ApplicationException("Переход не выполнен, так как присутствует плечо маршрута с Типом услуги = \"Транспортировка м/н\".");
        }
      } else if (!hasTIR) {
        throw new ApplicationException("Переход не выполнен, так как отсутствует плечо маршрута с Типом услуги = \"Транспортировка м/н\".");
      }

      List<TransportationLogViewEntity> stLeverages = entityManager
        .createQuery("select e from TransportationLogViewEntity e " +
          "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
          "  and e.jobComponentLogistic.extensionType = :type " +
          "  and e.itemLogistic.serviceType.leverageType = :leverageType", TransportationLogViewEntity.class)
        .setParameter("pdId", objectId)
        .setParameter("type", LEVERAGE)
        .setParameter("leverageType", ServiceType.LEVERAGE_TYPE.STORING)
        .getResultList();
      if (TRUE.equals(lo.getStoring()) && stLeverages.isEmpty()) {
        throw new ApplicationException("Переход не выполнен, так как отсутствует плечо маршрута с Типом услуги = \"Хранение\".");
      }
      boolean emptyStockNode = stLeverages.stream()
        .map(TransportationLogViewEntity::getJobComponentLogistic).filter(Objects::nonNull)
        .anyMatch(jcl -> jcl.getStockNode() == null);
      if (emptyStockNode) {
        throw new ApplicationException("Переход не выполнен, так как не заполнен Склад плеча с Типом услуги = \"Хранение\".");
      }

      loService.planningLogisticsOrder(objectId, usr);
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
