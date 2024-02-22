package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageLinkEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class TLogMessageOverride extends ServiceCommon implements IObjectMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return TransportationLog.class.equals(c);
	}


  /** {@inheritDoc} */
  @Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	@Override
	public void saveLinks(ObjectMessage objectMessage) {
  	TransportationLog obj = (TransportationLog)objectMessage.getParentObject();
  	if (obj!=null && obj.logisticsorder_id!=null) {
  		ObjectMessageLinkEntity link = new ObjectMessageLinkEntity();
  		Long meId = MetaEntity.getForEntityClass(LogisticsOrder.class).getId();
  		link.setMessage(entityManager.getReference(ObjectMessageEntity.class, objectMessage.getId()));
  		link.setMe(entityManager.getReference(StormMetaEntity.class, meId));
  		link.setObjectId(obj.logisticsorder_id);

  		entityManager.persist(link);
  	}
	}

}
