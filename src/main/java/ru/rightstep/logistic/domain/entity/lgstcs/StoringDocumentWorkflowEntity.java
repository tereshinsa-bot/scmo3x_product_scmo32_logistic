package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.storm.base.StormEntity;

import javax.persistence.Entity;
import javax.persistence.Table;


/** Рабочий процесс для Документа исполнения хранения */
@Entity
@Table(name="lgstcs_storing_document_workflow")
@OnDelete(action = OnDeleteAction.CASCADE)
public class StoringDocumentWorkflowEntity extends AbstractWorkflowEntity {

	@Override
	public Class<? extends StormEntity> getObjectClass() {
		return StoringDocument.class;
	}

}
