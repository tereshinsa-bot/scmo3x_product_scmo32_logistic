package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import java.util.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_sys.service.IRecipientProvider;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service(LogisticsOrderExecutors.BEAN_NAME)
public class LogisticsOrderExecutors extends ServiceCommon implements IRecipientProvider {
	protected final static String BEAN_NAME = "LogisticsOrderExecutors";

	/** {@inheritDoc} */
	@Override
	public void updateLang() {
		LangRU.put(BEAN_NAME, "Исполнители заявки", "Order executors");
	}

	/** {@inheritDoc} */
	@Override
	public int getOrder() {
		return 20;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED, readOnly = true)
	public List<Long> getUserIds(StormEntity se) {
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
					res.addAll(entityManager.createQuery("select e.id from UserEntity e where e.employee.id in (:empIds)", Long.class)
						.setParameter("empIds", empIdList)
						.getResultList());
				}
			}
		}

		return new ArrayList<>(res);
	}

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return c!=null && LogisticsOrder.class.isAssignableFrom(c);
	}

}
