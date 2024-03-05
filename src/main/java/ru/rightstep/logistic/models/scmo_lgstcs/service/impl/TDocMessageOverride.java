package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageLinkEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class TDocMessageOverride extends ServiceCommon implements IObjectMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return TransportationDocument.class.equals(c);
	}

  /** {@inheritDoc} */
  @Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	@Override
	public void saveLinks(ObjectMessage objectMessage) {
  	TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, objectMessage.objectId);
  	if (doc!=null && doc.getLines()!=null) {
  		ObjectMessageEntity msg = entityManager.getReference(ObjectMessageEntity.class, objectMessage.getId());
  		Long meId = MetaEntity.getForEntityClass(LogisticsOrder.class).getId();
  		StormMetaEntity me = entityManager.getReference(StormMetaEntity.class, meId);
  		for (TransportationLogViewEntity line:doc.getLines()) {
  			if (line.getLogisticsorder()!=null) {
		  		ObjectMessageLinkEntity link = new ObjectMessageLinkEntity();
		  		link.setMessage(msg);
		  		link.setMe(me);
		  		link.setObjectId(line.getLogisticsorder().getId());

		  		entityManager.persist(link);
  			}
  		}
  	}

	}


}
