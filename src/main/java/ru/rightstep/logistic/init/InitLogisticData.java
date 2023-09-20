package ru.rightstep.logistic.init;

import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;
import ru.rightstep.scmo.models.scmo_mdm.ItemType;

import java.util.ArrayList;
import java.util.List;

/** Инициализация данных модуля Логистика */
public class InitLogisticData extends AbstractInitScmoClass {

	@Override
	public int getRank() {
		return 3;
	}

	@Override
	protected void init(String appName) throws Exception {
		log.info("InitLogisticData");

		syncItemType();

		syncItem();
	}

	private void syncItem() {
		List<ItemEntity> list = new ArrayList<>();
		ItemEntity item = new ItemEntity();
		item.setName("Эталонный маршрут");
		item.setDescription("ТМЦ дл ведения эталонных логистических маршрутов");
		ItemTypeEntity itemType = em.createQuery("select e from ItemTypeEntity e where e.name = 'Эталонные маршруты'", ItemTypeEntity.class)
						.getResultStream().findAny().orElse(null);
		item.setItemtype(itemType);
		list.add(item);

		syncICode(ItemEntity.class, "where e.itemtype.name = 'Эталонные маршруты'", list);
	}

	private void syncItemType() {
		List<ItemTypeEntity> list = new ArrayList<>();
		ItemTypeEntity referenceRoutes = new ItemTypeEntity(ItemTypeEntity.Codes.STANDARD_ROUTES, "Эталонные маршруты", "Эталонные маршруты", ItemType.ITEM_TYPE.LOGISTICS_PSEUDOPRODUCTS);
		referenceRoutes.setManufactoryType(ItemType.MANUFACTORY_TYPE.JIT);
		list.add(referenceRoutes);
		ItemTypeEntity logisticLeverage = new ItemTypeEntity(ItemTypeEntity.Codes.LOGISTIC_LEVERAGE, "Логистические плечи", "Логистические плечи", ItemType.ITEM_TYPE.LOGISTICS_PSEUDOPRODUCTS);
		logisticLeverage.setManufactoryType(ItemType.MANUFACTORY_TYPE.JOB);
		list.add(logisticLeverage);
		stdSyncDict(ItemTypeEntity.class, list);
	}
}
