package ru.rightstep.logistic.models.scmo_lgstcs;

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceOfBundleEntity;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_jm.ShiftTaskLine;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.Service;
import ru.rightstep.scmo.models.scmo_mdm.Tax;
import ru.rightstep.scmo.models.scmo_mdm.UnitMeasureAllowed;
import ru.rightstep.scmo.storm.ScmoDataType;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@StormLang(ru = "Все услуги", en = "All services")
public class ServiceOfBundleAndDoc extends StormEntityJPA<ServiceOfBundleEntity> implements IHaveTableFooter {

  @StormColumn(orderNum = 10, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Пакет", en = "Bundle")
  @StormEntityRef(lazyLinkTo = Bundle.class)
  public Long bundle_id;

  @StormColumn(orderNum = 20, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 30, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Услуга", en = "Service")
  @StormEntityRef(lazyLinkTo = Service.class)
  public Long service_id;

  @StormColumn(orderNum = 40, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "ЕИ", en = "UM")
  @StormEntityRef(lazyLinkTo = UnitMeasureAllowed.class)
  public Long unitmeasure_id;

  @StormColumn(orderNum = 50, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Количество", en = "Quantity")
  public BigDecimal qty;

  @StormColumn(orderNum = 60, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Тариф", en = "Cost")
  public BigDecimal cost;

  @StormColumn(orderNum = 70, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 80, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма без НДС", en = "Amount")
  public BigDecimal amount;

  @StormColumn(orderNum = 90, useOnEdit = false, isPersisted = false)
  @StormEntityRef(lazyLinkTo = Tax.class)
  @StormLang(ru = "НДС, %", en = "Tax")
  public Long tax_id;

  @StormColumn(orderNum = 100, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма с НДС", en = "Total amount")
  public BigDecimal total_amount;

  @Override
  public Stream<? extends StormEntity> asStream(UserBase usr, String orderBy, Search colSearch) {
    List<ServiceOfBundleAndDoc> services = new ArrayList<>();

    List<TransportationDocument> docs = TransportationDocument.asStream(TransportationDocument.class, null, "str_code asc", colSearch)
            .sorted(Comparator.comparing(s -> s.bundleSequence)).collect(Collectors.toList());
    List<ServiceOfBundleGenerate> bundleServices = ServiceOfBundle.asList(ServiceOfBundleGenerate.class, null, "", colSearch);

    for (ServiceOfBundleGenerate bundleService : bundleServices) {
      ServiceOfBundleAndDoc service = new ServiceOfBundleAndDoc();
      service.bundle_id = bundleService.bundle_id;
      service.service_id = bundleService.service_id;
      service.unitmeasure_id = bundleService.unitmeasure_id;
      service.qty = bundleService.qty;
      service.cost = bundleService.cost;
      service.currency_id = bundleService.currency_id;
      service.amount = bundleService.amount;
      service.tax_id = bundleService.tax_id;
      service.total_amount = bundleService.total_amount;

      services.add(service);
    }

    for (TransportationDocument doc : docs) {
      List<LeverageDocumentService> docServices = LeverageDocumentService.asList(LeverageDocumentService.class, null, "", new Search().eqUnquoted("document_id", doc.id));
      for (LeverageDocumentService documentService : docServices) {
        ServiceOfBundleAndDoc service = new ServiceOfBundleAndDoc();
        service.document_id = doc.id;
        service.service_id = documentService.service_id;
        service.unitmeasure_id = documentService.unitmeasure_id;
        service.qty = documentService.qty;
        service.cost = documentService.cost;
        service.currency_id = documentService.currency_id;
        service.amount = documentService.amount;
        service.tax_id = documentService.tax_id;
        service.total_amount = documentService.total_amount;

        services.add(service);
      }
    }

    return services.stream();
  }

  @Override
  public void overrideTableFooterColEach(UserBase usr, MetaEntityField mef, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    StormWidgetParamsMeta params;
    if (StringUtils.isBlank(mef.wdg_pars)){
      params = new StormWidgetParamsMeta();
    }
    else {
      params = JsonHelper.jsonNodeToObject(JsonHelper.parse(mef.wdg_pars), StormWidgetParamsMeta.class);
    }
    if (mef.field_name.equals("total")) {
      mef.wdg_name = StormColumn.widget.text.name();
      mef.data_type= ScmoDataType.STRING_80.name();
    }
    params.assignIconConfig(null)
            .assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig().addColorClass(ColorClass.total));
    mef.wdg_pars = params.toJson();
  }

  @Override
  public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, StormWidgetParamsMeta.Contexts contextWp, List<? extends StormEntity> data) {
    Map<String, Object> res = new HashMap<>();
    res.put("service_id", "Итого");
    BigDecimal allTotalAmount = BigDecimal.ZERO;

    if (data != null) {
      List<ServiceOfBundleAndDoc> fullData = StormEntity.asList(ServiceOfBundleAndDoc.class, usr, "", colSearch);
      for (ServiceOfBundleAndDoc model : fullData) {
        if (model.total_amount != null) {
          allTotalAmount = allTotalAmount.add(model.total_amount);
        }
      }
    }

    res.put("total_amount", allTotalAmount.compareTo(BigDecimal.ZERO) == 0 ? null : allTotalAmount);

    return res;
  }
}
