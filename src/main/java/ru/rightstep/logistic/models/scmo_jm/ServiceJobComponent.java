package ru.rightstep.logistic.models.scmo_jm;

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
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceItem;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_jm.JobComponent;
import ru.rightstep.scmo.models.scmo_jm.JobComponentMaterialEditVisible;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_pdm.Component;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice.CURRENCY_LOOKUP_FIELDS;

@StormLang(ru = "Услуги плеча", en = "Leverage services")
public class ServiceJobComponent extends StormEntityJPA<JobComponentLogisticEntity> implements IHaveTableFooter {

  @StormColumn(orderNum = 10, useOnCreate = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  @StormJPA("jobcomponent_description")
  public String description;

  @StormColumn(orderNum = 20, useOnCreate = true)
  @StormLang(ru = "Тип услуги", en = "Service type")
  @StormEntityRef(lazyLinkTo = Item.class, backFilterJS = "bf().in('id', O.itemIds).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobcomponent_item_id")
  public Long item_id;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Правило расчета", en = "Calculation rule")
  @StormFixedSelect(enumClass = ServiceItem.CALCULATION_RULE.class)
  @StormValidator(screenRequired = true)
  public String calculationRule;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormEntityRef(lazyLinkTo = UnitMeasureAllowed.class, validateOnChange = "item_id", backFilterJS = UnitMeasureAllowed.DEFAULT_BACK_FILTER_JS)
  @StormLang(ru = "ЕИ", en = "UM")
  @StormJPA("jobcomponent_unitmeasure_id")
  public Long unitmeasure_id;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Количество", en = "Quantity")
  @StormJPA("jobcomponent_qtyBom")
  @StormValidator(screenRequired = true)
  public BigDecimal qty_converted;

  @StormColumn(orderNum = 60, useOnEdit = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class, lookupShowColumns = CURRENCY_LOOKUP_FIELDS)
  @StormValidator(screenRequired = true)
  public Long currency_id;

  @StormColumn(orderNum = 70, useOnEdit = false)
  @StormLang(ru = "Сумма без НДС", en = "Amount")
  @StormValidator(valGE = 0, screenRequired = true, js = "function(x,o,oo){ return !isNumeric(o.amount) " +
    "|| o.amount <= 10000000000 ? true : \"@{incorrect value_@@_некорректное значение}@\"; }")
  public BigDecimal amount;

  @StormColumn(orderNum = 80, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Tax.class)
  @StormLang(ru = "НДС, %", en = "Tax")
  public Long tax_id;

  @StormColumn(orderNum = 90, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма с НДС", en = "Total amount")
  public BigDecimal total_amount;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = JobComponent.class)
  @StormJPA("jobcomponent_parentJobComponent_id")
  public Long parent_jobcomponent_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = JobComponent.class)
  public Long jobcomponent_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Количество", en = "Quantity")
  @StormJPA("jobcomponent_qtyBom")
  public BigDecimal qty_bom = BigDecimal.ZERO;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String extensionType = JobComponentLogisticEntity.EXTENSION_TYPE.SERVICE.name();

  @StormColumn(useOnTable = false, isPersisted = false)
  public String itemIds;


  public BigDecimal getQty_converted() {
    Item item = StormEntity.findByIDRO(Item.class, this.item_id);
    if (item == null) {
      return BigDecimal.ZERO;
    }
    Long unitmeasureconvId = null;
    if (this.unitmeasure_id == null) {
      this.unitmeasure_id = item.unitmeasure_id;
    }
    // Определяем коэффициент пересчета
    if (!this.unitmeasure_id.equals(item.unitmeasure_id)) {
      unitmeasureconvId = UnitMeasureConv.getUnitMeasureConv(item.unitmeasure_id, this.unitmeasure_id, this.item_id, null);
    }
    if (unitmeasureconvId != null) {
      return UnitMeasureConv.convertQty(unitmeasureconvId, this.unitmeasure_id, this.qty_bom);
    }
    return this.qty_bom;
  }

