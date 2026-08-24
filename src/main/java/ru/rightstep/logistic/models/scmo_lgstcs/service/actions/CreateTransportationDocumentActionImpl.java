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
import ru.rightstep.core.bgtasks.BackgroundProcessManager;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.bgtasks.CreateTransportationDocumentAsync;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;

/**
 * Действие Автоматическая консолидация
 */
@Service(CreateTransportationDocumentActionImpl.NAME)
public class CreateTransportationDocumentActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  public static final String NAME = "CreateTransportationDocumentActionImpl";

  @Autowired
  private JobLeverageService jobLeverageService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Автоматическая консолидация", "Create transportation document");
    LangRU.put(NAME + ".description",
      "Автоматическая создание ДИ транспортировки для плеч с типом услуги Транспортировка и с видом транспорта с Самовывоз = Да. Выполняется в отдельном фоновом процессе.",
      "Create transportation documents from transportation self-delivery leverages. Background process.");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CreateTransportationDocumentActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.equals(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, objectId);
    if (logisticsOrder == null || logisticsOrder.getJcLogViews() == null) {
      return;
    }
    List<Long> ids = logisticsOrder.getJcLogViews().stream()
      .filter(v
        -> v.getJobcomponent() != null && v.getItemLogistic() != null && v.getItemLogistic().getServiceType() != null
        && ServiceType.LEVERAGE_TYPE.TRANSPORT.equals(v.getItemLogistic().getServiceType().getLeverageType())
        && v.getJobComponentLogistic() != null && v.getJobComponentLogistic().getTransportationType() != null
        && TRUE.equals(v.getJobComponentLogistic().getTransportationType().getSelfdelivery())
        && (v.getJobComponentLogistic().getDocumentLines() == null || v.getJobComponentLogistic().getDocumentLines().isEmpty()))
      .sorted(Comparator.comparing(v -> v.getJobcomponent().getBomLevel(), Comparator.nullsLast(Comparator.reverseOrder())))
      .map(v -> v.getJobcomponent().getId())
      .collect(Collectors.toList());
    // Необходимо последовательно, в порядке номеров плеч, создавать ДИ, т.к. они могут быть взаимозависимы,
    // например, через промежуточное хранение.
    for (Long id : ids) {
      CreateTransportationDocumentAsync proc = new CreateTransportationDocumentAsync();
      proc.setConfig(new CreateTransportationDocumentAsync.Config(Arrays.asList(id), usr));
      BackgroundProcessManager.getInstance().submit(proc);
    }

//    if (ids.isEmpty()) {
//      return;
//    }
//    List<TransportationLog> models = TransportationLog.asList(TransportationLog.class, usr, "",
//      new Search().in("id", ids));
//    appContext.publishEvent(new TransactionAfterCommitEvent(() -> jobLeverageService.createTransportationDocuments(models, usr)));
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
