package ru.rightstep.logistic.init;

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.FundingSourceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;
import ru.rightstep.scmo.models.scmo_mdm.ItemType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Инициализация данных модуля Логистика */
public class InitLogisticData extends AbstractInitScmoClass {

	@Override
	public int getRank() {
		return 3;
	}

	@Override
	protected void init(String appName) throws Exception {
		log.info("InitLogisticData");

		// Добавляем классификаторы
		syncClassifier();

		syncItemType();
		syncServiceType();
		syncFundingSource();

		syncItem();
	}

	private void syncClassifier() {
		em.getTransaction().begin();

		List<ClassifierEntity> existingClassifiers = em.createQuery("select e from ClassifierEntity e", ClassifierEntity.class).getResultList();
		Set<String> existCodes = existingClassifiers.stream().map(ClassifierEntity::getCode).collect(Collectors.toSet());

		ClassifierEntity logistic = new ClassifierEntity(
			"LOGISTIC_ROUTE",
			"Конфигуратор логистического маршрута",
			"Конфигуратор логистического маршрута",
			0);
		addClassifierIfNotExist(logistic, existCodes);

		em.getTransaction().commit();
	}

	private boolean addClassifierIfNotExist(ClassifierEntity element, Set<String> existCodes) {
		if (!existCodes.contains(element.getCode())){
			em.persist(element);
			return true;
		}
		return false;
	}

	private void syncItem() {
		List<ItemEntity> list = new ArrayList<>();
		ItemEntity item = new ItemEntity();
		item.setName("Эталонный маршрут");
		item.setCode(ItemTypeEntity.Codes.STANDARD_ROUTES);
		item.setDescription("ТМЦ для ведения эталонных логистических маршрутов");
		ItemTypeEntity itemType = em.createQuery("select e from ItemTypeEntity e where e.code = 'STANDARD_ROUTES'", ItemTypeEntity.class)
						.getResultStream().findAny().orElse(null);
		item.setItemtype(itemType);
		list.add(item);

		syncICode(ItemEntity.class, "where e.itemtype.code = '" + ItemTypeEntity.Codes.STANDARD_ROUTES + "'", list);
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

	private void syncServiceType() {
		List<ServiceTypeEntity> list = new ArrayList<>();
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.CUSTOMS_CLEARANCE, "Таможенное оформление", "Таможенное оформление"));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.INSURANCE, "Страхование", "Страхование"));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.INTERNATIONAL_TRANSPORTATION, "Транспортировка м/н", "Транспортировка м/н"));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.RF_TRANSPORTATION, "Транспортировка РФ", "Транспортировка РФ"));
		stdSyncDict(ServiceTypeEntity.class, list);
	}

	private void syncFundingSource() {
		List<FundingSourceEntity> list = new ArrayList<>();
		list.add(new FundingSourceEntity(FundingSourceEntity.Codes.OWN_FUNDS, "Собственные средства"));
		list.add(new FundingSourceEntity(FundingSourceEntity.Codes.STATE_CONTRACT, "Госконтракт"));
		list.add(new FundingSourceEntity(FundingSourceEntity.Codes.ASSET_CONTRIBUTION, "Имущественный взнос"));
		list.add(new FundingSourceEntity(FundingSourceEntity.Codes.BUYER_EXPENSE, "За счет покупателя (контрагента)"));
		list.add(new FundingSourceEntity(FundingSourceEntity.Codes.OTHER, "Иное (указать)"));
		stdSyncDict(FundingSourceEntity.class, list);
	}

}
