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

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.FundingSourceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressesEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrder;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_ppm.PurchasePlanConf;
import ru.rightstep.scmo.models.scmo_sys.LastFieldKey;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.ICopyable;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

//TODO вынести в LogisticsOrderVisible расчетные поля
@StormFieldGroupDef(fieldGroupName = CONTRACTORS, ru = "Контрагенты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, isCollapsed = true)
@StormFieldGroupDef(fieldGroupName = CUSTOMER, ru = "Заказчик", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, isCollapsed = true)
@StormFieldGroupDef(fieldGroupName = PLANNER, ru = "Ответственный за планирование", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, isCollapsed = true)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS, ru = "Информация о грузе + Коды аналитического учета")
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION_NOTES, ru = "Особые отметки", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, parent = SHIPMENT_INFORMATION_AND_ANALYTICS)
@StormFieldGroupDef(fieldGroupName = INVOICES, ru = "Товарные накладные/инвойсы")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormFieldGroupDef(fieldGroupName = ADDITIONAL_ORDERS, ru = "Дополнительные заявки")
@StormFieldGroupDef(fieldGroupName = ROUTE, ru = "Маршрут")
@StormFieldGroupDef(fieldGroupName = ATTACHMENTS, ru = "Вложения")
@StormFieldGroupDef(fieldGroupName = COMMENTS, ru = "Комментарии")
@StormFieldGroupDef(fieldGroupName = HISTORY, ru = "История")
@StormLang(ru = "Логистическая заявка", en = "Logistics order")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "str_code")})
public class LogisticsOrder extends PrimaryDemand implements ICopyable {

  public static final String CONTRACTORS = "Supplier";
  public static final String CUSTOMER = "Customer";
  public static final String PLANNER = "Planner";
  public static final String SHIPMENT_INFORMATION_AND_ANALYTICS = "Shipment information";
  public static final String SHIPMENT_INFORMATION_NOTES = "Special notes";
  public static final String INVOICES = "Invoices";
  public static final String PACKAGES = "Packages";
  public static final String ADDITIONAL_ORDERS = "Additional orders";
  public static final String ROUTE = "Route";
  public static final String ATTACHMENTS = "Attachments";
  public static final String COMMENTS = "Comments";
  public static final String HISTORY = "History";

  public static final String ROUTE_SELECTION_ACTION = "routeSelection";

  //Условие-предикат для определения полей для создания объектов на основе донора
  public final static Predicate<MetaEntityField> COPY_FILTER_WITHOUT_USEONCOPY_CONDITION = mef -> {
    if (mef == null || Stream.of("status_id", "mdm_code", "is_fixed_release", "asSingleString", "str_code")
      .anyMatch(s -> s.equalsIgnoreCase(mef.getColumnName()))) {
      return false;
    } else {
      return !mef.useOnCopy() && mef.isPersisted();
    }
  };

  public enum BASIS {
    @StormLang(en = "Series", ru = "Серия")
    SERIES,
    @StormLang(en = "PPO", ru = "ППО")
    PPO,
    @StormLang(en = "Sending for repair", ru = "Отправка в ремонт")
    REPAIR_SEND,
    @StormLang(en = "Return from repair", ru = "Возврат из ремонта")
    REPAIR_RETURN;

