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

@Service(LogisticsOrderAllMembers.BEAN_NAME)
public class LogisticsOrderAllMembers extends ServiceCommon implements IRecipientProvider {
	protected final static String BEAN_NAME = "LogisticsOrderAllMembers";

	/** {@inheritDoc} */
	@Override
	public void updateLang() {
		LangRU.put(BEAN_NAME, "Участники заявки", "Order participants");
	}

	/** {@inheritDoc} */
	@Override
	public int getOrder() {
		return 10;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager="transactionManager", propagation=Propagation.REQUIRED, readOnly = true)
	public List<Long> getUserIds(StormEntity se) {
		Set<Long> res = new HashSet<>();

		if (se!=null) {
			LogisticsOrderEntity o = entityManager.find(LogisticsOrderEntity.class, se.getId());
			if (o!=null) {
				if (o.getCreatedById()!=null) {
					res.add(o.getCreatedById()); //заказчик
				}

				//все исполнители
				IRecipientProvider executorsBean = appContext.getBean(LogisticsOrderExecutors.BEAN_NAME, IRecipientProvider.class);
				if (executorsBean!=null) {
					res.addAll(executorsBean.getUserIds(se));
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
