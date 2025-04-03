package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class BundleMessageOverride extends AbstractLogisticsMessageOverride {

  @Autowired
  protected BundleService bundleService;


  @Override
  public boolean isSuitableFor(Class<? extends StormEntity> c) {
    return Bundle.class.isAssignableFrom(c);
  }


  /** Список id всех участников логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderMembers(StormEntity se, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderMembersByBundle(se.getId(), logisticsOrderIds);
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

  /** Список id всех исполнителей логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderExecutors(StormEntity se, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderExecutorsByBundle(se.getId(), logisticsOrderIds);
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

  /** Список id всех заказчиков логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderCustomer(StormEntity se, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderCustomersByBundle(se.getId(), logisticsOrderIds);
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

  /** Список id всех плановиков логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderPlanner(StormEntity se, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderPlannersByBundle(se.getId(), logisticsOrderIds);
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

}
