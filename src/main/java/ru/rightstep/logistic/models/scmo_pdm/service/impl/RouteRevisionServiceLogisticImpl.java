package ru.rightstep.logistic.models.scmo_pdm.service.impl;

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

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.domain.entity.pdm.LogisticLeverageEntity;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLeverageViewEntity;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_mdm.ItemLogistic;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_pdm.LogisticLeverage;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic;
import ru.rightstep.logistic.models.scmo_pdm.service.IRouteRevisionServiceLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;
import ru.rightstep.scmo.domain.entity.pdm.ComponentEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;
import ru.rightstep.scmo.domain.entity.pdm.StepEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.IClassifierService;
import ru.rightstep.scmo.models.scmo_mdm.service.IItemBOMService;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.models.scmo_pdm.*;
import ru.rightstep.scmo.models.scmo_pdm.service.IRouteRevisionService;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.*;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.ERR_EMPTY_DEFAULTS;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_EMPTY;

@Service(RouteRevisionServiceLogisticImpl.BEAN_NAME)
public class RouteRevisionServiceLogisticImpl extends ServiceCommon implements IRouteRevisionServiceLogistic {

  public final static String BEAN_NAME = "RouteRevisionServiceLogisticImpl";

  @Autowired
  private IRouteRevisionService routeRevisionService;

  @Autowired
  private IRouteRevisionServiceLogistic self;

  @Autowired
  private IDataSource dataSource;

  @Autowired
  private IClassifierService classifierService;

  @Autowired
  private StatusTransitionService stService;

  @Autowired
  private IItemBOMService itemBOMService;


  private static class LeverageKey {
    private Integer number; //№ п/п
    private Long serviceType_id; //Тип услуги
    private Long transportationType_id; //Вид транспорта
    private Long shipper_id; //Грузоотправитель
    private Long shipperAddress_id; //Адрес грузоотправителя
    private Long receiver_id; //Грузополучатель
    private Long receiverAddress_id; //Адрес грузополучателя
    private Long stockNode_id; //Склад

