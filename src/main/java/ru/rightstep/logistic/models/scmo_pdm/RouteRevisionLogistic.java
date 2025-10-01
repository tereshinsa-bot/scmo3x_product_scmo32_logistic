package ru.rightstep.logistic.models.scmo_pdm;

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
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_pdm.service.IRouteRevisionServiceLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.SERVICE_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.LEVERAGES;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormFieldGroupDef(fieldGroupName = LEVERAGES, ru = "Плечи маршрута")
public class RouteRevisionLogistic extends AbstractStormExtension<RouteRevisionLog> {

  public static final String LEVERAGES = "Leverages";

  public static final String JS_VALID_ADDRESS_BY_SHIPPER = "function(x,o,oo){ return !isNumeric(o.shipperAddress_id) " +
    "|| o.shipper_id == x.contractor_id ? true : \"@{incorrect value_@@_некорректное значение}@\"; }";
  public static final String JS_VALID_ADDRESS_BY_RECEIVER = "function(x,o,oo){ return !isNumeric(o.receiverAddress_id) " +
    "|| o.receiver_id == x.contractor_id ? true : \"@{incorrect value_@@_некорректное значение}@\"; }";

  @StormColumn(orderNum = 30, useOnTable = false)
  @StormLang(ru = "Номер маршрута", en = "Route number")
  public String str_code;