  public String getItemIds() {
    List<Long> lst = new ArrayList<>();
    if (this.parent_jobcomponent_id != null) {
      lst = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> findItemIds(em), null);
    }
    lst.add(EMPTY_ID);
    return ScmoTools.IdsToString(lst);
  }

  private List<Long> findItemIds(EntityManager em) {
    List<Long> ids = new ArrayList<>();
    JobComponentLogisticEntity jcl = em
      .createQuery("select e from JobComponentLogisticEntity e where e.jobcomponent.id = :jcId", JobComponentLogisticEntity.class)
      .setParameter("jcId", this.parent_jobcomponent_id)
      .getResultStream().findAny().orElse(null);
    if (jcl != null && jcl.getContract() != null) {
      Contract contract = StormEntity.findByIDRO(Contract.class, jcl.getContract().getId());
      Long topContractId = contract.top_contract_id.getVal(contract).val;
      Long finalTopContractId = topContractId == null ? jcl.getContract().getId() : topContractId;
      List<Long> contractIds = StormEntity.asList(Contract.class).stream() //TODO низкая производительность!!! переделать!!!
        .filter(c -> finalTopContractId.equals(c.id) || finalTopContractId.equals(c.top_contract_id.getVal(c).val))
        .map(c -> c.id).collect(Collectors.toList());
      ids = em
        .createQuery("select distinct e.item.id from Item2ContractEntity e where e.contract.id in (:ctIds)", Long.class)
        .setParameter("ctIds", contractIds)
        .getResultList();
    }
    return ids;
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    Search search = super.prepareSearch(usr, colSearch);
    if (search == null) {
      search = new Search();
    }
    if (search.getSearchElement("extensionType") == null) {
      search.eqQuoted("extensionType", "SERVICE");
    }
    return search;
  }

  @Override
  public void validateBeforeSave(JobComponentLogisticEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    this.extensionType = JobComponentLogisticEntity.EXTENSION_TYPE.SERVICE.name();

    StormResult res;

    JobComponentEntity parentJc = null;
    if (this.parent_jobcomponent_id != null) {
      parentJc = em.find(JobComponentEntity.class, this.parent_jobcomponent_id);
    }
    if (this.parent_jobcomponent_id == null || parentJc == null) {
      throw new ApplicationException("Не указано плечо логистической заявки.");
    }
    if (parentJc.getJobSteps() == null || parentJc.getJobSteps().isEmpty()) {
      throw new ApplicationException("У плеча логистической заявки отсутствует заход.");
    }
    if (this.isJustCreated) {
      JobStepEntity js = parentJc.getJobSteps().get(0);
      int number = 1 + (js.getJobComponents() != null && !js.getJobComponents().isEmpty()
        ? js.getJobComponents().get(js.getJobComponents().size() - 1).getNumber() : 0);

      JobComponentMaterialEditVisible jc = new JobComponentMaterialEditVisible();
      jc.primarydemand_id = parentJc.getPrimarydemand().getId();
      jc.parent_jobcomponent_id = parentJc.getId();
      jc.jobstep_id = js.getId();
      jc.number = number;
      jc.item_id = this.item_id;
      jc.unitmeasure_id = this.unitmeasure_id;
      jc.qty_converted = this.qty_converted;
      jc.description = this.description;
      jc.bom_level = parentJc.getBomLevel() + 1;
      jc.plan_bom = PrimaryDemand.PLAN_JOBORDER_BOM.LEVEL_2_CLOSE.name();
      jc.issueTo = Component.ISSUE_TO.ALL.name();
      jc.is_qty_fixed = true;
      jc.isFromCRUD = true;
      res = jc.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      this.jobcomponent_id = jc.id;
    } else {
      JobComponentMaterialEditVisible jc = StormEntity.findByID(JobComponentMaterialEditVisible.class, this.jobcomponent_id);
      if (jc == null) {
        res = StormResult.dbError(StormResult.Action.SAVE, usr, false, this.presentAsSingleString());
        throw new ApplicationException(res.getLastMessage());
      }
      if (!Objects.equals(this.item_id, jc.item_id) || !Objects.equals(this.unitmeasure_id, jc.unitmeasure_id) ||
        !Objects.equals(this.qty_converted, jc.getQty_converted()) || !Objects.equals(this.description, jc.description)
      ) {
        jc.item_id = this.item_id;
        jc.unitmeasure_id = this.unitmeasure_id;
        jc.qty_converted = this.qty_converted;
        jc.description = this.description;
        jc.isFromCRUD = true;
        res = jc.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
//    ContractEntity contract = em
//      .createQuery("select e.contract from JobComponentLogisticEntity e " +
//        "where e.jobcomponent.id = :jcId and e.contract is not nulll", ContractEntity.class)
//      .setParameter("jcId", this.parent_jobcomponent_id)
  }

  @Override
  public void afterDelete(HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterDelete(request, context, entityManager, appContext, usr);

    JobComponent jc = StormEntity.findByID(JobComponent.class, this.jobcomponent_id);
    StormResult res = jc != null ? jc.delete(usr, true, false, null) : StormResult.emptySuccess();
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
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
    params.assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig().addColorClass(ColorClass.total));

    mef.wdg_pars = params.toJson();
  }

  @Override
  public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, StormWidgetParamsMeta.Contexts contextWp, List<? extends StormEntity> data) {
    Map<String, Object> res = new HashMap<>();
    BigDecimal sumAmount = BigDecimal.ZERO;
    BigDecimal sumTotalAmount = BigDecimal.ZERO;
    res.put("description", "ИТОГО");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<ServiceJobComponent> fullData = StormEntity.asList(ServiceJobComponent.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (ServiceJobComponent model : fullData) {
        if (model.amount != null) {
          sumAmount = sumAmount.add(model.amount);
        }
        if (model.total_amount != null) {
          sumTotalAmount = sumTotalAmount.add(model.total_amount);
        }
      }
      long countCurrency = data.stream().map(rec -> ((ServiceJobComponent) rec).currency_id).distinct().count();
      if (countCurrency != 1) {
        sumAmount = sumTotalAmount = null;
      }
    }
    res.put("amount", sumAmount);
    res.put("total_amount", sumTotalAmount);
    return res;
  }

}
