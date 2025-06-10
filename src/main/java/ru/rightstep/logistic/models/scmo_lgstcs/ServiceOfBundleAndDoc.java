package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.ServiceOfBundleEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.Service;
import ru.rightstep.scmo.models.scmo_mdm.Tax;
import ru.rightstep.scmo.models.scmo_mdm.UnitMeasureAllowed;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@StormLang(ru = "Все услуги", en = "All services")
public class ServiceOfBundleAndDoc extends StormEntityJPA<ServiceOfBundleEntity> {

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

    SearchElement se = colSearch.getSearchElement("!bundle_id", Eq.class);
    if (se != null) {
      Long bundle_id = Long.parseLong(se.readFilterUnq());
      List<TransportationDocument> docs = TransportationDocument.asStream(TransportationDocument.class, null, "str_code asc", new Search().eqUnquoted("bundle_id", bundle_id))
              .sorted(Comparator.comparing(s -> s.bundleSequence)).collect(Collectors.toList());
      List<ServiceOfBundle> bundleServices = ServiceOfBundle.asList(ServiceOfBundle.class, null, "", new Search().eqUnquoted("bundle_id", id));

      for (ServiceOfBundle bundleService : bundleServices) {
        ServiceOfBundleAndDoc service = new ServiceOfBundleAndDoc();
        service.bundle_id = bundle_id;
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
          service.bundle_id = bundle_id;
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
    }

    return services.stream();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends ServiceOfBundleEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);


  }
}
