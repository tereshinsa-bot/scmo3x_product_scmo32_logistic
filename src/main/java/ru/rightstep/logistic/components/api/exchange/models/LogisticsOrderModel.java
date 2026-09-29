package ru.rightstep.logistic.components.api.exchange.models;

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
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.core.domain.entity.adm.PersonRoleEntity;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.interfaces.ICode;
import ru.rightstep.core.utils.LocalDateTimeAdapter;
import ru.rightstep.logistic.components.api.exchange.models.root.DangerClassesRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.DeliveryObjectiveRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.GoodsOwnerRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.InsuranceRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.root.*;
import ru.rightstep.scmo.domain.entity.dm.CustomerOrderLineEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;

import jakarta.xml.bind.annotation.*;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = LogisticsOrderEntity.class)
@ModelDescription(stormClass = LogisticsOrder.class)
public class LogisticsOrderModel extends AbstractExchangeModel implements ICode {

	@XmlAttribute()
	private String code; //№ Заявки

	@KeyMapping(entity = ContractorEntity.class, internal = "supplier_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "supplier_id")
	private RefModel supplier; //Поставщик
	@JsonIgnore
	@XmlTransient
	private Long supplier_id; //Поставщик

	@KeyMapping(entity = IncotermEntity.class, internal = "incoterm_id", refObject = IncotermRoot.NAME)
	@ModelFieldDescription(stormColumn = "incoterm_id")
	private RefModel incoterm; //Условия поставки
	@JsonIgnore
	@XmlTransient
	private Long incoterm_id; //Условия поставки

	@KeyMapping(entity = ContractorContactEntity.class, internal = "shipper_contact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_contact_id")
	private RefModel shipper_contact; //Контакт грузоотправителя
	@JsonIgnore
	@XmlTransient
	private Long shipper_contact_id; //Контакт грузоотправителя

	@KeyMapping(entity = ContractorEntity.class, internal = "receiver_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_id")
	private RefModel receiver; //Грузополучатель
	@JsonIgnore
	@XmlTransient
	private Long receiver_id; //Грузополучатель

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "receiver_address_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_address_id")
	private RefModel receiver_address; //Адрес грузополучателя
	@JsonIgnore
	@XmlTransient
	private Long receiver_address_id; //Адрес грузополучателя

	@KeyMapping(entity = ContractorContactEntity.class, internal = "receiver_contact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_contact_id")
	private RefModel receiver_contact; //Контакт грузополучателя
	@JsonIgnore
	@XmlTransient
	private Long receiver_contact_id; //Контакт грузополучателя

	@XmlAttribute()
	private String shipment_name; //Наименование груза

	@KeyMapping(entity = GoodsOwnerEntity.class, internal = "goods_owner_id", refObject = GoodsOwnerRoot.NAME)
	@ModelFieldDescription(stormColumn = "goods_owner_id")
	private RefModel goods_owner; //Собственник имущества
	@JsonIgnore
	@XmlTransient
	private Long goods_owner_id; //Собственник имущества

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "shipper_address_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_address_id")
	private RefModel shipper_address; //Адрес грузоотправителя
	@JsonIgnore
	@XmlTransient
	private Long shipper_address_id; //Адрес грузоотправителя

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_ready_to_ship; //Дата готовности груза

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime requested_date; //Требуемая дата доставки

