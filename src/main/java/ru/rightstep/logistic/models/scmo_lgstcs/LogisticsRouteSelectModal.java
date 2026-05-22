package ru.rightstep.logistic.models.scmo_lgstcs;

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

import com.google.common.collect.Lists;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Area;
import ru.rightstep.scmo.models.scmo_mdm.ContractorAddress;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;

import java.util.List;
import java.util.Locale;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsRouteSelectModal.FILTER;
import static ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING;

@StormFieldGroupDef(fieldGroupName = FILTER, ru = "Фильтры", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001)
@StormLang(ru = "Выбор маршрута", en = "Route selection")
public class LogisticsRouteSelectModal extends StormEntityModal<Long> {

  public static final String FILTER = "Filter";

  private static final String EXECUTE_ACTION = "execute";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION), "Сохранить маршрут", "Save route");
  }

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Маршрут", en = "Route revision")
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class)
  public Long routerevision_id;

  @StormColumn(orderNum = 20)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long shipper_id;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Адрес отгрузки", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.shipper_id)" +
      ".eq('!address_type', '" + SHIPPING + "')" +
      ".eqUnq('!active', true)" +
      ".endBf")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 40)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Вид", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  public Long logisticsorder_type_id;

  @StormColumn(orderNum = 50)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long receiver_id;

  @StormColumn(orderNum = 60, useOnCreate = true)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.receiver_id)" +
      ".eq('!address_type', '" + SHIPPING + "')" +
      ".eqUnq('!active', true)" +
      ".endBf")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 70)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Зона отгрузки", en = "Shipping area")
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA("shipperAddress_area_id")
  public Long shippingArea_id;

  @StormColumn(orderNum = 80)
  @StormFieldGroup(fieldGroupName = FILTER)
  @StormLang(ru = "Зона доставки", en = "Delivery area")
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA("receiverAddress_area_id")
  public Long deliveryArea_id;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    if (mef.field_name.equals("routerevision_id")) {
      mef.back_filter_js = "bf()" +
        ".eqUnqOrNull('!viewLeverage_shipper_id', O.shipper_id)" +
        ".eqUnqOrNull('!viewLeverage_shipperAddress_id', O.shipperAddress_id)" +
        ".eqUnqOrNull('!viewLeverage_receiver_id', O.receiver_id)" +
        ".eqUnqOrNull('!viewLeverage_receiverAddress_id', O.receiverAddress_id)" +
        ".eqUnqOrNull('!viewLeverage_shippingArea_id', O.shippingArea_id)" +
        ".eqUnqOrNull('!viewLeverage_deliveryArea_id', O.deliveryArea_id)" +
        ".eqUnq('!logisticOrderType_id', O.logisticsorder_type_id)" +
        ".eqUnq('!revision_status_isApproved', true)" +
        ".eq('!itemtype_code', '" + ItemTypeEntity.Codes.STANDARD_ROUTES + "')" +
        ".eq('!route_type', '" + Route.ROUTE_TYPE.LOGISTIC_ROUTE.name() + "')" +
        ".endBf";
    }
  }

  @Override
  protected Long convertParentData(StormEntity parentRec) {
    LogisticsOrder logisticsOrder = (LogisticsOrder) parentRec;
    return logisticsOrder.id;
  }

  @Override
  public StormEntity initModalRecord(List<? extends StormEntity> parentRecords, UserBase usr, Locale locale) {
    LogisticsRouteSelectModal rec = (LogisticsRouteSelectModal) super.initModalRecord(parentRecords, usr, locale);
    if (parentRecords != null && !parentRecords.isEmpty()) {
      LogisticsOrder logisticsOrder = (LogisticsOrder) parentRecords.stream().findFirst().orElse(null);
      rec.logisticsorder_type_id = logisticsOrder.logisticsorder_type_id;
      rec.shipper_id = logisticsOrder.shipper_id;
      rec.shipperAddress_id = logisticsOrder.shipper_address_id;
      rec.receiver_id = logisticsOrder.receiver_id;
      rec.receiverAddress_id = logisticsOrder.receiver_address_id;
      rec.shippingArea_id = logisticsOrder.shippingArea_id;
      rec.deliveryArea_id = logisticsOrder.deliveryArea_id;
    }
    return rec;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Lists.newArrayList(
      new StormAction<LogisticsRouteSelectModal>(EXECUTE_ACTION, new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), EXECUTE_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(LogisticsRouteSelectModal model, UserBase usr) {
          try {
            LogisticsOrderService logisticsOrderService = Storm.getBean(LogisticsOrderService.class);
            List<Long> selectedIds = obtainParentData(model._parentData, Long.class, usr);
            for (Long logisticsorderId : selectedIds) {
              logisticsOrderService.updateRouteRevision(logisticsorderId, model.routerevision_id, usr);
            }
            return BaseController.ok();
          } catch (Exception ex) {
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }
    );
  }

}
