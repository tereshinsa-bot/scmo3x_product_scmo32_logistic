package ru.rightstep.logistic.components.api.exchange;

import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderPackagesModel;

public interface ILogisticsOrderPackagesExchangeService {
	void updateElement(LogisticsOrderPackagesModel line, Long id, Long appId, Long userId) throws Exception;

	Long createElement(LogisticsOrderPackagesModel line, int index, Long appId, Long userId) throws Exception;
}
