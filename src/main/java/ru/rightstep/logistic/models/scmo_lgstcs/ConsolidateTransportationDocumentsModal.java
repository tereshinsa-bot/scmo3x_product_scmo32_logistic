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
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.TransportationTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.iface.IMasterModel;
import ru.rightstep.scmo.storm.meta.StormMasterStepMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument.DOCUMENT_TYPE;

@StormLang(ru = "Консолидировать документы исполнения транспортировки", en = "Consolidate transportation documents")
public class ConsolidateTransportationDocumentsModal extends StormEntityModal<Long> implements IMasterModel {
  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Консолидировать", "Consolidate");
  }

  @StormColumn(orderNum = 10, useOnCreate = true)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class, backFilterJS = "bf().in('id', O.document_ids).endBf")
  @StormMasterStep("step1")
  @StormValidator(required = true, screenRequired = true)
  public Long document_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String document_ids;


  @Override
  protected Long convertParentData(StormEntity parentRec) {
    TransportationDocument transportationDocument = (TransportationDocument) parentRec;
    return transportationDocument.id;
  }

  @Override
  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
    ConsolidateTransportationDocumentsModal model = (ConsolidateTransportationDocumentsModal) super.initModalRecord(parentRecords, usr, locale);
    if (!parentRecords.isEmpty()) {
      List<Long> parentIds = parentRecords.stream().map(StormEntity::getId).collect(Collectors.toList());
      List<Long> docIds = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
          .createQuery("select distinct e.id from LeverageDocumentEntity e " +
            "join e.childDocuments ch " +
            "where e.id in (:ids) " +
            "  and ch.documentType in (:docTypes)", Long.class)
          .setParameter("ids", parentIds)
          .setParameter("docTypes", Arrays.asList(DOCUMENT_TYPE.SH, DOCUMENT_TYPE.ST))
          .getResultList()
        , null);
      model.document_ids = ScmoTools.IdsToString(docIds.isEmpty() ? parentIds : docIds);
    }
    return model;
  }

  @Override
  public List<StormMasterStepMeta> getStepConfig() {
    List<StormMasterStepMeta> steps = new ArrayList<>();
    steps.add(new StormMasterStepMeta("step1", "Шаг 1", ""));

    String description = "Проверка по суммарным показателям тарных мест по объему и весу выполнена.";
    if (this.curStep != null && curStep.equals("step1")) {
      JobLeverageService leverageService = Storm.getBean(JobLeverageService.class);
      TransportationTypeEntity transportationType = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
              entityManager.createQuery("select d.transportationType from TransportationDocumentEntity d " +
                              "where d.id = :id ", TransportationTypeEntity.class)
                      .setParameter("id", document_id)
                      .getResultStream().findAny().orElse(null), null);
      List<Long> documentIds = obtainParentData(this._parentData, Long.class, null);
      List<LeverageDocumentPackageEntity> packs = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
              entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                              "where p.document.id in (:ids) ", LeverageDocumentPackageEntity.class)
                      .setParameter("ids", documentIds)
                      .getResultList(), null);
      BigDecimal packsVolume = packs.stream()
              .map(LeverageDocumentPackageEntity::getVolume)
              .map(volume -> volume.setScale(2, RoundingMode.UP))
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
      BigDecimal packsGrossWeight = packs.stream()
              .map(LeverageDocumentPackageEntity::getGrossWeight)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
      String msg = leverageService.checkVolumeAndGrossWeightExceed(transportationType, packsVolume, packsGrossWeight);
      description = msg.equals("") ? description: msg;
    }
    steps.add(new StormMasterStepMeta("step2", "Шаг 2", description));

    return steps;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    if (curStep != null && !curStep.equals("step2")) {
      return new ArrayList<>();
    }
    return Lists.newArrayList(new StormAction<ConsolidateTransportationDocumentsModal>("Execute", "Выполнить") {
                                @Override
                                protected ResponseEntity<?> execute(ConsolidateTransportationDocumentsModal model, UserBase usr) {
                                  JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
                                  try {
                                    List<Long> documentIds = obtainParentData(model._parentData, Long.class, usr);
                                    jobLeverageService.consolidateTransportationDocuments(model.document_id, documentIds, usr);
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
