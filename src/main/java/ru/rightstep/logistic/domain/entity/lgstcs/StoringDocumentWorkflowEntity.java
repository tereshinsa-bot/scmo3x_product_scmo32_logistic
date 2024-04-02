package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.storm.base.StormEntity;

import javax.persistence.Entity;
import javax.persistence.Table;


/** Рабочий процесс для Документа исполнения хранения */
@Table(name="lgstcs_storing_document_workflow")
@Entity
public class StoringDocumentWorkflowEntity extends AbstractWorkflowEntity {

	@Override
	public Class<? extends StormEntity> getObjectClass() {
		return StoringDocument.class;
	}

}
