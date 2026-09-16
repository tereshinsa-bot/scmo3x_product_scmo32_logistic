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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.attachment.FileToEntityBaseEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_attachment.model.FileAttachmentModel;
import ru.rightstep.scmo.models.scmo_attachment.model.FileModel;
import ru.rightstep.scmo.models.scmo_attachment.model.FileToEntitySummaryModel;
import ru.rightstep.scmo.models.scmo_attachment.service.FileToEntityService;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;

import static java.lang.Boolean.TRUE;

@Service(CheckReceiptDocumentsActionImpl.NAME)
public class CheckReceiptDocumentsActionImpl extends ServiceCommon implements IWorkflowAction<CheckReceiptDocumentsActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckReceiptDocumentsActionImpl";

  @Autowired
  private FileToEntityService fileToEntityService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка документов на хранение/выдачу", "Check storage documents");
    LangRU.put(NAME + ".description", "Проверка документов на хранение/выдачу", "Check storage documents");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckReceiptDocumentsActionImpl.class.getSimpleName());
  }

  @Override
  public Class<CheckReceiptDocumentsActionCfg> getActionClass() {
    return CheckReceiptDocumentsActionCfg.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return StoringDocument.class.isAssignableFrom(c) || ShipmentDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null) {
      return;
    }
    if (!TRUE.equals(document.getReceiptDocuments())) {
      throw new ApplicationException("Необходимо отметить Документы на хранение/Документы на выдачу.");
    }
    CheckReceiptDocumentsActionCfg cfg = (CheckReceiptDocumentsActionCfg) action;
    if (cfg == null || cfg.classifier_id == null) {
      throw new ApplicationException("Не указан тип документа для документов на хранение/отгрузку.");
    }

    Class<? extends LeverageDocument> c = LeverageDocument.class;
    if (LeverageDocument.DOCUMENT_TYPE.ST.equals(document.getDocumentType())) {
      c = StoringDocument.class;
    } else if (LeverageDocument.DOCUMENT_TYPE.SH.equals(document.getDocumentType())) {
      c = ShipmentDocument.class;
    }
    LeverageDocument object = StormEntity.findByID(c, objectId);

    List<Long> ids = new ArrayList<>();
    FileToEntitySummaryModel fileModel = fileToEntityService.getFileToEntitySummaryModel(c, Arrays.asList(object), null);
    Map<String, FileModel> models = fileModel.getFileValuesMapByEntityId(objectId);
    for (FileModel fm : models.values()) {
      for (FileAttachmentModel att : fm.getAttachments()) {
        ids.add(att.getId());
      }
    }
    String doctype = Classifier.byIDRO(Classifier.class, cfg.classifier_id)
      .map(cl -> cl.name).orElse("требуемый документ");
    if (ids.isEmpty()) {
      throw new ApplicationException(String.format("Не приложен %s на хранение/отгрузку.", doctype));
    }
    boolean isDocumentExist = entityManager
      .createQuery("select a from FileToEntityBaseEntity a where a.id in (:ids)", FileToEntityBaseEntity.class)
      .setParameter("ids", ids)
      .getResultStream()
      .map(FileToEntityBaseEntity::getClassifier).filter(Objects::nonNull)
      .anyMatch(classifier -> classifier.getId().equals(cfg.classifier_id));
    if (!isDocumentExist) {
      throw new ApplicationException(String.format("Не приложен %s на хранение/отгрузку.", doctype));
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