    public static class CONST {
      public final static String SERIES = "SERIES";
      public final static String PPO = "PPO";
      public final static String REPAIR_SEND = "REPAIR_SEND";
      public final static String REPAIR_RETURN = "REPAIR_RETURN";
    }
  }

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), ROUTE_SELECTION_ACTION), "Выбор маршрута", "Route selection");
  }


  @StormColumn(orderNum = 10, useOnLookup = true, useOnEdit = false, useInSingleString = true)
  @StormLang(ru = "№ Заявки", en = "#")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvCode, screenRequired = true)
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("dateReceive")
  public LocalDateTime date_receive; //Дата перевода заявки в статус «Обработка»

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Дата готовности груза", en = "Ready to ship date")
  @StormJPA("dateReadyToShip")
  @StormValidator(screenRequired = true)
  public LocalDateTime date_ready_to_ship; //TODO валидация: не может быть ранее даты создания заявки

  @StormColumn(orderNum = 50, useOnEdit = false)
  @StormLang(ru = "Связанная заявка", en = "Parent logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormJPA("parentPrimaryDemand_id")
  public Long parent_primarydemand_id;

  @StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class)
  @StormJPA("logisticsOrderType_id")
  @StormValidator(screenRequired = true)
  public Long logisticsorder_type_id; //TODO значение по умолчанию

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Расчетная дата доставки", en = "Calc Delivery Date")
//  @StormJPA("view_dateCalcEnd") //TODO сделать view, кандидат на перенос в LogisticsOrderVisible?
  public LocalDateTime date_calc_end;

  //TODO кандидат на перенос в LogisticsOrderVisible
  @StormColumn(orderNum = 100, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Задачи", en = "Tasks")
//TODO
//  @StormCrudLookup(
//    hasRecordGetter = "hasTasks",
//    links = @StormEntityRef(
//      lazyLinkTo = Tasks.class,
//      backFilterJS = "bf().in('id', O.бла-бла.endBf",
//      tabLang = @StormLang(ru = "Список документов", en = "Documents List")
//    )
//  )
//  @StormJPA("parentPrimaryDemandList_ids") //TODO сделать select count(*) from ... ?
  public Integer tasks_count; // Системный счетчик на выполненных комментариев-заданий по заявке

  @StormColumn(orderNum = 101)
  @StormLang(ru = "Транспортировка РФ", en = "Shipment RF")
  @StormJPA("shipmentRF")
  public Boolean shipment_RF = false;

  @StormColumn(orderNum = 102)
  @StormLang(ru = "Транспортировка м/н", en = "Shipment abroad")
  @StormJPA("shipmentAbroad")
  public Boolean shipment_abroad = false;

  @StormColumn(orderNum = 103)
  @StormLang(ru = "Таможенное оформление", en = "Customs")
  public Boolean customs = false;

  @StormColumn(orderNum = 104)
  @StormLang(ru = "Страхование", en = "Insurance")
  public Boolean insurance = false;

  @StormColumn(orderNum = 110, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Заявка скорректирована", en = "Is changed")
//  @StormJPA("isChanged") //TODO решить isPersisted = false или true, в первом случае кандидат на перенос в LogisticsOrderVisible
  public Boolean is_changed = false;  // Указатель, корректировалась ли заявка после того, как маршрут был сформирован

  @StormColumn(orderNum = 120, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Перевыставить затраты", en = "Cost Reclaim")
//  @StormJPA("isNeedReissue") //TODO решить isPersisted = false или true, в первом случае кандидат на перенос в LogisticsOrderVisible
  public Boolean cost_reclaim;  // Индикатор, что по заявке необходимо выполнить процедуру перевыставления затрат

  /* Поставщик */
  @StormColumn(orderNum = 200)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormValidator(screenRequired = true)
  public Long supplier_id;

  @StormColumn(orderNum = 210)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eq('!contractor_id', O.contractor_id).endBf")
  @StormJPA("supplierContract_id")
  @StormValidator(screenRequired = true)
  public Long supplier_contract_id;

//TODO
//  @StormColumn(orderNum = 220)
//  @StormLang(ru = "Условия поставки", en = "Delivery terms")
//  @StormFieldGroup(fieldGroupName = SUPPLIER)
////TODO  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eq('!contractor_id', O.contractor_id).endBf")
//  @StormValidator(screenRequired = true)
//  @StormJPA("!!!")
//  public Long delivery_terms_id;
  @Deprecated
  @StormColumn(orderNum = 220)
  @StormLang(ru = "Условия поставки", en = "Delivery terms")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("deliveryTerms_str")
  @StormValidator(screenRequired = true)
  public String delivery_terms_str;

  @StormColumn(orderNum = 230)
  @StormLang(ru = "Назначение груза", en = "Destination of the shipment")
  @StormFixedSelect(enumClass = BASIS.class)
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormValidator(screenRequired = true)
  public String basis;

  @StormColumn(orderNum = 231, refreshFormOnChange = true)
  @StormLang(ru = "Собственник имущества", en = "Goods owner")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = GoodsOwner.class)
  @StormJPA("goodsOwner_id")
  @StormValidator(screenRequired = true)
  public Long goods_owner_id;

  @StormColumn(orderNum = 232)
  @StormLang(ru = "Иной собственник имущества", en = "Other goods owner")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("goodsOwnerOther")
  public String goods_owner_other;


  /* Грузоотправитель */
  @StormColumn(orderNum = 300, refreshFormOnChange = true)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormValidator(screenRequired = true)
  public Long shipper_id;

  @StormColumn(orderNum = 310)
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorAddresses.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!address_type', '" + ContractorAddressesEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormJPA("shipperAddress_id")
  public Long shipper_address_id;

  @StormColumn(orderNum = 320)
  @StormLang(ru = "Контакт грузоотправителя", en = "Shipper contact")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContacts.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).endBf")
  @StormJPA("shipperContact_id")
  public Long shipper_contact_id;

  @StormColumn(orderNum = 330, useOnEdit = false)
  @StormLang(ru = "E-mail грузоотправителя", en = "Shipper e-mail")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("shipperContact_email")
  @StormValidator(js = Contractor.JS_EMAIL)
  public String shipper_email;

  @StormColumn(orderNum = 340, useOnEdit = false)
  @StormLang(ru = "Телефон грузоотправителя", en = "Shipper phone")
  @StormJPA("shipperContact_phone")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  public String shipper_phone;


  /* Грузополучатель */
  @StormColumn(orderNum = 400, refreshFormOnChange = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormValidator(screenRequired = true)
  public Long receiver_id;

  @StormColumn(orderNum = 410)
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorAddresses.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressesEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormJPA("receiverAddress_id")
  public Long receiver_address_id;

  @StormColumn(orderNum = 420)
  @StormLang(ru = "Контакт грузополучателя", en = "Receiver contact")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContacts.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).endBf")
  @StormJPA("receiverContact_id")
  public Long receiver_contact_id;

  @StormColumn(orderNum = 430, useOnEdit = false)
  @StormLang(ru = "E-mail грузополучателя", en = "Receiver e-mail")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("receiverContact_email")
  @StormValidator(js = Contractor.JS_EMAIL)
  public String receiver_email;

  @StormColumn(orderNum = 440, useOnEdit = false)
  @StormLang(ru = "Телефон грузополучателя", en = "Receiver phone")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("receiverContact_phone")
  public String receiver_phone;


  /* Заказчик */
  @StormColumn(orderNum = 500, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Заказчик", en = "Customer")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long customer_id;

  @StormColumn(orderNum = 510, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Подразделение", en = "Customer department")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long customer_mlmnode_id;

  @StormColumn(orderNum = 520, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Контакт", en = "Customer contact")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long customer_contact_id;

  @StormColumn(orderNum = 530, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "E-mail", en = "Customer e-mail")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  public String customer_email;

  @StormColumn(orderNum = 540, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Телефон", en = "Customer phone")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  public String customer_phone;


  /* Ответственный за планирование */
  @StormColumn(orderNum = 600, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Контрагент", en = "Planner contractor")
  @StormFieldGroup(fieldGroupName = PLANNER)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long planner_contractor_id;

  @StormColumn(orderNum = 610, useOnEdit = false)
  @StormLang(ru = "Подразделение", en = "Planner department")
  @StormFieldGroup(fieldGroupName = PLANNER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("plannerContact_mlmNode_id")
  public Long planner_mlmnode_id;

  @StormColumn(orderNum = 620, refreshFormOnChange = true)
  @StormLang(ru = "Контакт", en = "Planner contact")
  @StormFieldGroup(fieldGroupName = PLANNER)
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("plannerContact_id")
  public Long planner_contact_id;

  @StormColumn(orderNum = 630, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "E-mail", en = "Planner e-mail")
  @StormFieldGroup(fieldGroupName = PLANNER)
  public String planner_email;

  @StormColumn(orderNum = 640, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Телефон", en = "Planner phone")
  @StormFieldGroup(fieldGroupName = PLANNER)
  public String planner_phone;



  /* Информация о грузе + Коды аналитического учета */
  @StormColumn(orderNum = 700)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  public Boolean fragile;

  @StormColumn(orderNum = 710)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("proneToBroke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("doNotTilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, refreshFormOnChange = true)
  @StormLang(ru = "Опасный", en = "Hazardous")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  public Boolean hazardous;

  @StormColumn(orderNum = 740)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = DangerClasses.class)
  @StormJPA("hazardClass_id")
  public Long hazard_class_id;

  @StormColumn(orderNum = 750, refreshFormOnChange = true)
  @StormLang(ru = "Контроль штабелирования", en = "Stacking control")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("stackingControl")
  public Boolean stacking_control;

  @StormColumn(orderNum = 760)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("numberStackingTiers")
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 770, refreshFormOnChange = true)
  @StormLang(ru = "Температурный контроль", en = "Temperature control")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("temperatureControl")
  public Boolean temperature_control;

  @StormColumn(orderNum = 780)
  @StormLang(ru = "Минимальная температура", en = "Minimum temperature")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("temperatureMin")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 790)
  @StormLang(ru = "Максимальная температура", en = "Maximum temperature")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("temperatureMax")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 800)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("shipmentName")
  public String shipment_name;

  @StormColumn(orderNum = 810)
  @StormLang(ru = "Наименование груза (eng)", en = "Shipment name (eng)")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("shipmentNameEng")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"shipment_name_eng\", \"^[^а-яА-ЯёЁ]*$\", false, scrvName, null, null, null, null, null, null, null, null, null);}")
  public String shipment_name_eng;

  @StormColumn(orderNum = 820)
  @StormLang(ru = "Стоимость груза", en = "Cost of goods")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("costOfGoods")
  @StormValidator(valGE = 0)
  public BigDecimal cost_of_goods;

  @StormColumn(orderNum = 830, showOnTable = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 840, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_NOTES)
  public String note;

  @StormColumn(orderNum = 850, refreshFormOnChange = true)
  @StormLang(ru = "Программа", en = "Program")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntity.Codes.PR_CL + "').endBf")
  @StormValidator(screenRequired = true)
  public Long programClassification_id;

  @StormColumn(orderNum = 860, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Проект", en = "Project")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf()" +
      ".eqUnq('!top_id', O.programClassification_id)" +
      ".eq('!root_code', '" + ClassifierEntity.Codes.PR_CL + "')" +
      ".endBf")
  @StormValidator(screenRequired = true)
  public Long projectClassification_id;

  @StormColumn(orderNum = 870)
  @StormLang(ru = "Номер заказа", en = "Customer order")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormValidator(stdTypes = StormValidator.StdJS.scrvHelp)
  public String customerorder;

  @StormColumn(orderNum = 880, refreshFormOnChange = true)
  @StormLang(ru = "Источник финансирования", en = "Funding source")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = FundingSource.class)
  @StormJPA("fundingSource_id")
  @StormValidator(screenRequired = true)
  public Long funding_source_id;

  @StormColumn(orderNum = 890)
  @StormLang(ru = "Иной источник финансирования", en = "Other funding source")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormJPA("fundingSourceOther")
  public String funding_source_other;

  @StormColumn(orderNum = 900)
  @StormLang(ru = "Компания", en = "Company")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = CompanyCodes.class)
  @StormJPA("companyCode_id")
