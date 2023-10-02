package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderWorkflowEntity;
import ru.rightstep.scmo.models.scmo_bpm.Workflow;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru="Рабочий процесс для логистической заявки", en="Logistics order workflow")
public class LogisticsOrderWorkflow extends Workflow<LogisticsOrderWorkflowEntity> {

	@Override
	public Class<? extends LogisticsOrderWorkflowEntity> getJPAEntityClass() {
		return LogisticsOrderWorkflowEntity.class;
	}

}
