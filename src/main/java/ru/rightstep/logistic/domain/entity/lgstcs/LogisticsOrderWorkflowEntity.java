package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.Entity;
import javax.persistence.Table;

import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.storm.base.StormEntity;


/** Рабочий процесс для Логистической заявки. */
@Table(name="lgstcs_logisticsorder_workflow")
@Entity
public class LogisticsOrderWorkflowEntity extends AbstractWorkflowEntity {

	@Override
	public Class<? extends StormEntity> getObjectClass() {
		return LogisticsOrder.class;
	}

}
