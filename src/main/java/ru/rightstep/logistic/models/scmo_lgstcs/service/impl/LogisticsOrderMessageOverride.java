package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.*;
import java.util.function.Function;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageOverride;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class LogisticsOrderMessageOverride extends ServiceCommon implements IObjectMessageOverride, IUpdateLang {

	@Autowired
	protected IEmployeeService employeeService;

	public static class ObjectUserGroup{
		private String code;
		private Function<StormEntity, List<Long>> usersFunction;

		public ObjectUserGroup(String code, Function<StormEntity, List<Long>> func) {
			setCode(code);
			setUsersFunction(func);
		}

		public String getCode() {
			return code;
		}
		public void setCode(String code) {
			this.code = code;
		}
		public Function<StormEntity, List<Long>> getUsersFunction() {
			return usersFunction;
		}
		public void setUsersFunction(Function<StormEntity, List<Long>> getUsersFunction) {
			this.usersFunction = getUsersFunction;
		}

	}

	private List<ObjectUserGroup> beanGroupsDefinitions;

	protected final static String GRP_NAME1 = "LogisticsOrderAllMembers";
	protected final static String GRP_NAME2 = "LogisticsOrderExecutors";
	protected final static String GRP_NAME3 = "LogisticsOrderCreator";
	protected final static String GRP_NAME4 = "LogisticsOrderPlanner";

	@PostConstruct
	private void postConstruct() {
		beanGroupsDefinitions = Arrays.asList(
				new ObjectUserGroup(GRP_NAME1, se->getOrderMembers(se)),
				new ObjectUserGroup(GRP_NAME2, se->getOrderExecutors(se)),
				new ObjectUserGroup(GRP_NAME3, se->getOrderCustomer(se)),
				new ObjectUserGroup(GRP_NAME4, se->getOrderPlanner(se))
		);
	}

	@Override
	public void updateLang() {
		LangRU.put(GRP_NAME1, "Участники заявки", "Order participants");
		LangRU.put(GRP_NAME2, "Исполнители заявки", "Order executors");
		LangRU.put(GRP_NAME3, "Заказчик", "Customer");
		LangRU.put(GRP_NAME4, "Плановик ", "Planner");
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
		List<UserGroupComplex> lst = new ArrayList<>();
		if (beanGroupsDefinitions!=null) {
			for (ObjectUserGroup grp:beanGroupsDefinitions) {
				UserGroupComplex rec = new UserGroupComplex();
				String code = grp.getCode();
				rec.id = new Integer(code.hashCode()).longValue();
				rec.isGroup = true;
				rec.isBean = true;
				rec.code = code;
				rec.name = LangRU.get(code);
				rec.setUsersFunction(grp.getUsersFunction());
				lst.add(rec);
			}
		}
		return lst;
	}

	/** Список id всех участников по заявке*/
	private List<Long> getOrderMembers(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			LogisticsOrderEntity o = entityManager.find(LogisticsOrderEntity.class, se.getId());
			if (o!=null) {
				if (o.getCreatedById()!=null) {
					res.add(o.getCreatedById()); //заказчик
				}
				res.addAll(getOrderExecutors(se));
			}
		}
		return new ArrayList<>(res);
	}

	/** Список id всех исполнителей по заявке*/
	private List<Long> getOrderExecutors(StormEntity se) {
		Set<Long> res = new HashSet<>();
		if (se!=null) {

			LogisticsOrderEntity o = entityManager.find(LogisticsOrderEntity.class, se.getId());
			if (o!=null) {

				List<Long> empIdList = new ArrayList<>(); //список id сотрудников

				if (o.getPlannerContact()!=null) {
					empIdList.add(o.getPlannerContact().getId());  //плановик
				}

				//Ответственные по плечам
				List<Long> leverageEmpIds = entityManager.createQuery("select jlc.foreman.id from JobComponentLogisticEntity jlc join jlc.jobcomponent jc"
						+ " where jc.primarydemand.id = :id and jlc.foreman is not null", Long.class)
						.setParameter("id", o.getId())
						.getResultList();
				if (leverageEmpIds.size()>0) {
					empIdList.addAll(leverageEmpIds);
				}

				if (empIdList.size()>0) {
					res.addAll(entityManager.createQuery("select e.id from UserEntity e where e.personRole.id in (:empIds)", Long.class)
						.setParameter("empIds", empIdList)
						.getResultList());
				}
			}
		}

		return new ArrayList<>(res);
	}

	/** id заказчика заявки */
	private List<Long> getOrderCustomer(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			LogisticsOrderEntity o = entityManager.find(LogisticsOrderEntity.class, se.getId());
			if (o!=null) {
				if (o.getCustomerContact()!=null) {
					Long usrId = employeeService.getUserByEmployee(o.getCustomerContact().getId());
					if (usrId!=null) {
						res.add(usrId);
					}
				}
			}
		}
		return new ArrayList<>(res);
	}

	/** id плановика заявки */
	private List<Long> getOrderPlanner(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			LogisticsOrderEntity o = entityManager.find(LogisticsOrderEntity.class, se.getId());
			if (o!=null) {
				if (o.getPlannerContact()!=null) {
					Long usrId = employeeService.getUserByEmployee(o.getPlannerContact().getId());
					if (usrId!=null) {
						res.add(usrId);
					}
				}
			}
		}
		return new ArrayList<>(res);
	}


}
