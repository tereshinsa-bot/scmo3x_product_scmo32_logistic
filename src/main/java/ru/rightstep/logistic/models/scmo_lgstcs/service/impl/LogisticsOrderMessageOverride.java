package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.*;


import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.model.ObjectUserGroup;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ILogisticsMessageOverride;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class LogisticsOrderMessageOverride extends ServiceCommon implements ILogisticsMessageOverride, IUpdateLang {

	@Autowired
	private LogisticsOrderService logisticsOrderService;

	private List<ObjectUserGroup> beanGroupsDefinitions;


	@Override
	public void afterPropertiesSet() throws Exception {
		super.afterPropertiesSet();
		postConstruct();
	}

	private void postConstruct() {
		beanGroupsDefinitions = Arrays.asList(
				new ObjectUserGroup(GRP_LOGISTICSORDERALLMEMBERS, se->getOrderMembers(se)),
				new ObjectUserGroup(GRP_LOGISTICSORDEREXECUTORS, se->getOrderExecutors(se)),
				new ObjectUserGroup(GRP_LOGISTICSORDERCUSTOMER, se->getOrderCustomer(se)),
				new ObjectUserGroup(GRP_LOGISTICSORDERPLANNER, se->getOrderPlanner(se)),
				new ObjectUserGroup(GRP_LOGISTICSORDERLEADERS, se->getOrderLeaders(se)),
				new ObjectUserGroup(GRP_LOGISTICSORDERCONTROLLERS, se->getOrderControllers(se)),
				new ObjectUserGroup(GRP_CUSTOMERLEADERS, se->getCustomerLeaders(se)),
				new ObjectUserGroup(GRP_CUSTOMERCONTROLLERS, se->getCustomerControllers(se))
		);
	}

	@Override
	public void updateLang() {
		LangRU.put(GRP_LOGISTICSORDERALLMEMBERS, "Участники заявки", "Order participants");
		LangRU.put(GRP_LOGISTICSORDEREXECUTORS, "Исполнители заявки", "Order executors");
		LangRU.put(GRP_LOGISTICSORDERCUSTOMER, "Заказчик", "Customer");
		LangRU.put(GRP_LOGISTICSORDERPLANNER, "Плановик", "Planner");
		LangRU.put(GRP_LOGISTICSORDERLEADERS, "Руководители", "Leaders");
		LangRU.put(GRP_LOGISTICSORDERCONTROLLERS, "Контролеры", "Controllers");
		LangRU.put(GRP_CUSTOMERLEADERS, "Руководители заказчика", "Customer leaders");
		LangRU.put(GRP_CUSTOMERCONTROLLERS, "Контролеры заказчика", "Customer controllers");
	}

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return LogisticsOrder.class.isAssignableFrom(c);
	}

	/** {@inheritDoc} */
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	@Override
	public void saveLinks(ObjectMessage objectMessage) {
	}

	/** {@inheritDoc} */
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED)
	@Override
	public List<UserGroupComplex> getUserGroups() {
		List<UserGroupComplex> lst = logisticsOrderService.getUserGroups(beanGroupsDefinitions);
		return lst;
	}

	/** Список id всех участников по заявке*/
	private List<Long> getOrderMembers(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			List<Long> listIds = logisticsOrderService.getOrderMembers(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}

	/** Список id всех исполнителей по заявке*/
	private List<Long> getOrderExecutors(StormEntity se) {
		Set<Long> res = new HashSet<>();
		if (se!=null) {
			List<Long> listIds = logisticsOrderService.getOrderExecutors(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** id заказчика заявки */
	private List<Long> getOrderCustomer(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			List<Long> listIds = logisticsOrderService.getOrderCustomer(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}

	/** id плановика заявки */
	private List<Long> getOrderPlanner(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			List<Long> listIds = logisticsOrderService.getOrderPlanner(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}

	/** id руководителя заказчика заявки */
	private List<Long> getOrderLeaders(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null) {
			List<Long> listIds = logisticsOrderService.getOrderLeader(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}

	/** id контролера заявки */
	private List<Long> getOrderControllers(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null) {
			List<Long> listIds = logisticsOrderService.getOrderController(se.getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}

	/** id руководителей заказчика заявки */
	private List<Long> getCustomerLeaders(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null) {
			List<Long> listIds = logisticsOrderService.getCustomerLeaders(se.getId());
			if (CollectionUtils.isNotEmpty(listIds)) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}

	/** id контролеров заказчика заявки */
	private List<Long> getCustomerControllers(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se != null) {
			List<Long> listIds = logisticsOrderService.getCustomerControllers(se.getId());
			if (CollectionUtils.isNotEmpty(listIds)) {
				res.addAll(listIds);
			}
		}
		return new ArrayList<>(res);
	}


}
