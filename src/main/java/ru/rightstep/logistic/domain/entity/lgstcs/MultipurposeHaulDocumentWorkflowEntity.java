package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.storm.base.StormEntity;

import javax.persistence.Entity;
import javax.persistence.Table;


/** Рабочий процесс для Документа исполнения универсального плеча */
@Table(name="lgstcs_multipurposehaul_document_workflow")
@Entity
public class MultipurposeHaulDocumentWorkflowEntity extends AbstractWorkflowEntity {

	@Override
	public Class<? extends StormEntity> getObjectClass() {
		return MultipurposeHaulDocument.class;
	}

}
