package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

@StormLang(ru = "Собственник имущества", en = "Goods owner")
public class GoodsOwner extends StormEntityJPADict<GoodsOwnerEntity> {

}
