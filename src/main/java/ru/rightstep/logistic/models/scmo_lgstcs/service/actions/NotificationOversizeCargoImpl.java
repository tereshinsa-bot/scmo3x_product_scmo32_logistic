package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.List;

@Service(NotificationOversizeCargoImpl.NAME)
public class NotificationOversizeCargoImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  public static final String NAME = "NotificationOversizeCargo";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Уведомление о негабаритном грузе", "Notification of oversized cargo");
    LangRU.put(NAME + ".description", "Уведомление о негабаритном грузе", "Notification of oversized cargo");
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }

    List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
            "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
            .setParameter("loId", objectId)
            .getResultList();
    LogisticDefaults defaults = LogisticDefaults.obtainRO();
    boolean isOversized = false;
    boolean isDefaultMaxHeightNull = defaults.maxHeight == null || defaults.maxHeight.compareTo(BigDecimal.ZERO) == 0;
    boolean isDefaultMaxLengthNull = defaults.maxLength == null || defaults.maxLength.compareTo(BigDecimal.ZERO) == 0;
    boolean isDefaultMaxWidthNull = defaults.maxWidth == null || defaults.maxWidth.compareTo(BigDecimal.ZERO) == 0;
    for (LogisticsOrderPackagesEntity pack : packages) {
      isOversized = !isDefaultMaxHeightNull && defaults.maxHeight.compareTo(pack.getDimHeight()) < 0 ||
              !isDefaultMaxLengthNull && defaults.maxLength.compareTo(pack.getDimLength()) < 0 ||
              !isDefaultMaxWidthNull && defaults.maxWidth.compareTo(pack.getDimWidth()) < 0;
      if (isOversized) {
        break;
      }
    }
    if (isOversized) {
      usr.createMessage(UserMessageLevel.WARN,"Негабаритный груз. " +
              "Необходимо проверить маршрут исполнения заявки в соответствии со сроками и требованиями по перевозке негабаритных грузов.");
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(NotificationOversizeCargoImpl.class.getSimpleName());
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
