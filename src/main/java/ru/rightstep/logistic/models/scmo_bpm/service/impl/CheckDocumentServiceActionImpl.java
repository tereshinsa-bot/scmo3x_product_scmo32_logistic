package ru.rightstep.logistic.models.scmo_bpm.service.impl;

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
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentServiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import static java.lang.Boolean.TRUE;

@Service(CheckDocumentServiceActionImpl.NAME)
public class CheckDocumentServiceActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckDocumentServiceActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка услуг документа исполнения", "Checking the document services");
    LangRU.put(NAME + ".description", "Проверка услуг документа исполнения", "Checking the document services");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckDocumentServiceActionImpl.class.getSimpleName());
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
    // Если у ДИ транспортировки Вид транспортировки имеет Тип транспортировки с Самовывоз = Да, то не проверять наличия хотя бы одной записи по вкладке Детализация
    if (LeverageDocument.DOCUMENT_TYPE.TR.equals(document.getDocumentType()) &&
      document.getTransportationType() != null && TRUE.equals(document.getTransportationType().getSelfdelivery())) {
      return;
    }
    List<LeverageDocumentServiceEntity> services = document.getLeverageDocumentServices();
    if (services != null && !services.isEmpty()) {
      services.stream().filter(s -> s.getQty() == null || BigDecimal.ZERO.equals(s.getQty()) || s.getCost() == null)
        .findAny().ifPresent(s -> {
          throw new ApplicationException("Существуют незаполненные Количество и/или Тариф во вкладке \"Детализация\".");
        });
    }
    ContractorEntity foremanSiteContractor = document.getForeman() != null
      && document.getForeman().getMlmNode() != null
      && document.getForeman().getMlmNode().getSite() != null
      ? document.getForeman().getMlmNode().getSite().getContractor() : null;
    if (Objects.equals(document.getContractor(), foremanSiteContractor) || TRUE.equals(document.getInHouseExecution())) {
      return;
    }
    if (services == null || services.isEmpty()) {
      throw new ApplicationException("Необходимо заполнить вкладку \"Детализация\".");
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
