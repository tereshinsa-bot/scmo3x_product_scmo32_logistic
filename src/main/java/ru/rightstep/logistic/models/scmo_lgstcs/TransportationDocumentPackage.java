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

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityComplex;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static java.math.BigDecimal.ZERO;

@StormLang(ru = "Тарные места документа исполнения", en = "Transportation document packages")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "number")})
public class TransportationDocumentPackage extends StormEntityComplex implements IHaveTableFooter {

  private final static String ERR_LOGISTICSORDER = "Unspecified logistics order.";
  private final static String ERR_LOGISTICSORDER_PACKAGE = "This package is not related to the package from the logistics order.";
  private final static String ERR_PACKAGE_NOT_EXISTS = "This package does no exists in the logistics order.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_LOGISTICSORDER, "Не указана заявка.");
    LangRU.put(ERR_LOGISTICSORDER_PACKAGE, "Тарное место не связано с тарным местом из заявки.");
    LangRU.put(ERR_PACKAGE_NOT_EXISTS, "Данное тарное место отсутствует в заявке.");
  }

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "№", en = "#")
  public Integer num;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, backFilterJS = "bf().in('id', O.logisticsOrders_ids).endBf")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Тип тарного места", en = "Container")
  @StormEntityRef(lazyLinkTo = Container.class)
  @StormValidator(screenRequired = true)
  public Long container_id;

  @StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Длина (мм)", en = "Length (mm)")
  @StormValidator(valGE = 0)
  @StormJPA("dimLength")
  public BigDecimal dim_length;

  @StormColumn(orderNum = 50, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Ширина (мм)", en = "Width (mm)")
  @StormValidator(valGE = 0)
  @StormJPA("dimWidth")
  public BigDecimal dim_width;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Высота (мм)", en = "Height (mm)")
  @StormValidator(valGE = 0)
  @StormJPA("dimHeight")
  public BigDecimal dim_height;

  @StormColumn(orderNum = 70, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Вес НЕТТО (кг)", en = "Net weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("netWeight")
  public BigDecimal net_weight;

  @StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  @StormValidator(valGE = 0,
    js = "function (x,o,oo) { return " +
      "Number(x.gross_weight) >= Number(x.net_weight) || !x.gross_weight || !x.net_weight ? true " +
      ": \"@{order min <= order max_@@_Вес БРУТТО должен быть не меньше веса НЕТТО}@\";}")
  @StormJPA("grossWeight")
  public BigDecimal gross_weight;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = LogisticsOrderPackages.class)
  public Long loPackage_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String logisticsOrders_ids;


  @Override
  public Stream<? extends StormEntity> asStream(UserBase usr, String orderBy, Search colSearch) {
    if (Search.isEmpty(colSearch)) {
      return Stream.empty();
    }
    String loIds = getLoIds(colSearch);
    AtomicInteger i = new AtomicInteger(1);
    Stream<TransportationDocumentPackage> res = StormEntity.asStream(LogisticsOrderPackages.class, usr, orderBy, colSearch)
      .flatMap(loPck -> {
        if (loPck.qty == null || loPck.qty <= 0) {
          return Stream.empty();
        }
        TransportationDocumentPackage model = StormEntity.copyEntity(loPck, new TransportationDocumentPackage(), (f) -> true);
        model.loPackage_id = loPck.id;
        return Stream
          .iterate(model, tdPck -> StormEntity.copyEntity(model, new TransportationDocumentPackage(), (f) -> true))
          .limit(loPck.qty);
      })
      .peek(model -> {
        model.num = i.getAndIncrement();
        model.id = Long.valueOf(model.num);
        model.logisticsOrders_ids = loIds;
      });
    res = StormEntityComplex.filterByCols(TransportationDocumentPackage.class, res, colSearch);
    res = StormEntityComplex.orderByComparator(TransportationDocumentPackage.class, res, orderBy);
    return res;
  }

  private static String getLoIds(Search colSearch) {
    return Optional.ofNullable(colSearch.getSearchElement("!logisticsorder_id"))
      .map(SearchElement::readFilterUnq).orElse(null);
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    cols = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    // При создании новой записи logisticsOrders_ids пустое, а в initRecord нет colSearch
    if (StringUtils.isBlank(this.logisticsOrders_ids) && Search.isNotEmpty(colSearch)) {
      String loIds = getLoIds(colSearch);
      if (StringUtils.isNotBlank(loIds)) {
        cols.forEach(col -> {
          switch (col.field_name) {
            case "logisticsorder_id":
              col.back_filter_js = "bf().in('id', '" + loIds + "').endBf";
          }
        });
      }
    }
    return cols;
  }

  @Override
  public void overrideTableFooterColEach(UserBase usr, MetaEntityField mef, Search colSearch, Contexts contextWp) {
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
  public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, Contexts contextWp, List<? extends StormEntity> data) {
    Map<String, Object> res = new HashMap<>();
    BigDecimal sumTotalNetWeight = ZERO;
    BigDecimal sumTotalGrossWeight = ZERO;
    res.put("dim_height", "ИТОГО ПАРТИЯ");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<TransportationDocumentPackage> fullData = StormEntity.asList(TransportationDocumentPackage.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (TransportationDocumentPackage model : fullData) {
        if (model.net_weight != null) {
          sumTotalNetWeight = sumTotalNetWeight.add(model.net_weight);
        }
        if (model.gross_weight != null) {
          sumTotalGrossWeight = sumTotalGrossWeight.add(model.gross_weight);
        }
      }
    }
    res.put("net_weight", sumTotalNetWeight);
    res.put("gross_weight", sumTotalGrossWeight);
    return res;
  }

  @Override
  public StormResult delete(UserBase usr, boolean isSilent, boolean disableSec, Contexts contextWp) {
    if (this.loPackage_id == null) {
      return StormResult.validationError(StormResult.Action.DELETE, usr, isSilent,
        ERR_LOGISTICSORDER_PACKAGE, null, this.presentAsSingleString());
    }
    LogisticsOrderPackages loPackage = StormEntity.findByID(LogisticsOrderPackages.class, this.loPackage_id);
    if (loPackage == null) {
      return StormResult.validationError(StormResult.Action.DELETE, usr, isSilent,
        ERR_PACKAGE_NOT_EXISTS, null, this.presentAsSingleString());
    }
    if (loPackage.qty == null || loPackage.qty <= 1) {
      return loPackage.delete(usr, isSilent, disableSec, contextWp);
    } else {
      loPackage.qty -= 1;
      return loPackage.save(usr, isSilent, disableSec, contextWp);
    }
  }

  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, Contexts contextWp) {
    StormResult res;
    if (this.logisticsorder_id == null) {
      return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
        ERR_LOGISTICSORDER, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
    }
    LogisticsOrderPackages oldPackage = null;
    if (this.loPackage_id != null) {
      oldPackage = StormEntity.findByID(LogisticsOrderPackages.class, this.loPackage_id);
      if (oldPackage == null) {
        return StormResult.validationError(StormResult.Action.DELETE, usr, isSilent,
          ERR_PACKAGE_NOT_EXISTS, null, this.presentAsSingleString());
      }
    }
    LogisticsOrderPackages newPackage = StormEntity.asStream(LogisticsOrderPackages.class, usr, "",
        new Search()
          .eqUnquoted("logisticsorder_id", this.logisticsorder_id)
          .eqUnquoted("container_id", this.container_id)
          .eqUnquoted("dim_length", this.dim_length)
          .eqUnquoted("dim_width", this.dim_width)
          .eqUnquoted("dim_height", this.dim_height)
          .eqUnquoted("net_weight", this.net_weight)
          .eqUnquoted("gross_weight", this.gross_weight))
      .findAny().orElse(null);
    if (newPackage != null) {
      if (this.loPackage_id != null && Objects.equals(newPackage.id, oldPackage.id)) {
        // Если у тарного места заявки кол-во == 1, то просто обновим его. Больше ничего не надо делать.
        if (oldPackage.qty == null || oldPackage.qty <= 1) { //на всякий случай проверим на NULL и <1
          oldPackage.dim_length = this.dim_length;
          oldPackage.container_id = this.container_id;
          oldPackage.dim_width = this.dim_width;
          oldPackage.dim_height = this.dim_height;
          oldPackage.net_weight = this.net_weight;
          oldPackage.gross_weight = this.gross_weight;
          oldPackage.qty = ScmoTools.coalesce(oldPackage.qty, 1);
          return oldPackage.save(usr, isSilent, disableSec, contextWp);
        }
      }
      // Либо добавили новоё место, либо изменили атрибуты другого так, что они совпали с этим
      newPackage.qty = newPackage.qty != null ? newPackage.qty + 1 : 1;
    } else {
      // Не нашли подходящее место, сделаем новое
      newPackage = new LogisticsOrderPackages();
      newPackage.logisticsorder_id = this.logisticsorder_id;
      newPackage.container_id = this.container_id;
      newPackage.dim_length = this.dim_length;
      newPackage.dim_width = this.dim_width;
      newPackage.dim_height = this.dim_height;
      newPackage.net_weight = this.net_weight;
      newPackage.gross_weight = this.gross_weight;
      newPackage.qty = 1;
    }
    res = newPackage.save(usr, isSilent, disableSec, contextWp);
    if (!res.wasSuccessful()) {
      return res;
    }
    // У прежнего места уменьшим кол-во
    if (this.loPackage_id != null) {
      if (oldPackage.qty == null || oldPackage.qty <= 1) {
        return oldPackage.delete(usr, isSilent, disableSec, contextWp);
      } else {
        oldPackage.qty -= 1;
        return oldPackage.save(usr, isSilent, disableSec, contextWp);
      }
    }
    return super.save(usr, isSilent, disableSec, contextWp);
  }

}
