package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import ru.rightstep.logistic.models.scmo_lgstcs.ShipmentDocument;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.storm.base.StormEntity;

import javax.persistence.Entity;
import javax.persistence.Table;


/** Рабочий процесс для Документа исполнения отгрузки с СВХ */
@Entity
@Table(name="lgstcs_shipment_document_workflow")
@OnDelete(action = OnDeleteAction.CASCADE)
public class ShipmentDocumentWorkflowEntity extends AbstractWorkflowEntity {

	@Override
	public Class<? extends StormEntity> getObjectClass() {
		return ShipmentDocument.class;
	}

}
