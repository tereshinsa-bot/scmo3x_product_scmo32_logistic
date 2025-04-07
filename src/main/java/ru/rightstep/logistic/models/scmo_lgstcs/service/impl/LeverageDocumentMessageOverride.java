package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.storm.base.StormEntity;

public abstract class LeverageDocumentMessageOverride extends AbstractLogisticsMessageOverride {

	@Autowired
	protected BundleService bundleService;


	/** {@inheritDoc} */
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	@Override
	public void saveLinks(ObjectMessage objectMessage) {
		LeverageDocumentEntity doc = JPAHelper.getReference(LeverageDocumentEntity.class, objectMessage.objectId, entityManager);
		if (doc!=null && doc.getLines()!=null) {
			Set<LogisticsOrderEntity> setOrders = new HashSet<>(doc.getLogisticsOrders());
			logisticsOrderService.saveObjectMessageLink(objectMessage, setOrders);
			if (doc.getBundle() != null) {
				Set<BundleEntity> setBundles = new HashSet<>();
				setBundles.add(doc.getBundle());
				bundleService.saveObjectMessageLink(objectMessage, setBundles);
			}
		}
	}

	/** Список id всех участников логистических заявок, привязанных к документу исполнения */
	@Override
	protected List<Long> getOrderMembers(StormEntity se, List<Long> logisticsOrderIds) {
		Set<Long> res = new HashSet<>();

		if (se instanceof LeverageDocument) {
			List<Long> listIds = logisticsOrderService.getOrderMembersByLeverageDocument(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** Список id всех исполнителей логистических заявок, привязанных к документу исполнения */
	@Override
	protected List<Long> getOrderExecutors(StormEntity se, List<Long> logisticsOrderIds) {
		Set<Long> res = new HashSet<>();

		if (se instanceof LeverageDocument) {
			List<Long> listIds = logisticsOrderService.getOrderExecutorsByLeverageDocument(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** Список id всех заказчиков логистических заявок, привязанных к документу исполнения */
	@Override
	protected List<Long> getOrderCustomer(StormEntity se, List<Long> logisticsOrderIds) {
		Set<Long> res = new HashSet<>();

		if (se instanceof LeverageDocument) {
			List<Long> listIds = logisticsOrderService.getOrderCustomersByLeverageDocument(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** Список id всех плановиков логистических заявок, привязанных к документу исполнения */
	@Override
	protected List<Long> getOrderPlanner(StormEntity se, List<Long> logisticsOrderIds) {
		Set<Long> res = new HashSet<>();

		if (se instanceof LeverageDocument) {
			List<Long> listIds = logisticsOrderService.getOrderPlannersByLeverageDocument(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

}
