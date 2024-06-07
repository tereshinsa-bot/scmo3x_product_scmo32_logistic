package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.ShipmentDocumentWorkflowEntity;
import ru.rightstep.scmo.models.scmo_bpm.Workflow;
import ru.rightstep.scmo.storm.annotation.StormLang;

@StormLang(ru="Рабочий процесс для Документа исполнения отгрузки с СВХ", en="Shipment document workflow")
public class ShipmentDocumentWorkflow extends Workflow<ShipmentDocumentWorkflowEntity> {

	@Override
	public Class<? extends ShipmentDocumentWorkflowEntity> getJPAEntityClass() {
		return ShipmentDocumentWorkflowEntity.class;
	}

}
