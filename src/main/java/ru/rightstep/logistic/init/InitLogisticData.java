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
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.SiteTypeEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.util.*;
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

		// Добавим дополнительные статусы в матрицу переходов
		createDefaultStatusTransition();

		// Добавляем классификаторы
		syncClassifier();

		syncItemType();
		syncSiteType();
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
		runOnce("delete_menu_mTypeOfDemand", (em)-> deleteMenu("mTypeOfDemand"));
	}

	//Вспомогательный класс для заполнения дефолтовой матрицы переходов.
	private static class CreateTransitionByNames {

		private String entityName;
		private String statusFromName;
		private String statusToName;

		private CreateTransitionByNames(String entityName, String statusFromName, String statusToName) {
			this.entityName = entityName;
			this.statusFromName = statusFromName;
			this.statusToName = statusToName;
		}
	}

	private void createDefaultStatusTransition() {

		List<CreateTransitionByNames> lst = new ArrayList<>();

		List<StatusTransition.ENTITIES> entityNames = Arrays.asList(StatusTransition.ENTITIES.ROUTEREVISION);
		for (StatusTransition.ENTITIES entity : entityNames) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, Status.NEW));

			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.APPROVED));
			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, Status.OBSOLETE, Status.NEW));
		}

		Map<String, StatusEntity> statusMap = new HashMap<>();
		List<StatusEntity> statuses = em.createQuery("select e from StatusEntity e where e.code IS NOT NULL", StatusEntity.class).getResultList();
		for (StatusEntity s:statuses) {
			statusMap.put(s.getCode(), s);
		}

		em.getTransaction().begin();

		List<StatusTransitionEntity> statusTransitions = em.createQuery("select e from StatusTransitionEntity e", StatusTransitionEntity.class).getResultList();
		Map<String,StatusTransitionEntity> mapExistsStatusTransitionsCodes = new HashMap<>();
		List<Long> statusTransitionsIds = new ArrayList<>();
		for (StatusTransitionEntity st:statusTransitions) {
			if (st.getEntityName()==null || st.getStatusTo() == null)
				continue;

			String code = String.join("_", st.getEntityName().name().toUpperCase(), (st.getStatusFrom() == null ? StormEntity.STR_EMPTY : st.getStatusFrom().getId().toString()), st.getStatusTo().getId().toString());
			mapExistsStatusTransitionsCodes.put(code, st);
		}

		for (CreateTransitionByNames entry : lst) {
			StatusEntity statusFrom = null;
			if (entry.statusFromName != null) {
				statusFrom = statusMap.get(entry.statusFromName);
			}
			StatusEntity statusTo = statusMap.get(entry.statusToName);

			if (statusTo==null)
				continue;

			String code = String.join("_", entry.entityName.toUpperCase(), (statusFrom == null ? StormEntity.STR_EMPTY : statusFrom.getId().toString()) , statusTo.getId().toString());

			if (mapExistsStatusTransitionsCodes.containsKey(code)) {
				StatusTransitionEntity st = mapExistsStatusTransitionsCodes.get(code);
				if (!st.isSystem()) {
					st.setSystem(true); // Теперь переход стал системным
				}
				statusTransitionsIds.add(st.getId());
				continue;
			}

			StatusTransitionEntity newStatusTransition = new StatusTransitionEntity();
			newStatusTransition.setEntityName(StatusTransition.ENTITIES.valueOf(entry.entityName));
			newStatusTransition.setStatusFrom(statusFrom);
			newStatusTransition.setStatusTo(statusTo);
			newStatusTransition.setSystem(true);

			em.persist(newStatusTransition);

			mapExistsStatusTransitionsCodes.put(code, newStatusTransition);
			statusTransitionsIds.add(newStatusTransition.getId());
		}
		//Удалить лишние переходы статусов
		List<StatusTransitionEntity> statusTransitionsToRemove = em
			.createQuery("select e from StatusTransitionEntity e " +
				"where e.entityName in (:entityNames) and e.id not in (:ids) and e.system = true", StatusTransitionEntity.class)
			.setParameter("entityNames", entityNames)
			.setParameter("ids", statusTransitionsIds)
			.getResultList();
		for (StatusTransitionEntity st:statusTransitionsToRemove) {
			em.remove(st);
		}

		em.getTransaction().commit();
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

	private void syncSiteType() {
		List<SiteTypeEntity> list = new ArrayList<>();
		list.add(new SiteTypeEntity("LOGISTIC", "Логистическая площадка", "Логистическая площадка", SiteType.SITE_TYPE.LOGISTIC_SITE));
		stdSyncDict(SiteTypeEntity.class, list);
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
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.STORING, "Хранение", "Хранение"));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.MULTIPURPOSE_HAUL_ROUTE, "Универсальное плечо", "Универсальное плечо"));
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
