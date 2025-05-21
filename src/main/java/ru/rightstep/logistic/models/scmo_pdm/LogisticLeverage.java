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

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.pdm.LogisticLeverageEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.logistic.models.scmo_pdm.service.IRouteRevisionServiceLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_pdm.*;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.SERVICE_TYPE_BACK_FILTER_JS;

@StormLang(ru = "Плечи маршрута", en = "Logistic leverages")
@StormEntityConfig(defaultOrder = @StormDefaultOrder(column = "number"), disableCopy = true)
public class LogisticLeverage extends StormEntityJPA<LogisticLeverageEntity> {

  public final static String ERR_STANDARD_ROUTE = "Standard route not set.";
  public final static String ERR_STANDARD_ROUTE_STEP = "Standard route does not have a step.";
  public final static String ERR_STANDARD_ROUTE_SN = "Empty or invalid S/N. Check the standard route item code.";
  public final static String ERR_NUMBER = "Empty number is not allowed.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_STANDARD_ROUTE, "Не задан эталонный маршрут.");
    LangRU.put(ERR_STANDARD_ROUTE_STEP, "У эталонного маршрута отсутствует заход.");
    LangRU.put(ERR_STANDARD_ROUTE_SN, "Пустой или недопустимый ЗН. Проверьте номенклатурный номер ТМЦ эталонного маршрута.");
    LangRU.put(ERR_NUMBER, "Пустой № п/п не допустим.");
  }

  @StormColumn(orderNum = 10, useOnLookup = true)
  @StormLang(ru = "№ п/п", en = "#")
  @StormValidator(screenRequired = true, valGT = 0)
  public Integer number;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true, useOnLookup = true, refreshFormOnChange = true)
  @StormLang(ru = "Тип услуги", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class, backFilterJS = SERVICE_TYPE_BACK_FILTER_JS)
  @StormValidator(screenRequired = true)
  @StormJPA("componentItemLogistic_serviceType_id")
  public Long serviceType_id;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("componentItemLogistic_shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class, validateOnChange = "shipper_id",
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.shipper_id || 0)" +
      ".eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "')" +
      ".eqUnq('!active', true)" +
      ".endBf")
  @StormValidator(screenRequired = true, js = RouteRevisionLogistic.JS_VALID_ADDRESS_BY_SHIPPER)
  @StormJPA("componentItemLogistic_shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 50, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("componentItemLogistic_receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class, validateOnChange = "receiver_id",
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.receiver_id || 0)" +
      ".eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "')" +
      ".eqUnq('!active', true)" +
      ".endBf")
  @StormValidator(screenRequired = true, js = RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA("componentItemLogistic_receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 70, useOnCreate = true)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  @StormJPA("componentRevisionLogistic_transportationType_id")
  public Long transportationType_id;

  @StormColumn(orderNum = 80, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Исполнитель", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!is_logistic', true).eqUnq('!active', true).endBf")
  @StormJPA("componentRevisionLogistic_contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 90, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormJPA("componentRevisionLogistic_contract_id")
  public Long contract_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Production time")
  @StormJPA("componentStep_productionTime")
  public BigDecimal production_time;

  @StormColumn(orderNum = 110, useOnCreate = true, useOnCopy = true, isPersisted = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Production time")
  @StormValidator(screenRequired = true, valGE = 0)
  public BigDecimal production_time_edit;

  public BigDecimal getProduction_time_edit() {
    return this.production_time != null ? this.production_time.divide(BigDecimal.valueOf(24), 8, RoundingMode.HALF_UP) : null;
  }

  @StormColumn(orderNum = 120, useOnCreate = true)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("componentRevisionLogistic_foreman_id")
  public Long foreman_id;

  @StormColumn(orderNum = 130, useOnEdit = false)
  @StormLang(ru = "Следующее плечо", en = "Next vertex")
  @StormEntityRef(backFilterJS = "bf().eqUnq('!top_revision_id', O.top_revision_id).ne('id', O.id).endBf")
  public Long next_vertex_id;

  @StormColumn(orderNum = 600, refreshFormOnChange = true)
  @StormLang(en = "Warehouse", ru = "Склад")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.shipper_id)" +
      ".eqUnq('!contractorAddress_id', O.shipperAddress_id)" +
      ".endBf")
  @StormJPA("componentRevisionLogistic_stockNode_id")
  public Long stockNode_id;


  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Уровень вложенности", en = "Bom level")
  @StormJPA("bomLevel")
  public Integer bom_level;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "ЗН", en = "SN")
  public Integer sn;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ItemLog.class)
  @StormJPA("topItem_id")
  public Long top_item_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Route.class)
  @StormJPA("topRoute_id")
  public Long top_route_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class)
  @StormJPA("topRevision_id")
  public Long top_revision_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ItemLog.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  public Long item_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Route.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  public Long route_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  public Long routerevision_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Step.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  public Long step_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Component.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  public Long component_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ItemLog.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  @StormJPA("componentItem_id")
  public Long component_item_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Route.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  @StormJPA("componentRoute_id")
  public Long component_route_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  @StormJPA("componentRevision_id")
  public Long component_revision_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Step.class, disableFK = true) //disableFK чтобы не словить ошибку валидации ERR_SAVE_VALIDATION_INVALID_REF при одновременном изменении нескольких строк
  @StormJPA("componentStep_id")
  public Long component_step_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("componentItemLogistic_serviceType_leverageType")
  public String leverageType;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("componentItemLogistic_serviceType_stormSingleString")
  public String serviceType_sss;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Integer oldNumber;

  @Deprecated
  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Наименование плеча", en = "Leverage name")
  @StormJPA("componentRevision_description")
  public String leverage_name;

  private List<Long> createdIDs; //ID Созданных записей для корректного отображения в GUI

  @Override
  public List<Long> getCreatedIDs() {
    return this.createdIDs;
  }


  public Long getNext_vertex_id() {
    if (this.next_vertex_id != null) {
      return next_vertex_id;
    }
    if (this.bom_level != null && this.bom_level == 1) {
      return null;
    }
    Step step = StormEntity.findByIDRO(Step.class, this.step_id);
    return step != null ? step.routerevision_id : null;
  }

  @Override
  public void entity2Model(LogisticLeverageEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.oldNumber = entity.getNumber();
    this.production_time_edit = getProduction_time_edit();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LogisticLeverageEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.isEmpty()) {
      return;
    }
    Map<Long, List<LogisticLeverageEntity>> mapByStep = entities.stream()
      .map(e -> (LogisticLeverageEntity) e).collect(Collectors.groupingBy(e -> e.getComponentStep().getId()));
    for (StormEntity model : models) {
      LogisticLeverage m = (LogisticLeverage) model;
      if (m.bom_level != null && m.bom_level > 1 && mapByStep.containsKey(m.step_id)) {
        m.next_vertex_id = mapByStep.get(m.step_id).get(0).getId();
      }
    }
  }

  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    LogisticLeverage leverage = (LogisticLeverage) super.initRecord(copyFromId, usr, locale);
    IDataSource ds = getDataSource();
    LogisticLeverageEntity lastLeverage = ds.executeInCommonTransaction((em, l) -> em
      .createQuery("select e from LogisticLeverageEntity e " +
        "where e.topRevision.id = :topRevision " +
        "order by e.bomLevel", LogisticLeverageEntity.class)
      .setParameter("topRevision", leverage.top_revision_id)
      .setMaxResults(1).getResultStream().findFirst().orElse(null), null);
    if (lastLeverage == null) {
      RouteRevisionLog rr = StormEntity.findByIDRO(RouteRevisionLog.class, leverage.top_revision_id);
      if (rr != null && rr.findRouteRO() != null) {
        Route route = rr.findRouteRO();
        if (route != null) {
          ItemLog item = StormEntity.findByIDRO(ItemLog.class, route.item_id);
          if (item != null) {
            leverage.shipper_id = (Long) item.externalCols.get("shipper_id");
            leverage.shipperAddress_id = (Long) item.externalCols.get("shipperAddress_id");
          }
        }
      }
    } else if (lastLeverage.getComponentItem() != null) {
      ItemLog item = StormEntity.findByIDRO(ItemLog.class, lastLeverage.getComponentItem().getId());
      if (item != null) {
        leverage.shipper_id = (Long) item.externalCols.get("receiver_id");
        leverage.shipperAddress_id = (Long) item.externalCols.get("receiverAddress_id");
      }
    }
    return leverage;
  }

  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {

    IRouteRevisionServiceLogistic revisionService = Storm.getBean(IRouteRevisionServiceLogistic.class);
    try {
    	this.validateBeforeSave(usr);

      if (this.isJustCreated) {
        this.id = revisionService.createLeverage(this, usr);
      } else {
        this.id = revisionService.updateLeverage(this, usr);
      }
      // ID созданной записи для корректного отображения в GUI
      if (this.createdIDs == null) {
        this.createdIDs = Arrays.asList(this.id);
      } else {
        this.createdIDs.add(this.id);
      }
    } catch (Exception ex) {
      return StormResult.validationError(usr, isSilent, ex);
    }
    StormResult stormResult = StormResult.emptySuccess();
    if (usr != null) {
      stormResult.addSuccess(StormResult.Action.SAVE, usr, isSilent, this.presentAsSingleString());
    }
    return stormResult;
  }

  @Override
  public StormResult validateAllBeforeSave(List<? extends StormEntity> models, UserBase usr, boolean isSilent, StormWidgetParamsMeta.Contexts contextWp) {
    // Могут одновременно изменять №пп у нескольких плеч. Номера могут быть от балды, важен порядок следования.
    // Поэтому для корректного сохранения установленного порядка перенумеруем плечи с учетом строк, которые не меняются.
    String ids = models.stream().map(StormEntity::idStr).collect(Collectors.joining(STR_COMMA));
    Long topRevisionId = models.stream().map(m -> ((LogisticLeverage) m).top_revision_id).findFirst().orElse(null); //д.б. только один top_revision_id TODO убедиться, что это так
    List<LogisticLeverage> otherLeverages = StormEntity.asList(LogisticLeverage.class, usr, "",
      new Search().eqUnquoted("top_revision_id", topRevisionId).notIn("id", ids));
    List<LogisticLeverage> sortedLeverages = Stream.concat(models.stream().map(m -> (LogisticLeverage) m), otherLeverages.stream())
      .filter(l -> l.number != null)
      .sorted(Comparator.comparing(l -> ((LogisticLeverage) l).number)
        .thenComparing(l -> ((LogisticLeverage) l).number - ScmoTools.coalesce(((LogisticLeverage) l).oldNumber, 0)))
      .collect(Collectors.toList());
    int num = 1;
    for (LogisticLeverage leverage : sortedLeverages) {
      leverage.number = num++;
    }
    return super.validateAllBeforeSave(models, usr, isSilent, contextWp);
  }

  public void validateBeforeSave(UserBase usr) {
    IDataSource ds = Storm.getBean(IDataSource.class);
    if (ScmoTools.isEmptyId(this.top_revision_id)) {
      throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
        ERR_STANDARD_ROUTE, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
    }
    if (this.sn == null) {
      RouteRevisionLog topRevision = StormEntity.findByIDRO(RouteRevisionLog.class, this.top_revision_id);
      if (topRevision == null) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_STANDARD_ROUTE, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      ItemLog topItem = StormEntity.findByIDRO(ItemLog.class, topRevision.item_id);
      if (topItem == null) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_STANDARD_ROUTE, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      try {
        this.sn = Integer.parseInt(topItem.str_code);
      } catch (NumberFormatException e) {
      }
    }
    if (this.sn == null) {
    	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
        ERR_STANDARD_ROUTE_SN, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
    }
    if (this.isJustCreated) {
      // Новое плечо добавляем в конец (2-й уровень BOM)
      this.number = 1 + ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select e.number from LogisticLeverageEntity e " +
          "where e.topRevision.id = :topRevisionId " +
          "order by e.number desc", Integer.class)
        .setParameter("topRevisionId", this.top_revision_id)
        .getResultStream().findFirst().orElse(0), null);
    }
    this.number = this.number == null ? 1 : this.number;
    if (this.production_time_edit != null) {
      this.production_time = this.production_time_edit.multiply(BigDecimal.valueOf(24));
    }
    this.production_time = ScmoTools.coalesce(this.production_time, BigDecimal.ZERO);

    if (this.shipper_id == null) {
      this.shipperAddress_id = null;
    }
    if (this.receiver_id == null) {
      this.receiverAddress_id = null;
    }
