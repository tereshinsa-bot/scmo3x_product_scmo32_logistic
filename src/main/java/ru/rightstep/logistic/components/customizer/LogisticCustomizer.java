package ru.rightstep.logistic.components.customizer;

import org.springframework.stereotype.Component;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.customizer.BaseCustomizer;
import ru.rightstep.scmo.components.customizer.ICustomizer;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_mdm.Item;
import ru.rightstep.scmo.storm.base.StormEntity;

/** Реализация кастомизируемых функций для модуля Логистика */
@Component
@OverrideBean(ICustomizer.BEAN_NAME)
public class LogisticCustomizer extends BaseCustomizer {

  @Override
  protected String getPDSSStringLOG(PrimaryDemand pd, Item item) {
    LogisticsOrder order = null;
    if (pd instanceof LogisticsOrder) {
      order = (LogisticsOrder) pd;
    } else {
      order = StormEntity.findByID(LogisticsOrder.class, pd.id);
    }
    return order != null ? order.str_code : StormEntity.STR_EMPTY;
  }

  @Override
  protected String getPDSSStringCOL(PrimaryDemand pd, Item item) {
    String res = StormEntity.STR_EMPTY;
    CustomerOrderLine customerOrderLine = pd.findCustomerOrderLine();
    if (customerOrderLine != null && customerOrderLine.sn != null){
      res = String.format("%s", customerOrderLine.sn);
    }
    return res;
  }
}
