package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Виды логистической заявки", en = "Logistics order types")
public class LogisticsOrderType extends StormEntityJPADict<LogisticsOrderTypeEntity> {
}
