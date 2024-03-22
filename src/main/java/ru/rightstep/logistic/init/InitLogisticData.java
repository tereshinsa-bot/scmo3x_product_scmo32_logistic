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

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.commons.io.IOUtils;
import org.springframework.core.io.Resource;

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.ClassFindUtils;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.MultipurposeHaulLog;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntity;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntityRef;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.SiteTypeEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.load.MetaEntityRefModel;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;

import javax.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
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
		/** Статус "Исполнение" */
		public final static String EXECUTION = "EXECUTION";
		/** Статус "Корректировка" */
		public final static String ADJUSTMENT = "ADJUSTMENT";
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

		syncMetaEntityRef();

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

		runOnce("#15282", em->{
			setupSystemTabs(LogisticsOrder.class, true, true, true);
			setupSystemTabs(TransportationLog.class, true, false, false);
			setupSystemTabs(MultipurposeHaulLog.class, true, false, false);
		});

		/** Заполнение поля "РД доставки" (dateCalcEnd) в документах исполнения */
		runOnce("#15874", (em)-> runOnce_15874(em));
	}

	//Вспомогательный класс для заполнения дефолтовой матрицы переходов.
	private static class CreateTransitionByNames {

		private String entityName;
		private String statusFromName;
		private String statusToName;
		private Integer priority;

		private CreateTransitionByNames(String entityName, String statusFromName, String statusToName, Integer priority) {
			this.entityName = entityName;
			this.statusFromName = statusFromName;
			this.statusToName = statusToName;
			this.priority = priority;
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

		StatusEntity statusExecution = new StatusEntity(EXECUTION, "Исполнение");
		statusHalted.setIsProcessing(true);
		list.add(statusExecution);

		StatusEntity statusAdjustment = new StatusEntity(ADJUSTMENT, "Корректировка");
		statusHalted.setIsProcessing(true);
		list.add(statusAdjustment);

		stdSyncDict(StatusEntity.class, list);
	}

	private void createDefaultStatusTransition() {

		List<CreateTransitionByNames> lst = new ArrayList<>();

		// Ревизия маршрута
		List<StatusTransition.ENTITIES> entityNamesRR = Arrays.asList(StatusTransition.ENTITIES.ROUTEREVISIONLOG);
		for (StatusTransition.ENTITIES entity : entityNamesRR) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, Status.NEW, 1));

			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.APPROVED, 1));
			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.OBSOLETE, 2));

			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.OBSOLETE, 1));

			lst.add(new CreateTransitionByNames(entityName, Status.OBSOLETE, Status.NEW, 1));
		}

		// Заход
		List<StatusTransition.ENTITIES> entityNamesJS = Arrays.asList(StatusTransition.ENTITIES.JOBSTEPLOG);
		for (StatusTransition.ENTITIES entity : entityNamesJS) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, Status.NEW, 1));

			lst.add(new CreateTransitionByNames(entityName, Status.NEW, Status.APPROVING, 1));

			lst.add(new CreateTransitionByNames(entityName, Status.APPROVING, Status.NEW, 1));
			lst.add(new CreateTransitionByNames(entityName, Status.APPROVING, Status.APPROVED, 2));

			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.NEW, 1));
			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.APPROVING, 2));
			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.PROCESSING, 3));
			lst.add(new CreateTransitionByNames(entityName, Status.APPROVED, Status.OBSOLETE, 4));

			lst.add(new CreateTransitionByNames(entityName, Status.PROCESSING, Status.APPROVED, 1));
			lst.add(new CreateTransitionByNames(entityName, Status.PROCESSING, Status.COMPLETED, 2));
			lst.add(new CreateTransitionByNames(entityName, Status.PROCESSING, Status.STOPPED, 3));
			lst.add(new CreateTransitionByNames(entityName, Status.PROCESSING, Status.OBSOLETE, 4));

			lst.add(new CreateTransitionByNames(entityName, Status.COMPLETED, Status.PROCESSING, 1));

			lst.add(new CreateTransitionByNames(entityName, Status.STOPPED, Status.PROCESSING, 1));
		}

		// Документ исполнения транспортировки
		List<StatusTransition.ENTITIES> entityNamesTD = Arrays.asList(StatusTransition.ENTITIES.TRANSPORTATIONDOCUMENT);
		for (StatusTransition.ENTITIES entity : entityNamesTD) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, WAITING, 1));

			lst.add(new CreateTransitionByNames(entityName, WAITING, SHIPMENT, 1));
			lst.add(new CreateTransitionByNames(entityName, WAITING, UNREADY, 2));
			lst.add(new CreateTransitionByNames(entityName, WAITING, Status.OBSOLETE, 3));

			lst.add(new CreateTransitionByNames(entityName, UNREADY, SHIPMENT, 1));

			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, UNREADY, 1));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, ENROUTE, 2));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, STORING, 3));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, DELIVERED, 4));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, HALTED, 5));
			lst.add(new CreateTransitionByNames(entityName, SHIPMENT, Status.OBSOLETE, 6));

			lst.add(new CreateTransitionByNames(entityName, ENROUTE, SHIPMENT, 1));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, STORING, 2));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, DELIVERED, 3));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, HALTED, 4));
			lst.add(new CreateTransitionByNames(entityName, ENROUTE, Status.OBSOLETE, 5));

			lst.add(new CreateTransitionByNames(entityName, STORING, ENROUTE, 1));
			lst.add(new CreateTransitionByNames(entityName, STORING, DELIVERED, 2));
			lst.add(new CreateTransitionByNames(entityName, STORING, HALTED, 3));
			lst.add(new CreateTransitionByNames(entityName, STORING, Status.OBSOLETE, 4));

			lst.add(new CreateTransitionByNames(entityName, HALTED, UNREADY, 1));
			lst.add(new CreateTransitionByNames(entityName, HALTED, SHIPMENT, 2));
			lst.add(new CreateTransitionByNames(entityName, HALTED, ENROUTE, 3));
			lst.add(new CreateTransitionByNames(entityName, HALTED, STORING, 4));
			lst.add(new CreateTransitionByNames(entityName, HALTED, Status.OBSOLETE, 6));
		}

		// Документ исполнения универсального плеча
		List<StatusTransition.ENTITIES> entityNamesMHD = Arrays.asList(StatusTransition.ENTITIES.MULTIPURPOSEHAULDOCUMENT);
		for (StatusTransition.ENTITIES entity : entityNamesMHD) {
			String entityName = entity.name();

			lst.add(new CreateTransitionByNames(entityName, null, WAITING, 1));

			lst.add(new CreateTransitionByNames(entityName, WAITING, EXECUTION, 1));
			lst.add(new CreateTransitionByNames(entityName, WAITING, Status.STOPPED, 2));
			lst.add(new CreateTransitionByNames(entityName, WAITING, Status.OBSOLETE, 3));
			lst.add(new CreateTransitionByNames(entityName, WAITING, ADJUSTMENT, 4));

			lst.add(new CreateTransitionByNames(entityName, EXECUTION, ADJUSTMENT, 1));
			lst.add(new CreateTransitionByNames(entityName, EXECUTION, Status.COMPLETED, 2));
			lst.add(new CreateTransitionByNames(entityName, EXECUTION, Status.OBSOLETE, 3));
			lst.add(new CreateTransitionByNames(entityName, EXECUTION, Status.STOPPED, 4));

			lst.add(new CreateTransitionByNames(entityName, ADJUSTMENT, EXECUTION, 1));
			lst.add(new CreateTransitionByNames(entityName, ADJUSTMENT, Status.COMPLETED, 2));

			lst.add(new CreateTransitionByNames(entityName, Status.STOPPED, EXECUTION, 1));
			lst.add(new CreateTransitionByNames(entityName, Status.STOPPED, ADJUSTMENT, 2));
			lst.add(new CreateTransitionByNames(entityName, Status.STOPPED, Status.COMPLETED, 3));
			lst.add(new CreateTransitionByNames(entityName, Status.STOPPED, Status.OBSOLETE, 4));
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

			if (statusTo==null) {
				continue;
			}

			String code = String.join("_", entry.entityName.toUpperCase(), (statusFrom == null ? StormEntity.STR_EMPTY : statusFrom.getId().toString()) , statusTo.getId().toString());

			StatusTransition.ENTITIES entityName = StatusTransition.ENTITIES.valueOf(entry.entityName);
			// Проверка наличия по ключу entity_name, status_from_id, priority
			StatusEntity finalStatusFrom = statusFrom;
			StatusTransitionEntity existsStatusTransitionEntity = statusTransitions
				.stream()
				.filter((e)
					-> (!mapExistsStatusTransitionsCodes.containsKey(code) || !Objects.equals(e, mapExistsStatusTransitionsCodes.get(code)))
					&& Objects.equals(e.getEntityName(),entityName)
					&& Objects.equals(e.getStatusFrom(),finalStatusFrom)
					&& Objects.equals(e.getPriority(),entry.priority)
				)
				.findAny()
				.orElse(null)
				;
			if (existsStatusTransitionEntity != null) {
				/**
				 * Нашли по ключу entity_name, status_from_id, priority переход - снимаем признак СИСТЕМНЫЙ и меняем приоритет на отрицательный.
				 * По признаку несистемности и отрицательного приоритета потом установится правильный приоритет и системность.
				 */
				String entityNameRU = LangRU.get(StormEntity.entityColonPrefix(StatusTransition.class, "entity_name") + entityName.name());
				String msg = String.format(
					"При обработке перехода объекта \"%s\" из статуса \"%s\" в статус \"%s\" с приоритетом %d"
						+ " попался переход из статуса \"%s\" в статус \"%s\" с таким же приоритетом %d.",
					entityNameRU,
					(statusFrom == null ? StormEntity.STR_EMPTY : statusFrom.getName()),
					statusTo.getName(),
					entry.priority,
					(existsStatusTransitionEntity.getStatusFrom() == null ? StormEntity.STR_EMPTY : existsStatusTransitionEntity.getStatusFrom().getName()),
					existsStatusTransitionEntity.getStatusTo().getName(),
					existsStatusTransitionEntity.getPriority()
				);
				log.warn(msg);
				// У всех последующих переходов меняем приоритет и системность
				statusTransitions.stream()
					.filter((e)
						-> Objects.equals(e.getEntityName(),entityName)
						&& Objects.equals(e.getStatusFrom(),finalStatusFrom)
						&& e.getPriority() > existsStatusTransitionEntity.getPriority()
					)
					.forEach((e) -> {
						e.setSystem(false);
						if (e.getPriority() > 0) {
							e.setPriority(100 * (0 - e.getPriority()));
						}
					});
				// У найденого тоже меняем приоритет и системность
				existsStatusTransitionEntity.setSystem(false);
				if (existsStatusTransitionEntity.getPriority() > 0) {
					existsStatusTransitionEntity.setPriority(100 * (0 - existsStatusTransitionEntity.getPriority()));
				}
				// Все изменения сразу сбрасываем в базу
				em.flush();
			}

			if (mapExistsStatusTransitionsCodes.containsKey(code)) {
				StatusTransitionEntity st = mapExistsStatusTransitionsCodes.get(code);
				if (!st.isSystem()) {
					st.setSystem(true); // Теперь переход стал системным
					if (st.getPriority() < 0 || !Objects.equals(st.getPriority(),entry.priority)) {
						// Если приоритет отрицательный, значит сработала проверка на дубли переходов и теперь переход надо установить в свой приоритет
						st.setPriority(entry.priority);
					}
				}
				statusTransitionsIds.add(st.getId());
				continue;
			}

			StatusTransitionEntity newStatusTransition = new StatusTransitionEntity();
			newStatusTransition.setEntityName(entityName);
			newStatusTransition.setStatusFrom(statusFrom);
			newStatusTransition.setStatusTo(statusTo);
			newStatusTransition.setSystem(true);
			newStatusTransition.setPriority(entry.priority);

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
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.CUSTOMS_CLEARANCE, "Таможенное оформление", "Таможенное оформление", ServiceType.LEVERAGE_TYPE.CUSTOMS));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.INSURANCE, "Страхование", "Страхование", ServiceType.LEVERAGE_TYPE.MULTIPURPOSE));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.INTERNATIONAL_TRANSPORTATION, "Транспортировка м/н", "Транспортировка м/н", ServiceType.LEVERAGE_TYPE.TRANSPORT));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.RF_TRANSPORTATION, "Транспортировка РФ", "Транспортировка РФ", ServiceType.LEVERAGE_TYPE.TRANSPORT));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.STORING, "Хранение", "Хранение", ServiceType.LEVERAGE_TYPE.STORING));
		list.add(new ServiceTypeEntity(ServiceTypeEntity.Codes.MULTIPURPOSE_HAUL_ROUTE, "Универсальное плечо", "Универсальное плечо", ServiceType.LEVERAGE_TYPE.MULTIPURPOSE));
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
		list.add(new LogisticsOrderTypeEntity(LogisticsOrderTypeEntity.Codes.URGENT, "Срочная", 1));
		list.add(new LogisticsOrderTypeEntity(LogisticsOrderTypeEntity.Codes.EMERGENCY, "Аварийная", 2));
		list.add(new LogisticsOrderTypeEntity(LogisticsOrderTypeEntity.Codes.PLANNED, "Стандартная", 3));
		stdSyncDict(LogisticsOrderTypeEntity.class, list);
	}

	/** Удалить лишние переходы статусов */
	private void runOnce_deleteStatusTransition(EntityManager em) {
		em.createQuery("delete from StatusTransitionEntity where entityName in (:entityNames) and system = false")
			.setParameter("entityNames", Arrays.asList(StatusTransition.ENTITIES.JOBSTEP, StatusTransition.ENTITIES.ROUTEREVISION))
			.executeUpdate();
	}

	/**
	 * Синхронизация контекстных переходов
	 *
	 * Префикс backFilter в параметрах контекстного перехода укажет, что значение нужно взять из bf адресной строки
	 * (на формах документов там находятся bprocess_code), на основе которых можно подфильтровать
	 * */
	private void syncMetaEntityRef() throws Exception {
		//Формируем эталонный список из файла
		Resource[] resArr = ClassFindUtils.getInstance().getResourcesByPattern("classpath*:logistic/init/MetaEntityRef.json");
		if (resArr.length==0) return;
		String data = IOUtils.toString(resArr[0].getInputStream(), StandardCharsets.UTF_8);

		List<MetaEntityRefModel> refs = new ArrayList<>();
		List<JsonNode> rawList = JsonHelper.JSON2List(data);
		for (JsonNode node:rawList){
			if (node.isObject()){
				MetaEntityRefModel refModel = JsonHelper.jsonNodeToObject(node, MetaEntityRefModel.class);
				refs.add(refModel);
			}
		}

		em.getTransaction().begin();
		List<StormMetaEntityRef> lst = em.createQuery("select e from StormMetaEntityRef e", StormMetaEntityRef.class).getResultList();
		Map<String, StormMetaEntityRef> existKeysMap = new HashMap<>();
		for (StormMetaEntityRef ref:lst) {
			Class<? extends StormEntity> c = MetaEntity.getClassByMetaEntityId(ref.getEntity().getId());
			if (c==null) {
				em.remove(ref);
				continue;
			}
			String moen = StormEntity.entityFullName(c);
			String key = String.join("_", moen, ref.getName());
			existKeysMap.put(key, ref);
		}
		for (MetaEntityRefModel refModel: refs) {
			String key =  String.join("_", refModel.getEntity(), refModel.getName());
			Class<? extends StormEntity> c = null;
			try {
				c = StormEntity.getStormEntityClass(refModel.getEntity());
			}
			catch (ClassNotFoundException e) {
				log.error(e.getLocalizedMessage(), e);
				continue;
			}

			StormMetaEntityRef ref = existKeysMap.get(key);
			if (ref==null) {
				MetaEntity me = MetaEntity.getForEntityClass(c);

				ref = new StormMetaEntityRef();
				ref.setEntity(em.getReference(StormMetaEntity.class, me.id));
				ref.setName(refModel.getName());
				em.persist(ref);
			}

			if (!Objects.equals(ref.getOrderNum(), refModel.getOrderNum()))
				ref.setOrderNum(refModel.getOrderNum());

			if (!Objects.equals(ref.getUrl(), refModel.getUrl()))
				ref.setUrl(refModel.getUrl());

			if (!Objects.equals(ref.getInNewTab(), refModel.getInNewTab()))
				ref.setInNewTab(refModel.getInNewTab());

			if (!Objects.equals(ref.getUseAsAction(), refModel.getUseAsAction()))
				ref.setUseAsAction(refModel.getUseAsAction());

			if (ref.getTargetEntity()!=null && refModel.getTargetEntity()==null)
				ref.setTargetEntity(null);

			if (refModel.getTargetEntity()!=null) {
				try {
					Class<? extends StormEntity> tc = StormEntity.getStormEntityClass(refModel.getTargetEntity());
					MetaEntity targetMe = MetaEntity.getForEntityClass(tc);
					if (ref.getTargetEntity()==null || !ref.getTargetEntity().getId().equals(targetMe.id)) {
						ref.setTargetEntity(em.getReference(StormMetaEntity.class, targetMe.id));
					}
				}
				catch (ClassNotFoundException e) {
					log.error(e.getLocalizedMessage(), e);
					continue;
				}
			}
		}
		em.getTransaction().commit();
	}

	private void setupSystemTabs(Class<? extends StormEntity> c, boolean showComments, boolean showAttachments, boolean showAuditlogTab) {
		IDataSource ds = applicationContext.getBean(IDataSource.class);
		ds.executeInCommonTransaction((eMgr, l)->{
			MetaEntity me = MetaEntity.getForEntityClass(c);
			me.showAttachmentsTab = showAttachments;
			me.showCommentsTab = showComments;
			me.showAuditlogTab = showAuditlogTab;
			me.storm_object_version = -1; //не проверять версию записи
			me.save(true, true);
			return true;
		}, null);
	}

	/** Заполнение поля "РД доставки" (dateCalcEnd) в документах исполнения */
	private void runOnce_15874(EntityManager em) {
		QueryMeta meta = new QueryMeta();
		meta.attachFilterAnd(FilterExpression.isNull(new FieldExpression("dateCalcEnd")));
		List<LeverageDocumentEntity> listLeverageDocumentEntity = meta.createTypedQuery(em, LeverageDocumentEntity.class, LeverageDocumentEntity.class).getResultList();
		for (LeverageDocumentEntity enLeverageDocument : listLeverageDocumentEntity) {
			Set<TransportationLogViewEntity> list = enLeverageDocument.getLines();
			if (list != null && !list.isEmpty()) {
				TransportationLogViewEntity earliestLeverage = list
						.stream()
						.sorted(Comparator.comparing(TransportationLogViewEntity::getDateStart))
						.findAny()
						.orElse(null)
						;
				if (earliestLeverage != null) {
					enLeverageDocument.setDateCalcEnd(earliestLeverage.getDateCalcEnd());
				}
			}
		}
	}

}
