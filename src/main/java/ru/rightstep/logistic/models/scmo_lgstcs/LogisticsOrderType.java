package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Виды логистической заявки", en = "Logistics order types")
@StormEntityConfig(
		defaultOrder =
				@StormDefaultOrder(column = "priority")
		)
public class LogisticsOrderType extends StormEntityJPADict<LogisticsOrderTypeEntity> {

	@StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
	@StormLang(ru = "Приоритет", en = "Priority")
	@StormValidator(screenRequired = true, valGE = 1)
	public Integer priority;

}
