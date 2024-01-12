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
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.FundingSource;
import ru.rightstep.logistic.models.scmo_lgstcs.GoodsOwner;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.SiteTypeEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.init.InitLogisticData.StatusCodes.*;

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

	public static class StatusCodes {
		/** Статус "Груз не готов" */
		public final static String UNREADY = "UNREADY";
		/** Статус "Ожидание этапа" */
		public final static String WAITING = "WAITING";
		/** Статус "Отгрузка" */
		public final static String SHIPMENT = "SHIPMENT";
		/** Статус "Груз в пути" */
		public final static String ENROUTE = "ENROUTE";
		/** Статус "Промежуточное хранение" */
		public final static String STORING = "STORING";
		/** Статус "Груз доставлен" */
		public final static String DELIVERED = "DELIVERED";
		/** Статус "Груз остановлен" */
		public final static String HALTED = "HALTED";
	}

	@Override
	public int getRank() {
		return 3;
	}

	@Override
	protected void init(String appName) throws Exception {
		log.info("InitLogisticData");

		StatusTransitionService statusTransitionService = applicationContext.getBean(StatusTransitionService.class);

		syncStatuses();
		createDefaultStatusTransition(); // Добавим дополнительные статусы в матрицу переходов
		runOnce("#15705_delete", this::runOnce_deleteStatusTransition);
		statusTransitionService.refreshCache();

		// Добавляем классификаторы
		syncClassifier();

		syncItemType();
		syncSiteType();
		syncIncoterms();
		syncItemPlanningGroup();
		syncServiceType();
		syncFundingSource();
		syncGoodsOwner();
		syncLogisticsOrderType();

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

	private void syncStatuses() {
		List<StatusEntity> list = new ArrayList<>();

		StatusEntity statusUnReady = new StatusEntity(UNREADY, "Груз не готов");
		statusUnReady.setIsNew(true);
		list.add(statusUnReady);

		StatusEntity statusWaiting = new StatusEntity(WAITING, "Ожидание этапа");
		statusWaiting.setIsApproving(true);
		list.add(statusWaiting);

		StatusEntity statusShipment = new StatusEntity(SHIPMENT, "Отгрузка");
		statusShipment.setIsApproved(true);
		list.add(statusShipment);

		StatusEntity statusEnRoute = new StatusEntity(ENROUTE, "Груз в пути");
		statusEnRoute.setIsProcessing(true);
		list.add(statusEnRoute);
		StatusEntity statusStoring = new StatusEntity(STORING, "Промежуточное хранение");
		statusStoring.setIsProcessing(true);
		list.add(statusStoring);

		StatusEntity statusDelivered = new StatusEntity(DELIVERED, "Груз доставлен");
		statusDelivered.setIsCompleted(true);
		list.add(statusDelivered);

		StatusEntity statusHalted = new StatusEntity(HALTED, "Груз остановлен");
		statusHalted.setIsStopped(true);
		list.add(statusHalted);

		stdSyncDict(StatusEntity.class, list);
	}

	private void createDefaultStatusTransition() {

		List<CreateTransitionByNames> lst = new ArrayList<>();

		// Ревизия маршрута
		List<StatusTransition.ENTITIES> entityNamesRR = Arrays.asList(StatusTransition.ENTITIES.ROUTEREVISIONLOG);
		for (StatusTransition.ENTITIES entity : entityNamesRR) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, Status.NEW));

			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.APPROVED));
			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, Status.OBSOLETE, Status.NEW));
		}

		// Заход
		List<StatusTransition.ENTITIES> entityNamesJS = Arrays.asList(StatusTransition.ENTITIES.JOBSTEPLOG);
		for (StatusTransition.ENTITIES entity : entityNamesJS) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, Status.NEW));

			lst.add(new CreateTransitionByNames(entityName, Status.NEW, WAITING));
			lst.add(new CreateTransitionByNames(entityName, Status.NEW, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, Status.NEW, HALTED));

			lst.add(new CreateTransitionByNames(entityName, WAITING, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, WAITING, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, DELIVERED));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, HALTED));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, ENROUTE, STORING));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, DELIVERED));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, HALTED));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, STORING, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, STORING, DELIVERED));
			lst.add(new CreateTransitionByNames(entityName, STORING, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, HALTED, UNREADY));
			lst.add(new CreateTransitionByNames(entityName, HALTED, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, HALTED, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, HALTED, STORING));
			lst.add(new CreateTransitionByNames(entityName, HALTED, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, UNREADY, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, UNREADY, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, UNREADY, HALTED));
		}

		// Документ исполнения
		List<StatusTransition.ENTITIES> entityNamesTD = Arrays.asList(StatusTransition.ENTITIES.TRANSPORTATIONDOCUMENT);
		for (StatusTransition.ENTITIES entity : entityNamesTD) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, WAITING));

			lst.add(new CreateTransitionByNames(entityName, WAITING, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, WAITING, UNREADY));
			lst.add(new CreateTransitionByNames(entityName, WAITING, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, UNREADY, SHIPMENT));

			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, UNREADY));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, STORING));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, DELIVERED));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, HALTED));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, ENROUTE, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, STORING));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, DELIVERED));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, HALTED));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, STORING, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, STORING, DELIVERED));
			lst.add(new CreateTransitionByNames(entityName, STORING, HALTED));
			lst.add(new CreateTransitionByNames(entityName, STORING, Status.OBSOLETE));

			lst.add(new CreateTransitionByNames(entityName, HALTED, UNREADY));
			lst.add(new CreateTransitionByNames(entityName, HALTED, SHIPMENT));
			lst.add(new CreateTransitionByNames(entityName, HALTED, ENROUTE));
			lst.add(new CreateTransitionByNames(entityName, HALTED, STORING));
			lst.add(new CreateTransitionByNames(entityName, HALTED, Status.OBSOLETE));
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

	private void syncLogisticsOrderType() {
		List<LogisticsOrderTypeEntity> list = new ArrayList<>();
		list.add(new LogisticsOrderTypeEntity(LogisticsOrderTypeEntity.Codes.EMERGENCY, "Аварийная"));
		list.add(new LogisticsOrderTypeEntity(LogisticsOrderTypeEntity.Codes.PLANNED, "Плановая"));
		list.add(new LogisticsOrderTypeEntity(LogisticsOrderTypeEntity.Codes.UNPLANNED, "Внеплановая"));
		stdSyncDict(LogisticsOrderTypeEntity.class, list);
	}

	/** Удалить лишние переходы статусов */
	private void runOnce_deleteStatusTransition(EntityManager em) {
		em.createQuery("delete from StatusTransitionEntity where entityName in (:entityNames) and system = false")
			.setParameter("entityNames", Arrays.asList(StatusTransition.ENTITIES.JOBSTEP, StatusTransition.ENTITIES.ROUTEREVISION))
			.executeUpdate();
	}

}