//  @StormValidator(screenRequired = true)
  public Long company_code_id;

  @StormColumn(orderNum = 910)
  @StormLang(ru = "Идентификатор ГОЗ/ГГЗ", en = "SDO")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  public String sdo;

  @StormColumn(orderNum = 920)
  @StormLang(ru = "МВЗ", en = "MVZ")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = MVZ.class)
  @StormValidator(screenRequired = true)
  public Long mvz_id;

  @StormColumn(orderNum = 930)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormValidator(stdTypes = StormValidator.StdJS.scrvHelp)
  public String customerorderline;

  @StormColumn(orderNum = 940)
  @StormLang(ru = "ОАУ", en = "Analytical object")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = AnalyticalObject.class)
  @StormJPA("analyticalObject_id")
  @StormValidator(screenRequired = true)
  public Long analytical_object_id;

  @StormColumn(orderNum = 950)
  @StormLang(ru = "Статья БДДС", en = "Section BDDS")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = SectionBDDS.class)
//  @StormValidator(screenRequired = true)
  public Long sectionBDDS_id;

  @StormColumn(orderNum = 960)
  @StormLang(ru = "Цель перевозок", en = "Delivery objective")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS)
  @StormEntityRef(lazyLinkTo = DeliveryObjective.class)
  @StormJPA("deliveryObjective_id")
  @StormValidator(screenRequired = true)
  public Long delivery_objective_id;


  @StormColumn(orderNum = 2010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderInvoices.class,
        backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = INVOICES)
  @StormLang(ru = "Товарные накладные/инвойсы", en = "Invoices")
  public String invoices;

  @StormColumn(orderNum = 2020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderPackages.class,
        backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;

  @StormColumn(orderNum = 2040, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderChildren.class,
        backFilterJS = "bf().eqUnq('!parent_primarydemand_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = ADDITIONAL_ORDERS)
  @StormLang(ru = "Дополнительные заявки", en = "Additional orders")
  public String children;

  @StormColumn(orderNum = 2050, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable
//TODO
//    , widgetParms = @StormWidgetParams(
//      links = @StormEntityRef(
//        lazyLinkTo = .class,
//        backFilterJS = "bf().eqUnq('!parent_primarydemand_id', O.id).endBf"
//      )
//    )
  )
  @StormFieldGroup(fieldGroupName = ROUTE)
  @StormLang(ru = "Маршрут", en = "Order route")
  public String order_route;

//  @StormColumn(orderNum = 2060, showOnTable = false, isPersisted = false, useOnEdit = false,
//    widgetType = extTable
////TODO
////    , widgetParms = @StormWidgetParams(
////      links = @StormEntityRef(
////        lazyLinkTo = .class,
////        backFilterJS = "bf().eqUnq('!parent_primarydemand_id', O.id).endBf"
////      )
////    )
//  )
//  @StormFieldGroup(fieldGroupName = ATTACHMENTS)
//  @StormLang(ru = "Вложения", en = "Attachments")
//  public String attachments;

  @StormColumn(orderNum = 2070, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable
//TODO
//    , widgetParms = @StormWidgetParams(
//      links = @StormEntityRef(
//        lazyLinkTo = .class,
//        backFilterJS = "bf().eqUnq('!parent_primarydemand_id', O.id).endBf"
//      )
//    )
  )
  @StormFieldGroup(fieldGroupName = COMMENTS)
  @StormLang(ru = "Комментарии", en = "Comments")
  public String comments;

  @StormColumn(orderNum = 2080, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderHistory.class,
        backFilterJS = "bf().eqUnq('!object_id', O.id).eq('!logeventtype_code', 'update').endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = HISTORY)
  @StormLang(ru = "История", en = "History")
  public String log_fields;

  @StormColumn(orderNum = 3000, isPersisted = false, useOnTable = false, useOnCopy = true)
  @StormLang(ru = "Копировать строку", en = "Copy line")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormValidator(screenRequired = true)
  public Long copyFrom_id;

  @Override
  public Long getCopyFrom_id() {
    return copyFrom_id;
  }

  @Override
  public void setCopyFrom_id(Long copyFrom_id) {
    this.copyFrom_id = copyFrom_id;
  }

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean isMyDivision;

  @JsonIgnore
  @Override
  public Predicate<MetaEntityField> getFieldsFilter() {
    return COPY_FILTER_WITHOUT_USEONCOPY_CONDITION;
  }


  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    List<String> pdMefs = MetaEntityField.getEntityBaseColumns(PrimaryDemand.class).stream()
      .map(mef -> mef.field_name).collect(Collectors.toList());
    mefs.forEach(mef -> {
      switch (mef.field_name) {
        case "stepRoute":
          break;
        case "status_id":
          mef.order_num = 60;
          mef.use_on_create = false;
          mef.use_on_edit = false;
          mef.use_on_copy = false;
          mef.show_on_table = true;
          mef.use_on_table = true;
          mef.columnNameRU = "Статус заявки";
          break;
        case "routerevision_id":
          mef.order_num = 70;
          mef.use_on_create = false;
          mef.use_on_edit = true;
          mef.use_on_copy = false;
          mef.show_on_table = true;
          mef.use_on_table = true;
          mef.back_filter_js = "bf().eq('!route_type', '" + Route.ROUTE_TYPE.LOGISTIC_ROUTE.name() + "').endBf";
//        mef.screen_validator_js = "" //TODO Обязательный=Да, кроме статусов «Новый» и «Обработка»
          mef.columnNameRU = "Маршрут";
          break;
        case "date_due":
          //TODO Не может быть ранее даты готовности груза.
          // При заполнении в статусе «Новый», не может быть ранее, чем дата готовности груза плюс одни календарные сутки.
          // Но Плановик может выставить равной
          mef.order_num = 40;
          mef.use_on_create = true;
          mef.use_on_edit = true;
          mef.use_on_copy = true;
          mef.show_on_table = true;
          mef.use_on_table = true;
          mef.is_screen_required = true;
          mef.columnNameRU = "Требуемая дата доставки";
          break;
        case "projectClassification_id":
          if (!ScmoTools.isEmptyId(entId)) {
            mef.use_on_edit = mef.is_screen_required = this.programClassification_id != null;
          }
          break;
        case "funding_source_other":
          if (!ScmoTools.isEmptyId(entId)) {
            mef.use_on_edit = mef.is_screen_required = isEditableFSO();
          }
          break;
        case "goods_owner_other":
          if (!ScmoTools.isEmptyId(entId)) {
            mef.use_on_edit = mef.is_screen_required = isEditableGOO();
          }
          break;
        case "shipper_address_id":
        case "shipper_contact_id":
          if (!ScmoTools.isEmptyId(entId)) {
            mef.use_on_edit = this.shipper_id != null;
          }
          break;
        case "receiver_address_id":
        case "receiver_contact_id":
          if (!ScmoTools.isEmptyId(entId)) {
            mef.use_on_edit = this.receiver_id != null;
          }
          break;
        case "isMyDivision":
          break;
        default:
          if (pdMefs.contains(mef.field_name)) {
            mef.use_on_create = false;
            mef.use_on_edit = false;
            mef.use_on_table = false;
            mef.use_on_lookup = false;
          }
          break;
      }
    });
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(usr, search, contextWp);

    if (this.planner_contact_id != null) {
      UserEntity userEn = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
        .createQuery("select e from UserEntity e " +
          "join fetch e.employee empl " +
          "where empl.id = :id " +
          "order by e.id desc", UserEntity.class)
        .setParameter("id", planner_contact_id)
        .setMaxResults(1).getResultStream().findAny().orElse(null), null);
      if (userEn != null) {
        this.planner_email = userEn.getEmail();
        this.planner_phone = userEn.getPhone();
      }
      Employee empl = StormEntity.findByIDRO(Employee.class, this.planner_contact_id);
      if (empl != null) {
        this.planner_mlmnode_id = empl.mlm_node_id;
        if (empl.mlm_node_id != null) {
          MlmNode mlmNode = StormEntity.findByIDRO(MlmNode.class, empl.mlm_node_id);
          Site site = StormEntity.findByIDRO(Site.class, mlmNode.site_id);
          if (site != null) {
            this.planner_contractor_id = site.contractor_id;
          }
        }
      }
    } else {
      this.planner_email = null;
      this.planner_phone = null;
      this.planner_mlmnode_id = null;
      this.planner_contractor_id = null;
    }
    cols.forEach(col -> {
      switch (col.field_name) {
        case "projectClassification_id":
          col.use_on_edit = col.is_screen_required = this.programClassification_id != null;
          if (this.programClassification_id == null) {
            this.projectClassification_id = null;
          }
          break;
        case "shipper_address_id":
        case "shipper_contact_id":
          col.use_on_edit = this.shipper_id != null;
          break;
        case "receiver_address_id":
        case "receiver_contact_id":
          col.use_on_edit = this.receiver_id != null;
          break;
        case "funding_source_other":
          col.use_on_edit = col.is_screen_required = isEditableFSO();
          if (!col.use_on_edit) {
            this.funding_source_other = null;
          }
          break;
        case "goods_owner_other":
          col.use_on_edit = col.is_screen_required = isEditableGOO();
          if (!col.use_on_edit) {
            this.goods_owner_other = null;
          }
          break;
        case "hazard_class":
          col.is_screen_required = this.hazardous != null && this.hazardous;
          break;
        case "number_stacking_tiers":
          col.is_screen_required = this.stacking_control != null && this.stacking_control;
          break;
        case "temperature_min":
        case "temperature_max":
          col.is_screen_required = this.temperature_control != null && this.temperature_control;
          break;
      }
    });
    return cols;
  }

  private boolean isEditableFSO() {
    FundingSource fundingSource = null;
    if (this.funding_source_id != null) {
      fundingSource = StormEntity.findByIDRO(FundingSource.class, this.funding_source_id);
    }
    return fundingSource != null && FundingSourceEntity.Codes.OTHER.equals(fundingSource.str_code);
  }

  private boolean isEditableGOO() {
    GoodsOwner goodsOwner = null;
    if (this.goods_owner_id != null) {
      goodsOwner = StormEntity.findByIDRO(GoodsOwner.class, this.goods_owner_id);
    }
    return goodsOwner != null && GoodsOwnerEntity.Codes.OTHER.equals(goodsOwner.str_code);
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);
    if (colSearch == null) {
      colSearch = new Search();
    }

    SearchElement elMode = colSearch.deleteSearchElement("!view_mode", Eq.class);
    if (elMode != null) {
      switch (elMode.readFilterValFS(PurchasePlanConf.class)) {
        case LogisticsOrderConf.VIEW_MODE.CONST.MY:
          colSearch.eqUnquoted("!created_by", usr.id);
          break;
        case LogisticsOrderConf.VIEW_MODE.CONST.MY_DIVISION:
          Employee employee = ((User)usr).findEmployee();
          colSearch.eqUnquoted("!isMyDivision", true);
          break;
      }
    }
    return colSearch;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends PrimaryDemandEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.size() == 0) {
      return;
    }
    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    Long userMlmNodeId = null;
    if (usr != null && usr.findEmployee() != null) {
      userMlmNodeId = usr.findEmployee().mlm_node_id;
    }

    List<Long> customerUserIds = entities.stream().map(EntityBase::getCreatedById).distinct().collect(Collectors.toList());
    Map<Long, EmployeeEntity> customerEmployeeMap = em
      .createQuery("select e from UserEntity e " +
        "join fetch e.employee empl " +
        "where e.id in (:ids)", UserEntity.class)
      .setParameter("ids", customerUserIds)
      .getResultStream()
      .collect(Collectors.toMap(EntityBase::getId, UserEntity::getEmployee, (f, s) -> f.getId() > s.getId() ? f : s));
    Map<Long, UserEntityBase> customerUserMap = entities.stream()
      .map(EntityBase::getCreatedBy).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, Function.identity(), (f, s) -> f));

    List<Long> plannerIds = models.stream().map(m -> ((LogisticsOrder) m).planner_contact_id).distinct().collect(Collectors.toList());
    // Для сотрудника берем первого попавшегося пользователя, связанного с ним
    Map<Long, UserEntity> plannerUserMap = em
      .createQuery("select e from UserEntity e " +
        "join fetch e.employee empl " +
        "where empl.id in (:ids)", UserEntity.class)
      .setParameter("ids", plannerIds)
      .getResultStream()
      .collect(Collectors.toMap(u -> u.getEmployee().getId(), Function.identity(), (f, s) -> f));
    Map<Long, EmployeeEntity> plannerMap = entities.stream()
      .map(e -> ((LogisticsOrderEntity)e).getPlannerContact()).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, Function.identity(), (f, s) -> f));

    for (StormEntity model : models) {
      LogisticsOrder m = (LogisticsOrder) model;
      if (m.created_by != null && customerUserMap.containsKey(m.created_by)) {
        UserEntityBase user = customerUserMap.get(m.created_by);
        m.customer_email = user.getEmail();
        m.customer_phone = user.getPhone();
      }
      if (m.created_by != null && customerEmployeeMap.containsKey(m.created_by)) {
        EmployeeEntity empl = customerEmployeeMap.get(m.created_by);
        m.customer_contact_id = empl.getId();
        m.customer_mlmnode_id = empl.getMlmNode() != null ? empl.getMlmNode().getId() : null;
        m.customer_id = empl.getMlmNode() != null && empl.getMlmNode().getSite() != null && empl.getMlmNode().getSite().getContractor() != null
          ? empl.getMlmNode().getSite().getContractor().getId() : null;
      }
      if (m.planner_contact_id != null && plannerUserMap.containsKey(m.planner_contact_id)) {
        UserEntityBase user = plannerUserMap.get(m.planner_contact_id);
        m.planner_email = user.getEmail();
        m.planner_phone = user.getPhone();
      }
      if (m.planner_contact_id != null && plannerMap.containsKey(m.planner_contact_id)) {
        EmployeeEntity empl = plannerMap.get(m.planner_contact_id);
        m.planner_contractor_id = empl.getMlmNode() != null && empl.getMlmNode().getSite() != null && empl.getMlmNode().getSite().getContractor() != null
          ? empl.getMlmNode().getSite().getContractor().getId() : null;
      }
      m.isMyDivision = m.customer_mlmnode_id == userMlmNodeId || m.planner_mlmnode_id == userMlmNodeId;
    }
  }

  @Override
  public StormResult validateBeforeSave(UserBase usr, boolean isSilent, StormWidgetParamsMeta.Contexts contextWp) {
    if (this.isJustCreated) {
      if (this.demand_type == null) {
        this.demand_type = DEMAND_TYPE.LOG.name();
      }
    }
    if (this.str_code == null) {
      this.str_code = LastFieldKey.createLastFieldKey(usr, LogisticsOrder.class, "str_code", "", STR_EMPTY);
    }
    if (this.item_id == null) {
      this.item_id = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
        .createQuery("select e.id from ItemEntity e where e.itemtype.code = :typeCode", Long.class)
        .setParameter("typeCode", ItemTypeEntity.Codes.STANDARD_ROUTES)
        .setMaxResults(1).getResultStream().findAny().orElse(null), null);
    }
    if (this.programClassification_id == null) {
      this.projectClassification_id = null;
    }
    if (this.shipper_id == null) {
      this.shipper_address_id = null;
      this.shipper_contact_id = null;
    }
    if (this.receiver_id == null) {
      this.receiver_address_id = null;
      this.receiver_contact_id = null;
    }
    return super.validateBeforeSave(usr, isSilent, contextWp);
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    StormModalAction createSiteAction = new StormModalAction(
      ROUTE_SELECTION_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), ROUTE_SELECTION_ACTION)),
      LogisticsRouteSelectModal.class);
    return Arrays.asList(createSiteAction);
  }

  @Override
  public Class<? extends PrimaryDemandEntity> getJPAEntityClass() {
    return LogisticsOrderEntity.class;
  }

  @Override
  public Class<? extends StatusAllowed> getStatusAllowedClass() {
    return super.getStatusAllowedClass(); //TODO
  }
}
