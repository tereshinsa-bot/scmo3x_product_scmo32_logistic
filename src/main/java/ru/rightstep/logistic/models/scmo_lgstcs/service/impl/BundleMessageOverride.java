package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class BundleMessageOverride extends AbstractLogisticsMessageOverride {

  @Override
  public boolean isSuitableFor(Class<? extends StormEntity> c) {
    return Bundle.class.isAssignableFrom(c);
  }

  /** Список id всех участников логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderMembers(StormEntity se) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderMembersByBundle(se.getId());
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

  /** Список id всех исполнителей логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderExecutors(StormEntity se) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderExecutorsByBundle(se.getId());
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

  /** Список id всех заказчиков логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderCustomer(StormEntity se) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderCustomersByBundle(se.getId());
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

  /** Список id всех плановиков логистических заявок, привязанных к документам исполнения Пакета */
  @Override
  protected List<Long> getOrderPlanner(StormEntity se) {
    Set<Long> res = new HashSet<>();

    if (se instanceof Bundle) {
      List<Long> listIds = logisticsOrderService.getOrderPlannersByBundle(se.getId());
      if (listIds != null && !listIds.isEmpty()) {
        res.addAll(listIds);
      }
    }

    return new ArrayList<>(res);
  }

}
