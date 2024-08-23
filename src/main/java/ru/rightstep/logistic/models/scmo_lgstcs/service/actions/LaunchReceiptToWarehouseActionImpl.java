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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;

@Service(LaunchReceiptToWarehouseActionImpl.NAME)
public class LaunchReceiptToWarehouseActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "LaunchReceiptToWarehouseActionImpl";

  @Autowired
  private JobLeverageService jobLeverageService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Запустить поступление на СВХ", "Launch receipt to warehouse");
    LangRU.put(NAME + ".description", "Запустить поступление на СВХ", "Launch receipt to warehouse");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(LaunchReceiptToWarehouseActionImpl.class.getSimpleName().hashCode()).longValue();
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
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null) {
      return;
    }

    List<TransportationLogViewEntity> leveragesToStoring = document.getLeverages().stream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(JobComponentEntity::getParentJobComponent).filter(Objects::nonNull)
      .map(pjc -> entityManager.find(TransportationLogViewEntity.class, pjc.getId())).filter(Objects::nonNull)
      .filter(v -> v.getJobComponentLogistic() != null && v.getLogisticsorder() != null)
      .filter(v -> v.getItemLogistic() != null && v.getItemLogistic().getServiceType() != null)
      .filter(v -> ServiceType.LEVERAGE_TYPE.STORING.equals(v.getItemLogistic().getServiceType().getLeverageType()))
      .collect(Collectors.toList());
    if (!leveragesToStoring.isEmpty()) {
      if (document.getTransportationType() == null || !TRUE.equals(document.getTransportationType().getRequiredAutoData())) {
        throw new ApplicationException("Переход на следующий шаг невозможен, так как у Вида транспорта в документе исполнения атрибут \"Заполнять реквизиты авто\" не равен ДА.");
      }
      if (document.getDriverContact() == null || document.getTransportfleet() == null ||
        document.getDriverPhones() == null || document.getDriverPhones().isEmpty()) {
        throw new ApplicationException("Переход на следующий шаг невозможен, так как не заполнены данные водителя и а/м.");
      }
      leveragesToStoring.stream()
        .filter(v -> v.getFirstJobstep() == null || v.getFirstJobstep().getStatus() == null || !v.getFirstJobstep().getStatus().getIsApproved())
        .findAny().ifPresent(v -> {
          throw new ApplicationException("Переход на следующий шаг невозможен, так как существуют несогласованные плечи Хранения.");
        });

      jobLeverageService.createStoringDocumentsFromTransportDoc(objectId, usr);
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    jobLeverageService.deleteStoringDocumentsFromTransportDoc(objectId, usr);
  }

}
