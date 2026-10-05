package ru.rightstep.logistic.components.api.exchange;

import ru.rightstep.logistic.components.api.exchange.models.TransportationDocumentModel;

public interface ITransportationDocumentExchangeService {
	void updateElement(TransportationDocumentModel line, Long id, Long appId, Long userId) throws Exception;

	Long createElement(TransportationDocumentModel line, int index, Long appId, Long userId) throws Exception;
}
