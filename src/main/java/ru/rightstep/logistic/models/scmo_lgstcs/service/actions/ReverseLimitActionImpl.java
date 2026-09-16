package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_bpm.ReverseLimitActionCfg;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.bpm.WFStepActionEntity;
import ru.rightstep.scmo.domain.entity.bpm.WFStepLinkEntity;
import ru.rightstep.scmo.domain.entity.bpm.WFStepRouteEntity;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.time.LocalDateTime;
import java.util.List;

@Service(ReverseLimitActionImpl.NAME)
public class ReverseLimitActionImpl extends ServiceCommon implements IWorkflowAction<ReverseLimitActionCfg, StormEntity>, IUpdateLang {
  public static final String NAME = "ReverseLimitActionImpl";
  public static final String ERROR = NAME + ".error";
  @Autowired
  private IWorkflowService workflowService;
  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Ограничение отката, дней", "Limit reverse, days");
    LangRU.put(NAME + ".description", "Ограничение отката, дней", "Limit reverse, days");
    LangRU.put(ERROR, "Откат перехода запрещен после %d дней от выполнения перехода.",
            "Rolling back a transition is prohibited after %d days from completing the transition.");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(ReverseLimitActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ReverseLimitActionCfg> getActionClass() {
    return ReverseLimitActionCfg.class;
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if(action == null){
      return;
    }
    ReverseLimitActionCfg cfg = (ReverseLimitActionCfg) action;
    Integer limit = cfg.reverseLimit;
    if(limit != null && !usr.isAdmin()){
      if (ScmoTools.isEmptyId(objectId)) {
        return;
      }
      List<WFStepRouteEntity> entities = entityManager.createQuery("SELECT r FROM WFStepRouteEntity r " +
              "WHERE r.objectId =: objectId ORDER BY r.createDate DESC",WFStepRouteEntity.class)
              .setParameter("objectId",objectId)
              .getResultList();
      if(entities.isEmpty()){
        return;
      }
      LocalDateTime createDate = entities.get(0).getCreateDate();
      createDate = createDate.plusDays(limit);
      if(createDate.isBefore(LocalDateTime.now())){
        throw new ApplicationException(String.format(LangRU.get(ERROR),limit));
      }
    }
  }
  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
  }
}