//	@KeyMapping(entity = FundingSourceEntity.class, internal = "funding_source_id", refObject = FundingSourceRoot.NAME)
//	@ModelFieldDescription(stormColumn = "funding_source_id")
//	private RefModel funding_source; //Источник финансирования
//	@JsonIgnore
//	@XmlTransient
//	private Long funding_source_id; //Источник финансирования

	@KeyMapping(entity = CostCenterEntity.class, internal = "costcenter_id", refObject = CostCenterRoot.NAME)
	@ModelFieldDescription(stormColumn = "costcenter_id")
	private RefModel costcenter; //МВЗ
	@JsonIgnore
	@XmlTransient
	private Long costcenter_id; //МВЗ

	@KeyMapping(entity = AnalyticalObjectEntity.class, internal = "analytical_object_id", refObject = AnalyticalObjectRoot.NAME)
	@ModelFieldDescription(stormColumn = "analytical_object_id")
	private RefModel analytical_object; //ОАУ
	@JsonIgnore
	@XmlTransient
	private Long analytical_object_id; //ОАУ

	@KeyMapping(entity = CashFlowBidgetItemEntity.class, internal = "cashflowbidgetitem_id", refObject = CashFlowBidgetItemRoot.NAME)
	@ModelFieldDescription(stormColumn = "cashflowbidgetitem_id")
	private RefModel cashflowbidgetitem; //Статья БДДС
	@JsonIgnore
	@XmlTransient
	private Long cashflowbidgetitem_id; //Статья БДДС

	@KeyMapping(entity = DeliveryObjectiveEntity.class, internal = "delivery_objective_id", refObject = DeliveryObjectiveRoot.NAME)
	@ModelFieldDescription(stormColumn = "delivery_objective_id")
	private RefModel delivery_objective; //Тип потребности
	@JsonIgnore
	@XmlTransient
	private Long delivery_objective_id; //Тип потребности

	@KeyMapping(entity = ClassifierEntity.class, internal = "projectClassification_id", refObject = ClassifierRoot.NAME)
	@ModelFieldDescription(stormColumn = "projectClassification_id")
	private RefModel projectClassification; //Проект
	@JsonIgnore
	@XmlTransient
	private Long projectClassification_id; //Проект

	@XmlAttribute()
	private Boolean cost_reclaim; //Перевыставить затраты

	@KeyMapping(entity = DangerClassesEntity.class, internal = "hazard_class_id", refObject = DangerClassesRoot.NAME)
	@ModelFieldDescription(stormColumn = "hazard_class_id")
	private RefModel hazard_class; //Класс опасности
	@JsonIgnore
	@XmlTransient
	private Long hazard_class_id; //Класс опасности

	@XmlAttribute()
	private Boolean hazardous; //Опасный

	@KeyMapping(entity = EmployeeEntity.class, internal = "customer_contact_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "customer_contact_id")
	private RefModel customer_contact; //Контакт заказчика
	@JsonIgnore
	@XmlTransient
	private Long customer_contact_id; //Контакт заказчика

	@KeyMapping(entity = ContractEntity.class, internal = "supplier_contract_id", refObject = ContractRoot.NAME)
	@ModelFieldDescription(stormColumn = "supplier_contract_id")
	private RefModel supplier_contract; //Договор поставщика
	@JsonIgnore
	@XmlTransient
	private Long supplier_contract_id; //Договор поставщика

//	@KeyMapping(entity = CompanyCodeYakEntity.class, internal = "companyCode_id", refObject = CompanyCodeYakRoot.NAME)
//	@ModelFieldDescription(stormColumn = "companyCode_id")
//	private RefModel companyCode; //Компания
//	@JsonIgnore
//	@XmlTransient
//	private Long companyCode_id; //Компания

	@KeyMapping(entity = MlmNodeEntity.class, internal = "planner_mlmnode_id", refObject = MlmNodeRoot.NAME)
	@ModelFieldDescription(stormColumn = "planner_mlmnode_id")
	private RefModel planner_mlmnode; //Подразделение ответственного за планирование
	@JsonIgnore
	@XmlTransient
	private Long planner_mlmnode_id; //Подразделение ответственного за планирование

	@XmlAttribute()
	private String planner_email; //E-mail ответственного за планирование

	@XmlAttribute()
	private String planner_phone; //Телефон ответственного за планирование

	@KeyMapping(entity = EmployeeEntity.class, internal = "planner_contact_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "planner_contact_id")
	private RefModel planner_contact; //Контакт ответственного за планирование
	@JsonIgnore
	@XmlTransient
	private Long planner_contact_id; //Контакт ответственного за планирование

	@KeyMapping(entity = ClassifierEntity.class, internal = "programClassification_id", refObject = ClassifierRoot.NAME)
	@ModelFieldDescription(stormColumn = "programClassification_id")
	private RefModel programClassification; //Программа
	@JsonIgnore
	@XmlTransient
	private Long programClassification_id; //Программа

	@KeyMapping(entity = ContractorEntity.class, internal = "shipper_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_id")
	private RefModel shipper; //Грузоотправитель
	@JsonIgnore
	@XmlTransient
	private Long shipper_id; //Грузоотправитель

	@KeyMapping(entity = ItemTypeEntity.class, internal = "logisticsorder_type_id", refObject = ItemTypeRoot.NAME)
	@ModelFieldDescription(stormColumn = "logisticsorder_type_id")
	private RefModel logisticsorder_type; //Вид заявки
	@JsonIgnore
	@XmlTransient
	private Long logisticsorder_type_id; //Вид заявки

	@XmlElementWrapper
	@XmlElement(name="receiver_phone")
	@KeyMapping(entity = ContractorContactPhoneEntity.class, internal="receiver_phone_ids", refObject = ContractorContactPhoneRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_phone_ids")
	private List<RefModel> receiver_phones; //Телефон грузополучателя
	@JsonIgnore
	@XmlTransient
	private List<Long> receiver_phone_ids; //Телефон грузополучателя

	@XmlElementWrapper
	@XmlElement(name="receiver_email")
	@KeyMapping(entity = ContractorContactEmailEntity.class, internal="receiver_email_ids", refObject = ContractorContactEmailRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_email_ids")
	private List<RefModel> receiver_emails; //E-mail грузополучателя
	@JsonIgnore
	@XmlTransient
	private List<Long> receiver_email_ids; //E-mail грузополучателя

	@XmlElementWrapper
	@XmlElement(name="shipper_phone")
	@KeyMapping(entity = ContractorContactPhoneEntity.class, internal="shipper_phone_ids", refObject = ContractorContactPhoneRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_phone_ids")
	private List<RefModel> shipper_phones; //Телефон грузополучателя
	@JsonIgnore
	@XmlTransient
	private List<Long> shipper_phone_ids; //Телефон грузоотправителя

	@XmlElementWrapper
	@XmlElement(name="shipper_email")
	@KeyMapping(entity = ContractorContactEmailEntity.class, internal="shipper_email_ids", refObject = ContractorContactEmailRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_email_ids")
	private List<RefModel> shipper_emails; //E-mail грузоотправителя
	@JsonIgnore
	@XmlTransient
	private List<Long> shipper_email_ids; //E-mail грузоотправителя

	@KeyMapping(entity = InsuranceEntity.class, internal = "insurance_id", refObject = InsuranceRoot.NAME)
	@ModelFieldDescription(stormColumn = "insurance_id")
	private RefModel insurance; //Страхование
	@JsonIgnore
	@XmlTransient
	private Long insurance_id; //Страхование

//	@XmlElementWrapper
//	@XmlElement(name="productionOrder")
//	@KeyMapping(entity = ProductionOrderYakEntity.class, internal="productionOrder_ids", refObject = ProductionOrderYakRoot.NAME)
//	@ModelFieldDescription(stormColumn = "productionOrder_ids")
//	private List<RefModel> productionOrders; //Номер заказа/Статья затрат
//	@JsonIgnore
//	@XmlTransient
//	private List<Long> productionOrder_ids; //Номер заказа/Статья затрат

	@KeyMapping(entity = EmployeeEntity.class, internal = "economist_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "economist_id")
	private RefModel economist; //Финансовый контролер
	@JsonIgnore
	@XmlTransient
	private Long economist_id; //Финансовый контролер

	@KeyMapping(entity = EmployeeEntity.class, internal = "leader_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "leader_id")
	private RefModel leader; //Руководитель заказчика
	@JsonIgnore
	@XmlTransient
	private Long leader_id; //Руководитель заказчика

	@KeyMapping(entity = ItemEntity.class, internal = "item_id", refObject = ItemRoot.NAME)
	@ModelFieldDescription(stormColumn = "item_id")
	private RefModel item; //ТМЦ
	@JsonIgnore
	@XmlTransient
	private Long item_id; //ТМЦ

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_receive;  //Дата заявки

	@XmlAttribute() //
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_due; //Дата доставки (план)

	@XmlAttribute() //
	private BigDecimal completion_rate; //Выполнено, %

	@KeyMapping(entity = StatusEntity.class, internal = "status_id", refObject = StatusRoot.NAME)
	@ModelFieldDescription(stormColumn = "status_id")
	private RefModel status; //Статус заявки
	@JsonIgnore
	@XmlTransient
	private Long status_id; //Статус заявки

	@XmlAttribute()
	private Boolean customs; //Таможенное оформление

	@XmlAttribute()
	private Boolean shipment_RF; //Транспортировка РФ

	@XmlAttribute()
	private Boolean shipment_abroad; //Транспортировка международная

	@XmlAttribute()
	private Boolean is_changed; //Заявка скорректирована

	@XmlAttribute()
	private Boolean deliveryBySupplier; //Доставка силами поставщика

	@XmlAttribute()
	private Boolean shipmentBySupplier; //Отгрузка со склада силами поставщика

	@KeyMapping(entity = AreaEntity.class, internal = "shippingArea_id", refObject = AreaRoot.NAME)
	@ModelFieldDescription(stormColumn = "shippingArea_id")
	private RefModel shippingArea; //Зона отгрузки
	@JsonIgnore
	@XmlTransient
	private Long shippingArea_id; //Зона отгрузки

	@KeyMapping(entity = AreaEntity.class, internal = "deliveryArea_id", refObject = AreaRoot.NAME)
	@ModelFieldDescription(stormColumn = "deliveryArea_id")
	private RefModel deliveryArea; //Зона доставки
	@JsonIgnore
	@XmlTransient
	private Long deliveryArea_id; //Зона доставки

	@KeyMapping(entity = MlmNodeEntity.class, internal = "customer_mlmnode_id", refObject = MlmNodeRoot.NAME)
	@ModelFieldDescription(stormColumn = "customer_mlmnode_id")
	private RefModel customer_mlmnode; //Подразделение заказчика
	@JsonIgnore
	@XmlTransient
	private Long customer_mlmnode_id; //Подразделение заказчика

	@XmlAttribute()
	private String customer_email; //E-mail заказчика

	@XmlAttribute()
	private String customer_phone; //Телефон заказчика

	@XmlAttribute()
	private Boolean fragile; //Хрупкий

	@XmlAttribute()
	private Boolean prone_to_broke; //Подвержен бою

	@XmlAttribute()
	private Boolean do_not_tilt; //Запрещено кантовать

	@XmlAttribute()
	private Boolean stacking_control; //Контроль штабелирования

	@XmlAttribute()
	private Integer number_stacking_tiers; //Кол-во ярусов штабелирования

	@XmlAttribute()
	private Boolean temperature_control; //Температурный контроль

	@XmlAttribute()
	private BigDecimal temperature_min; //Минимальная температура, °C

	@XmlAttribute()
	private BigDecimal temperature_max; //Максимальная температура, °C

	@XmlAttribute()
	private String shipment_name_eng; //Наименование груза (eng)

	@XmlAttribute()
	private BigDecimal cost_of_goods; //Стоимость груза с НДС

	@KeyMapping(entity = CurrencyEntity.class, internal = "currency_id", refObject = CurrencyRoot.NAME)
	@ModelFieldDescription(stormColumn = "currency_id")
	private RefModel currency; //Валюта
	@JsonIgnore
	@XmlTransient
	private Long currency_id; //Валюта

	@XmlAttribute()
	private BigDecimal voucherlineTotalServicesAmount; //Стоимость услуг ТЭО с НДС

	@XmlAttribute()
	private String note; //Особые отметки

	@KeyMapping(entity = MlmNodeEntity.class, internal = "leader_mlmnode_id", refObject = MlmNodeRoot.NAME)
	@ModelFieldDescription(stormColumn = "leader_mlmnode_id")
	private RefModel leader_mlmnode; //Подразделение руководителя заказчика
	@JsonIgnore
	@XmlTransient
	private Long leader_mlmnode_id; //Подразделение руководителя заказчика

	@XmlAttribute()
	@ModelFieldDescription(stormColumn = "leader")
	private String leader_sss; //ФИО руководителя заказчика

	@XmlAttribute()
	private String leader_email; //E-mail руководителя заказчика

	@XmlAttribute()
	private String leader_phone; //Телефон руководителя заказчика

	@KeyMapping(entity = MlmNodeEntity.class, internal = "economist_mlmnode_id", refObject = MlmNodeRoot.NAME)
	@ModelFieldDescription(stormColumn = "economist_mlmnode_id")
	private RefModel economist_mlmnode; //Подразделение финансового контролёра
	@JsonIgnore
	@XmlTransient
	private Long economist_mlmnode_id; //Подразделение финансового контролёра

	@KeyMapping(entity = PersonRoleEntity.class, internal = "economist_personRole_id", refObject = PersonRoleRoot.NAME)
	@ModelFieldDescription(stormColumn = "economist_personRole_id")
	private RefModel economist_personRole; //Финансовый контролёр
	@JsonIgnore
	@XmlTransient
	private Long economist_personRole_id; //Финансовый контролёр

	@XmlAttribute()
	private String economist_email; //E-mail финансового контролёра

	@XmlAttribute()
	private String economist_phone; //Телефон финансового контролёра

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_actual_start; //Дата начала исполнения

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_actual_end; //Дата завершения исполнения

	@XmlElementWrapper
	@XmlElement(name="colList")
	@KeyMapping(entity = CustomerOrderLineEntity.class, internal="colList_ids", refObject = CustomerOrderLineRoot.NAME)
	@ModelFieldDescription(stormColumn = "colList_ids")
	private List<RefModel> colLists; //№ ВС
	@JsonIgnore
	@XmlTransient
	private List<Long> colList_ids; //№ ВС

	@XmlElementWrapper
	@XmlElement(name="governmentContract")
	@KeyMapping(entity = GovernmentContractEntity.class, internal="governmentContracts_ids", refObject = GovernmentContractRoot.NAME)
	@ModelFieldDescription(stormColumn = "governmentContracts_ids")
	private List<RefModel> governmentContracts; //№ Идентификатора ГОЗ/ГОС/ФНБ
	@JsonIgnore
	@XmlTransient
	private List<Long> governmentContracts_ids; //№ Идентификатора ГОЗ/ГОС/ФНБ

	@XmlAttribute()
	private BigDecimal totalServicesAmount; //Сумма услуг в рублях с НДС

	@XmlElementWrapper
	@XmlElement(name = "invoice")
	private List<LogisticsOrderInvoiceModel> invoices;

//	@XmlElementWrapper
//	@XmlElement(name = "package")
//	private List<LogisticsOrderPackagesGenerateYakModel> packages;

	@XmlElementWrapper
	@XmlElement(name = "order_route")
	@ModelFieldDescription(stormColumn = "order_route")
	private List<JobLeverageModel> order_routes;


	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public RefModel getSupplier() {
		return supplier;
	}

	public void setSupplier(RefModel supplier) {
		this.supplier = supplier;
	}

	public Long getSupplier_id() {
		return supplier_id;
	}

	public void setSupplier_id(Long supplier_id) {
		this.supplier_id = supplier_id;
	}

	public RefModel getIncoterm() {
		return incoterm;
	}

	public void setIncoterm(RefModel incoterm) {
		this.incoterm = incoterm;
	}

	public Long getIncoterm_id() {
		return incoterm_id;
	}

	public void setIncoterm_id(Long incoterm_id) {
		this.incoterm_id = incoterm_id;
	}

	public RefModel getShipper_contact() {
		return shipper_contact;
	}

	public void setShipper_contact(RefModel shipper_contact) {
		this.shipper_contact = shipper_contact;
	}

	public Long getShipper_contact_id() {
		return shipper_contact_id;
	}

	public void setShipper_contact_id(Long shipper_contact_id) {
		this.shipper_contact_id = shipper_contact_id;
	}

	public RefModel getReceiver() {
		return receiver;
	}

	public void setReceiver(RefModel receiver) {
		this.receiver = receiver;
	}

	public Long getReceiver_id() {
		return receiver_id;
	}

	public void setReceiver_id(Long receiver_id) {
		this.receiver_id = receiver_id;
	}

	public RefModel getReceiver_address() {
		return receiver_address;
	}

	public void setReceiver_address(RefModel receiver_address) {
		this.receiver_address = receiver_address;
	}

	public Long getReceiver_address_id() {
		return receiver_address_id;
	}

	public void setReceiver_address_id(Long receiver_address_id) {
		this.receiver_address_id = receiver_address_id;
	}

	public RefModel getReceiver_contact() {
		return receiver_contact;
	}

	public void setReceiver_contact(RefModel receiver_contact) {
		this.receiver_contact = receiver_contact;
	}

	public Long getReceiver_contact_id() {
		return receiver_contact_id;
	}

	public void setReceiver_contact_id(Long receiver_contact_id) {
		this.receiver_contact_id = receiver_contact_id;
	}

	public String getShipment_name() {
		return shipment_name;
	}

	public void setShipment_name(String shipment_name) {
		this.shipment_name = shipment_name;
	}

	public RefModel getGoods_owner() {
		return goods_owner;
	}

	public void setGoods_owner(RefModel goods_owner) {
		this.goods_owner = goods_owner;
	}

	public Long getGoods_owner_id() {
		return goods_owner_id;
	}

	public void setGoods_owner_id(Long goods_owner_id) {
		this.goods_owner_id = goods_owner_id;
	}

	public RefModel getShipper_address() {
		return shipper_address;
	}

	public void setShipper_address(RefModel shipper_address) {
		this.shipper_address = shipper_address;
	}

	public Long getShipper_address_id() {
		return shipper_address_id;
	}

	public void setShipper_address_id(Long shipper_address_id) {
		this.shipper_address_id = shipper_address_id;
	}

	public LocalDateTime getDate_ready_to_ship() {
		return date_ready_to_ship;
	}

	public void setDate_ready_to_ship(LocalDateTime date_ready_to_ship) {
		this.date_ready_to_ship = date_ready_to_ship;
	}

	public LocalDateTime getRequested_date() {
		return requested_date;
	}

	public void setRequested_date(LocalDateTime requested_date) {
		this.requested_date = requested_date;
	}

	public RefModel getCostcenter() {
		return costcenter;
	}

	public void setCostcenter(RefModel costcenter) {
		this.costcenter = costcenter;
	}

	public Long getCostcenter_id() {
		return costcenter_id;
	}

	public void setCostcenter_id(Long costcenter_id) {
		this.costcenter_id = costcenter_id;
	}

	public RefModel getAnalytical_object() {
		return analytical_object;
	}

	public void setAnalytical_object(RefModel analytical_object) {
		this.analytical_object = analytical_object;
	}

	public Long getAnalytical_object_id() {
		return analytical_object_id;
	}

	public void setAnalytical_object_id(Long analytical_object_id) {
		this.analytical_object_id = analytical_object_id;
	}

	public RefModel getCashflowbidgetitem() {
		return cashflowbidgetitem;
	}

	public void setCashflowbidgetitem(RefModel cashflowbidgetitem) {
		this.cashflowbidgetitem = cashflowbidgetitem;
	}

	public Long getCashflowbidgetitem_id() {
		return cashflowbidgetitem_id;
	}

	public void setCashflowbidgetitem_id(Long cashflowbidgetitem_id) {
		this.cashflowbidgetitem_id = cashflowbidgetitem_id;
	}

	public RefModel getDelivery_objective() {
		return delivery_objective;
	}

	public void setDelivery_objective(RefModel delivery_objective) {
		this.delivery_objective = delivery_objective;
	}

	public Long getDelivery_objective_id() {
		return delivery_objective_id;
	}

	public void setDelivery_objective_id(Long delivery_objective_id) {
		this.delivery_objective_id = delivery_objective_id;
	}

	public RefModel getProjectClassification() {
		return projectClassification;
	}

	public void setProjectClassification(RefModel projectClassification) {
		this.projectClassification = projectClassification;
	}

	public Long getProjectClassification_id() {
		return projectClassification_id;
	}

	public void setProjectClassification_id(Long projectClassification_id) {
		this.projectClassification_id = projectClassification_id;
	}

	public Boolean getCost_reclaim() {
		return cost_reclaim;
	}

	public void setCost_reclaim(Boolean cost_reclaim) {
		this.cost_reclaim = cost_reclaim;
	}

	public RefModel getHazard_class() {
		return hazard_class;
	}

	public void setHazard_class(RefModel hazard_class) {
		this.hazard_class = hazard_class;
	}

	public Long getHazard_class_id() {
		return hazard_class_id;
	}

	public void setHazard_class_id(Long hazard_class_id) {
		this.hazard_class_id = hazard_class_id;
	}

	public Boolean getHazardous() {
		return hazardous;
	}

	public void setHazardous(Boolean hazardous) {
		this.hazardous = hazardous;
	}

	public RefModel getCustomer_contact() {
		return customer_contact;
	}

	public void setCustomer_contact(RefModel customer_contact) {
		this.customer_contact = customer_contact;
	}

	public Long getCustomer_contact_id() {
		return customer_contact_id;
	}

	public void setCustomer_contact_id(Long customer_contact_id) {
		this.customer_contact_id = customer_contact_id;
	}

	public RefModel getSupplier_contract() {
		return supplier_contract;
	}

	public void setSupplier_contract(RefModel supplier_contract) {
		this.supplier_contract = supplier_contract;
	}

	public Long getSupplier_contract_id() {
		return supplier_contract_id;
	}

	public void setSupplier_contract_id(Long supplier_contract_id) {
		this.supplier_contract_id = supplier_contract_id;
	}

	public RefModel getPlanner_mlmnode() {
		return planner_mlmnode;
	}

	public void setPlanner_mlmnode(RefModel planner_mlmnode) {
		this.planner_mlmnode = planner_mlmnode;
	}

	public Long getPlanner_mlmnode_id() {
		return planner_mlmnode_id;
	}

	public void setPlanner_mlmnode_id(Long planner_mlmnode_id) {
		this.planner_mlmnode_id = planner_mlmnode_id;
	}

	public String getPlanner_email() {
		return planner_email;
	}

	public void setPlanner_email(String planner_email) {
		this.planner_email = planner_email;
	}

	public String getPlanner_phone() {
		return planner_phone;
	}

	public void setPlanner_phone(String planner_phone) {
		this.planner_phone = planner_phone;
	}

	public RefModel getPlanner_contact() {
		return planner_contact;
	}

	public void setPlanner_contact(RefModel planner_contact) {
		this.planner_contact = planner_contact;
	}

	public Long getPlanner_contact_id() {
		return planner_contact_id;
	}

	public void setPlanner_contact_id(Long planner_contact_id) {
		this.planner_contact_id = planner_contact_id;
	}

	public RefModel getProgramClassification() {
		return programClassification;
	}

	public void setProgramClassification(RefModel programClassification) {
		this.programClassification = programClassification;
	}

	public Long getProgramClassification_id() {
		return programClassification_id;
	}

	public void setProgramClassification_id(Long programClassification_id) {
		this.programClassification_id = programClassification_id;
	}

	public RefModel getShipper() {
		return shipper;
	}

	public void setShipper(RefModel shipper) {
		this.shipper = shipper;
	}

	public Long getShipper_id() {
		return shipper_id;
	}

	public void setShipper_id(Long shipper_id) {
		this.shipper_id = shipper_id;
	}

	public RefModel getLogisticsorder_type() {
		return logisticsorder_type;
	}

	public void setLogisticsorder_type(RefModel logisticsorder_type) {
		this.logisticsorder_type = logisticsorder_type;
	}

	public Long getLogisticsorder_type_id() {
		return logisticsorder_type_id;
	}

	public void setLogisticsorder_type_id(Long logisticsorder_type_id) {
		this.logisticsorder_type_id = logisticsorder_type_id;
	}

	public List<RefModel> getReceiver_phones() {
		return receiver_phones;
	}

	public void setReceiver_phones(List<RefModel> receiver_phones) {
		this.receiver_phones = receiver_phones;
	}

	public List<Long> getReceiver_phone_ids() {
		return receiver_phone_ids;
	}

	public void setReceiver_phone_ids(List<Long> receiver_phone_ids) {
		this.receiver_phone_ids = receiver_phone_ids;
	}

	public List<RefModel> getReceiver_emails() {
		return receiver_emails;
	}

	public void setReceiver_emails(List<RefModel> receiver_emails) {
		this.receiver_emails = receiver_emails;
	}

	public List<Long> getReceiver_email_ids() {
		return receiver_email_ids;
	}

	public void setReceiver_email_ids(List<Long> receiver_email_ids) {
		this.receiver_email_ids = receiver_email_ids;
	}

	public List<RefModel> getShipper_phones() {
		return shipper_phones;
	}

	public void setShipper_phones(List<RefModel> shipper_phones) {
		this.shipper_phones = shipper_phones;
	}

	public List<Long> getShipper_phone_ids() {
		return shipper_phone_ids;
	}

	public void setShipper_phone_ids(List<Long> shipper_phone_ids) {
		this.shipper_phone_ids = shipper_phone_ids;
	}

	public List<RefModel> getShipper_emails() {
		return shipper_emails;
	}

	public void setShipper_emails(List<RefModel> shipper_emails) {
		this.shipper_emails = shipper_emails;
	}

	public List<Long> getShipper_email_ids() {
		return shipper_email_ids;
	}

	public void setShipper_email_ids(List<Long> shipper_email_ids) {
		this.shipper_email_ids = shipper_email_ids;
	}

	public RefModel getInsurance() {
		return insurance;
	}

	public void setInsurance(RefModel insurance) {
		this.insurance = insurance;
	}

	public Long getInsurance_id() {
		return insurance_id;
	}

	public void setInsurance_id(Long insurance_id) {
		this.insurance_id = insurance_id;
	}

	public RefModel getEconomist() {
		return economist;
	}

	public void setEconomist(RefModel economist) {
		this.economist = economist;
	}

	public Long getEconomist_id() {
		return economist_id;
	}

	public void setEconomist_id(Long economist_id) {
		this.economist_id = economist_id;
	}

	public RefModel getLeader() {
		return leader;
	}

	public void setLeader(RefModel leader) {
		this.leader = leader;
	}

	public Long getLeader_id() {
		return leader_id;
	}

	public void setLeader_id(Long leader_id) {
		this.leader_id = leader_id;
	}

	public RefModel getItem() {
		return item;
	}

	public void setItem(RefModel item) {
		this.item = item;
	}

	public Long getItem_id() {
		return item_id;
	}

	public void setItem_id(Long item_id) {
		this.item_id = item_id;
	}

	public LocalDateTime getDate_receive() {
		return date_receive;
	}

	public void setDate_receive(LocalDateTime date_receive) {
		this.date_receive = date_receive;
	}

	public LocalDateTime getDate_due() {
		return date_due;
	}

	public void setDate_due(LocalDateTime date_due) {
		this.date_due = date_due;
	}

	public BigDecimal getCompletion_rate() {
		return completion_rate;
	}

	public void setCompletion_rate(BigDecimal completion_rate) {
		this.completion_rate = completion_rate;
	}

	public RefModel getStatus() {
		return status;
	}

	public void setStatus(RefModel status) {
		this.status = status;
	}

	public Long getStatus_id() {
		return status_id;
	}

	public void setStatus_id(Long status_id) {
		this.status_id = status_id;
	}

	public Boolean getCustoms() {
		return customs;
	}

	public void setCustoms(Boolean customs) {
		this.customs = customs;
	}

	public Boolean getShipment_RF() {
		return shipment_RF;
	}

	public void setShipment_RF(Boolean shipment_RF) {
		this.shipment_RF = shipment_RF;
	}

	public Boolean getShipment_abroad() {
		return shipment_abroad;
	}

	public void setShipment_abroad(Boolean shipment_abroad) {
		this.shipment_abroad = shipment_abroad;
	}

	public Boolean getIs_changed() {
		return is_changed;
	}

	public void setIs_changed(Boolean is_changed) {
		this.is_changed = is_changed;
	}

	public Boolean getDeliveryBySupplier() {
		return deliveryBySupplier;
	}

	public void setDeliveryBySupplier(Boolean deliveryBySupplier) {
		this.deliveryBySupplier = deliveryBySupplier;
	}

	public Boolean getShipmentBySupplier() {
		return shipmentBySupplier;
	}

	public void setShipmentBySupplier(Boolean shipmentBySupplier) {
		this.shipmentBySupplier = shipmentBySupplier;
	}

	public RefModel getShippingArea() {
		return shippingArea;
	}

	public void setShippingArea(RefModel shippingArea) {
		this.shippingArea = shippingArea;
	}

	public Long getShippingArea_id() {
		return shippingArea_id;
	}

	public void setShippingArea_id(Long shippingArea_id) {
		this.shippingArea_id = shippingArea_id;
	}

	public RefModel getDeliveryArea() {
		return deliveryArea;
	}

	public void setDeliveryArea(RefModel deliveryArea) {
		this.deliveryArea = deliveryArea;
	}

	public Long getDeliveryArea_id() {
		return deliveryArea_id;
	}

	public void setDeliveryArea_id(Long deliveryArea_id) {
		this.deliveryArea_id = deliveryArea_id;
	}

	public RefModel getCustomer_mlmnode() {
		return customer_mlmnode;
	}

	public void setCustomer_mlmnode(RefModel customer_mlmnode) {
		this.customer_mlmnode = customer_mlmnode;
	}

	public Long getCustomer_mlmnode_id() {
		return customer_mlmnode_id;
	}

	public void setCustomer_mlmnode_id(Long customer_mlmnode_id) {
		this.customer_mlmnode_id = customer_mlmnode_id;
	}

	public String getCustomer_email() {
		return customer_email;
	}

	public void setCustomer_email(String customer_email) {
		this.customer_email = customer_email;
	}

	public String getCustomer_phone() {
		return customer_phone;
	}

	public void setCustomer_phone(String customer_phone) {
		this.customer_phone = customer_phone;
	}

	public Boolean getFragile() {
		return fragile;
	}

	public void setFragile(Boolean fragile) {
		this.fragile = fragile;
	}

	public Boolean getProne_to_broke() {
		return prone_to_broke;
	}

	public void setProne_to_broke(Boolean prone_to_broke) {
		this.prone_to_broke = prone_to_broke;
	}

	public Boolean getDo_not_tilt() {
		return do_not_tilt;
	}

	public void setDo_not_tilt(Boolean do_not_tilt) {
		this.do_not_tilt = do_not_tilt;
	}

	public Boolean getStacking_control() {
		return stacking_control;
	}

	public void setStacking_control(Boolean stacking_control) {
		this.stacking_control = stacking_control;
	}

	public Integer getNumber_stacking_tiers() {
		return number_stacking_tiers;
	}

	public void setNumber_stacking_tiers(Integer number_stacking_tiers) {
		this.number_stacking_tiers = number_stacking_tiers;
	}

	public Boolean getTemperature_control() {
		return temperature_control;
	}

	public void setTemperature_control(Boolean temperature_control) {
		this.temperature_control = temperature_control;
	}

	public BigDecimal getTemperature_min() {
		return temperature_min;
	}

	public void setTemperature_min(BigDecimal temperature_min) {
		this.temperature_min = temperature_min;
	}

	public BigDecimal getTemperature_max() {
		return temperature_max;
	}

	public void setTemperature_max(BigDecimal temperature_max) {
		this.temperature_max = temperature_max;
	}

	public String getShipment_name_eng() {
		return shipment_name_eng;
	}

	public void setShipment_name_eng(String shipment_name_eng) {
		this.shipment_name_eng = shipment_name_eng;
	}

	public BigDecimal getCost_of_goods() {
		return cost_of_goods;
	}

	public void setCost_of_goods(BigDecimal cost_of_goods) {
		this.cost_of_goods = cost_of_goods;
	}

	public RefModel getCurrency() {
		return currency;
	}

	public void setCurrency(RefModel currency) {
		this.currency = currency;
	}

	public Long getCurrency_id() {
		return currency_id;
	}

	public void setCurrency_id(Long currency_id) {
		this.currency_id = currency_id;
	}

	public BigDecimal getVoucherlineTotalServicesAmount() {
		return voucherlineTotalServicesAmount;
	}

	public void setVoucherlineTotalServicesAmount(BigDecimal voucherlineTotalServicesAmount) {
		this.voucherlineTotalServicesAmount = voucherlineTotalServicesAmount;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public RefModel getLeader_mlmnode() {
		return leader_mlmnode;
	}

	public void setLeader_mlmnode(RefModel leader_mlmnode) {
		this.leader_mlmnode = leader_mlmnode;
	}

	public Long getLeader_mlmnode_id() {
		return leader_mlmnode_id;
	}

	public void setLeader_mlmnode_id(Long leader_mlmnode_id) {
		this.leader_mlmnode_id = leader_mlmnode_id;
	}

	public String getLeader_sss() {
		return leader_sss;
	}

	public void setLeader_sss(String leader_sss) {
		this.leader_sss = leader_sss;
	}

	public String getLeader_email() {
		return leader_email;
	}

	public void setLeader_email(String leader_email) {
		this.leader_email = leader_email;
	}

	public String getLeader_phone() {
		return leader_phone;
	}

	public void setLeader_phone(String leader_phone) {
		this.leader_phone = leader_phone;
	}

	public RefModel getEconomist_mlmnode() {
		return economist_mlmnode;
	}

	public void setEconomist_mlmnode(RefModel economist_mlmnode) {
		this.economist_mlmnode = economist_mlmnode;
	}

	public Long getEconomist_mlmnode_id() {
		return economist_mlmnode_id;
	}

	public void setEconomist_mlmnode_id(Long economist_mlmnode_id) {
		this.economist_mlmnode_id = economist_mlmnode_id;
	}

	public RefModel getEconomist_personRole() {
		return economist_personRole;
	}

	public void setEconomist_personRole(RefModel economist_personRole) {
		this.economist_personRole = economist_personRole;
	}

	public Long getEconomist_personRole_id() {
		return economist_personRole_id;
	}

	public void setEconomist_personRole_id(Long economist_personRole_id) {
		this.economist_personRole_id = economist_personRole_id;
	}

	public String getEconomist_email() {
		return economist_email;
	}

	public void setEconomist_email(String economist_email) {
		this.economist_email = economist_email;
	}

	public String getEconomist_phone() {
		return economist_phone;
	}

	public void setEconomist_phone(String economist_phone) {
		this.economist_phone = economist_phone;
	}

	public LocalDateTime getDate_actual_start() {
		return date_actual_start;
	}

	public void setDate_actual_start(LocalDateTime date_actual_start) {
		this.date_actual_start = date_actual_start;
	}

	public LocalDateTime getDate_actual_end() {
		return date_actual_end;
	}

	public void setDate_actual_end(LocalDateTime date_actual_end) {
		this.date_actual_end = date_actual_end;
	}

	public List<RefModel> getColLists() {
		return colLists;
	}

	public void setColLists(List<RefModel> colLists) {
		this.colLists = colLists;
	}

	public List<Long> getColList_ids() {
		return colList_ids;
	}

	public void setColList_ids(List<Long> colList_ids) {
		this.colList_ids = colList_ids;
	}

	public List<RefModel> getGovernmentContracts() {
		return governmentContracts;
	}

	public void setGovernmentContracts(List<RefModel> governmentContracts) {
		this.governmentContracts = governmentContracts;
	}

	public List<Long> getGovernmentContracts_ids() {
		return governmentContracts_ids;
	}

	public void setGovernmentContracts_ids(List<Long> governmentContracts_ids) {
		this.governmentContracts_ids = governmentContracts_ids;
	}

	public BigDecimal getTotalServicesAmount() {
		return totalServicesAmount;
	}

	public void setTotalServicesAmount(BigDecimal totalServicesAmount) {
		this.totalServicesAmount = totalServicesAmount;
	}

	public List<LogisticsOrderInvoiceModel> getInvoices() {
		return invoices;
	}

	public void setInvoices(List<LogisticsOrderInvoiceModel> invoices) {
		this.invoices = invoices;
	}

	public List<JobLeverageModel> getOrder_routes() {
		return order_routes;
	}

	public void setOrder_routes(List<JobLeverageModel> order_routes) {
		this.order_routes = order_routes;
	}
}