  @StormColumn(orderNum = 60, useOnEdit = false, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormValidator(required = true, screenRequired = true)
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  @StormLang(ru = "Вид заявки", en = "Order_type")
  public Long logisticOrderType_id;

  @StormColumn(orderNum = 70, useOnEdit = false, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormJPA(value = "viewLeverage_shipper_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
      expression = "(select il.shipper.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long shipper_id;

  @StormColumn(orderNum = 80, useOnEdit = false, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Адрес отгрузки", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(js = JS_VALID_ADDRESS_BY_SHIPPER)
  @StormJPA(value = "viewLeverage_shipperAddress_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
      expression = "(select il.shipperAddress.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long shipperAddress_id;

  @StormColumn(orderNum = 100, useOnEdit = false, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormJPA(value = "viewLeverage_receiver_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
      expression = "(select il.receiver.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long receiver_id;

  @StormColumn(orderNum = 110, useOnEdit = false, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(js = JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA(value = "viewLeverage_receiverAddress_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
    expression = "(select il.receiverAddress.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long receiverAddress_id;

  @StormColumn(orderNum = 160, useOnEdit = false, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormLang(ru = "Зона отгрузки", en = "Shipping area")
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA(value = "viewLeverage_shippingArea_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
      expression = "(select il.shippingArea.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long shippingArea_id;

  @StormColumn(orderNum = 170, useOnEdit = false, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormLang(ru = "Зона доставки", en = "Delivery area")
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA(value = "viewLeverage_deliveryArea_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
      expression = "(select il.deliveryArea.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long deliveryArea_id;

  @StormColumn(orderNum = 720, useOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Тип", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class, backFilterJS = SERVICE_TYPE_BACK_FILTER_JS)
  @StormJPA(value = "viewLeverage_serviceType_id",
    fieldExpression = @StormJPAFunction( //по другому обойти soft-фильтрацию не удалось
      expression = "(select il.serviceType.id from ItemLogisticEntity il where il.item = {0})", fields = "route_item_id"))
  public Long serviceType_id;

  @StormColumn(orderNum = 730, useOnTable = false)
  @StormLang(ru = "Исполнитель", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long contractor_id;

  @StormColumn(orderNum = 740, useOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  public Long contract_id;

  @StormColumn(orderNum = 750, useOnTable = false)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long foreman_id;

  @StormColumn(orderNum = 760, useOnTable = false)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  public Long transportationType_id;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public BigDecimal production_time; //используется для создания захода, присвоение значения в RouteRevisionServiceImplLogistic.createLeverage

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Integer sn; //используется для создания ограничения ревизии, присвоение значения в RouteRevisionServiceImplLogistic.createLeverage

  @StormColumn(useOnTable = false)
  public Long stockNode_id;

  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = @StormEntityRef(
        lazyLinkTo = LogisticLeverage.class,
        backFilterJS = "bf().eqUnq('!top_revision_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = LEVERAGES)
  @StormLang(ru = "Плечи маршрута", en = "Logistic leverages")
  public String leverages;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("status_isApproved")
  public Boolean isApproved;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "logisticOrderType_id":
      case "shipper_id":
      case "shipperAddress_id":
      case "receiver_id":
      case "receiverAddress_id":
      case "shippingArea_id":
      case "deliveryArea_id":
      case "created_at":
      case "status_id":
        mef.use_on_table = true;
        mef.show_on_table = true;
        break;
      case "name":
        mef.columnNameRU = "Наименование маршрута";
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.use_on_create = true;
        mef.use_on_copy = true;
        mef.use_on_edit = true;
        break;
      case "route_id":
        mef.use_on_table = false;
        mef.show_on_table = false;
        mef.show_on_detail = false;
        mef.use_on_edit = false;
        break;
      case "servicetype_id":
      case "leverages":
        mef.use_on_table = true;
        mef.show_on_table = false;
        break;
      default:
        mef.use_on_table = false;
        mef.use_on_create = false;
        mef.use_on_copy = false;
        break;
    }
  }

  @Override
  public List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, StormEntity model, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideCols(usr, cols, colSearch, model, contextWp);

    if (ScmoTools.isNotEmptyId(model.id)) {
      boolean standardRoute = isStandardRoute(model.id);
      boolean isNew;
      if (standardRoute) {
        RouteRevisionLog routeRevision = (RouteRevisionLog) model;
        isNew = StormEntity.byIDRO(Status.class, routeRevision.status_id).map(s -> s.is_new).orElse(false);
      } else {
        isNew = false;
      }
      cols.forEach(mef -> {
        if (standardRoute && !isNew) {
          mef.use_on_edit = false;
        }
        switch (mef.field_name) {
          case "name":
          case "status_id":
            mef.use_on_edit = true;
            break;
          case "shipperAddress_id":
            mef.columnNameRU = standardRoute ? "Адрес отгрузки" : "Адрес грузоотправителя";
            break;
          case "receiverAddress_id":
            mef.columnNameRU = standardRoute ? "Адрес доставки" : "Адрес грузополучателя";
            break;
          case "shippingArea_id":
          case "deliveryArea_id":
            if (standardRoute) {
              mef.is_screen_required = model.externalCols.get("shippingArea_id") != null || model.externalCols.get("deliveryArea_id") != null;
            }
            break;
        }
      });
    }
    return cols;
  }

  private static boolean isStandardRoute(Long routeRevisionId) {
    return Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> {
      RouteRevisionEntity rr = em.find(RouteRevisionEntity.class, routeRevisionId);
      return rr != null && rr.getRoute() != null && rr.getRoute().getItem() != null &&
        rr.getRoute().getItem().getItemtype() != null &&
        ItemTypeEntity.Codes.STANDARD_ROUTES.equals(rr.getRoute().getItem().getItemtype().getCode());
    }, null);
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return RouteRevisionLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "revision";
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    entityConfigMeta.setOpenDetailOnCreate(true);
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);
  }

  @Override
  public void refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp, StormEntity model, List<MetaEntityField> newCols) {
    super.refreshOnDataChange(fieldName, usr, search, contextWp, model, newCols);
    switch (fieldName) {
      case "shipper_id":
        model.externalCols.remove("shipperAddress_id");
        break;
      case "receiver_id":
        model.externalCols.remove("receiverAddress_id");
        break;
      case "serviceType_id":
        this.stockNode_id = null;
        break;
      case "shippingArea_id":
      case "deliveryArea_id":
        if (isStandardRoute(model.id)) {
          boolean useArea = model.externalCols.get("shippingArea_id") != null || model.externalCols.get("deliveryArea_id") != null;
          if (useArea) {
            model.externalCols.remove("shipper_id");
            model.externalCols.remove("shipperAddress_id");
            model.externalCols.remove("receiver_id");
            model.externalCols.remove("receiverAddress_id");
          }
          for (MetaEntityField col : newCols) {
            switch (col.field_name) {
              case "shippingArea_id":
              case "deliveryArea_id":
                col.is_screen_required = useArea;
                break;
            }
          }
        }
        break;
    }
  }

  @Override
  public void preBeforeDelete(StormEntity model, HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    RouteRevisionLog routeRevision = (RouteRevisionLog) model;
    if (!routeRevision.isNew()) {
      StormResult res = StormResult.validationError(StormResult.Action.DELETE, usr, true, RouteRevision.ERR_ROUTEREVISION_STATUS_CONSTRAINT,
        RouteRevision.STR_ROUTEREVISION_CHANGE_RESTRICTION, routeRevision.presentAsSingleString());
      throw new ApplicationException(res.getLastMessage());
    }
    boolean standardRoute = isStandardRoute(routeRevision.id);
    if (standardRoute) {
      boolean logisticsOrderExists = entityManager
        .createQuery("select e from LogisticsOrderEntity e where e.routerevision.id = :id")
        .setParameter("id", routeRevision.id)
        .setMaxResults(1).getResultStream().findAny().isPresent();
      if (logisticsOrderExists) {
        throw new ApplicationException("Удалить эталонный маршрут нельзя, существуют заявки с данным эталонным маршрутом.");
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
          "Удалить эталонный маршрут нельзя, в логистических заявках %s присутствуют ссылки на плечи.", loCodes));
      }
    }
    try {
      getRevisionLogisticService().deleteLeverages(model.id, usr);
    } catch (Exception ex) {
      throw new ApplicationException(ex.getLocalizedMessage(), ex);
    }
    boolean lastRevision = routeRevision.findParent().listChildren(null).size() == 1;
    appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
      StormResult res = StormResult.emptySuccess();
      if (standardRoute) {
        // Удалить ТМЦ эталонного маршрута
        ItemLog item = StormEntity.findByID(ItemLog.class, routeRevision.item_id);
        res = item.delete(usr, true, false, null);
      } else if (lastRevision) {
        // При удалении последней ревизии удалить маршрут
        Route route = StormEntity.findByID(Route.class, routeRevision.route_id);
        res = route.delete(usr, true, false, context);
      }
      if (!res.wasSuccessful()) {
        usr.createMessage(UserMessageLevel.ERROR, res.getLastMessage()); //TODO проверить, что сообщение не дублирует стандартное поведение
      }
    }));
    // Удаление ТМЦ эталонного маршрута
    routeRevision.setParentContext(true); //для обхода ограничения удаления последней ревизии
    super.preBeforeDelete(model, request, context, entityManager, appContext, usr);
  }

  @Override
  public void preValidateBeforeSave(StormEntity model, EntityBase entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.preValidateBeforeSave(model, entity, locale, context, em, appContext, usr);
    RouteRevisionLog routeRevision = (RouteRevisionLog) model;
    IRouteRevisionServiceLogistic revisionLogisticService = getRevisionLogisticService();

    boolean standardRoute = ScmoTools.isEmptyId(routeRevision.route_id) || isStandardRoute(model.id); //для эталонных маршрутов route_id изначально не известен

    routeRevision.copyBOM = false;
    routeRevision.copyResources = false;
    routeRevision.copyOperations = false;
    routeRevision.copyItemRevisionRestrictions = false;
    routeRevision.copyRouteRevisionRestrictions = false;

    if (standardRoute) {
      if (model.externalCols.get("shippingArea_id") != null && model.externalCols.get("deliveryArea_id") != null) {
        model.externalCols.remove("shipper_id");
        model.externalCols.remove("shipperAddress_id");
        model.externalCols.remove("receiver_id");
        model.externalCols.remove("receiverAddress_id");
      }
      revisionLogisticService.validateStandardRoute(routeRevision);
      if (routeRevision.isJustCreated && ScmoTools.isEmptyId(routeRevision.route_id)) {
        routeRevision.route_id = revisionLogisticService.findOrCreateRoute(routeRevision, usr);
      }
    }

    if (ScmoTools.isNotEmptyId(routeRevision.route_id)) {
      RouteEntity routeEn = em.find(RouteEntity.class, routeRevision.route_id);
      if (routeEn != null &&
        Route.ROUTE_TYPE.LOGISTIC_ROUTE.equals(routeEn.getRouteType()) &&
        !ItemType.ITEM_TYPE.LOGISTICS_PSEUDOPRODUCTS.equals(routeEn.getItem().getItemtype().getItemType())) {
        throw new ApplicationException("Для ТМЦ с видом отличным от \"Логистические псевдоизделия\" не разрешен выбор маршрута с типом \"Логистический маршрут\".");
      }
    }

    if (standardRoute && !routeRevision.isJustCreated) {
      revisionLogisticService.validateStandardRouteLeverages(routeRevision, usr);
    }
  }

  @Override
  public void afterSave(StormEntity model, EntityBase entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(model, entity, httpRequest, context, em, appContext, usr);
    RouteRevisionLog routeRevision = (RouteRevisionLog) model;
    IRouteRevisionServiceLogistic revisionLogisticService = getRevisionLogisticService();
    revisionLogisticService.createStepAndRestriction(routeRevision, usr);
    if (routeRevision.isJustCreated && ScmoTools.isNotEmptyId(routeRevision.copyFrom_id)) {
      if (isStandardRoute(routeRevision.id)) {
        revisionLogisticService.copyLeverages(routeRevision.copyFrom_id, routeRevision.id, usr);
      }
    }
  }

  private static IRouteRevisionServiceLogistic getRevisionLogisticService() {
    return Storm.getBean(IRouteRevisionServiceLogistic.class);
  }

}
