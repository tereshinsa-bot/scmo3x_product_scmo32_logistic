package ru.rightstep.logistic.models.scmo_bpm.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentStatementLogisticService;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_ppm.PaymentStatement;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;


/** Действие "Документ исполнения оплачен" */
@Service(SetPaidLeverageDocumentActionImpl.NAME)
public class SetPaidLeverageDocumentActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity> {

	public static final String NAME = "SetPaidLeverageDocumentAction";

	@Autowired
	private PaymentStatementLogisticService paymentStatementLogisticService;





	@Override
	public Long getActionClassId() {
		return SyntheticId.build(SetPaidLeverageDocumentActionImpl.class.getSimpleName());
	}

	@Override
	public Class<ActionAbstract<?>> getActionClass() {
		return null;
	}

	@Override
	public boolean isSuitableFor(Class<?> c) {
		return PaymentStatement.class.isAssignableFrom(c);
	}

	@Override
	public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
		if (ScmoTools.isEmptyId(objectId)) {
			return;
		}
	}

	@Override
	public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
		if (ScmoTools.isEmptyId(objectId)) {
			return;
		}
	}

}
