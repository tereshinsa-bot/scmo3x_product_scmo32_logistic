package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.Arrays;
import java.util.List;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.logistic.models.scmo_lgstcs.model.ObjectUserGroup;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ILogisticsMessageOverride;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.storm.base.StormEntity;

/** Абстрактный класс для использования в объектах логистики для отправки сообщений */
public abstract class AbstractLogisticsMessageOverride extends ServiceCommon implements ILogisticsMessageOverride, IUpdateLang {

	@Autowired
	protected LogisticsOrderService logisticsOrderService;

	private List<ObjectUserGroup> beanGroupsDefinitions;


	@Override
	public void updateLang() {
		LangRU.put(GRP_LOGISTICSORDERALLMEMBERS, "Участники заявки", "Order participants");
		LangRU.put(GRP_LOGISTICSORDEREXECUTORS, "Исполнители заявки", "Order executors");
		LangRU.put(GRP_LOGISTICSORDERCUSTOMER, "Заказчик", "Customer");
		LangRU.put(GRP_LOGISTICSORDERPLANNER, "Плановик", "Planner");
	}

	@Override
	public void afterPropertiesSet() throws Exception {
		super.afterPropertiesSet();
		postConstruct();
	}

	private void postConstruct() {
		beanGroupsDefinitions = Arrays.asList(
				new ObjectUserGroup(GRP_LOGISTICSORDERALLMEMBERS, (se, ids) -> getOrderMembers(se, ids)),
				new ObjectUserGroup(GRP_LOGISTICSORDEREXECUTORS, (se, ids) -> getOrderExecutors(se, ids)),
				new ObjectUserGroup(GRP_LOGISTICSORDERCUSTOMER, (se, ids) -> getOrderCustomer(se, ids)),
				new ObjectUserGroup(GRP_LOGISTICSORDERPLANNER, (se, ids) -> getOrderPlanner(se, ids))
		);
	}

	/** Список id всех участников логистических заявок */
	protected abstract List<Long> getOrderMembers(StormEntity se, List<Long> logisticsOrderIds);
	
	/** Список id всех исполнителей логистических заявок */
	protected abstract List<Long> getOrderExecutors(StormEntity se, List<Long> logisticsOrderIds);

	/** Список id всех заказчиков логистических заявок */
	protected abstract List<Long> getOrderCustomer(StormEntity se, List<Long> logisticsOrderIds);

	/** Список id всех плановиков логистических заявок */
	protected abstract List<Long> getOrderPlanner(StormEntity se, List<Long> logisticsOrderIds);

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return false;
	}

	@Override
	public void saveLinks(ObjectMessage objectMessage) {
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED, readOnly = true)
	public List<UserGroupComplex> getUserGroups() {
		List<UserGroupComplex> lst = logisticsOrderService.getUserGroups(beanGroupsDefinitions);
		return lst;
	}

}
