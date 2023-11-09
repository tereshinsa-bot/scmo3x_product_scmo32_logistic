package ru.rightstep.logistic.init;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.FundingSourceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.IncotermEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.FundingSource;
import ru.rightstep.logistic.models.scmo_lgstcs.GoodsOwner;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemPlanningGroupEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;
import ru.rightstep.scmo.models.scmo_mdm.Item;
import ru.rightstep.scmo.models.scmo_mdm.ItemPlanningGroup;
import ru.rightstep.scmo.models.scmo_mdm.ItemType;
import ru.rightstep.scmo.storm.Storm;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Инициализация данных модуля Логистика */
public class InitLogisticData extends AbstractInitScmoClass {

	public static class ClassifierCodes {
		/** Классификатор логистических маршрутов */
		public static final String LOGISTIC_ROUTE = "LOGISTIC_ROUTE";

		/** Классификатор ТМЦ эталонного маршрута */
		public static final String ROUTE_ITEM = "ROUTE_ITEM";

		/** Классификатор ТМЦ плеча эталонного маршрута */
		public static final String VERTEX_ITEM = "VERTEX_ITEM";

		/** Классификатор ревизий плеч маршрутов */
		public static final String VERTEX_REVISION = "VERTEX_REVISION";
	}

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
		syncIncoterms();
		syncItemPlanningGroup();
		syncServiceType();
		syncFundingSource();
		syncGoodsOwner();

		syncItem();

		// Заполнить SingleString для системных записей
		runOnce("#15003", (em)-> Storm.sysRepareSingleString(ServiceType.class, true));
		runOnce("#15162", (em)-> Storm.sysRepareSingleString(FundingSource.class, true));
		runOnce("#15163", (em)-> Storm.sysRepareSingleString(GoodsOwner.class, true));
	}

	private void syncClassifier() {
		em.getTransaction().begin();

		List<ClassifierEntity> existingClassifiers = em.createQuery("select e from ClassifierEntity e", ClassifierEntity.class).getResultList();
		Set<String> existCodes = existingClassifiers.stream().map(ClassifierEntity::getCode).collect(Collectors.toSet());

		ClassifierEntity logistic = new ClassifierEntity(
			ClassifierCodes.LOGISTIC_ROUTE,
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

	private void syncIncoterms() {
		List<IncotermEntity> list = new ArrayList<>();
		list.add(new IncotermEntity("EXW", "Ex works", "Франко завод"));
		list.add(new IncotermEntity("FCA", "Free Carrier", "Франко перевозчик"));
		list.add(new IncotermEntity("FAS", "Free alongside ship", "Свободно вдоль борта"));
		list.add(new IncotermEntity("FOB", "Free on board", "Свободно на борту"));
		list.add(new IncotermEntity("CFR", "Cost & Freight", "Стоимость и фрахт"));
		list.add(new IncotermEntity("CIF", "Cost Insurance and Freight", "Страхование и фрахт"));
		list.add(new IncotermEntity("CIP", "Carriage and Insurance Paid to", "Перевозка и страхование оплачены до"));
		list.add(new IncotermEntity("CPT", "Carriage Paid To", "Перевозка оплачена до"));
		list.add(new IncotermEntity("DAP", "Delivered At Point", "Поставка в пункте"));
		list.add(new IncotermEntity("DPU", "Delivered Named Place Unloaded", "Поставка на место выгрузки"));
		list.add(new IncotermEntity("DDP", "Delivered Duty Paid", "Поставка с уплатой пошлин"));
		stdSyncDict(IncotermEntity.class, list);
	}

	private void syncItemPlanningGroup() {
		List<ItemPlanningGroupEntity> list = new ArrayList<>();
		ItemPlanningGroupEntity itemPlanningGroup = new ItemPlanningGroupEntity();
		itemPlanningGroup.setCode(ItemPlanningGroup.SYSTEM_LOGISTIC_CODE);
		itemPlanningGroup.setName(ItemPlanningGroup.SYSTEM_LOGISTIC_CODE);
		itemPlanningGroup.setRouteRule(Item.PLANNING_ROUTE_RULE_BY_RESTRICTION);
		itemPlanningGroup.setRevisionRule(Item.PLANNING_REV_RULE_BYRESTRICTIONS);
		itemPlanningGroup.setPhantomType(Item.PHANTOM.NOT);
		itemPlanningGroup.setIsCriticalItem(true);
		itemPlanningGroup.setSystem(true);
		list.add(itemPlanningGroup);

		stdSyncDict(ItemPlanningGroupEntity.class, list);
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

	private void syncGoodsOwner() {
		List<GoodsOwnerEntity> list = new ArrayList<>();
		list.add(new GoodsOwnerEntity(GoodsOwnerEntity.Codes.OWN, "Собственное имущество"));
		list.add(new GoodsOwnerEntity(GoodsOwnerEntity.Codes.OTHER, "Иное (указать)"));
		stdSyncDict(GoodsOwnerEntity.class, list);
	}

}
