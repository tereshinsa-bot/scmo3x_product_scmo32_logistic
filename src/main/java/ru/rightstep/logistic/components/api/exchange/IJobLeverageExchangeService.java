package ru.rightstep.logistic.components.api.exchange;

import ru.rightstep.logistic.components.api.exchange.models.JobLeverageModel;

public interface IJobLeverageExchangeService {
	void updateElement(JobLeverageModel line, Long id, Long appId, Long userId) throws Exception;

	Long createElement(JobLeverageModel line, int index, Long appId, Long userId) throws Exception;
}
