package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import static ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity.Codes.EMERGENCY;
import static ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity.Codes.URGENT;

@Service(NotificationUrgencyImpl.NAME)
public class NotificationUrgencyImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  public static final String NAME = "NotificationUrgency";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Уведомление о срочности", "Notification of urgency");
    LangRU.put(NAME + ".description", "Уведомление о срочности", "Notification of urgency");
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    if (usr == null) {
      Long userId = Security.getInstance().getCurrentUserId();
      usr = UserBase.findByIDRO(UserBase.class, userId);
    }
    if (usr == null) {
      return;
    }

    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, objectId);
    boolean isEmergencyOrUrgent = EMERGENCY.equals(lo.getLogisticsOrderType().getCode()) || URGENT.equals(lo.getLogisticsOrderType().getCode());
    if (isEmergencyOrUrgent) {
      usr.createMessage(UserMessageLevel.WARN,"Заявка срочная. Необходимо проверить маршрут исполнения заявки на соответствии ГВХ с выбранным видом транспорта.");
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(NotificationUrgencyImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.equals(c);
  }
}
