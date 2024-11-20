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
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineArchiveEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.List;

@Service(ArchiveDocumentLinesActionImpl.NAME)
public class ArchiveDocumentLinesActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ArchiveDocumentLinesActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Архивировать строки документа", "Archive document lines");
    LangRU.put(NAME + ".description", "Архивировать строки документа", "Archive document lines");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(ArchiveDocumentLinesActionImpl.class.getSimpleName().hashCode()).longValue();
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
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
    document.getLines().forEach(line -> {
      LeverageDocumentLineArchiveEntity archiveLine = new LeverageDocumentLineArchiveEntity();
      archiveLine.setDocument(line.getDocument());
      archiveLine.setJobComponentLogistic(line.getJobComponentLogistic());
      archiveLine.setNumber(line.getNumber());
      entityManager.persist(archiveLine);
    });
    LeverageDocument doc = StormEntity.findByID(LeverageDocument.class, objectId);
    if (doc != null) {
      doc.streamChildren()
        .filter(ch -> ch instanceof AbstractLeverageDocumentLine)
        .forEach(line -> {
          line.setParentContext(true);
          StormResult res = ((AbstractLeverageDocumentLine) line).delete(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
          if (line instanceof TransportationDocumentLine || line instanceof MultipurposeHaulDocumentLine) {
            Search search = new Search()
              .eqUnquoted("document_id", ((AbstractLeverageDocumentLine) line).document_id);
            // Удалить из ДИ тарные места. Эти тарные места не должны удаляться из Заявки и других ДИ.
            List<LeverageDocumentPackage> listDocPck = StormEntity.asList(LeverageDocumentPackage.class, usr, null, search);
            for (LeverageDocumentPackage docPck : listDocPck) {
              res = docPck.delete(usr, true, false, null);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res.getLastMessage());
              }
            }
            // Удалить из ДИ услуги
            List<LeverageDocumentService> listDocSrv = StormEntity.asList(LeverageDocumentService.class, usr, null, search);
            for (LeverageDocumentService docSrv : listDocSrv) {
              res = docSrv.delete(usr, true, false, null);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res.getLastMessage());
              }
            }
          }
        });
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