//    if (this.contractor_id == null) {
//      this.contract_id = null;
//    }
    if (this.serviceType_id != null &&
      this.shipper_id != null && this.shipperAddress_id != null &&
      this.receiver_id != null && this.receiverAddress_id != null) {
      boolean duplicate = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select e.id from LogisticLeverageEntity e " +
          "join e.componentItemLogistic cil " +
          "where e.id <> :id and e.topRevision.id = :topRevisionId " +
          "  and cil.serviceType.id = :serviceTypeId " +
          "  and cil.shipper.id = :shipperId " +
          "  and cil.shipperAddress.id = :shipperAddressId " +
          "  and cil.receiver.id = :receiverId " +
          "  and cil.receiverAddress.id = :receiverAddressId", Long.class)
        .setParameter("id", this.id)
        .setParameter("topRevisionId", this.top_revision_id)
        .setParameter("serviceTypeId", this.serviceType_id)
        .setParameter("shipperId", this.shipper_id)
        .setParameter("shipperAddressId", this.shipperAddress_id)
        .setParameter("receiverId", this.receiver_id)
        .setParameter("receiverAddressId", this.receiverAddress_id)
        .getResultStream().findAny().isPresent(), null);
      if (duplicate) {
        throw new ApplicationException(
          "В маршруте не должны быть указаны два плеча с одинаковыми атрибутами Тип услуги, Грузоотправитель с адресом, Грузополучатель с адресом."
        );
      }
    }
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    IRouteRevisionServiceLogistic revisionService = Storm.getBean(IRouteRevisionServiceLogistic.class);
    try {
      UserBase usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
      revisionService.deleteLeverage(this, usr);
    } catch (Exception ex) {
      throw new ApplicationException(ex.getLocalizedMessage(), ex);
    }
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);
    switch (fieldName) {
      case "shipper_id":
        this.shipperAddress_id = null;
        break;
      case "receiver_id":
        this.receiverAddress_id = null;
        break;
      case "contractor_id":
        this.contract_id = null;
        break;
      case "contract_id":
        if (this.contract_id != null && this.contractor_id == null) {
          this.contractor_id = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(ContractEntity.class, this.contract_id))
            .map(ContractEntity::getContractor).filter(Objects::nonNull)
            .map(EntityBase::getId).orElse(null), null);
        }
        break;
      case "serviceType_id":
        this.stockNode_id = null;
        String lvType = StormEntity.byIDRO(ServiceType.class, this.serviceType_id)
          .map(serviceType -> serviceType.leverageType)
          .orElse(null);
        for (MetaEntityField col : cols) {
          switch (col.field_name) {
            case "transportationType_id":
              col.is_screen_required = LEVERAGE_TYPE.TRANSPORT.name().equals(lvType);
              break;
            case "stockNode_id":
              col.is_screen_required = LEVERAGE_TYPE.STORING.name().equals(lvType);
              break;
          }
        }
        break;
      case "stockNode_id":
        if (this.stockNode_id != null && LEVERAGE_TYPE.STORING.name().equals(this.leverageType) &&
          (this.shipper_id == null || this.shipperAddress_id == null || this.receiver_id == null || this.receiverAddress_id == null)) {
          WarehouseLog warehouse = StormEntity.findByIDRO(WarehouseLog.class, this.stockNode_id);
          if (warehouse != null) {
            this.shipper_id = ScmoTools.coalesce(this.shipper_id, (Long) warehouse.externalCols.get("contractor_id"));
            this.shipperAddress_id = ScmoTools.coalesce(this.shipperAddress_id, (Long) warehouse.externalCols.get("contractorAddress_id"));
            this.receiver_id = ScmoTools.coalesce(this.receiver_id, this.shipper_id, (Long) warehouse.externalCols.get("contractor_id"));
            this.receiverAddress_id = ScmoTools.coalesce(this.receiverAddress_id, this.shipperAddress_id, (Long) warehouse.externalCols.get("contractorAddress_id"));
          }
        }
        break;
    }
    return cols;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    cols = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isEmptyId(entId)) {
      return cols;
    }

    Long topRevisionId = this.top_revision_id;
    if (ScmoTools.isEmptyId(topRevisionId) && Search.isNotEmpty(colSearch)) {
      topRevisionId = colSearch.getSearchElementLongValue("!top_revision_id");
    }
    Status status = StormEntity.byIDRO(RouteRevisionLog.class, topRevisionId)
      .map(rr -> StormEntity.findByIDRO(Status.class, rr.status_id)).orElse(null);
    boolean isNew = status != null && status.is_new;
    boolean isApproved = status != null && status.is_approved;
    cols.forEach(mef -> {
        switch (mef.field_name) {
          case "transportationType_id":
            mef.is_screen_required = LEVERAGE_TYPE.TRANSPORT.name().equals(this.leverageType);
            break;
          case "stockNode_id":
            mef.use_on_edit = isNew && LEVERAGE_TYPE.STORING.name().equals(this.leverageType);
            mef.is_screen_required = LEVERAGE_TYPE.STORING.name().equals(this.leverageType);
            break;
          case "foreman_id":
          case "production_time_edit":
            mef.use_on_edit = isNew || isApproved;
            break;
          default:
            if (!isNew) {
              mef.use_on_edit = false;
            }
            break;
        }
      }
    );

    return cols;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

    if (!Search.isEmpty(colSearch)) {
      if (usr != null) {
        Long topRevisionId = colSearch.getSearchElementLongValue("!top_revision_id");
        if (!NumbersHelper.isEmptyId(topRevisionId)) {
          Status status = StormEntity.byIDRO(RouteRevisionLog.class, topRevisionId)
            .map(rr -> StormEntity.findByIDRO(Status.class, rr.status_id)).orElse(null);
          boolean isNew = status != null && status.is_new;
          boolean isApproved = status != null && status.is_approved;
          if (!isNew) {
            entityConfigMeta.setDisableCreate(true);
            entityConfigMeta.setDisableDelete(true);
            entityConfigMeta.setDisableCopy(true);
          }
          if (!isNew && !isApproved) {
            entityConfigMeta.setDisableEdit(true);
            entityConfigMeta.setDisableSave(true);
          }
        }
      }
    }
  }

  @Override
  public String presentAsSingleString() {
    if (this.number == null) return null;
    return this.serviceType_sss == null ? this.number.toString() : String.format("%s: %s", this.number, this.serviceType_sss);
  }

}
