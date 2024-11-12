package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.*;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.model.ObjectUserGroup;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class LogisticsOrderMessageOverride extends ServiceCommon implements IObjectMessageOverride, IUpdateLang {

	@Autowired
	private LogisticsOrderService logisticsOrderService;

	private List<ObjectUserGroup> beanGroupsDefinitions;

	protected final static String GRP_NAME1 = "LogisticsOrderAllMembers";
	protected final static String GRP_NAME2 = "LogisticsOrderExecutors";
	protected final static String GRP_NAME3 = "LogisticsOrderCreator";
	protected final static String GRP_NAME4 = "LogisticsOrderPlanner";
	protected final static String GRP_NAME5 = "LogisticsOrderLeaders";
	protected final static String GRP_NAME6 = "LogisticsOrderControllers";





	@PostConstruct
	private void postConstruct() {
		beanGroupsDefinitions = Arrays.asList(
				new ObjectUserGroup(GRP_NAME1, se->getOrderMembers(se)),
				new ObjectUserGroup(GRP_NAME2, se->getOrderExecutors(se)),
				new ObjectUserGroup(GRP_NAME3, se->getOrderCustomer(se)),
				new ObjectUserGroup(GRP_NAME4, se->getOrderPlanner(se)),
				new ObjectUserGroup(GRP_NAME5, se->getOrderLeaders(se)),
				new ObjectUserGroup(GRP_NAME6, se->getOrderControllers(se))
		);
	}

	@Override
	public void updateLang() {
		LangRU.put(GRP_NAME1, "Участники заявки", "Order participants");
		LangRU.put(GRP_NAME2, "Исполнители заявки", "Order executors");
		LangRU.put(GRP_NAME3, "Заказчик", "Customer");
		LangRU.put(GRP_NAME4, "Плановик ", "Planner");
		LangRU.put(GRP_NAME5, "Руководители ", "Leaders");
		LangRU.put(GRP_NAME6, "Контролеры ", "Controllers");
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

	/** Список id всех руководителей рабочих групп, куда входит Заказчик */
	private List<Long> getOrderLeaders(StormEntity se) {
		List<Long> res = new ArrayList<>();

		if (se != null) {
			MetaEntity me = MetaEntity.getForEntityClass(se.getClass());
			if (me != null) {
				List<Long> orderCustomerIds = logisticsOrderService.getOrderCustomer(se.getId());
				if (orderCustomerIds != null && !orderCustomerIds.isEmpty()) {
					res = entityManager
						.createQuery("select distinct m.user.id from User2GroupEntity e " +
							"join e.group g " +
							"join g.members m " +
							"where e.user.id in (:userId) " +
							"  and g.me.id = :meId and g.obsoleted = false " +
							"  and m.leader = true", Long.class)
						.setParameter("userId", orderCustomerIds)
						.setParameter("meId", me.id)
						.getResultList();
				}
			}
		}
		return res;
	}

	/** Список id всех контролеров рабочих групп, куда входит Заказчик */
	private List<Long> getOrderControllers(StormEntity se) {
		List<Long> res = new ArrayList<>();

		if (se != null) {
			MetaEntity me = MetaEntity.getForEntityClass(se.getClass());
			if (me != null) {
				List<Long> orderCustomerIds = logisticsOrderService.getOrderCustomer(se.getId());
				if (orderCustomerIds != null && !orderCustomerIds.isEmpty()) {
					res = entityManager
						.createQuery("select distinct m.user.id from User2GroupEntity e " +
							"join e.group g " +
							"join g.members m " +
							"where e.user.id in (:userId) " +
							"  and g.me.id = :meId and g.obsoleted = false " +
							"  and m.controller = true", Long.class)
						.setParameter("userId", orderCustomerIds)
						.setParameter("meId", me.id)
						.getResultList();
				}
			}
		}
		return res;
	}


}
