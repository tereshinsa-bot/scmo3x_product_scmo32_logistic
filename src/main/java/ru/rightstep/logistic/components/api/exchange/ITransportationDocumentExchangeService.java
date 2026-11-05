package ru.rightstep.logistic.components.api.exchange;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.components.api.exchange.models.TransportationDocumentModel;

import jakarta.persistence.EntityManager;
import java.util.List;

public interface ITransportationDocumentExchangeService {
	void updateElement(TransportationDocumentModel line, Long id, Long appId, Long userId) throws Exception;

	Long createElement(TransportationDocumentModel line, int index, Long appId, Long userId) throws Exception;

	void afterFillModelList(Long appId, EntityManager em, List<? extends EntityBase> lstE, List<? extends TransportationDocumentModel> lstM);
}
