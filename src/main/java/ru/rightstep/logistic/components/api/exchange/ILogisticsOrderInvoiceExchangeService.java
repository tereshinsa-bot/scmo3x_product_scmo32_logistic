package ru.rightstep.logistic.components.api.exchange;

import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderInvoiceModel;

public interface ILogisticsOrderInvoiceExchangeService {
	void updateElement(LogisticsOrderInvoiceModel line, Long id, Long appId, Long userId) throws Exception;

	Long createElement(LogisticsOrderInvoiceModel line, int index, Long appId, Long userId) throws Exception;
}
