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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_EMPTY;

@Service(CheckPreviousLeverageActionImpl.NAME)
public class CheckPreviousLeverageActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckPreviousLeverageActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка статуса предыдущих плеч", "Check previous leverages status");
    LangRU.put(NAME + ".description", "Проверка статуса предыдущих плеч логистической заявки", "Check previous leverages status");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckPreviousLeverageActionImpl.class.getSimpleName());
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
//    List<JobComponentLogisticEntity> notCompletedLeverages = entityManager
//      .createQuery("select prevjcl from LeverageDocumentLineEntity e " +
//        "join e.jobComponentLogistic.jobcomponent jc " +
//        "join JobComponentEntity prevjc on prevjc.parentJobComponent = jc " +
//        "join JobComponentLogisticEntity prevjcl on prevjcl.jobcomponent = prevjc " +
//        "where e.document.id = :docId " +
//        "  and prevjcl.extensionType = :type", JobComponentLogisticEntity.class)
//      .setParameter("docId", objectId)
//      .setParameter("type", LEVERAGE)
//      .getResultStream()
//      .filter(jcl -> jcl.getJobcomponent().getJobSteps() != null && !jcl.getJobcomponent().getJobSteps().isEmpty())
//      .filter(jcl -> {
//        StatusEntity status = jcl.getJobcomponent().getJobSteps().get(0).getStatus();
//        return status == null || (!status.getIsCompleted() && !status.getIsClosed());
//      })
//      .collect(Collectors.toList());
    List<JobComponentLogisticEntity> notCompletedLeverages = entityManager
      .createQuery("select e.prevJobComponentLogistic from TransportationLogViewEntity e " +
        "join e.jobComponentLogistic.documentLines lines " +
        "where lines.document.id = :docId " +
        "  and e.prevStatus.isCompleted = false and e.prevStatus.isClosed = false " +
        "  and e.jobComponentLogistic.extensionType = :type" +
        "  and e.prevJobComponentLogistic.extensionType = :type", JobComponentLogisticEntity.class)
      .setParameter("docId", objectId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    if (!notCompletedLeverages.isEmpty()) {
      Set<Long> pdIds = notCompletedLeverages.stream()
        .map(JobComponentLogisticEntity::getLogisticsOrder).filter(Objects::nonNull)
        .map(EntityBase::getId).collect(Collectors.toSet());
      Map<Long, Integer> maxLevelMap = entityManager
        .createQuery("select jc.primarydemand.id, max(jc.bomLevel) from JobComponentLogisticEntity e " +
          "join e.jobcomponent jc " +
          "where jc.primarydemand.id in (:pdIds) and jc.bomLevel is not null " +
          "  and e.extensionType = :extType " +
          "group by jc.primarydemand.id", Object[].class)
        .setParameter("pdIds", pdIds)
        .setParameter("extType", JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE)
        .getResultStream()
        .collect(Collectors.toMap(o -> (Long) o[0], o -> (Integer) o[1]));
      String leverages = notCompletedLeverages.stream()
        .map(jcl -> {
          String locode = STR_EMPTY;
          int number = 0;
          if (jcl.getLogisticsOrder() != null) {
            locode = jcl.getLogisticsOrder().getCode();
          }
          if (jcl.getLogisticsOrder() != null && maxLevelMap.containsKey(jcl.getLogisticsOrder().getId()) &&
            jcl.getJobcomponent() != null && jcl.getJobcomponent().getBomLevel() != null) {
            number = maxLevelMap.get(jcl.getLogisticsOrder().getId()) - jcl.getJobcomponent().getBomLevel() + 1;
          }
          String ret = String.format("\nЗаявка %s, п/п %s", locode, number);
          LeverageDocumentEntity doc = jcl.getLastDocument();
          if (doc != null) {
            ret += ", ДИ " + doc.getCode();
            if (doc.getWorkflowStep() != null) {
              ret += ", " + doc.getWorkflowStep().getStormSingleString();
            }
          }
          return ret;
        })
        .collect(Collectors.joining(";"));
      throw new ApplicationException(String.format("Переход не выполнен, так как не все предыдущие плечи были завершены:%s.", leverages));
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
