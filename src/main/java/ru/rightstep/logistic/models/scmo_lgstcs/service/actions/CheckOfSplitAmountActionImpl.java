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
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service(CheckOfSplitAmountActionImpl.NAME)
public class CheckOfSplitAmountActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  public static final String NAME = "CheckOfSplitAmountActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка разделения стоимости груза", "Check of split amount");
    LangRU.put(NAME + ".description", "Проверка разделения стоимости груза", "Check of split amount");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckOfSplitAmountActionImpl.class.getSimpleName());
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
    List<Long> loIds = entityManager
      .createQuery("select e.id from LogisticsOrderEntity e where e.parentPrimaryDemand.id = :pdId", Long.class)
      .setParameter("pdId", objectId)
      .getResultList();
    if (loIds.isEmpty()) {
      return;
    }
    loIds.add(objectId);
    List<LogisticsOrderInvoice> invoices = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
      new Search().in("logisticsorder_id", loIds));
    BigDecimal parentAmount = invoices.stream()
      .filter(i -> objectId.equals(i.logisticsorder_id))
      .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal childAmount = invoices.stream()
      .filter(i -> !objectId.equals(i.logisticsorder_id))
      .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    if (!parentAmount.equals(childAmount)) {
      throw new ApplicationException("Переход не выполнен, так как неправильно разделена стоимость груза между дочерними заявками.");
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
