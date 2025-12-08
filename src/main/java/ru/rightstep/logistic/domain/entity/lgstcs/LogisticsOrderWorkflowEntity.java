package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.Entity;
import javax.persistence.Table;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.storm.base.StormEntity;


/** Рабочий процесс для Логистической заявки. */
@Entity
@Table(name="lgstcs_logisticsorder_workflow")
@OnDelete(action = OnDeleteAction.CASCADE)
public class LogisticsOrderWorkflowEntity extends AbstractWorkflowEntity {

	@Override
	public Class<? extends StormEntity> getObjectClass() {
		return LogisticsOrder.class;
	}

}
