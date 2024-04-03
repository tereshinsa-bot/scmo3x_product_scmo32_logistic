package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.StoringDocumentWorkflowEntity;
import ru.rightstep.scmo.models.scmo_bpm.Workflow;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru="Рабочий процесс для Документа исполнения хранения", en="Storing document workflow")
public class StoringDocumentWorkflow extends Workflow<StoringDocumentWorkflowEntity> {

	@Override
	public Class<? extends StoringDocumentWorkflowEntity> getJPAEntityClass() {
		return StoringDocumentWorkflowEntity.class;
	}

}
