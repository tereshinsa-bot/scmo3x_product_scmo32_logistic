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
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.List;

import static java.lang.Boolean.TRUE;

/**
 * Действие установки "Ставка согласована"
 */
@Service(SetPriceConfirmedActionImpl.NAME)
public class SetPriceConfirmedActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "SetPriceConfirmedActionImpl";


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Установить \"Ставка согласована\"", "Set \"Price confirmed\"");
    LangRU.put(NAME + ".description", "Установить \"Ставка согласована\" в Пакете для собственного транспорта", "Set \"Price confirmed\" in the Bundle for own transport");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(SetPriceConfirmedActionImpl.class.getSimpleName().hashCode()).longValue();
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return TransportationDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    TransportationDocument document = StormEntity.findByID(TransportationDocument.class, objectId);
    if (document == null || document.bundle_id == null) {
      return;
    }
    Bundle bundle = StormEntity.findByID(Bundle.class, document.bundle_id);
    if (bundle == null || !TRUE.equals(bundle.ownTransport)) {
      return;
    }
    List<TransportationDocument> docs = bundle.lstTransportationDocument();
    StormResult res;
    if (docs.size() > 1) {
      boolean allCompleted = docs.stream()
        .filter(doc -> !doc.id.equals(objectId))
        .allMatch(doc -> Status.byIDRO(Status.class, doc.status_id).filter(s -> s.is_completed).isPresent());
      if (allCompleted) {
        bundle.priceconfirmed = true;
        res = bundle.save(usr, isSilent, true, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    } else {
      document.priceconfirmed = true;
      res = document.save(usr, isSilent, true, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    TransportationDocument document = StormEntity.findByID(TransportationDocument.class, objectId);
    if (document == null || document.bundle_id == null) {
      return;
    }
    Bundle bundle = StormEntity.findByID(Bundle.class, document.bundle_id);
    if (bundle == null || !TRUE.equals(bundle.ownTransport)) {
      return;
    }
    StormResult res;
    if (bundle.lstTransportationDocument().size() > 1) {
      bundle.priceconfirmed = false;
      res = bundle.save(usr, isSilent, true, null);
    } else {
      document.priceconfirmed = false;
      res = document.save(usr, isSilent, true, null);
    }
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
  }

}
