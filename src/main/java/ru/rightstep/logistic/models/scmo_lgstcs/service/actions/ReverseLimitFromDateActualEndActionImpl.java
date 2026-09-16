package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.ReverseLimitFromDateActualEndActionConfig;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.time.LocalDate;

@Service(ReverseLimitFromDateActualEndActionImpl.NAME)
public class ReverseLimitFromDateActualEndActionImpl extends ServiceCommon implements IWorkflowAction<ReverseLimitFromDateActualEndActionConfig, StormEntity>, IUpdateLang {

  protected static final String NAME = "ReverseLimitFromDateActualEndActionImpl";

  private static final String ERROR = NAME + ".error";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Ограничение отката дней от фактической даты завершения", "Limit days to revert document from actual end date");
    LangRU.put(NAME + ".description", "Ограничение отката дней от фактической даты завершения", "Limit days to revert document from actual end date");
    LangRU.put(ERROR, "Откат перехода запрещен после %d дней от фактической даты завершения.",
      "Rolling back a transition is prohibited after %d days from actual end date.");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(ReverseLimitFromDateActualEndActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ReverseLimitFromDateActualEndActionConfig> getActionClass() {
    return ReverseLimitFromDateActualEndActionConfig.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
  }


  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (action == null || ScmoTools.isEmptyId(objectId) || usr.isAdmin()) {
      return;
    }
    ReverseLimitFromDateActualEndActionConfig cfg = (ReverseLimitFromDateActualEndActionConfig) action;
    Integer limit = cfg.reverseLimit;
    if (limit == null || limit < 1) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null || document.getDateActualEnd() == null) {
      return;
    }
    LocalDate checkDate = document.getDateActualEnd().plusDays(limit).toLocalDate();
    if (checkDate.isBefore(LocalDate.now())) {
      throw new ApplicationException(String.format(LangRU.get(ERROR), limit));
    }
  }

}
