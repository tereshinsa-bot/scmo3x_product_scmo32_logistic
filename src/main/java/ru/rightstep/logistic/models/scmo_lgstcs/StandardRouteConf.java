package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.StandardRouteConfEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_amm.AbstractReportConf;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.meta.StormEntityRefMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormLang(ru = "Эталонные маршруты", en = "Standard routes")
@StormFieldGroupDef(fieldGroupName = "RouteRevisionLogistic", ru = "Ревизии эталонного маршрута")
@StormEntityConfig(liteLoadMode = true)
public class StandardRouteConf extends AbstractReportConf<StandardRouteConfEntity> {

  @StormColumn(orderNum = 10)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  public Long shipper_id;

//  @StormColumn(orderNum = 20)
//  @StormEntityRef(lazyLinkTo = .class)
//  @StormLang(ru = "Адрес отгрузки", en = "Address_for_dispatch")
//  public Long address_for_dispatch_id;

  @StormColumn(orderNum = 30)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  public Long receiver_id;

//  @StormColumn(orderNum = 40)
//  @StormEntityRef(lazyLinkTo = .class)
//  @StormLang(ru = "Адрес доставки", en = "Delivery address")
//  public Long delivery_address_id;

  //  Статус - выбор из справочника статусов, выводятся только эталонные маршруты с указанным статусом, множественный выбор.
  @StormColumn(orderNum = 50)
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormLang(ru = "Статус", en = "Status")
  public Long status_id;

  @StormColumn(orderNum = 60, showOnTable = false, isPersisted = false, useOnEdit = false, widgetType = extTable)
  @StormLang(en = "RouteRevisionLogistic", ru = "Ревизии эталонного маршрута")
  @StormFieldGroup(fieldGroupName = "RouteRevisionLogistic")
  public String revision;

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    if (mef.field_name.equals("revision")) {
      String bf = "bf()" +
        ".eqUnq('!shipper_id', O.shipper_id)" +
//                                          ".eqUnq('!address_for_dispatch_id', O.address_for_dispatch_id)" +
        ".eqUnq('!receiver_id', O.receiver_id)" +
//                                          ".eqUnq('!delivery_address_id', O.delivery_address_id)" +
        ".eqUnq('!status_id', O.status_id)" +
        ".eq('!itemtype_code', '" + ItemTypeEntity.Codes.STANDARD_ROUTES + "')" +
        ".eq('!route_type', '" + Route.ROUTE_TYPE.LOGISTIC_ROUTE.name() + "')" +
        ".endBf";
      mef.wdg_pars = new StormWidgetParamsMeta()
        .assignBlockDetailedView(false)
        .addLink(new StormEntityRefMeta()
          .assignLazyLink(RouteRevisionLog.class)
          .assignFilter(bf))
        .toJson();
    }
  }
}
