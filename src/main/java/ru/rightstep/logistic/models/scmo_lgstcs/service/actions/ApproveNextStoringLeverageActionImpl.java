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
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.List;
import java.util.stream.Collectors;

@Service(ApproveNextStoringLeverageActionImpl.NAME)
public class ApproveNextStoringLeverageActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ApproveNextStoringLeverageActionImpl";

  @Autowired
  private IWorkflowService workflowService;

  @Autowired
  private ServiceLeverageDocument serviceLeverageDocument;

  @Autowired
  protected StatusTransitionService stService;


  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Согласовать плечо Хранения", "Approve next storing leverage");
    LangRU.put(NAME + ".description", "Согласовать плечо Хранения", "Approve next storing leverage");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(ApproveNextStoringLeverageActionImpl.class.getSimpleName().hashCode()).longValue();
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
    if (document == null || document.getLeverages() == null) {
      return;
    }
    Long statusId = stService.getApprovedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    StatusEntity status = null;
    if (statusId != null) {
      status = entityManager.find(StatusEntity.class, statusId);
    }
    if (status == null) {
      return;
    }
    List<JobStepEntity> jsList = document.getLeverages().stream()
      .map(JobComponentLogisticEntity::getNextJobComponentLogistic)
      .filter(jcl
        -> jcl != null
        && jcl.getItemLogistic() != null
        && jcl.getItemLogistic().getServiceType() != null
        && ServiceType.LEVERAGE_TYPE.STORING.equals(jcl.getItemLogistic().getServiceType().getLeverageType()))
      .map(JobComponentLogisticEntity::getFirstJobstep)
      .filter(js -> js != null && js.getStatus() != null && js.getStatus().getIsApproving())
      .collect(Collectors.toList());
    for (JobStepEntity js : jsList) {
      js.setStatus(status);
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
