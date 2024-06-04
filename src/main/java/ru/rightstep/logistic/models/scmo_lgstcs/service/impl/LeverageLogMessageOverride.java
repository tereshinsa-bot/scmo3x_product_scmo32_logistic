package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_jm.AbstractLeverageLog;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.storm.base.StormEntity;

public abstract class LeverageLogMessageOverride extends AbstractLogisticsMessageOverride {

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	public void saveLinks(ObjectMessage objectMessage) {
		TransportationLogViewEntity log = JPAHelper.getReference(TransportationLogViewEntity.class, objectMessage.objectId, entityManager);
		if (log != null && log.getLogisticsorder() != null) {
			Set<LogisticsOrderEntity> set = new HashSet<LogisticsOrderEntity>();
			set.add(log.getLogisticsorder());
			logisticsOrderService.saveObjectMessageLink(objectMessage,set);
		}
	}

	/** Список id участников логистической заявки плеча */
	@Override
	protected List<Long> getOrderMembers(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null && (se instanceof TransportationLog || se instanceof AbstractLeverageLog)) {
			List<Long> listIds = logisticsOrderService.getOrderMembersByLeverageLog(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** Список id исполнителей логистической заявки плеча */
	@Override
	protected List<Long> getOrderExecutors(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null && (se instanceof TransportationLog || se instanceof AbstractLeverageLog)) {
			List<Long> listIds = logisticsOrderService.getOrderExecutorsByLeverageLog(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** id заказчика логистической заявки плеча */
	@Override
	protected List<Long> getOrderCustomer(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null && (se instanceof TransportationLog || se instanceof AbstractLeverageLog)) {
			List<Long> listIds = logisticsOrderService.getOrderCustomerByLeverageLog(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** id плановика логистической заявки плеча */
	@Override
	protected List<Long> getOrderPlanner(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null && (se instanceof TransportationLog || se instanceof AbstractLeverageLog)) {
			List<Long> listIds = logisticsOrderService.getOrderPlannerByLeverageLog(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

}
