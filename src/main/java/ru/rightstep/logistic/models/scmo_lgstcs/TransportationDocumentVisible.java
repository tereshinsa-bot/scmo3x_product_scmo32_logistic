package ru.rightstep.logistic.models.scmo_lgstcs;

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import java.math.BigDecimal;
import java.util.*;

import static java.math.BigDecimal.ZERO;

/** Документы исполнения транспортировки */
public class TransportationDocumentVisible extends TransportationDocument implements IHaveTableFooter {

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "document_id":
        mef.use_on_table = true;
        break;
    }
  }

  @Override
  public void overrideTableFooterColEach(UserBase usr, MetaEntityField mef, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    StormWidgetParamsMeta params;
    if (StringUtils.isBlank(mef.wdg_pars)) {
      params = new StormWidgetParamsMeta();
    } else {
      params = JsonHelper.jsonNodeToObject(JsonHelper.parse(mef.wdg_pars), StormWidgetParamsMeta.class);
    }
    params
      .assignIconConfig(null)
      .assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig().addColorClass(ColorClass.total));
    mef.wdg_pars = params.toJson();
  }

  @Override
  public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, StormWidgetParamsMeta.Contexts contextWp, List<? extends StormEntity> data) {
    Map<String, Object> res = new HashMap<>();
    int numberOfPackages = 0;
    BigDecimal totalGrossWeight = BigDecimal.ZERO;
    BigDecimal paidWeight = BigDecimal.ZERO;
    BigDecimal volume = BigDecimal.ZERO;
    BigDecimal sumAmount = BigDecimal.ZERO;
    BigDecimal sumServicesTotalAmount = ZERO;
    if (data != null) {
      boolean calculateTotalAmount = true;
      Long currencyId = EMPTY_ID;
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<TransportationDocument> fullData = StormEntity.asList(TransportationDocument.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (TransportationDocument model : fullData) {
        if (model.number_of_packages != null) {
          numberOfPackages = numberOfPackages + model.number_of_packages;
        }
        if (model.logisticsorder_packages_total_gross_weight != null) {
          totalGrossWeight = totalGrossWeight.add(model.logisticsorder_packages_total_gross_weight);
        }
        if (model.logisticsorder_packages_paid_weight != null) {
          paidWeight = paidWeight.add(model.logisticsorder_packages_paid_weight);
        }
        if (model.logisticsorder_packages_volume != null) {
          volume = volume.add(model.logisticsorder_packages_volume);
        }
        if (calculateTotalAmount) {
          if (Objects.equals(currencyId, EMPTY_ID) || Objects.equals(currencyId, model.currency_id)) {
            currencyId = model.currency_id;
            if (model.amount != null) {
              sumAmount = sumAmount.add(model.amount);
            }
          } else {
            // Разные валюты - не считаем
            calculateTotalAmount = false;
            sumAmount = null;
          }
        }
        if (model.services_total_amount != null) {
          sumServicesTotalAmount = sumServicesTotalAmount.add(model.services_total_amount);
        }
      }
    }
    res.put("document_id", "Итого");
    res.put("number_of_packages", numberOfPackages == 0 ? null : numberOfPackages);
    res.put("logisticsorder_packages_total_gross_weight", totalGrossWeight.compareTo(BigDecimal.ZERO) == 0 ? null : totalGrossWeight);
    res.put("logisticsorder_packages_paid_weight", paidWeight.compareTo(BigDecimal.ZERO) == 0 ? null : paidWeight);
    res.put("logisticsorder_packages_volume", volume.compareTo(BigDecimal.ZERO) == 0 ? null : volume);
    res.put("amount", sumAmount == null || sumAmount.compareTo(BigDecimal.ZERO) == 0 ? null : sumAmount);
    res.put("services_total_amount", sumServicesTotalAmount.compareTo(BigDecimal.ZERO) == 0 ? null : sumServicesTotalAmount);
    return res;
  }

}
