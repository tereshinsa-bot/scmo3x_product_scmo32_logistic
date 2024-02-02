package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.MultipurposeHaulDocumentWorkflowEntity;
import ru.rightstep.scmo.models.scmo_bpm.Workflow;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru="Рабочий процесс для Документа исполнения универсального плеча", en="Multipurpose haul document workflow")
public class MultipurposeHaulDocumentWorkflow extends Workflow<MultipurposeHaulDocumentWorkflowEntity> {

	@Override
	public Class<? extends MultipurposeHaulDocumentWorkflowEntity> getJPAEntityClass() {
		return MultipurposeHaulDocumentWorkflowEntity.class;
	}

}
