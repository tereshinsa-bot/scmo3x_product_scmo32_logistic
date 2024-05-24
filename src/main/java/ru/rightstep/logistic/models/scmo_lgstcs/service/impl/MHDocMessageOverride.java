package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.logistic.domain.entity.lgstcs.MultipurposeHaulDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.model.ObjectUserGroup;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class MHDocMessageOverride extends ServiceCommon implements IObjectMessageOverride, IUpdateLang {

	@Autowired
	private LogisticsOrderService logisticsOrderService;

	private final static String GRP_LOGISTICSORDERALLMEMBERS = "LogisticsOrderAllMembers";

	private List<ObjectUserGroup> beanGroupsDefinitions;





	@Override
	public void updateLang() {
		LangRU.put(GRP_LOGISTICSORDERALLMEMBERS, "Участники заявки", "Order participants");
	}

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return MultipurposeHaulDocument.class.equals(c);
	}

	@PostConstruct
	private void postConstruct() {
		beanGroupsDefinitions = Arrays.asList(
				new ObjectUserGroup(GRP_LOGISTICSORDERALLMEMBERS, (se) -> getOrderMembers(se))
		);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	public void saveLinks(ObjectMessage objectMessage) {
		MultipurposeHaulDocumentEntity doc = entityManager.find(MultipurposeHaulDocumentEntity.class, objectMessage.objectId);
		if (doc != null && doc.getLines() != null) {
			logisticsOrderService.saveObjectMessageLink(objectMessage,doc.getLogisticsOrders());
		}
	}

	/** Список id всех участников по логистических заявок, привязанных к документу исполнения */
	private List<Long> getOrderMembers(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null && se instanceof MultipurposeHaulDocument) {
			List<Long> listIds = logisticsOrderService.getOrderMembersByLeverageDocument(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED, readOnly = true)
	@Override
	public List<UserGroupComplex> getUserGroups() {
		List<UserGroupComplex> lst = logisticsOrderService.getUserGroups(beanGroupsDefinitions);
		return lst;
	}
}
