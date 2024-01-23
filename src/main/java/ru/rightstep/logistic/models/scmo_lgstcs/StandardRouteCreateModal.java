package ru.rightstep.logistic.models.scmo_lgstcs;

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

import com.google.common.collect.Lists;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;

import java.util.List;

@StormLang(ru = "Создать Эталонного маршрута", en = "Standard route creation")
public class StandardRouteCreateModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Создать маршрут", "Create route");
  }

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Наименование маршрута", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;


  @Override
  protected Long convertParentData(StormEntity parentRec) {
    LogisticsOrder logisticsOrder = (LogisticsOrder) parentRec;
    return logisticsOrder.id;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<StandardRouteCreateModal>(EXECUTE_ACTION, new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(StandardRouteCreateModal model, UserBase usr) {
          LogisticsOrderService logisticsOrderService = Storm.getBean(LogisticsOrderService.class);
          try {
            Long logisticsorderId = obtainParentData(model._parentData, Long.class, usr).get(0);
            logisticsOrderService.createStandardRoute(model.name, logisticsorderId, usr);
            return BaseController.ok();
          } catch (Exception ex) {
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }
    );
  }

}
