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
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import static java.lang.Boolean.TRUE;

@Service(CheckOwnTransportContractorActionImpl.NAME)
public class CheckOwnTransportContractorActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckOwnTransportContractorActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка по Собственному транспорту - Определение ТЭК", "Own Transport check - Contractor");
    LangRU.put(NAME + ".description", "Проверка по Собственному транспорту - Определение ТЭК", "Own Transport check - Contractor");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckOwnTransportContractorActionImpl.class.getSimpleName());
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
    // Если у ДИ транспортировки Вид транспортировки имеет Тип транспортировки с Самовывоз = Да, то не проверять атрибуты ТЭК
    if (LeverageDocument.DOCUMENT_TYPE.TR.equals(document.getDocumentType()) &&
      document.getTransportationType() != null && TRUE.equals(document.getTransportationType().getSelfdelivery())) {
      return;
    }
    if (!TRUE.equals(document.getOwnTransport())) {
      if (document.getContractorNotificationDate() == null ||
        document.getContractor() == null ||
        document.getContract() == null ||
        document.getContractorContact() == null ||
        document.getContractorsignatory() == null ||
        document.getContractormandate() == null ||
        document.getContractorEmails() == null || document.getContractorEmails().isEmpty() ||
        document.getContractorPhones() == null || document.getContractorPhones().isEmpty()) {
        throw new ApplicationException("Необходимо заполнить дату Поручения экспедитору, ТЭК и сопутствующие реквизиты.");
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
