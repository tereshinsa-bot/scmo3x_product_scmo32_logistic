package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

import java.math.BigDecimal;

@StormLang(ru = "Виды логистической заявки", en = "Logistics order types")
@StormEntityConfig(
		defaultOrder =
				@StormDefaultOrder(column = "priority")
		)
public class LogisticsOrderType extends StormEntityJPADict<LogisticsOrderTypeEntity> {

	public static final String LOGISTICS_ORDER_TYPE_BACK_FILTER_JS = "bf().eqUnq('!obsoleted', false).endBf";

	@StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
	@StormLang(ru = "Приоритет", en = "Priority")
	@StormValidator(screenRequired = true, valGE = 1)
	public Integer priority;

	@StormColumn(orderNum = 40)
	@StormLang(ru = "Устаревшая", en = "Obsoleted")
	public Boolean obsoleted = false;

	@StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
	@StormLang(ru = "Время согласования (ч.)", en = "Approval time (h.)")
	@StormValidator(screenRequired = true, valGE = 0)
	@StormJPA("approvalTime")
	public BigDecimal approval_time;

}
