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
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;

import java.util.*;
import java.util.stream.Collectors;

@StormLang(ru = "Объединить в Пакет", en = "Combine transportation documents into a Bundle")
public class CombineTransportationDocsIntoBundleModal extends StormEntityModal<Long> {
  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Консолидировать", "Consolidate");
  }

  @StormColumn(orderNum = 10, useOnCreate = true)
  @StormLang(ru = "Номер пакета", en = "Bundle number")
  @StormEntityRef(lazyLinkTo = Bundle.class, backFilterJS = "bf().in('id', O.bundle_ids).endBf")
  @StormValidator(required = true, screenRequired = true)
  public Long bundle_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String bundle_ids;


  @Override
  protected Long convertParentData(StormEntity parentRec) {
    TransportationDocument transportationDocument = (TransportationDocument) parentRec;
    return transportationDocument.id;
  }

  @Override
  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
    CombineTransportationDocsIntoBundleModal model = (CombineTransportationDocsIntoBundleModal) super.initModalRecord(parentRecords, usr, locale);
    if (!parentRecords.isEmpty()) {
      List<Long> parentIds = parentRecords.stream().map(StormEntity::getId).collect(Collectors.toList());
      model.bundle_ids = parentRecords.stream()
        .map(m -> ((TransportationDocument) m).bundle_id).filter(Objects::nonNull)
        .distinct().map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));
    }
    return model;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<CombineTransportationDocsIntoBundleModal>("Execute", "Выполнить") {
        @Override
        protected ResponseEntity<?> execute(CombineTransportationDocsIntoBundleModal model, UserBase usr) {
          BundleService bundleService = Storm.getBean(BundleService.class);
          try {
            List<Long> documentIds = obtainParentData(model._parentData, Long.class, usr);
            bundleService.CombineTransportationDocumentsIntoBundle(model.bundle_id, documentIds, usr);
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
