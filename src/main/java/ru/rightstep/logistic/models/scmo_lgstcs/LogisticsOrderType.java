package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@StormLang(ru = "Виды логистической заявки", en = "Logistics order types")
@StormEntityConfig(
        defaultOrder = {
                @StormDefaultOrder(column = "number")
        })
public class LogisticsOrderType extends StormEntityJPADict<LogisticsOrderTypeEntity> {

        @StormColumn(orderNum = 10, useOnTable = false)
        public String number;
}
