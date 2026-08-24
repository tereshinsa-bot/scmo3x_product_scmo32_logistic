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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

/** Действие "Установить статус Выполняется у первого плеча Хранения дочерней заявки" */
@Service(SetStatusOfFirstStLeverageOfChildOrderActionImpl.NAME)
public class SetStatusOfFirstStLeverageOfChildOrderActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "SetStatusOfFirstStLeverageOfChildOrderActionImpl";

  @Autowired
  private StatusTransitionService stService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Установить статус Выполняется у первого плеча Хранения дочерней заявки",
      "Set first Storing leverage status to Processing at the child logistics order");
    LangRU.put(NAME + ".description", "Установить статус Выполняется у первого плеча Хранения дочерней заявки",
      "Set first Storing leverage status to Processing at the child logistics order");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(SetStatusOfFirstStLeverageOfChildOrderActionImpl.class.getSimpleName());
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
    if (document == null || document.getLeverages().isEmpty()) {
      return;
    }

    Long statusProcessingId = stService.getProcessingStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (statusProcessingId == null) {
      throw new ApplicationException(StatusTransition.ERR_STATUS_PROCESSING);
    }

    document.getLeverages().stream()
      .map(JobComponentLogisticEntity::getPrevJobComponentLogistic)
      .filter(jcl
        -> jcl != null && jcl.getJobcomponent() != null
        && ServiceType.LEVERAGE_TYPE.STORING.equals(jcl.getLeverageType())
        && jcl.getPrevJobComponentLogistic() == null
        && jcl.getLogisticsOrder() != null && jcl.getLogisticsOrder().getParentPrimaryDemand() != null)
      .forEach(jcl -> {
        JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, jcl.getJobcomponent().getId());
        assert jobLeverage != null;
        jobLeverage.status_id = statusProcessingId;
        StormResult res = jobLeverage.save(usr, isSilent, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      });
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
