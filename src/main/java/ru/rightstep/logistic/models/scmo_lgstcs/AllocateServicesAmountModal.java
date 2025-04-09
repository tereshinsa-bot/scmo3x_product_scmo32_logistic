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
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@StormLang(ru = "Распределение стоимости услуг", en = "Allocate services amount by package")
public class AllocateServicesAmountModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  private final static String DATEFROMTO = "function (x,o,oo) { " +
    "return isNaN(Date.parse(x.dateFrom)) || isNaN(Date.parse(x.dateTo)) || (Date.parse(x.dateTo) - Date.parse(x.dateFrom)) >= 0 " +
    "? true : \"@{Date from <= Date to_@@_ДАТА С должна быть меньше или равна ДАТЕ ПО}@\";}";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Выполнить", "Execute");
  }


  @StormColumn(orderNum = 10,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата с", en = "Date from")
  @StormValidator(screenRequired = true)
  public LocalDateTime dateFrom;

  @StormColumn(orderNum = 20,
    widgetParms = @StormWidgetParams(
      initDate = StormWidgetParams.CastToOption.endOf,
      dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата по", en = "Date to")
  @StormValidator(screenRequired = true)
  public LocalDateTime dateTo = LocalDateTime.now();


  @Override
  protected Long convertParentData(StormEntity parentRec) {
    return parentRec.id;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<AllocateServicesAmountModal>("execute", "Выполнить") {

        @Override
        protected ResponseEntity<?> execute(AllocateServicesAmountModal model, UserBase usr) {
          try {
            ServiceLeverageDocument serviceDoc = Storm.getBean(ServiceLeverageDocument.class);
            List<Long> docIds = StormEntity.asStream(TransportationDocument.class, usr, "",
                new Search().between(StormEntity.STR_CREATED_AT, model.dateFrom, model.dateTo))
              .map(StormEntity::getId).collect(Collectors.toList());
            for (Long docId : docIds) {
              serviceDoc.allocateServicesAmountByPackage(null, docId, usr);
            }
            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = ApplicationException.createFromException(ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }

      }
    );
  }

}