    public LeverageKey(LogisticLeverageEntity leverage) {
      this.number = leverage.getNumber();
      ItemLogisticEntity il = leverage.getComponentItemLogistic() != null ? leverage.getComponentItemLogistic() : null;
      if (il != null) {
        this.serviceType_id = il.getServiceType() != null ? il.getServiceType().getId() : null;
        this.shipper_id = il.getShipper() != null ? il.getShipper().getId() : null;
        this.shipperAddress_id = il.getShipperAddress() != null ? il.getShipperAddress().getId() : null;
        this.receiver_id = il.getReceiver() != null ? il.getReceiver().getId() : null;
        this.receiverAddress_id = il.getReceiverAddress() != null ? il.getReceiverAddress().getId() : null;
      }
      RouteRevisionLogisticEntity rrl = leverage.getComponentRevisionLogistic() != null ? leverage.getComponentRevisionLogistic() : null;
      if (rrl != null) {
        this.transportationType_id = rrl.getTransportationType() != null ? rrl.getTransportationType().getId() : null;
        this.stockNode_id = rrl.getStockNode() != null ? rrl.getStockNode().getId() : null;
      }
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof LeverageKey)) return false;
      LeverageKey that = (LeverageKey) o;
      return Objects.equals(number, that.number) &&
        Objects.equals(serviceType_id, that.serviceType_id) &&
        Objects.equals(transportationType_id, that.transportationType_id) &&
        Objects.equals(shipper_id, that.shipper_id) && Objects.equals(shipperAddress_id, that.shipperAddress_id) &&
        Objects.equals(receiver_id, that.receiver_id) && Objects.equals(receiverAddress_id, that.receiverAddress_id) &&
        Objects.equals(stockNode_id, that.stockNode_id);
    }

    @Override
    public int hashCode() {
      return Objects.hash(number, serviceType_id, transportationType_id, shipper_id, shipperAddress_id,
        receiver_id, receiverAddress_id, stockNode_id);
    }
  }


  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public Long findOrCreateRoute(RouteRevisionLog routeRevision, UserBase usr) {
    if (routeRevision == null || StringUtils.isBlank(routeRevision.name) ||
      routeRevision.externalCols.get("logisticOrderType_id") == null) {
      return null;
    }
    boolean useArea = routeRevision.externalCols.get("viewLeverage_shippingArea_id") != null ||
      routeRevision.externalCols.get("viewLeverage_deliveryArea_id") != null;
    if (useArea &&
      (routeRevision.externalCols.get("viewLeverage_shippingArea_id") == null || routeRevision.externalCols.get("viewLeverage_deliveryArea_id") == null)) {
      return null;
    }
    if (!useArea &&
      (routeRevision.externalCols.get("viewLeverage_shipper_id") == null ||
        routeRevision.externalCols.get("viewLeverage_shipperAddress_id") == null ||
        routeRevision.externalCols.get("viewLeverage_receiver_id") == null ||
        routeRevision.externalCols.get("viewLeverage_receiverAddress_id") == null)) {
      return null;
    }
    StormResult res;
    Long routeId = findRoute(routeRevision);
    if (routeId != null) {
      // Если маршрут найден, то аннулируем другие ревизии
      Long stoppedStatusId = stService.getStoppedStatusId(StatusAllowed.ENTITY_NAME_ROUTEREVISIONLOG, usr);
      if (stoppedStatusId != null) {
        List<RouteRevisionLog> rrList = entityManager
          .createQuery("select e from RouteRevisionEntity e " +
            "where e.route.id = :routeId " +
            " and e.status.isStopped = false", RouteRevisionEntity.class)
          .setParameter("routeId", routeId)
          .getResultStream()
          .map(rr -> dataSource.entity2Model(rr, RouteRevisionLog.class, null, null, entityManager))
          .collect(Collectors.toList());
        for (RouteRevisionLog rr : rrList) {
          rr.status_id = stoppedStatusId;
          res = rr.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
        ItemLog item = entityManager
          .createQuery("select e.item from RouteEntity e " +
            "where e.id = :id" +
            " and e.item.status.isStopped = true", ItemEntity.class)
          .setParameter("id", routeId)
          .getResultStream().findAny()
          .map(i -> dataSource.entity2Model(i, ItemLog.class, null, null, entityManager))
          .orElse(null);
        if (item != null) {
          item.status_id = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_ITEM, usr);
          res = item.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
      return routeId;
    }
    // Маршрут не найден. Создаем новую ТМЦ.
    LogisticDefaults defaults = LogisticDefaults.obtainRO();
    if (defaults == null || defaults.itemtype_id == null || defaults.unitmeasure_id == null ||
      defaults.itemplanninggroup_id == null || defaults.iteminventorygroup_id == null) {
      throw new ApplicationException(LangRU.get(ERR_EMPTY_DEFAULTS));
    }

    ItemLog item = new ItemLog();
    item.name = routeRevision.name;
    item.itemtype_id = defaults.itemtype_id;
    item.itemplanninggroup_id = defaults.itemplanninggroup_id;
    item.iteminventorygroup_id = defaults.iteminventorygroup_id;
    item.unitmeasure_id = defaults.unitmeasure_id;
    setItemExternalCols(routeRevision, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов RouteRevisionLog
    res = item.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    // Создаем новый технологический маршрут. Через JPA, чтобы не создавать ревизию по умолчанию.
    SiteEntity siteEn = self.getLogisticSite();
    RouteEntity routeEn = new RouteEntity();
    routeEn.setItem(JPAHelper.getReference(ItemEntity.class, item.id, entityManager));
    routeEn.setName(Route.ROUTE_TYPE.LOGISTIC_ROUTE.getRuName());
    routeEn.setRouteType(Route.ROUTE_TYPE.LOGISTIC_ROUTE);
    routeEn.setSite(siteEn);
    routeEn.setIsPrimary(true);
    routeEn.setStormSingleString(routeEn.getName());
    entityManager.persist(routeEn);
    return routeEn.getId();
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void validateStandardRoute(RouteRevisionLog routeRevision) {
    if (routeRevision == null) {
      return;
    }
    if (StringUtils.isBlank(routeRevision.name)) {
      throw new ApplicationException("Не заполнено наименование маршрута.");
    }

    Object logisticOrderTypeId = routeRevision.externalCols.get("logisticOrderType_id");
    Object shippingAreaId = routeRevision.externalCols.get("viewLeverage_shippingArea_id");
    Object deliveryAreaId = routeRevision.externalCols.get("viewLeverage_deliveryArea_id");
    Object shipperId = routeRevision.externalCols.get("viewLeverage_shipper_id");
    Object shipperAddressId = routeRevision.externalCols.get("viewLeverage_shipperAddress_id");
    Object receiverId = routeRevision.externalCols.get("viewLeverage_receiver_id");
    Object receiverAddressId = routeRevision.externalCols.get("viewLeverage_receiverAddress_id");

    if (logisticOrderTypeId == null) {
      throw new ApplicationException("Вид заявки должен быть заполнен.");
    }

    boolean useArea = shippingAreaId != null || deliveryAreaId != null;
    boolean useAddress = shipperId != null || shipperAddressId != null || receiverId != null || receiverAddressId != null;
    if (useArea &&
      (shippingAreaId == null || deliveryAreaId == null) &&
      useAddress &&
      (shipperId == null || shipperAddressId == null || receiverId == null || receiverAddressId == null)) {
      throw new ApplicationException("Необходимо полностью заполнить информацию по адресам или зонам.");
    }
    if (useArea &&
      (shippingAreaId == null || deliveryAreaId == null)) {
      throw new ApplicationException("Необходимо полностью заполнить информацию по зонам.");
    }
    if (useAddress &&
      (shipperId == null || shipperAddressId == null || receiverId == null || receiverAddressId == null)) {
      throw new ApplicationException("Необходимо полностью заполнить информацию по адресам.");
    }

    boolean otherExists = entityManager
      .createQuery("select e.id from RouteRevisionLogisticEntity e " +
        "join e.revision.route.item i " +
        "where e.revision.id <> :id " +
        "  and e.revision.name = :name " +
        "  and i.itemtype.code = :itemType", Long.class)
      .setParameter("id", routeRevision.id)
      .setParameter("name", routeRevision.name)
      .setParameter("itemType", ItemTypeEntity.Codes.STANDARD_ROUTES)
      .getResultStream().findAny().isPresent();
    if (otherExists) {
      throw new ApplicationException(String.format("Не удалось создать или изменить маршрут \"%s\". " +
        "Маршрут с таким наименованием уже существует в системе.", routeRevision.name));
    }
    if (!routeRevision.isJustCreated) {
      RouteRevision dbRouteRevision = StormEntity.findByIDInNewTransRO(RouteRevision.class, routeRevision.id);
      Long oldStatusId = dbRouteRevision != null ? dbRouteRevision.status_id : null;
      Status status = StormEntity.findByIDRO(Status.class, routeRevision.status_id);
      if (status != null && status.is_new && !Objects.equals(oldStatusId, routeRevision.status_id)) {
        boolean logisticsOrderExists = entityManager
          .createQuery("select e from LogisticsOrderEntity e where e.routerevision.id = :id")
          .setParameter("id", routeRevision.id)
          .setMaxResults(1).getResultStream().findAny().isPresent();
        if (logisticsOrderExists) {
          throw new ApplicationException("Перевод в статус \"Новый\" запрещен. Существуют заявки с данным эталонным маршрутом.");
        }
        List<JobComponentEntity> jcs = entityManager
          .createQuery("select jc from LogisticLeverageEntity e " +
            "join JobComponentEntity jc on jc.routerevision = e.componentRevision " +
            "where e.topRevision.id = :topRevisionId", JobComponentEntity.class)
          .setParameter("topRevisionId", routeRevision.id)
          .getResultList();
        if (!jcs.isEmpty()) {
          String loCodes = jcs.stream()
            .map(JobComponentEntity::getPrimarydemand).filter(Objects::nonNull)
            .map(PrimaryDemandEntity::getStormSingleStringShort).filter(StringUtils::isNotBlank)
            .distinct().collect(Collectors.joining(StormEntity.STR_COMMA_SPACE));
          throw new ApplicationException(String.format(
            "Изменить статус эталонного маршрута нельзя, в логистических заявках %s присутствуют ссылки на плечи.", loCodes));
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  @Override
  public void validateStandardRouteLeverages(RouteRevisionLog routeRevision, UserBase usr) {
    if (routeRevision == null || routeRevision.isJustCreated) {
      return;
    }

    Long logisticOrderTypeId = (Long) routeRevision.externalCols.get("logisticOrderType_id");
    Long shippingAreaId = (Long) routeRevision.externalCols.get("viewLeverage_shippingArea_id");
    Long deliveryAreaId = (Long) routeRevision.externalCols.get("viewLeverage_deliveryArea_id");
    Long shipperId = (Long) routeRevision.externalCols.get("viewLeverage_shipper_id");
    Long shipperAddressId = (Long) routeRevision.externalCols.get("viewLeverage_shipperAddress_id");
    Long receiverId = (Long) routeRevision.externalCols.get("viewLeverage_receiver_id");
    Long receiverAddressId = (Long) routeRevision.externalCols.get("viewLeverage_receiverAddress_id");
    boolean useArea = shippingAreaId != null || deliveryAreaId != null;
    if (!useArea && (shipperId == null || shipperAddressId == null || receiverId == null || receiverAddressId == null)) {
      throw new ApplicationException("В эталонном маршруте должны быть заполнены атрибуты: Грузоотправитель, Адрес отгрузки, Грузополучатель, Адрес доставки.");
    }

    RouteRevision dbRouteRevision = StormEntity.findByIDInNewTransRO(RouteRevision.class, routeRevision.id);
    Long oldStatusId = dbRouteRevision != null ? dbRouteRevision.status_id : null;
    Status status = StormEntity.findByIDRO(Status.class, routeRevision.status_id);
    if (status != null && status.is_approved && !Objects.equals(oldStatusId, routeRevision.status_id)) {
      List<LogisticLeverage> leverages = StormEntity.asList(LogisticLeverage.class, usr, "number",
        new Search().eqUnquoted("top_revision_id", routeRevision.id));
      if (leverages.isEmpty()) {
        throw new ApplicationException("Перевод в статус \"Утвержден\" запрещен. У эталонного маршрута нет плеч.");
      }

      if (useArea) {
        boolean singleSeverage = leverages.size() == 1;
        // Изменение Грузоотправителя/Грузополучателя приведут к перестройке ТСИ эталонного маршрута.
        // Чтобы минимизировать ошибки, типа "object references an unsaved transient instance - save the transient instance before flushing... ",
        // начнем менять ТСИ с головы
        LogisticLeverage lastLeverage = leverages.get(leverages.size() - 1);
        boolean updLastLev = !singleSeverage && (lastLeverage.receiver_id != null || lastLeverage.receiverAddress_id != null);
        if (updLastLev) {
          lastLeverage.receiver_id = null;
          lastLeverage.receiverAddress_id = null;
          StormResult res = lastLeverage.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
          LogisticLeverageEntity leverage = entityManager.find(LogisticLeverageEntity.class, lastLeverage.id);
          if (leverage != null) {
            entityManager.refresh(leverage);
          }
        }
        // А теперь поменяем хвост ТСИ
        LogisticLeverage firstLeverage = leverages.get(0);
        boolean updFstLev = firstLeverage.shipper_id != null || firstLeverage.shipperAddress_id != null ||
          (singleSeverage && (firstLeverage.receiver_id != null || firstLeverage.receiverAddress_id != null));
        if (updFstLev) {
          firstLeverage.shipper_id = null;
          firstLeverage.shipperAddress_id = null;
          if (singleSeverage) {
            firstLeverage.receiver_id = null;
            firstLeverage.receiverAddress_id = null;
          }
          StormResult res = firstLeverage.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
          LogisticLeverageEntity leverage = entityManager.find(LogisticLeverageEntity.class, firstLeverage.id);
          if (leverage != null) {
            entityManager.refresh(leverage);
          }
        }
      }

      LogisticLeverageEntity wrongLeverage = entityManager
        .createQuery("select e from LogisticLeverageEntity e " +
          "join e.componentItemLogistic cil " +
          "join ItemLogisticEntity il on il.item = e.item " +
          "where e.topRevision.id = :id " +
          "  and (e.number = 1 and (cil.shipper.id <> :shipperId or cil.shipperAddress.id <> :shipperAddressId) and :useArea = false " +
          "    or e.bomLevel = 1 and (cil.receiver.id <> :receiverId or cil.receiverAddress.id <> :receiverAddressId) and :useArea = false " +
          "    or e.bomLevel > 1 and (cil.receiver <> il.shipper or cil.receiverAddress <> il.shipperAddress) " +
          "    or cil.serviceType.leverageType <> :transport and (cil.receiver <> cil.shipper or cil.receiverAddress <> cil.shipperAddress) " +
          "    or cil.serviceType.leverageType = :transport and cil.receiver = cil.shipper and cil.receiverAddress = cil.shipperAddress) " +
          "order by e.number", LogisticLeverageEntity.class)
        .setParameter("id", routeRevision.id)
        .setParameter("shipperId", shipperId)
        .setParameter("shipperAddressId", shipperAddressId)
        .setParameter("receiverId", receiverId)
        .setParameter("receiverAddressId", receiverAddressId)
        .setParameter("transport", TRANSPORT)
        .setParameter("useArea", useArea)
        .getResultStream().findFirst().orElse(null);
      if (wrongLeverage != null) {
        String msg = "Не соблюдается правило:";
        ItemLogisticEntity itemLogistic = wrongLeverage.getComponentItemLogistic();
        Long wlShipperId = itemLogistic.getShipper() != null ? itemLogistic.getShipper().getId() : null;
        Long wlShipperAddressId = itemLogistic.getShipperAddress() != null ? itemLogistic.getShipperAddress().getId() : null;
        Long wlReceiverId = itemLogistic.getReceiver() != null ? itemLogistic.getReceiver().getId() : null;
        Long wlReceiverAddressId = itemLogistic.getReceiverAddress() != null ? itemLogistic.getReceiverAddress().getId() : null;
        if (!useArea && wrongLeverage.getNumber() == 1 &&
          (!Objects.equals(wlShipperId, shipperId) || !Objects.equals(wlShipperAddressId, shipperAddressId))) {
          throw new ApplicationException(String.format(
            "%s Грузоотправитель и его адрес в плече с номером 1 не равны Грузоотправителю и его адресу в эталонном маршруте.",
            msg));
        } else if (!useArea && wrongLeverage.getBomLevel() == 1 &&
          (!Objects.equals(wlReceiverId, receiverId) || !Objects.equals(wlReceiverAddressId, receiverAddressId))) {
          throw new ApplicationException(String.format(
            "%s Грузополучатель и его адрес в плече с номером %s не равны Грузополучателю и его адресу в эталонном маршруте.",
            msg, wrongLeverage.getNumber()));
        } else if (!TRANSPORT.equals(itemLogistic.getServiceType().getLeverageType()) &&
          (!Objects.equals(wlReceiverId, wlShipperId) || !Objects.equals(wlReceiverAddressId, wlShipperAddressId))) {
          throw new ApplicationException(String.format("%s В плече с номером %s с типом услуги %s Грузоотправитель и его адрес не равны Грузополучателю и его адресу.",
            msg, wrongLeverage.getNumber(), itemLogistic.getServiceType().getStormSingleString()));
        } else if (TRANSPORT.equals(itemLogistic.getServiceType().getLeverageType()) &&
          Objects.equals(wlReceiverId, wlShipperId) && Objects.equals(wlReceiverAddressId, wlShipperAddressId)) {
          throw new ApplicationException(String.format("%s В плече с номером %s с типом услуги %s Грузоотправитель и его адрес равны Грузополучателю и его адресу.",
            msg, wrongLeverage.getNumber(), itemLogistic.getServiceType().getStormSingleString()));
        } else {
          throw new ApplicationException(String.format(
            "%s Грузоотправитель и его адрес в плече с номером %s не равны Грузополучателю и его адресу в плече с номером %s.",
            msg, wrongLeverage.getNumber() + 1, wrongLeverage.getNumber()));
        }
      }

      boolean wrongStoring = entityManager
        .createQuery("select e from LogisticLeverageEntity e " +
          "join e.componentItemLogistic il " +
          "left join e.itemLogistic pil " + //следующее плечо
          "left join pil.serviceType pst " +
          "left join LogisticLeverageEntity chlv on chlv.routerevision = e " + //предыдущее плечо
          "left join chlv.componentItemLogistic chil " +
          "left join chil.serviceType chst " +
          "where e.topRevision.id = :id " +
          "  and il.serviceType.leverageType = :storing " +
          "  and (e.bomLevel = 1 " +
          "   or pst.leverageType <> :transport " +
          "   or chst.leverageType <> :transport)", LogisticLeverageEntity.class)
        .setParameter("id", routeRevision.id)
        .setParameter("storing", STORING)
        .setParameter("transport", TRANSPORT)
        .getResultStream().findFirst().isPresent();
      if (wrongStoring) {
        String msg = "Не соблюдается правило: Плечо Хранение может быть либо только промежуточным между плечами с типом Транспортировка, " +
          "либо быть первым по маршруту перед плечом с типом Транспортировка.";
        throw new ApplicationException(msg);
      }

      List<RouteRevisionEntity> otherRevisions;
      if (useArea) {
        otherRevisions = entityManager
          .createQuery("select e.revision from RouteRevisionLogisticEntity e " +
              "join e.viewLeverage v " +
              "where e.revision.id <> :id " +
              "  and e.logisticOrderType.id = :loTypeId " +
              "  and v.shippingArea.id = :shippingAreaId " +
              "  and v.deliveryArea.id = :deliveryAreaId"
            , RouteRevisionEntity.class)
          .setParameter("id", routeRevision.id)
          .setParameter("loTypeId", logisticOrderTypeId)
          .setParameter("shippingAreaId", shippingAreaId)
          .setParameter("deliveryAreaId", deliveryAreaId)
          .getResultList();
      } else {
        otherRevisions = entityManager
          .createQuery("select e.revision from RouteRevisionLogisticEntity e " +
              "join e.viewLeverage v " +
              "where e.revision.id <> :id " +
              "  and e.logisticOrderType.id = :loTypeId " +
              "  and v.shipper.id = :shipperId " +
              "  and v.shipperAddress.id = :shipperAddressId " +
              "  and v.receiver.id = :receiverId " +
              "  and v.receiverAddress.id = :receiverAddressId"
            , RouteRevisionEntity.class)
          .setParameter("id", routeRevision.id)
          .setParameter("loTypeId", logisticOrderTypeId)
          .setParameter("shipperId", shipperId)
          .setParameter("shipperAddressId", shipperAddressId)
          .setParameter("receiverId", receiverId)
          .setParameter("receiverAddressId", receiverAddressId)
          .getResultList();
      }
      if (!otherRevisions.isEmpty()) {
        List<Long> rrIds = otherRevisions.stream().map(EntityBase::getId).collect(Collectors.toList());
        rrIds.add(routeRevision.id);
        Map<Long, List<LogisticLeverageEntity>> map = entityManager
          .createQuery("select e from LogisticLeverageEntity e " +
            "where e.topRevision.id in (:topRevisionIds)", LogisticLeverageEntity.class)
          .setParameter("topRevisionIds", rrIds)
          .getResultStream().collect(Collectors.groupingBy(l -> l.getTopRevision().getId()));
        if (map.containsKey(routeRevision.id)) {
          Set<LeverageKey> rrLeverages = map.get(routeRevision.id).stream().map(LeverageKey::new).collect(Collectors.toSet());
          if (!rrLeverages.isEmpty()) {
            map.remove(routeRevision.id);
            for (List<LogisticLeverageEntity> lst : map.values()) {
              Set<LeverageKey> otherRrLeverages = lst.stream().map(LeverageKey::new).collect(Collectors.toSet());
              if (rrLeverages.size() == otherRrLeverages.size() && rrLeverages.containsAll(otherRrLeverages)) {
                String otherRevisionName = lst.get(0).getTopRevision().getName();
                throw new ApplicationException(String.format("Маршрут \"%s\" не сохранен, так как он совпадает с маршрутом \"%s\".",
                  routeRevision.name, otherRevisionName));
              }
            }
          }
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public SiteEntity getLogisticSite() {
    LogisticDefaults defaults = LogisticDefaults.obtainRO();
    SiteEntity siteEn = null;
    if (defaults != null && defaults.site_id != null) {
      siteEn = entityManager.find(SiteEntity.class, defaults.site_id);
    }
    if (siteEn == null) {
      siteEn = entityManager
        .createQuery("select e from SiteEntity e where e.siteType.siteType = :siteType", SiteEntity.class)
        .setParameter("siteType", SiteType.SITE_TYPE.LOGISTIC_SITE)
        .getResultStream().findAny().orElse(null);
    }
    return siteEn;
  }

  /**
   * Поиск Route "эталонного маршрута" по атрибутам RouteRevision
   *
   * @param routeRevision эталонный маршрут (ревизия маршрута)
   * @return ID маршрута ТМЦ
   */
  private Long findRoute(RouteRevisionLog routeRevision) {
    if (routeRevision == null) {
      return null;
    }
    if (StringUtils.isNotBlank(routeRevision.name)) {
      return entityManager
        .createQuery("select e.id from RouteEntity e " +
          "where e.item.name = :name " +
          "  and e.routeType = :type", Long.class)
        .setParameter("name", routeRevision.name)
        .setParameter("type", Route.ROUTE_TYPE.LOGISTIC_ROUTE)
        .setMaxResults(1).getResultStream().findAny().orElse(null);
    }
    Long logisticOrderTypeId = (Long) routeRevision.externalCols.get("logisticOrderType_id");

    Long shippingAreaId = (Long) routeRevision.externalCols.get("viewLeverage_shippingArea_id");
    Long deliveryAreaId = (Long) routeRevision.externalCols.get("viewLeverage_deliveryArea_id");
    boolean useArea = shippingAreaId != null || deliveryAreaId != null;
    if (useArea) {
      if (logisticOrderTypeId != null && shippingAreaId != null && deliveryAreaId != null) {
        return entityManager
          .createQuery("select e.revision.route.id from RouteRevisionLogisticEntity e " +
              "join e.viewLeverage v " +
              "where e.logisticOrderType.id = :loTypeId " +
              "  and v.shippingArea.id = :shippingAreaId " +
              "  and v.deliveryArea.id = :deliveryAreaId "
            , Long.class)
          .setParameter("loTypeId", logisticOrderTypeId)
          .setParameter("shippingAreaId", shippingAreaId)
          .setParameter("deliveryAreaId", deliveryAreaId)
          .setMaxResults(1).getResultStream().findAny().orElse(null);
      }
    } else {
      Long shipperId = (Long) routeRevision.externalCols.get("viewLeverage_shipper_id");
      Long shipperAddressId = (Long) routeRevision.externalCols.get("viewLeverage_shipperAddress_id");
      Long receiverId = (Long) routeRevision.externalCols.get("viewLeverage_receiver_id");
      Long receiverAddressId = (Long) routeRevision.externalCols.get("viewLeverage_receiverAddress_id");
      if (logisticOrderTypeId != null &&
        shipperId != null && shipperAddressId != null && receiverId != null && receiverAddressId != null) {
        return entityManager
          .createQuery("select e.revision.route.id from RouteRevisionLogisticEntity e " +
              "join e.viewLeverage v " +
              "where e.logisticOrderType.id = :loTypeId " +
              "  and v.shipper.id = :shipperId " +
              "  and v.shipperAddress.id = :shipperAddressId " +
              "  and v.receiver.id = :receiverId " +
              "  and v.receiverAddress.id = :receiverAddressId"
            , Long.class)
          .setParameter("loTypeId", logisticOrderTypeId)
          .setParameter("shipperId", shipperId)
          .setParameter("shipperAddressId", shipperAddressId)
          .setParameter("receiverId", receiverId)
          .setParameter("receiverAddressId", receiverAddressId)
          .setMaxResults(1).getResultStream().findAny().orElse(null);
      }
    }
    return null;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createStepAndRestriction(RouteRevisionLog routeRevision, UserBase usr) {
    if (routeRevision == null) {
      return;
    }
    StormResult res = StormResult.emptySuccess();
    // Заход
    BigDecimal productionTime = (BigDecimal) routeRevision.externalCols.get("production_time");
    Long foremanId = (Long) routeRevision.externalCols.get("foreman_id");
    MlmNodeEntity mlmNode = null;
    if (ScmoTools.isNotEmptyId(foremanId)) {
      EmployeeEntity foreman = entityManager.find(EmployeeEntity.class, foremanId);
      if (foreman != null) {
        mlmNode = foreman.getMlmNode();
      }
    }
    if (mlmNode == null) {
      Long mlmNodeId = routeRevision.findRouteRO().site_id;
      if (mlmNodeId != null) {
        mlmNode = entityManager.find(MlmNodeEntity.class, mlmNodeId);
      }
    }
    if (mlmNode == null) {
      mlmNode = self.getLogisticSite();
    }
    Step step = routeRevision.findFirstStep();
    if (step == null) {
      if (mlmNode == null) {
        throw new ApplicationException("Отсутствует площадка с типом \"Логистическая площадка\".");
      }
      step = new Step();
      step.routerevision_id = routeRevision.id;
      step.number = 10;
      step.production_time = ScmoTools.coalesce(productionTime, BigDecimal.ZERO);
      step.mlm_node_id = mlmNode != null ? mlmNode.getId() : null;
      res = step.save(usr, true, false, null);
    } else if (mlmNode != null && !Objects.equals(mlmNode.getId(), step.mlm_node_id)) {
      if (!isStandardRoute(routeRevision.id, entityManager)) {
        step.mlm_node_id = mlmNode.getId();
        res = step.save(usr, true, false, null);
      }
    }
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    // Ограничение по модели
    LogisticDefaults defaults = LogisticDefaults.obtainRO();
    if (defaults == null || defaults.model_id == null) {
      throw new ApplicationException(LangRU.get(ERR_EMPTY_DEFAULTS));
    }
    Integer sn = (Integer) routeRevision.externalCols.get("sn");
    if (sn == null) {
      String itemCode = entityManager
        .createQuery("select i.code from RouteRevisionEntity e " +
          "join e.route.item i " +
          "where e.id = :id", String.class)
        .setParameter("id", routeRevision.id)
        .getResultStream().findAny().orElse(null);
      try {
        sn = Integer.parseInt(itemCode);
      } catch (NumberFormatException e) {
      }
    }
    if (sn == null) {
      throw new ApplicationException("Пустой или недопустимый ЗН. Проверьте номенклатурный номер ТМЦ эталонного маршрута.");
    }
    boolean rrrmExists = entityManager
      .createQuery("select e.id from RouteRevisionRestrictionModelEntity e " +
        "where e.routerevision.id = :rrId " +
        "  and e.model.id = :modelId " +
        "  and :sn between e.snFrom and e.snTo", Long.class)
      .setParameter("rrId", routeRevision.id)
      .setParameter("modelId", defaults.model_id)
      .setParameter("sn", sn)
      .getResultStream().findAny().isPresent();
    if (!rrrmExists) {
      RouteRevisionRestrictionModel routeRevisionRestrictionModel = new RouteRevisionRestrictionModel();
      routeRevisionRestrictionModel.routerevision_id = routeRevision.id;
      routeRevisionRestrictionModel.model_id = defaults.model_id;
      routeRevisionRestrictionModel.sn_from = sn;
      routeRevisionRestrictionModel.sn_to = sn;
      res = routeRevisionRestrictionModel.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public Long createLeverage(LogisticLeverage leverage, UserBase usr) {
    if (leverage == null) {
      return 0L;
    }
    StormResult res;
    // Зоны в эталонном маршруте (ЭМ) определяются из представления.
    // А если ЭМ был создан в этой же транзакции (например, при копировании ЭМ),
    // то для получения их значений в Storm модели, необходимо сбросить кэши.
    RouteRevisionLogisticEntity rrl = entityManager
      .createQuery("select e from RouteRevisionLogisticEntity e where e.revision.id = :id", RouteRevisionLogisticEntity.class)
      .setParameter("id", leverage.top_revision_id)
      .getResultStream().findAny().orElse(null);
    if (rrl != null) {
      RouteRevisionLeverageViewEntity rrlView = entityManager.find(RouteRevisionLeverageViewEntity.class, rrl.getId());
      if (rrlView != null) {
        entityManager.refresh(rrlView);
      }
      entityManager.refresh(rrl);
    }
    StormCache.remove(RouteRevisionLog.class, leverage.top_revision_id);
    RouteRevisionLog rrTop = StormEntity.findByIDRO(RouteRevisionLog.class, leverage.top_revision_id);
    if (rrTop == null) {
      res = StormResult.processError(StormResult.Action.EXEC, usr, true, String.format(LangRU.get(LogisticLeverage.ERR_STANDARD_ROUTE), leverage.presentAsSingleString()));
      throw new ApplicationException(res);
    }
    if (ScmoTools.isEmptyId(leverage.shipper_id)) {
      leverage.shipperAddress_id = null;
    }
    if (ScmoTools.isEmptyId(leverage.receiver_id)) {
      leverage.receiverAddress_id = null;
    }
    if (ScmoTools.isEmptyId(leverage.serviceType_id)) {
      throw new ApplicationException("Тип услуги не должен быть пустыми.");
    }
    Object shippingAreaId = rrTop.externalCols.get("viewLeverage_shippingArea_id");
    Object deliveryAreaId = rrTop.externalCols.get("viewLeverage_deliveryArea_id");
    boolean useArea = shippingAreaId != null || deliveryAreaId != null;
    if (!useArea &&
      (ScmoTools.isEmptyId(leverage.shipper_id) || ScmoTools.isEmptyId(leverage.shipperAddress_id) ||
       ScmoTools.isEmptyId(leverage.receiver_id) || ScmoTools.isEmptyId(leverage.receiverAddress_id))) {
      throw new ApplicationException("Атрибуты \"Грузоотправитель\", \"Адрес грузоотправителя\", \"Грузополучатель\", \"Адрес грузополучателя\" не должны быть пустыми.");
    }
    if (ScmoTools.isNotEmptyId(leverage.shipper_id) && ScmoTools.isEmptyId(leverage.shipperAddress_id)) {
      throw new ApplicationException("Адрес грузоотправителя не должны быть пустыми.");
    }
    if (ScmoTools.isNotEmptyId(leverage.receiver_id) && ScmoTools.isEmptyId(leverage.receiverAddress_id)) {
      throw new ApplicationException("Адрес грузополучателя не должны быть пустыми.");
    }

    Long itemId;
    Route route;
    RouteEntity routeEn = entityManager
      .createQuery("select r from RouteRevisionLogisticEntity e " +
        "join e.revision.route r " +
        "join ItemLogisticEntity il on il.item = r.item " +
        "where il.serviceType.id = :serviceTypeId " +
        "  and (:shipperId is null and il.shipper.id is null" +
        "    or il.shipper.id = :shipperId) " +
        "  and (:shipperAddressId is null and il.shipperAddress.id is null" +
        "    or il.shipperAddress.id = :shipperAddressId) " +
        "  and (:receiverId is null and il.receiver.id is null" +
        "    or il.receiver.id = :receiverId) " +
        "  and (:receiverAddressId is null and il.receiverAddress.id is null" +
        "    or il.receiverAddress.id = :receiverAddressId) " +
        "  and r.item.itemtype.code = :itemType", RouteEntity.class)
      .setParameter("serviceTypeId", leverage.serviceType_id)
      .setParameter("shipperId", ScmoTools.isNotEmptyId(leverage.shipper_id) ? leverage.shipper_id : null)
      .setParameter("shipperAddressId", ScmoTools.isNotEmptyId(leverage.shipperAddress_id) ? leverage.shipperAddress_id : null)
      .setParameter("receiverId", ScmoTools.isNotEmptyId(leverage.receiver_id) ? leverage.receiver_id : null)
      .setParameter("receiverAddressId", ScmoTools.isNotEmptyId(leverage.receiverAddress_id) ? leverage.receiverAddress_id : null)
      .setParameter("itemType", ItemTypeEntity.Codes.LOGISTIC_LEVERAGE)
      .getResultStream().findAny().orElse(null);
    if (routeEn != null) {
      itemId = routeEn.getItem().getId();
      route = dataSource.entity2Model(routeEn, Route.class, null, null, entityManager);
    } else {
      // Аналогичного плеча нет. Создаем новую ТМЦ.
      LogisticDefaults defaults = LogisticDefaults.obtainRO();
      if (defaults == null || defaults.itemtypeLeverage_id == null || defaults.unitmeasure_id == null ||
        defaults.itemplanninggroup_id == null || defaults.iteminventorygroup_id == null) {
        throw new ApplicationException(LangRU.get(ERR_EMPTY_DEFAULTS));
      }

      ItemLog item = new ItemLog();
      item.itemtype_id = defaults.itemtypeLeverage_id;
      item.itemplanninggroup_id = defaults.itemplanninggroup_id;
      item.iteminventorygroup_id = defaults.iteminventorygroup_id;
      item.unitmeasure_id = defaults.unitmeasure_id;
      setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов LogisticLeverage
      item.name = self.calcLeverageName(item);
      res = item.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      itemId = item.id;

      // Создаем новый технологический маршрут. Через JPA, чтобы не создавать ревизию по умолчанию.
      SiteEntity siteEn = null;
      if (ScmoTools.isNotEmptyId(leverage.foreman_id)) {
        EmployeeEntity foreman = entityManager.find(EmployeeEntity.class, leverage.foreman_id);
        if (foreman != null && foreman.getMlmNode() != null) {
          siteEn = foreman.getMlmNode().getSite();
        }
      }
      if (siteEn == null) {
        siteEn = self.getLogisticSite();
      }
      routeEn = new RouteEntity();
      routeEn.setItem(JPAHelper.getReference(ItemEntity.class, item.id, entityManager));
      routeEn.setName(Route.ROUTE_TYPE.LOGISTIC_ROUTE.getRuName());
      routeEn.setRouteType(Route.ROUTE_TYPE.LOGISTIC_ROUTE);
      routeEn.setSite(siteEn);
      routeEn.setIsPrimary(true);
      routeEn.setStormSingleString(routeEn.getName());
      entityManager.persist(routeEn);
      route = dataSource.entity2Model(routeEn, Route.class, null, null, entityManager);
    }

    // Ревизия (плечо маршрута)
    RouteRevisionLog routeRevision = new RouteRevisionLog();
    routeRevision.route_id = route.id;
    routeRevision.name = routeRevisionService.nextRevisionName(route);
    routeRevision.description = leverage.leverage_name;
    routeRevision.routerevision_version = 0L;
    routeRevision.copyFrom_id = StormEntity.EMPTY_ID; //костыль! иначе при создании будет копироваться ТСИ последней ревизии
    routeRevision.copyBOM = false;
    routeRevision.copyOperations = false;
    setRouteRevisionExternalCols(leverage, routeRevision); // Заполним значения атрибутов RouteRevisionLogistic из соответствующих атрибутов LogisticLeverage
    res = routeRevision.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    // Созданное плечо добавим компонентом в ТСИ эталонного маршрута
    Component component = addLeverageToBom(leverage, itemId, usr);
    // Перевесить дочерние плечи с родителя на это плечо
    Long exclCompId = component.id;
    Long oldStepId = component.step_id;
    Long newStepId = entityManager
      .createQuery("select e.id from StepEntity e " +
        "join e.routeRevision rr " +
        "where rr.id = :rrId " +
        "order by e.number", Long.class)
      .setParameter("rrId", routeRevision.id)
      .getResultStream().findFirst().orElse(null);
    moveLeverages(oldStepId, newStepId, routeRevision.id, exclCompId, usr);

    return routeRevision.id;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public Long updateLeverage(LogisticLeverage leverage, UserBase usr) {
    if (leverage == null) {
      return 0L;
    }
    StormResult res;
    if (ScmoTools.isEmptyId(leverage.serviceType_id)) {
      throw new ApplicationException("Тип услуги не должен быть пустыми.");
    }
    RouteRevisionLog rrTop = StormEntity.findByIDRO(RouteRevisionLog.class, leverage.top_revision_id);
    if (rrTop == null) {
      res = StormResult.processError(StormResult.Action.EXEC, usr, true, String.format(LangRU.get(LogisticLeverage.ERR_STANDARD_ROUTE), leverage.presentAsSingleString()));
      throw new ApplicationException(res);
    }
    boolean useArea = rrTop.externalCols.get("viewLeverage_shippingArea_id") != null || rrTop.externalCols.get("viewLeverage_deliveryArea_id") != null;
    if (!useArea &&
      (ScmoTools.isEmptyId(leverage.shipper_id) || ScmoTools.isEmptyId(leverage.shipperAddress_id) ||
       ScmoTools.isEmptyId(leverage.receiver_id) || ScmoTools.isEmptyId(leverage.receiverAddress_id))) {
      throw new ApplicationException("Атрибуты \"Грузоотправитель\", \"Адрес грузоотправителя\", \"Грузополучатель\", \"Адрес грузополучателя\" не должны быть пустыми.");
    }

    Long routeRevisionId = leverage.id;
    RouteRevisionLog routeRevision = StormEntity.findByID(RouteRevisionLog.class, routeRevisionId);
    if (routeRevision == null) {
      // Если вдруг пришло плечо которого нет, надо его создать
      return self.createLeverage(leverage, usr);
    }

    LogisticLeverage dbLeverage = StormEntity.findByIDInNewTransRO(LogisticLeverage.class, routeRevisionId);
    boolean numberChanged = dbLeverage != null && !Objects.equals(leverage.number, dbLeverage.number); //изменился порядок следования плеча
    boolean keyChanged = dbLeverage != null && //изменились ключевые атрибуты плеча
      (
        !Objects.equals(leverage.serviceType_id, dbLeverage.serviceType_id) ||
        !Objects.equals(leverage.shipper_id, dbLeverage.shipper_id) ||
        !Objects.equals(leverage.shipperAddress_id, dbLeverage.shipperAddress_id) ||
        !Objects.equals(leverage.receiver_id, dbLeverage.receiver_id) ||
        !Objects.equals(leverage.receiverAddress_id, dbLeverage.receiverAddress_id)
      );

    if (numberChanged) {
      // Если одновременно меняется несколько плеч, то плечо уже могли переподвесить
      //TODO убедиться, что поиск обновленного плеча работает
      StormCache.remove(LogisticLeverage.class, routeRevisionId);
      LogisticLeverage currLeverage = StormEntity.findByID(LogisticLeverage.class, routeRevisionId);
      // Перевесить дочерние плечи на родительское плечо
      moveLeverages(currLeverage.component_step_id, currLeverage.step_id, currLeverage.routerevision_id, null, usr);
      // Исключить плечо из ТСИ
      Component component = StormEntity.findByID(Component.class, currLeverage.component_id);
      res = component.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    if (keyChanged) {
      // Необходимо пересоздать плечо, т.к это уже новая ТМЦ
      self.deleteLeverage(leverage, usr);
      routeRevisionId = self.createLeverage(leverage, usr);
    }
    if (numberChanged) {
      Long oldStepId;
      Long newStepId;
      Long exclCompId = null;
      if (keyChanged) {
        //TODO убедиться, что так работает, иначе определять заходы и компонент через ревизии, компоненты...
        StormCache.remove(LogisticLeverage.class, routeRevisionId);
        LogisticLeverageEntity newLeverage = entityManager.find(LogisticLeverageEntity.class, routeRevisionId);
        oldStepId = newLeverage.getStep().getId();
        newStepId = newLeverage.getComponentStep().getId();
        exclCompId = newLeverage.getComponent().getId();
      } else {
        // Добавить плечо в ТСИ на новое место
        Component component = addLeverageToBom(leverage, routeRevision.item_id, usr);
        oldStepId = component.step_id;
        newStepId = leverage.component_step_id; //???
        exclCompId = component.id;
      }
      // Перевесить дочерние плечи родителя на это плечо
      moveLeverages(oldStepId, newStepId, routeRevisionId, exclCompId, usr);
    }
    if (keyChanged) {
      return routeRevisionId;
    }

    // Обновить прочие атрибуты плеча
    StormCache.remove(RouteRevision.class, routeRevisionId);
    routeRevision = StormEntity.findByID(RouteRevisionLog.class, routeRevisionId); //ревизия могла измениться
    routeRevision.description = leverage.leverage_name;
    setRouteRevisionExternalCols(leverage, routeRevision); // Заполним значения атрибутов RouteRevisionLogistic из соответствующих атрибутов LogisticLeverage
    res = routeRevision.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    ItemLog item = StormEntity.findByID(ItemLog.class, leverage.component_item_id);
    setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов LogisticLeverage
    res = item.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    StormCache.remove(Step.class, leverage.component_step_id);
    Step step = StormEntity.findByID(Step.class, leverage.component_step_id);
    if (step != null && leverage.production_time != null &&
      !Objects.equals(step.production_time, leverage.production_time)) {
      step.production_time = leverage.production_time;
      res = step.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    return routeRevision.id;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void copyLeverages(Long frRtRevisionId, Long toRtRevisionId, UserBase usr) {
    if (ScmoTools.isEmptyId(frRtRevisionId) || ScmoTools.isEmptyId(toRtRevisionId)) {
      return;
    }
    List<LogisticLeverage> frLeverages = StormEntity.asList(LogisticLeverage.class, usr, "number",
      new Search().eqUnquoted("top_revision_id", frRtRevisionId));
    for (LogisticLeverage ftLeverage : frLeverages) {
      LogisticLeverage toLeverage = new LogisticLeverage();
      toLeverage.top_revision_id = toRtRevisionId;
      toLeverage.serviceType_id = ftLeverage.serviceType_id;
      toLeverage.shipper_id = ftLeverage.shipper_id;
      toLeverage.shipperAddress_id = ftLeverage.shipperAddress_id;
      toLeverage.receiver_id = ftLeverage.receiver_id;
      toLeverage.receiverAddress_id = ftLeverage.receiverAddress_id;
      toLeverage.transportationType_id = ftLeverage.transportationType_id;
      toLeverage.contractor_id = ftLeverage.contractor_id;
      toLeverage.contract_id = ftLeverage.contract_id;
      toLeverage.foreman_id = ftLeverage.foreman_id;
      toLeverage.production_time = ftLeverage.production_time;
      toLeverage.stockNode_id = ftLeverage.stockNode_id;
      StormResult res = toLeverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  /**
   * Добавление плеча в эталонный маршрут (создание компонента)
   *
   * @param leverage        плечо
   * @param componentItemId ID ТМЦ плеча
   * @param usr             пользователь
   * @return созданный компонент
   */
  private Component addLeverageToBom(LogisticLeverage leverage, Long componentItemId, UserBase usr) {
    StormResult res;
    Long stepId;
    Long routerevisionId;
    LogisticLeverageEntity parentLeverage = entityManager
      .createQuery("select e from LogisticLeverageEntity e " +
        "where e.topRevision.id = :topRevisionId " +
        "  and e.number >= :number " +
        "order by e.number", LogisticLeverageEntity.class)
      .setParameter("topRevisionId", leverage.top_revision_id)
      .setParameter("number", leverage.number)
      .getResultStream().findFirst().orElse(null);
    if (parentLeverage != null) {
      routerevisionId = parentLeverage.getComponentRevision().getId();
      stepId = parentLeverage.getComponentStep().getId();
    } else {
      //самое верхнее плечо
      RouteRevisionEntity parentRevision = entityManager.find(RouteRevisionEntity.class, leverage.top_revision_id);
      if (parentRevision == null) {
        res = StormResult.processError(StormResult.Action.EXEC, usr, true,
          String.format(LangRU.get(LogisticLeverage.ERR_STANDARD_ROUTE), leverage.presentAsSingleString()));
        throw new ApplicationException(res.getLastMessage());
      }
      StepEntity step = entityManager //parentRevision.getFirstStep() м.б. NULL, если одновременно создаются эталонный маршрут и плечи
        .createQuery("select e from StepEntity e " +
          "where e.routeRevision.id = :rrId " +
          "order by e.number", StepEntity.class)
        .setParameter("rrId", parentRevision.getId())
        .setMaxResults(1).getResultStream().findFirst().orElse(null);
      if (step == null) {
        res = StormResult.processError(StormResult.Action.EXEC, usr, true,
          String.format(LangRU.get(LogisticLeverage.ERR_STANDARD_ROUTE_STEP), leverage.presentAsSingleString()));
        throw new ApplicationException(res.getLastMessage());
      }
      routerevisionId = parentRevision.getId();
      stepId = step.getId();
    }
    Component component = new Component();
    component.routerevision_id = routerevisionId;
    component.step_id = stepId;
    component.number = itemBOMService.getMaxNumber(component.step_id);
    component.component_item_id = componentItemId;
    component.qty_converted = BigDecimal.ONE;
    res = component.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    return component;
  }

  /**
   * Перемещение плеч с одного родителя на другого
   *
   * @param oldStepId  ID старого родительского захода
   * @param newStepId  ID нового родительского захода
   * @param newRrevId  ID новой родительского ревизии
   * @param exclCompId ID компонента, который не надо перемещать
   * @param usr        пользователь
   */
  private void moveLeverages(Long oldStepId, Long newStepId, Long newRrevId, Long exclCompId, UserBase usr) {
    if (oldStepId == null || newStepId == null || newRrevId == null) {
      return;
    }
    StormResult res;
    if (exclCompId == null) {
      exclCompId = StormEntity.EMPTY_ID;
    }
    List<ComponentEntity> lst = entityManager
      .createQuery("select e from ComponentEntity e " +
        "where e.step.id = :stepId and e.id <> :exclCompId", ComponentEntity.class)
      .setParameter("stepId", oldStepId)
      .setParameter("exclCompId", exclCompId)
      .getResultList();
    for (ComponentEntity compEn : lst) {
      Component oldComp = dataSource.entity2Model(compEn, Component.class, null, null, entityManager);
      res = oldComp.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      Component newComp = new Component();
      newComp.routerevision_id = newRrevId;
      newComp.step_id = newStepId;
      newComp.number = itemBOMService.getMaxNumber(newComp.step_id);
      newComp.component_item_id = compEn.getComponentItem().getId();
      newComp.qty_converted = compEn.getQtyConverted();
      res = newComp.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  /** Копирование значений атрибутов из LogisticLeverage в RouteRevisionLogistic по совпадению наименования атрибута */
  private static void setRouteRevisionExternalCols(LogisticLeverage leverage, RouteRevisionLog routeRevision) {
    List<MetaEntityField> rrevCols = MetaEntityField.getEntityBaseColumns(RouteRevisionLog.class).stream()
      .filter(mef -> RouteRevisionLogistic.class.getName().equals(mef.extensionClass))
      .collect(Collectors.toList());
    for (MetaEntityField mefRrev : rrevCols) {
      MetaEntityField mefLeverage = MetaEntityField.getFieldMeta(LogisticLeverage.class, mefRrev.field_name);
      if (mefLeverage != null) {
        mefRrev.fld(routeRevision, mefLeverage.fld(leverage));
      }
    }
    routeRevision.externalCols.put("viewLeverage_shipper_id", leverage.shipper_id);
    routeRevision.externalCols.put("viewLeverage_shipperAddress_id", leverage.shipperAddress_id);
    routeRevision.externalCols.put("viewLeverage_receiver_id", leverage.receiver_id);
    routeRevision.externalCols.put("viewLeverage_receiverAddress_id", leverage.receiverAddress_id);
    routeRevision.externalCols.put("viewLeverage_serviceType_id", leverage.serviceType_id);
  }

  /** Копирование значений атрибутов из LogisticLeverage в ItemLogistic по совпадению наименования атрибута */
  private static void setItemExternalCols(LogisticLeverage leverage, ItemLog item) {
    List<MetaEntityField> itemCols = MetaEntityField.getEntityBaseColumns(ItemLog.class).stream()
      .filter(mef -> ItemLogistic.class.getName().equals(mef.extensionClass))
      .collect(Collectors.toList());
    for (MetaEntityField mefItem : itemCols) {
      MetaEntityField mefLeverage = MetaEntityField.getFieldMeta(leverage.getClass(), mefItem.field_name);
      if (mefLeverage != null) {
        mefItem.fld(item, mefLeverage.fld(leverage));
      }
    }
  }

  /** Копирование значений атрибутов из RouteRevision в ItemLogistic */
  private static void setItemExternalCols(RouteRevisionLog routeRevision, ItemLog item) {
    item.externalCols.put("serviceType_id", routeRevision.externalCols.get("viewLeverage_serviceType_id"));
    item.externalCols.put("shipper_id", routeRevision.externalCols.get("viewLeverage_shipper_id"));
    item.externalCols.put("shipperAddress_id", routeRevision.externalCols.get("viewLeverage_shipperAddress_id"));
    item.externalCols.put("receiver_id", routeRevision.externalCols.get("viewLeverage_receiver_id"));
    item.externalCols.put("receiverAddress_id", routeRevision.externalCols.get("viewLeverage_receiverAddress_id"));
    item.externalCols.put("shippingArea_id", routeRevision.externalCols.get("viewLeverage_shippingArea_id"));
    item.externalCols.put("deliveryArea_id", routeRevision.externalCols.get("viewLeverage_deliveryArea_id"));
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteLeverage(LogisticLeverage leverage, UserBase usr) {
    if (leverage == null) {
      return;
    }
    StormResult res;
    RouteRevisionLog routeRevision = StormEntity.findByID(RouteRevisionLog.class, leverage.id);
    if (routeRevision == null) {
      return;
    }
    // Если одновременно меняется/удаляется несколько плеч, то плечо уже могли переподвесить. Поэтому перечитаем его.
    LogisticLeverage currLeverage = StormEntity.findByID(LogisticLeverage.class, leverage.id);
    // Перевесить дочерние плечи на родительское плечо
    moveLeverages(currLeverage.component_step_id, currLeverage.step_id, currLeverage.routerevision_id, null, usr);
    // Исключение из эталонного маршрута
    Component component = StormEntity.findByID(Component.class, currLeverage.component_id);
    if (component != null) {
      res = component.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    Long obsoleteStatusId = stService.getObsoleteStatusId(StatusAllowed.ENTITY_NAME_ROUTEREVISIONLOG, usr);
    boolean isLastRevision = entityManager
      .createQuery("select e.id from RouteRevisionEntity e " +
        "where e.route.id = :routeId and e.id <> :id", Long.class)
      .setParameter("routeId", routeRevision.route_id)
      .setParameter("id", routeRevision.id)
      .getResultList().isEmpty();
    if (!isLastRevision) {
      // Костыль для обхода ошибки типа "object references an unsaved transient instance - save the transient instance before flushing : ru.rightstep.logistic.domain.entity.pdm.LogisticLeverageEntity.componentRevisionLogistic -> ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity"
      //TODO найти другое решение проблемы
      LogisticLeverageEntity lv = entityManager.find(LogisticLeverageEntity.class, leverage.id);
      entityManager.detach(lv);
      // Удаление плеча
      res = routeRevision.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      //TODO если на ревизию есть ссылки в ПСИ, перевести статус в "Аннулирован" и удалить ограничение по модели (с id ТМЦ-эталонного маршрута ?)
    } else if (obsoleteStatusId != null && !obsoleteStatusId.equals(routeRevision.status_id)) {
      // Костыль для обхода ошибки типа "object references an unsaved transient instance - save the transient instance before flushing : ru.rightstep.logistic.domain.entity.pdm.LogisticLeverageEntity.componentRevisionLogistic -> ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity"
      //TODO найти другое решение проблемы
      LogisticLeverageEntity lv = entityManager.find(LogisticLeverageEntity.class, leverage.id);
      entityManager.detach(lv);
      // Если это единственная ревизия в маршруте, то переведем статус в "Аннулирован"
      StormCache.remove(RouteRevisionLog.class, routeRevision.id);
      routeRevision = StormEntity.findByID(RouteRevisionLog.class, routeRevision.id); //запись могла измениться
      routeRevision.status_id = obsoleteStatusId;
      res = routeRevision.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      List<RouteRevisionRestrictionModel> restrictionModels = routeRevision.listRouteRevisionRestrictionModel();
      for (RouteRevisionRestrictionModel rm : restrictionModels) {
        res = rm.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteLeverages(Long routeRevisionId, UserBase usr) {
    List<LogisticLeverageEntity> leverages = entityManager
      .createQuery("select e from LogisticLeverageEntity e " +
        "where e.routerevision.id = :id", LogisticLeverageEntity.class)
      .setParameter("id", routeRevisionId)
      .getResultList();
    leverages.forEach(leverageEn -> {
      LogisticLeverage leverage = dataSource.entity2Model(leverageEn, LogisticLeverage.class, null, null, entityManager);
      self.deleteLeverage(leverage, usr);
    });
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public String calcLeverageName(ItemLog item) {
    Long serviceTypeId = (Long) item.externalCols.get("serviceType_id");
    String serviceTypeName = STR_EMPTY;
    if (serviceTypeId != null) {
      ServiceTypeEntity serviceType = entityManager.find(ServiceTypeEntity.class, serviceTypeId);
      if (serviceType != null) {
        serviceTypeName = serviceType.getName();
      }
    }
    Long emptyId = 0L;
    String shipperId = ScmoTools.coalesce(item.externalCols.get("shipper_id"), emptyId).toString();
    String shipperAddressId = ScmoTools.coalesce(item.externalCols.get("shipperAddress_id"), emptyId).toString();
    String receiverId = ScmoTools.coalesce(item.externalCols.get("receiver_id"), emptyId).toString();
    String receiverAddressId = ScmoTools.coalesce(item.externalCols.get("receiverAddress_id"), emptyId).toString();
    return String.format("%s: %s %s - %s %s",
      serviceTypeName, shipperId, shipperAddressId, receiverId, receiverAddressId);
  }

  private static boolean isStandardRoute(Long routeRevisionId, EntityManager em) {
    return routeRevisionId != null && em
      .createQuery("select e.id from RouteRevisionEntity e " +
        "where id = :id and e.route.item.itemtype.code = :itemType", Long.class)
      .setParameter("id", routeRevisionId)
      .setParameter("itemType", ItemTypeEntity.Codes.STANDARD_ROUTES)
      .setMaxResults(1).getResultStream().findAny().isPresent();
  }

}
