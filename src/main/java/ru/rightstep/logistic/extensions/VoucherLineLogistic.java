package ru.rightstep.logistic.extensions;

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLineLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.ContractorAddress;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormFieldGroupDefMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.math.BigDecimal.ZERO;

public class VoucherLineLogistic extends AbstractStormExtension<VoucherLine> {

  public static final String LOGISTIC_PARAMETERS = "Logistic parameters";

  @StormColumn(orderNum = 140, useOnEdit = false)
  @StormLang(ru = "Номер поручения экспедитора", en = "Contractor order number")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  public String contractorOrderNumber;

  @StormColumn(orderNum = 150,  useOnEdit = false)
  @StormLang(ru = "Номер пакета", en = "Bundle number")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = Bundle.class, forceShortPack = true)
  public Long bundle_id;

  @StormColumn(orderNum = 160,  useOnEdit = false)
  @StormLang(ru = "Документ исполнения транспортировки", en = "Transportation document")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = LeverageDocument.class, forceShortPack = true)
  public Long document_id;

  @StormColumn(orderNum = 165,  useOnEdit = false)
  @StormLang(ru = "Дата документа транспорта", en = "Transportation document date")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  public LocalDateTime document_createDate;

  @StormColumn(orderNum = 166, useOnEdit = false)
  @StormLang(ru = "Ответственный исполнитель ДИ", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class, forceShortPack = true)
  public Long document_foreman_id;

  @StormColumn(orderNum = 170,  useOnEdit = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, forceShortPack = true)
  public Long logisticsorder_id;

  @StormColumn(orderNum = 180,  useOnEdit = false)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  public BigDecimal grossWeight;

  @StormColumn(orderNum = 190, useOnEdit = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  public BigDecimal paidWeight;

  @StormColumn(orderNum = 200, useOnEdit = false,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата отгрузки (факт)", en = "Actual start date")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 210, useOnEdit = false,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата доставки (факт)", en = "Actual end date")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  public LocalDateTime dateActualEnd;

  @StormColumn(orderNum = 220, useOnEdit = false)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  public Long shipper_id;

  @StormColumn(orderNum = 230, useOnEdit = false)
  @StormLang(ru = "Адрес отгрузки", en = "Shipper address")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  public Long shipperAddress_id;

  @StormColumn(orderNum = 240, useOnEdit = false, refreshFormOnChange = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  public Long receiver_id;

  @StormColumn(orderNum = 250, useOnEdit = false)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormFieldGroup(fieldGroupName = LOGISTIC_PARAMETERS)
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  public Long receiverAddress_id;

  @StormColumn(orderNum = 260, useOnEdit = false)
  @StormLang(ru = "Количество мест", en = "Number of packages")
  public Integer numberOfPackages;

  @StormColumn(orderNum = 270, useOnEdit = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  public String document_waybill;

  @StormColumn(orderNum = 280, useOnEdit = false)
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  public LocalDateTime document_dateWaybill;

  @StormColumn(orderNum = 290, useOnEdit = false)
  @StormLang(ru = "Дата Поручения экспедитору", en = "Contractor notification date")
  public LocalDateTime bundle_contractorNotificationDate;

  @StormColumn(orderNum = 450, useOnEdit = false)
  @StormLang(ru = "Подразделение заказчика", en = "Customer department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long logisticsorder_customerContact_mlmNode_id;

  @StormColumn(orderNum = 460, useOnEdit = false)
  @StormLang(ru = "Контакт заказчика", en = "Customer contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long logisticsorder_customerContact_id;


  @Override
  public void overrideGroupDefs(List<StormFieldGroupDefMeta> baseGroupList, UserBase usr, Long id, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideGroupDefs(baseGroupList, usr, id, colSearch, contextWp);
    StormFieldGroupDefMeta groupMeta = new StormFieldGroupDefMeta();
    groupMeta.setGroupName(LOGISTIC_PARAMETERS);
    groupMeta.setGroupLabel("Логистические параметры");
    groupMeta.setType(StormFieldGroupDef.GroupType.PANE);
    groupMeta.setCollapsable(false);
    groupMeta.setHeaderless(true);
    groupMeta.setOrderNum(140);
    baseGroupList.add(groupMeta);
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);
    entityConfigMeta.setDisableDelete(true);
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "contractor_id":
        mef.lookup_columns = "str_code,name,is_logistic";
        mef.back_filter_js = "bf().eqUnq('!is_logistic', true).endBf";
        break;
    }
  }

  @Override
  public void overrideTableFooterColEach(StormEntity model, UserBase usr, MetaEntityField mef, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideTableFooterColEach(model, usr, mef, colSearch, contextWp);

    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    if (me == null || contextWp == null || contextWp.getContextItem("lookup_ref") == null ||
      !contextWp.getContextItem("lookup_ref").getValue().contains(me.getFullName())) {
      return;
    }
    StormWidgetParamsMeta params;
    if (StringUtils.isBlank(mef.wdg_pars)) {
      params = new StormWidgetParamsMeta();
    } else {
      params = JsonHelper.jsonNodeToObject(JsonHelper.parse(mef.wdg_pars), StormWidgetParamsMeta.class);
    }
    params.assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig().addColorClass(ColorClass.total));

    mef.wdg_pars = params.toJson();
  }

  @Override
  public void overrideTableFooterData(StormEntity emptyLoader, Map<String, Object> baseFooterData, UserBase usr, String orderBy, Search colSearch, StormWidgetParamsMeta.Contexts contextWp, List<? extends StormEntity> data) {
    super.overrideTableFooterData(emptyLoader, baseFooterData, usr, orderBy, colSearch, contextWp, data);

    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    if (me == null || contextWp == null || contextWp.getContextItem("lookup_ref") == null ||
      !contextWp.getContextItem("lookup_ref").getValue().contains(me.getFullName())) {
      return;
    }
    Map<String, Object> res = new HashMap<>();
    BigDecimal sumTotalServicesAmount = ZERO;
    baseFooterData.put("contractor_id", "Итого");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<VoucherLine> fullData = StormEntity.asList(VoucherLine.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (VoucherLine model : fullData) {
        if (model.totalServicesAmount != null) {
          sumTotalServicesAmount = sumTotalServicesAmount.add(model.totalServicesAmount);
        }
      }
    }
    baseFooterData.put("totalServicesAmount", sumTotalServicesAmount.compareTo(ZERO) == 0 ? null : sumTotalServicesAmount);
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return VoucherLineLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "voucherLine";
  }

}
