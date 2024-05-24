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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@StormLang(ru = "Перенос данных тарных мест", en = "Update packages from logistics order")
public class UpdatePackageFromOrderModal extends StormEntityModal<Long> {

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Выполнить", "Execute");
  }

  @StormColumn(orderNum = 10, useOnCreate = true)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, backFilterJS = "bf().in('id', O.logisticsorder_ids).endBf")
  @StormValidator(required = true, screenRequired = true)
  public Long logisticsorder_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String logisticsorder_ids;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long document_id;


  @Override
  protected Long convertParentData(StormEntity parentRec) {
    TransportationDocument transportationDocument = (TransportationDocument) parentRec;
    return transportationDocument.id;
  }

  @Override
  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
    UpdatePackageFromOrderModal model = (UpdatePackageFromOrderModal) super.initModalRecord(parentRecords, usr, locale);
    if (parentRecords != null && !parentRecords.isEmpty()) {
      model.document_id = parentRecords.get(0).id;
      if (model.document_id != null) {
        model.logisticsorder_ids = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> {
          LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, model.document_id);
          return doc == null ? null
            : doc.getLogisticsOrders().stream().map(EntityBase::getId).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));
        }, null);
      }
    }
    return model;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<UpdatePackageFromOrderModal>(EXECUTE_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(UpdatePackageFromOrderModal model, UserBase usr) {
          ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
          try {
            serviceLeverageDocument.updatePackageFromOrder(model.logisticsorder_id, model.document_id, usr);
            return BaseController.ok();
          } catch (Exception e) {
            log.error(e.getLocalizedMessage(), e);
            ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }
    );
  }

}
