package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentWorkflowEntity;
import ru.rightstep.scmo.models.scmo_bpm.Workflow;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru="Рабочий процесс для Документа исполнения", en="Transportation document workflow")
public class TransportationDocumentWorkflow extends Workflow<TransportationDocumentWorkflowEntity> {

	@Override
	public Class<? extends TransportationDocumentWorkflowEntity> getJPAEntityClass() {
		return TransportationDocumentWorkflowEntity.class;
	}

}
