package ru.rightstep.logistic.models.scmo_dm.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.models.scmo_dm.service.impl.PrimaryDemandServiceImpl;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;

@Service("PrimaryDemandServiceLg")
@OverrideBean("PrimaryDemandService")
public class PrimaryDemandServiceImolLg extends PrimaryDemandServiceImpl {

  @Override
  @Transactional(transactionManager="transactionManager", propagation = Propagation.REQUIRED)
  public LocalDateTime startDateForLogistic(LocalDateTime cDate, Long pdId) {
    EntityManager em = entityManager;
    LogisticsOrderEntity lg = em.find(LogisticsOrderEntity.class, pdId);
    if (lg != null && lg.getDateReadyToShip() != null &&
    cDate.compareTo(lg.getDateReadyToShip()) < 0) {
      return lg.getDateReadyToShip();
    }
    return cDate;
  }
}
