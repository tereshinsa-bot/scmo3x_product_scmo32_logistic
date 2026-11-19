package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.core.utils.LocalDateTimeAdapter;
import ru.rightstep.logistic.components.api.exchange.models.root.BundleRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderTypeRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.TransportFleetRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportFleetEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.*;
import ru.rightstep.scmo.components.api.exchange.models.root.*;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.WarehouseEntity;

import jakarta.xml.bind.annotation.*;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Модель "Документы исполнения Транспортировки" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= TransportationDocumentEntity.class)
@ModelDescription(stormClass = TransportationDocument.class)
public class TransportationDocumentModel extends AbstractExchangeModel {

	@XmlAttribute()
	@ModelFieldDescription(stormColumn = "str_code")
	private String code; //№ Документа транспорт

	@XmlAttribute(name = "goodsAmount")
	@JsonProperty("goodsAmount")
	private BigDecimal amount; //Стоимость

	@KeyMapping(entity = AreaEntity.class, internal = "arrivalArea_id", refObject = AreaRoot.NAME)
	@ModelFieldDescription(stormColumn = "arrivalArea_id")
	private RefModel arrivalArea; //Зона прилета
	@JsonIgnore
	@XmlTransient
	private Long arrivalArea_id; //Зона прилета

	@KeyMapping(entity = BundleEntity.class, internal = "bundle_id", refObject = BundleRoot.NAME)
	@ModelFieldDescription(stormColumn = "bundle_id")
	private RefModel bundle; //Номер пакета
	@JsonIgnore
	@XmlTransient
	private Long bundle_id; //Номер пакета

	@XmlAttribute()
	private Integer bundleSequence; //Номер ДИ в пакете

	@KeyMapping(entity = StatusEntity.class, internal = "bundleStatus_id", refObject = StatusRoot.NAME)
	@ModelFieldDescription(stormColumn = "status_id")
	private RefModel bundleStatus; //Статус пакета
	@JsonIgnore
	@XmlTransient
	private Long bundleStatus_id; //Статус пакета

	@KeyMapping(entity = ContractEntity.class, internal = "contract_id", refObject = ContractRoot.NAME)
	@ModelFieldDescription(stormColumn = "contract_id")
	private RefModel contract; //Договор
	@JsonIgnore
	@XmlTransient
	private Long contract_id; //Договор

	@KeyMapping(entity = ContractEntity.class, internal = "mainContract_id", refObject = ContractRoot.NAME)
	@ModelFieldDescription(stormColumn = "mainContract_id")
	private RefModel mainContract; //Основной договор
	@JsonIgnore
	@XmlTransient
	private Long mainContract_id; //Основной договор

	@KeyMapping(entity = ContractEntity.class, internal = "topContractId", refObject = ContractRoot.NAME)
	@ModelFieldDescription(stormColumn = "topContractId")
	private RefModel topContract; //Головной договор
	@JsonIgnore
	@XmlTransient
	private Long topContractId; //Головной договор

	@KeyMapping(entity = ContractorContactEntity.class, internal = "contractorContact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractorContact_id")
	private RefModel contractorContact; //Ответственный
	@JsonIgnore
	@XmlTransient
	private Long contractorContact_id; //Ответственный

	@KeyMapping(entity = ContractorEntity.class, internal = "contractor_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractor_id")
	private RefModel contractor; //ТЭК
	@JsonIgnore
	@XmlTransient
	private Long contractor_id; //ТЭК

	@KeyMapping(entity = PowerOfAttorneyEntity.class, internal = "contractormandate_id", refObject = PowerOfAttorneyRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractormandate_id")
	private RefModel contractormandate; //Доверенность
	@JsonIgnore
	@XmlTransient
	private Long contractormandate_id; //Доверенность

	@XmlAttribute()
	private Boolean contractorNotification; //Уведомление ТЭК

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime contractorNotificationDate; //Дата Поручения экспедитору

	@XmlAttribute()
	private String contractorOrderNumber; //Номер поручения экспедитора

	@KeyMapping(entity = ContractorContactEntity.class, internal = "contractorsignatory_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractorsignatory_id")
	private RefModel contractorsignatory; //Подписант
	@JsonIgnore
	@XmlTransient
	private Long contractorsignatory_id; //Подписант

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime created_at; //Дата ДИ

	@XmlElement(name = "goodsCurrency")
	@JsonProperty("goodsCurrency")
	@KeyMapping(entity = CurrencyEntity.class, internal = "currency_id", refObject = CurrencyRoot.NAME)
	@ModelFieldDescription(stormColumn = "currency_id")
	private RefModel currency; //Валюта
	@JsonIgnore
	@XmlTransient
	private Long currency_id; //Валюта

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateActualEnd; //Дата доставки (факт)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateActualStart; //Дата отгрузки (факт)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateCalcEnd; //РД доставки

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateCalcStart; //РД отгрузки

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateDocumentReceipt; //Дата Акта приема

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateDue; //Дата доставки (план)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateStart; //Дата отгрузки (план)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateWaybill; //Дата ТН

	@KeyMapping(entity = AreaEntity.class, internal = "deliveryArea_id", refObject = AreaRoot.NAME)
	@ModelFieldDescription(stormColumn = "deliveryArea_id")
	private RefModel deliveryArea; //Зона доставки
	@JsonIgnore
	@XmlTransient
	private Long deliveryArea_id; //Зона доставки

	@KeyMapping(entity = AreaEntity.class, internal = "departureArea_id", refObject = AreaRoot.NAME)
	@ModelFieldDescription(stormColumn = "departureArea_id")
	private RefModel departureArea; //Зона вылета
	@JsonIgnore
	@XmlTransient
	private Long departureArea_id; //Зона вылета

	@XmlAttribute()
	private String description; //Задание

	@XmlAttribute()
	private String documentReceipt; //Акт приема, №

	@XmlAttribute()
	private Boolean documentsReceived; //Документы получены

	@XmlAttribute()
	private Boolean do_not_tilt; //Запрещено кантовать

	@KeyMapping(entity = ContractorContactEntity.class, internal = "driverContact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "driverContact_id")
	private RefModel driverContact; //ФИО водителя
	@JsonIgnore
	@XmlTransient
	private Long driverContact_id; //ФИО водителя

	@XmlAttribute()
	private String driverPassportData; //Данные паспорта водителя

	@XmlAttribute()
	private String driverPassportNumber; //Номер паспорта водителя

	@XmlAttribute()
	private String driverPassportSeries; //Серия паспорта водителя

	@XmlAttribute()
	private Integer executionTime; //Срок исполнения, дней

	@KeyMapping(entity = EmployeeEntity.class, internal = "foreman_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "foreman_id")
	private RefModel foreman; //Ответственный
	@JsonIgnore
	@XmlTransient
	private Long foreman_id; //Ответственный

	@XmlAttribute()
	private String foremanEmail; //E-mail

	@KeyMapping(entity = PowerOfAttorneyEntity.class, internal = "foremanmandate_id", refObject = PowerOfAttorneyRoot.NAME)
	@ModelFieldDescription(stormColumn = "foremanmandate_id")
	private RefModel foremanmandate; //Доверенность ответственного
	@JsonIgnore
	@XmlTransient
	private Long foremanmandate_id; //Доверенность ответственного

	@KeyMapping(entity = MlmNodeEntity.class, internal = "foreman_mlmNode_id", refObject = MlmNodeRoot.NAME)
	@ModelFieldDescription(stormColumn = "foreman_mlmNode_id")
	private RefModel foreman_mlmNode; //Подразделение
	@JsonIgnore
	@XmlTransient
	private Long foreman_mlmNode_id; //Подразделение

	@KeyMapping(entity = ContractorEntity.class, internal = "foreman_mlmNode_view_site_contractor_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "foreman_mlmNode_view_site_contractor_id")
	private RefModel foreman_mlmNode_site_contractor; //Контрагент площадки подразделения ответственного
	@JsonIgnore
	@XmlTransient
	private Long foreman_mlmNode_view_site_contractor_id; //Контрагент площадки подразделения ответственного

	@XmlAttribute()
	private String foremanPhone; //Телефон

	@KeyMapping(entity = ContractorContactEntity.class, internal = "foremansignatory_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "foremansignatory_id")
	private RefModel foremansignatory; //Подписант
	@JsonIgnore
	@XmlTransient
	private Long foremansignatory_id; //Подписант

	@XmlAttribute()
	private Boolean fragile; //Хрупкий

	@XmlAttribute()
	private Boolean inHouseExecution; //Собственное исполнение

	@XmlAttribute()
	private String reportWorkDone; //Отчет о проделанной работе

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime logisticsorder_datereceive; //Дата заявки

	@XmlAttribute()
	private String logisticsorder_numbers; //№ заявки

	@XmlAttribute()
	private BigDecimal logisticsorder_packages_paid_weight; //Платный вес (кг)

	@XmlAttribute()
	private BigDecimal logisticsorder_packages_total_gross_weight; //Общий вес БРУТТО (кг)

	@XmlAttribute()
	private BigDecimal logisticsorder_packages_volume; //Объем (м3)

	@XmlAttribute()
	private Boolean logisticsorder_shipmentabroad; //Транспортировка м/н

	@XmlAttribute()
	private String logisticsorder_shipments; //Наименование груза

	@KeyMapping(entity = LogisticsOrderTypeEntity.class, internal = "logisticsordertype_id", refObject = LogisticsOrderTypeRoot.NAME)
	@ModelFieldDescription(stormColumn = "logisticsordertype_id")
	private RefModel logisticsordertype; //Вид заявки
	@JsonIgnore
	@XmlTransient
	private Long logisticsordertype_id; //Вид заявки

	@XmlAttribute()
	private String note; //Особые отметки

	@XmlAttribute()
	private Integer number_of_packages; //Количество мест

	@XmlAttribute()
	private Integer number_stacking_tiers; //Кол-во ярусов штабелирования

	@XmlAttribute()
	private Boolean ownTransport; //Собственный транспорт

	@KeyMapping(entity = StatusEntity.class, internal = "prevStatus_id", refObject = StatusRoot.NAME)
	@ModelFieldDescription(stormColumn = "prevStatus_id")
	private RefModel prevStatus; //Статус предыдущего плеча
	@JsonIgnore
	@XmlTransient
	private Long prevStatus_id; //Статус предыдущего плеча

	@XmlAttribute()
	private Boolean priceconfirmed; //Ставка согласована

	@XmlAttribute()
	private Boolean prone_to_broke; //Подвержен бою

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "receiverAddress_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverAddress_id")
	private RefModel receiverAddress; //Адрес доставки
	@JsonIgnore
	@XmlTransient
	private Long receiverAddress_id; //Адрес доставки

	@KeyMapping(entity = ContractorContactEntity.class, internal = "receiverContact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverContact_id")
	private RefModel receiverContact; //Контакт грузополучателя
	@JsonIgnore
	@XmlTransient
	private Long receiverContact_id; //Контакт грузополучателя

	@KeyMapping(entity = CountryEntity.class, internal = "receiverCountry_id", refObject = CountryRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverCountry_id")
	private RefModel receiverCountry; //Страна доставки
	@JsonIgnore
	@XmlTransient
	private Long receiverCountry_id; //Страна доставки

	@KeyMapping(entity = ContractorEntity.class, internal = "receiver_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_id")
	private RefModel receiver; //Грузополучатель
	@JsonIgnore
	@XmlTransient
	private Long receiver_id; //Грузополучатель

	@KeyMapping(entity = CurrencyEntity.class, internal = "services_currency_id", refObject = CurrencyRoot.NAME)
	@ModelFieldDescription(stormColumn = "services_currency_id")
	private RefModel services_currency; //Валюта услуг
	@JsonIgnore
	@XmlTransient
	private Long services_currency_id; //Валюта услуг

	@XmlAttribute()
	private BigDecimal services_total_amount; //Сумма услуг с НДС

	@XmlAttribute()
	private BigDecimal servicesTotalAmount; //Стоимость услуг с НДС

	@XmlAttribute()
	private BigDecimal servicesTotalAmountBasicCurrency; //Сумма услуг в рублях с НДС

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "shipperAddress_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverAddress_id")
	private RefModel shipperAddress; //Адрес отгрузки
	@JsonIgnore
	@XmlTransient
	private Long shipperAddress_id; //Адрес отгрузки

	@KeyMapping(entity = ContractEntity.class, internal = "shipperContact_id", refObject = ContractRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipperContact_id")
	private RefModel shipperContact; //Контакт грузоотправителя
	@JsonIgnore
	@XmlTransient
	private Long shipperContact_id; //Контакт грузоотправителя

	@KeyMapping(entity = CountryEntity.class, internal = "shipperCountry_id", refObject = CountryRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipperCountry_id")
	private RefModel shipperCountry; //Страна отгрузки
	@JsonIgnore
	@XmlTransient
	private Long shipperCountry_id; //Страна отгрузки

	@KeyMapping(entity = ContractorEntity.class, internal = "shipper_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_id")
	private RefModel shipper; //Грузоотправитель
	@JsonIgnore
	@XmlTransient
	private Long shipper_id; //Грузоотправитель

	@KeyMapping(entity = AreaEntity.class, internal = "shippingArea_id", refObject = AreaRoot.NAME)
	@ModelFieldDescription(stormColumn = "shippingArea_id")
	private RefModel shippingArea; //Зона отгрузки
	@JsonIgnore
	@XmlTransient
	private Long shippingArea_id; //Зона отгрузки

	@KeyMapping(entity = WarehouseEntity.class, internal = "shippingStockNode_id", refObject = WarehouseRoot.NAME)
	@ModelFieldDescription(stormColumn = "shippingStockNode_id")
	private RefModel shippingStockNode; //Склад отгрузки
	@JsonIgnore
	@XmlTransient
	private Long shippingStockNode_id; //Склад отгрузки

	@KeyMapping(entity = StatusEntity.class, internal = "status_id", refObject = StatusRoot.NAME)
	@ModelFieldDescription(stormColumn = "status_id")
	private RefModel status; //Статус
	@JsonIgnore
	@XmlTransient
	private Long status_id; //Статус

	@KeyMapping(entity = WarehouseEntity.class, internal = "storingStockNode_id", refObject = WarehouseRoot.NAME)
	@ModelFieldDescription(stormColumn = "storingStockNode_id")
	private RefModel storingStockNode; //Склад поставки
	@JsonIgnore
	@XmlTransient
	private Long storingStockNode_id; //Склад поставки

	@XmlAttribute()
	private BigDecimal temperature_max; //Максимальная температура, °C

	@XmlAttribute()
	private BigDecimal temperature_min; //Минимальная температура, °C

	@KeyMapping(entity = TransportationTypeEntity.class, internal = "transportationType_id", refObject = TransportationTypeRoot.NAME)
	@ModelFieldDescription(stormColumn = "transportationType_id")
	private RefModel transportationType; //Вид транспорта
	@JsonIgnore
	@XmlTransient
	private Long transportationType_id; //Вид транспорта

	@KeyMapping(entity = TransportFleetEntity.class, internal = "transportfleet_id", refObject = TransportFleetRoot.NAME)
	@ModelFieldDescription(stormColumn = "transportfleet_id")
	private RefModel transportfleet; //№ а/м
	@JsonIgnore
	@XmlTransient
	private Long transportfleet_id; //№ а/м

	@XmlAttribute()
	private String vehicleMake; //Марка а/м

	@XmlAttribute()
	private String waybill;

	@XmlElementWrapper
	@XmlElement(name = "contractorEmail")
	@ModelFieldDescription(stormColumn = "contractorEmails_ids")
	private List<ContractorContactEmailModel> contractorEmails; //E-mail

	@XmlElementWrapper
	@XmlElement(name = "contractorPhone")
	@ModelFieldDescription(stormColumn = "contractorPhones_ids")
	private List<ContractorContactPhoneModel> contractorPhones; //Телефон

	@XmlElementWrapper
	@XmlElement(name = "deliveryObjective")
	@ModelFieldDescription(stormColumn = "deliveryObjective_ids")
	private List<DeliveryObjectiveModel> deliveryObjectives; //Тип потребности

	@XmlElementWrapper
	@XmlElement(name = "driverPhone")
	@ModelFieldDescription(stormColumn = "driverPhones_ids")
	private List<ContractorContactPhoneModel> driverPhones; //Телефон водителя

	@XmlElementWrapper
	@XmlElement(name = "governmentContract")
	@ModelFieldDescription(stormColumn = "governmentContract_ids")
	private List<GovernmentContractModel> governmentContracts; //Идентификатор ГОЗ/ГОС

	@XmlElementWrapper
	@XmlElement(name = "hazard_class")
	@ModelFieldDescription(stormColumn = "hazard_class_ids")
	private List<DangerClassesModel> hazard_classes; //Класс опасности

	@XmlElementWrapper
	@XmlElement(name = "receiverEmail")
	@ModelFieldDescription(stormColumn = "receiverEmails_ids")
	private List<ContractorContactEmailModel> receiverEmails; //E-mail грузополучателя

	@XmlElementWrapper
	@XmlElement(name = "receiverPhone")
	@ModelFieldDescription(stormColumn = "receiverPhones_ids")
	private List<ContractorContactPhoneModel> receiverPhones; //Телефон грузополучателя

	@XmlElementWrapper
	@XmlElement(name = "shipperEmail")
	@ModelFieldDescription(stormColumn = "shipperEmails_ids")
	private List<ContractorContactEmailModel> shipperEmails; //E-mail грузоотправителя

	@XmlElementWrapper
	@XmlElement(name = "shipperPhone")
	@ModelFieldDescription(stormColumn = "shipperPhones_ids")
	private List<ContractorContactPhoneModel> shipperPhones; //Телефон грузоотправителя

	@XmlElement
	private ContractorModel receiverModel; //Грузополучатель

	@XmlElement
	private ContractorModel shipperModel; //Грузоотправитель

	@XmlElement
	private AddressModel receiverAddressModel; //Адрес доставки

	@XmlElement
	private AddressModel shipperAddressModel; //Адрес отгрузки

	@XmlElement
	private AddressModel receiverLegalAddressModel; //Юридический адрес доставки

	@XmlElement
	private AddressModel shipperLegalAddressModel; //Юридический адрес отгрузки

	@XmlElement
	private TransportationTypeModel transportationTypeModel; //Вид транспорта

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateCalcEndManual; //Дата доставки (ожидаемая)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateCalcStartManual; //Дата отгрузки (ожидаемая)

	@XmlAttribute()
	private Boolean longVehicle; //Длинномер

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public RefModel getArrivalArea() {
		return arrivalArea;
	}

	public void setArrivalArea(RefModel arrivalArea) {
		this.arrivalArea = arrivalArea;
	}

	public Long getArrivalArea_id() {
		return arrivalArea_id;
	}

	public void setArrivalArea_id(Long arrivalArea_id) {
		this.arrivalArea_id = arrivalArea_id;
	}

	public RefModel getBundle() {
		return bundle;
	}

	public void setBundle(RefModel bundle) {
		this.bundle = bundle;
	}

	public Long getBundle_id() {
		return bundle_id;
	}

	public void setBundle_id(Long bundle_id) {
		this.bundle_id = bundle_id;
	}

	public Integer getBundleSequence() {
		return bundleSequence;
	}

	public void setBundleSequence(Integer bundleSequence) {
		this.bundleSequence = bundleSequence;
	}

	public RefModel getBundleStatus() {
		return bundleStatus;
	}

	public void setBundleStatus(RefModel bundleStatus) {
		this.bundleStatus = bundleStatus;
	}

	public Long getBundleStatus_id() {
		return bundleStatus_id;
	}

	public void setBundleStatus_id(Long bundleStatus_id) {
		this.bundleStatus_id = bundleStatus_id;
	}

	public RefModel getContract() {
		return contract;
	}

	public void setContract(RefModel contract) {
		this.contract = contract;
	}

	public Long getContract_id() {
		return contract_id;
	}

	public void setContract_id(Long contract_id) {
		this.contract_id = contract_id;
	}

	public RefModel getMainContract() {
		return mainContract;
	}

	public void setMainContract(RefModel mainContract) {
		this.mainContract = mainContract;
	}

	public Long getMainContract_id() {
		return mainContract_id;
	}

	public void setMainContract_id(Long mainContract_id) {
		this.mainContract_id = mainContract_id;
	}

	public RefModel getTopContract() {
		return topContract;
	}

	public void setTopContract(RefModel topContract) {
		this.topContract = topContract;
	}

	public Long getTopContractId() {
		return topContractId;
	}

	public void setTopContractId(Long topContractId) {
		this.topContractId = topContractId;
	}

	public RefModel getContractorContact() {
		return contractorContact;
	}

	public void setContractorContact(RefModel contractorContact) {
		this.contractorContact = contractorContact;
	}

	public Long getContractorContact_id() {
		return contractorContact_id;
	}

	public void setContractorContact_id(Long contractorContact_id) {
		this.contractorContact_id = contractorContact_id;
	}

	public RefModel getContractor() {
		return contractor;
	}

	public void setContractor(RefModel contractor) {
		this.contractor = contractor;
	}

	public Long getContractor_id() {
		return contractor_id;
	}

	public void setContractor_id(Long contractor_id) {
		this.contractor_id = contractor_id;
	}

	public RefModel getContractormandate() {
		return contractormandate;
	}

	public void setContractormandate(RefModel contractormandate) {
		this.contractormandate = contractormandate;
	}

	public Long getContractormandate_id() {
		return contractormandate_id;
	}

	public void setContractormandate_id(Long contractormandate_id) {
		this.contractormandate_id = contractormandate_id;
	}

	public Boolean getContractorNotification() {
		return contractorNotification;
	}

	public void setContractorNotification(Boolean contractorNotification) {
		this.contractorNotification = contractorNotification;
	}

	public LocalDateTime getContractorNotificationDate() {
		return contractorNotificationDate;
	}

	public void setContractorNotificationDate(LocalDateTime contractorNotificationDate) {
		this.contractorNotificationDate = contractorNotificationDate;
	}

	public String getContractorOrderNumber() {
		return contractorOrderNumber;
	}

	public void setContractorOrderNumber(String contractorOrderNumber) {
		this.contractorOrderNumber = contractorOrderNumber;
	}

	public RefModel getContractorsignatory() {
		return contractorsignatory;
	}

	public void setContractorsignatory(RefModel contractorsignatory) {
		this.contractorsignatory = contractorsignatory;
	}

	public Long getContractorsignatory_id() {
		return contractorsignatory_id;
	}

	public void setContractorsignatory_id(Long contractorsignatory_id) {
		this.contractorsignatory_id = contractorsignatory_id;
	}

	public LocalDateTime getCreated_at() {
		return created_at;
	}

	public void setCreated_at(LocalDateTime created_at) {
		this.created_at = created_at;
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

	public LocalDateTime getDateActualEnd() {
		return dateActualEnd;
	}

	public void setDateActualEnd(LocalDateTime dateActualEnd) {
		this.dateActualEnd = dateActualEnd;
	}

	public LocalDateTime getDateActualStart() {
		return dateActualStart;
	}

	public void setDateActualStart(LocalDateTime dateActualStart) {
		this.dateActualStart = dateActualStart;
	}

	public LocalDateTime getDateCalcEnd() {
		return dateCalcEnd;
	}

	public void setDateCalcEnd(LocalDateTime dateCalcEnd) {
		this.dateCalcEnd = dateCalcEnd;
	}

	public LocalDateTime getDateCalcStart() {
		return dateCalcStart;
	}

	public void setDateCalcStart(LocalDateTime dateCalcStart) {
		this.dateCalcStart = dateCalcStart;
	}

	public LocalDateTime getDateDocumentReceipt() {
		return dateDocumentReceipt;
	}

	public void setDateDocumentReceipt(LocalDateTime dateDocumentReceipt) {
		this.dateDocumentReceipt = dateDocumentReceipt;
	}

	public LocalDateTime getDateDue() {
		return dateDue;
	}

	public void setDateDue(LocalDateTime dateDue) {
		this.dateDue = dateDue;
	}

	public LocalDateTime getDateStart() {
		return dateStart;
	}

	public void setDateStart(LocalDateTime dateStart) {
		this.dateStart = dateStart;
	}

	public LocalDateTime getDateWaybill() {
		return dateWaybill;
	}

	public void setDateWaybill(LocalDateTime dateWaybill) {
		this.dateWaybill = dateWaybill;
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

	public RefModel getDepartureArea() {
		return departureArea;
	}

	public void setDepartureArea(RefModel departureArea) {
		this.departureArea = departureArea;
	}

	public Long getDepartureArea_id() {
		return departureArea_id;
	}

	public void setDepartureArea_id(Long departureArea_id) {
		this.departureArea_id = departureArea_id;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getDocumentReceipt() {
		return documentReceipt;
	}

	public void setDocumentReceipt(String documentReceipt) {
		this.documentReceipt = documentReceipt;
	}

	public Boolean getDocumentsReceived() {
		return documentsReceived;
	}

	public void setDocumentsReceived(Boolean documentsReceived) {
		this.documentsReceived = documentsReceived;
	}

	public Boolean getDo_not_tilt() {
		return do_not_tilt;
	}

	public void setDo_not_tilt(Boolean do_not_tilt) {
		this.do_not_tilt = do_not_tilt;
	}

	public RefModel getDriverContact() {
		return driverContact;
	}

	public void setDriverContact(RefModel driverContact) {
		this.driverContact = driverContact;
	}

	public Long getDriverContact_id() {
		return driverContact_id;
	}

	public void setDriverContact_id(Long driverContact_id) {
		this.driverContact_id = driverContact_id;
	}

	public String getDriverPassportData() {
		return driverPassportData;
	}

	public void setDriverPassportData(String driverPassportData) {
		this.driverPassportData = driverPassportData;
	}

	public String getDriverPassportNumber() {
		return driverPassportNumber;
	}

	public void setDriverPassportNumber(String driverPassportNumber) {
		this.driverPassportNumber = driverPassportNumber;
	}

	public String getDriverPassportSeries() {
		return driverPassportSeries;
	}

	public void setDriverPassportSeries(String driverPassportSeries) {
		this.driverPassportSeries = driverPassportSeries;
	}

	public Integer getExecutionTime() {
		return executionTime;
	}

	public void setExecutionTime(Integer executionTime) {
		this.executionTime = executionTime;
	}

	public RefModel getForeman() {
		return foreman;
	}

	public void setForeman(RefModel foreman) {
		this.foreman = foreman;
	}

	public Long getForeman_id() {
		return foreman_id;
	}

	public void setForeman_id(Long foreman_id) {
		this.foreman_id = foreman_id;
	}

	public String getForemanEmail() {
		return foremanEmail;
	}

	public void setForemanEmail(String foremanEmail) {
		this.foremanEmail = foremanEmail;
	}

	public RefModel getForemanmandate() {
		return foremanmandate;
	}

	public void setForemanmandate(RefModel foremanmandate) {
		this.foremanmandate = foremanmandate;
	}

	public Long getForemanmandate_id() {
		return foremanmandate_id;
	}

	public void setForemanmandate_id(Long foremanmandate_id) {
		this.foremanmandate_id = foremanmandate_id;
	}

	public RefModel getForeman_mlmNode() {
		return foreman_mlmNode;
	}

	public void setForeman_mlmNode(RefModel foreman_mlmNode) {
		this.foreman_mlmNode = foreman_mlmNode;
	}

	public Long getForeman_mlmNode_id() {
		return foreman_mlmNode_id;
	}

	public void setForeman_mlmNode_id(Long foreman_mlmNode_id) {
		this.foreman_mlmNode_id = foreman_mlmNode_id;
	}

	public RefModel getForeman_mlmNode_site_contractor() {
		return foreman_mlmNode_site_contractor;
	}

	public void setForeman_mlmNode_site_contractor(RefModel foreman_mlmNode_site_contractor) {
		this.foreman_mlmNode_site_contractor = foreman_mlmNode_site_contractor;
	}

	public Long getForeman_mlmNode_view_site_contractor_id() {
		return foreman_mlmNode_view_site_contractor_id;
	}

	public void setForeman_mlmNode_view_site_contractor_id(Long foreman_mlmNode_view_site_contractor_id) {
		this.foreman_mlmNode_view_site_contractor_id = foreman_mlmNode_view_site_contractor_id;
	}

	public String getForemanPhone() {
		return foremanPhone;
	}

	public void setForemanPhone(String foremanPhone) {
		this.foremanPhone = foremanPhone;
	}

	public RefModel getForemansignatory() {
		return foremansignatory;
	}

	public void setForemansignatory(RefModel foremansignatory) {
		this.foremansignatory = foremansignatory;
	}

	public Long getForemansignatory_id() {
		return foremansignatory_id;
	}

	public void setForemansignatory_id(Long foremansignatory_id) {
		this.foremansignatory_id = foremansignatory_id;
	}

	public Boolean getFragile() {
		return fragile;
	}

	public void setFragile(Boolean fragile) {
		this.fragile = fragile;
	}

	public Boolean getInHouseExecution() {
		return inHouseExecution;
	}

	public void setInHouseExecution(Boolean inHouseExecution) {
		this.inHouseExecution = inHouseExecution;
	}

	public String getReportWorkDone() {
		return reportWorkDone;
	}

	public void setReportWorkDone(String reportWorkDone) {
		this.reportWorkDone = reportWorkDone;
	}

	public LocalDateTime getLogisticsorder_datereceive() {
		return logisticsorder_datereceive;
	}

	public void setLogisticsorder_datereceive(LocalDateTime logisticsorder_datereceive) {
		this.logisticsorder_datereceive = logisticsorder_datereceive;
	}

	public String getLogisticsorder_numbers() {
		return logisticsorder_numbers;
	}

	public void setLogisticsorder_numbers(String logisticsorder_numbers) {
		this.logisticsorder_numbers = logisticsorder_numbers;
	}

	public BigDecimal getLogisticsorder_packages_paid_weight() {
		return logisticsorder_packages_paid_weight;
	}

	public void setLogisticsorder_packages_paid_weight(BigDecimal logisticsorder_packages_paid_weight) {
		this.logisticsorder_packages_paid_weight = logisticsorder_packages_paid_weight;
	}

	public BigDecimal getLogisticsorder_packages_total_gross_weight() {
		return logisticsorder_packages_total_gross_weight;
	}

	public void setLogisticsorder_packages_total_gross_weight(BigDecimal logisticsorder_packages_total_gross_weight) {
		this.logisticsorder_packages_total_gross_weight = logisticsorder_packages_total_gross_weight;
	}

	public BigDecimal getLogisticsorder_packages_volume() {
		return logisticsorder_packages_volume;
	}

	public void setLogisticsorder_packages_volume(BigDecimal logisticsorder_packages_volume) {
		this.logisticsorder_packages_volume = logisticsorder_packages_volume;
	}

	public Boolean getLogisticsorder_shipmentabroad() {
		return logisticsorder_shipmentabroad;
	}

	public void setLogisticsorder_shipmentabroad(Boolean logisticsorder_shipmentabroad) {
		this.logisticsorder_shipmentabroad = logisticsorder_shipmentabroad;
	}

	public String getLogisticsorder_shipments() {
		return logisticsorder_shipments;
	}

	public void setLogisticsorder_shipments(String logisticsorder_shipments) {
		this.logisticsorder_shipments = logisticsorder_shipments;
	}

	public RefModel getLogisticsordertype() {
		return logisticsordertype;
	}

	public void setLogisticsordertype(RefModel logisticsordertype) {
		this.logisticsordertype = logisticsordertype;
	}

	public Long getLogisticsordertype_id() {
		return logisticsordertype_id;
	}

	public void setLogisticsordertype_id(Long logisticsordertype_id) {
		this.logisticsordertype_id = logisticsordertype_id;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public Integer getNumber_of_packages() {
		return number_of_packages;
	}

	public void setNumber_of_packages(Integer number_of_packages) {
		this.number_of_packages = number_of_packages;
	}

	public Integer getNumber_stacking_tiers() {
		return number_stacking_tiers;
	}

	public void setNumber_stacking_tiers(Integer number_stacking_tiers) {
		this.number_stacking_tiers = number_stacking_tiers;
	}

	public Boolean getOwnTransport() {
		return ownTransport;
	}

	public void setOwnTransport(Boolean ownTransport) {
		this.ownTransport = ownTransport;
	}

	public RefModel getPrevStatus() {
		return prevStatus;
	}

	public void setPrevStatus(RefModel prevStatus) {
		this.prevStatus = prevStatus;
	}

	public Long getPrevStatus_id() {
		return prevStatus_id;
	}

	public void setPrevStatus_id(Long prevStatus_id) {
		this.prevStatus_id = prevStatus_id;
	}

	public Boolean getPriceconfirmed() {
		return priceconfirmed;
	}

	public void setPriceconfirmed(Boolean priceconfirmed) {
		this.priceconfirmed = priceconfirmed;
	}

	public Boolean getProne_to_broke() {
		return prone_to_broke;
	}

	public void setProne_to_broke(Boolean prone_to_broke) {
		this.prone_to_broke = prone_to_broke;
	}

	public RefModel getReceiverAddress() {
		return receiverAddress;
	}

	public void setReceiverAddress(RefModel receiverAddress) {
		this.receiverAddress = receiverAddress;
	}

	public Long getReceiverAddress_id() {
		return receiverAddress_id;
	}

	public void setReceiverAddress_id(Long receiverAddress_id) {
		this.receiverAddress_id = receiverAddress_id;
	}

	public RefModel getReceiverContact() {
		return receiverContact;
	}

	public void setReceiverContact(RefModel receiverContact) {
		this.receiverContact = receiverContact;
	}

	public Long getReceiverContact_id() {
		return receiverContact_id;
	}

	public void setReceiverContact_id(Long receiverContact_id) {
		this.receiverContact_id = receiverContact_id;
	}

	public RefModel getReceiverCountry() {
		return receiverCountry;
	}

	public void setReceiverCountry(RefModel receiverCountry) {
		this.receiverCountry = receiverCountry;
	}

	public Long getReceiverCountry_id() {
		return receiverCountry_id;
	}

	public void setReceiverCountry_id(Long receiverCountry_id) {
		this.receiverCountry_id = receiverCountry_id;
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

	public RefModel getServices_currency() {
		return services_currency;
	}

	public void setServices_currency(RefModel services_currency) {
		this.services_currency = services_currency;
	}

	public Long getServices_currency_id() {
		return services_currency_id;
	}

	public void setServices_currency_id(Long services_currency_id) {
		this.services_currency_id = services_currency_id;
	}

	public BigDecimal getServices_total_amount() {
		return services_total_amount;
	}

	public void setServices_total_amount(BigDecimal services_total_amount) {
		this.services_total_amount = services_total_amount;
	}

	public BigDecimal getServicesTotalAmount() {
		return servicesTotalAmount;
	}

	public void setServicesTotalAmount(BigDecimal servicesTotalAmount) {
		this.servicesTotalAmount = servicesTotalAmount;
	}

	public BigDecimal getServicesTotalAmountBasicCurrency() {
		return servicesTotalAmountBasicCurrency;
	}

	public void setServicesTotalAmountBasicCurrency(BigDecimal servicesTotalAmountBasicCurrency) {
		this.servicesTotalAmountBasicCurrency = servicesTotalAmountBasicCurrency;
	}

	public RefModel getShipperAddress() {
		return shipperAddress;
	}

	public void setShipperAddress(RefModel shipperAddress) {
		this.shipperAddress = shipperAddress;
	}

	public Long getShipperAddress_id() {
		return shipperAddress_id;
	}

	public void setShipperAddress_id(Long shipperAddress_id) {
		this.shipperAddress_id = shipperAddress_id;
	}

	public RefModel getShipperContact() {
		return shipperContact;
	}

	public void setShipperContact(RefModel shipperContact) {
		this.shipperContact = shipperContact;
	}

	public Long getShipperContact_id() {
		return shipperContact_id;
	}

	public void setShipperContact_id(Long shipperContact_id) {
		this.shipperContact_id = shipperContact_id;
	}

	public RefModel getShipperCountry() {
		return shipperCountry;
	}

	public void setShipperCountry(RefModel shipperCountry) {
		this.shipperCountry = shipperCountry;
	}

	public Long getShipperCountry_id() {
		return shipperCountry_id;
	}

	public void setShipperCountry_id(Long shipperCountry_id) {
		this.shipperCountry_id = shipperCountry_id;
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

	public RefModel getShippingStockNode() {
		return shippingStockNode;
	}

	public void setShippingStockNode(RefModel shippingStockNode) {
		this.shippingStockNode = shippingStockNode;
	}

	public Long getShippingStockNode_id() {
		return shippingStockNode_id;
	}

	public void setShippingStockNode_id(Long shippingStockNode_id) {
		this.shippingStockNode_id = shippingStockNode_id;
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

	public RefModel getStoringStockNode() {
		return storingStockNode;
	}

	public void setStoringStockNode(RefModel storingStockNode) {
		this.storingStockNode = storingStockNode;
	}

	public Long getStoringStockNode_id() {
		return storingStockNode_id;
	}

	public void setStoringStockNode_id(Long storingStockNode_id) {
		this.storingStockNode_id = storingStockNode_id;
	}

	public BigDecimal getTemperature_max() {
		return temperature_max;
	}

	public void setTemperature_max(BigDecimal temperature_max) {
		this.temperature_max = temperature_max;
	}

	public BigDecimal getTemperature_min() {
		return temperature_min;
	}

	public void setTemperature_min(BigDecimal temperature_min) {
		this.temperature_min = temperature_min;
	}

	public RefModel getTransportationType() {
		return transportationType;
	}

	public void setTransportationType(RefModel transportationType) {
		this.transportationType = transportationType;
	}

	public Long getTransportationType_id() {
		return transportationType_id;
	}

	public void setTransportationType_id(Long transportationType_id) {
		this.transportationType_id = transportationType_id;
	}

	public RefModel getTransportfleet() {
		return transportfleet;
	}

	public void setTransportfleet(RefModel transportfleet) {
		this.transportfleet = transportfleet;
	}

	public Long getTransportfleet_id() {
		return transportfleet_id;
	}

	public void setTransportfleet_id(Long transportfleet_id) {
		this.transportfleet_id = transportfleet_id;
	}

	public String getVehicleMake() {
		return vehicleMake;
	}

	public void setVehicleMake(String vehicleMake) {
		this.vehicleMake = vehicleMake;
	}

	public String getWaybill() {
		return waybill;
	}

	public void setWaybill(String waybill) {
		this.waybill = waybill;
	}

	public List<ContractorContactEmailModel> getContractorEmails() {
		return contractorEmails;
	}

	public void setContractorEmails(List<ContractorContactEmailModel> contractorEmails) {
		this.contractorEmails = contractorEmails;
	}

	public List<ContractorContactPhoneModel> getContractorPhones() {
		return contractorPhones;
	}

	public void setContractorPhones(List<ContractorContactPhoneModel> contractorPhones) {
		this.contractorPhones = contractorPhones;
	}

	public List<DeliveryObjectiveModel> getDeliveryObjectives() {
		return deliveryObjectives;
	}

	public void setDeliveryObjectives(List<DeliveryObjectiveModel> deliveryObjectives) {
		this.deliveryObjectives = deliveryObjectives;
	}

	public List<ContractorContactPhoneModel> getDriverPhones() {
		return driverPhones;
	}

	public void setDriverPhones(List<ContractorContactPhoneModel> driverPhones) {
		this.driverPhones = driverPhones;
	}

	public List<GovernmentContractModel> getGovernmentContracts() {
		return governmentContracts;
	}

	public void setGovernmentContracts(List<GovernmentContractModel> governmentContracts) {
		this.governmentContracts = governmentContracts;
	}

	public List<DangerClassesModel> getHazard_classes() {
		return hazard_classes;
	}

	public void setHazard_classes(List<DangerClassesModel> hazard_classes) {
		this.hazard_classes = hazard_classes;
	}

	public List<ContractorContactEmailModel> getReceiverEmails() {
		return receiverEmails;
	}

	public void setReceiverEmails(List<ContractorContactEmailModel> receiverEmails) {
		this.receiverEmails = receiverEmails;
	}

	public List<ContractorContactPhoneModel> getReceiverPhones() {
		return receiverPhones;
	}

	public void setReceiverPhones(List<ContractorContactPhoneModel> receiverPhones) {
		this.receiverPhones = receiverPhones;
	}

	public List<ContractorContactEmailModel> getShipperEmails() {
		return shipperEmails;
	}

	public void setShipperEmails(List<ContractorContactEmailModel> shipperEmails) {
		this.shipperEmails = shipperEmails;
	}

	public List<ContractorContactPhoneModel> getShipperPhones() {
		return shipperPhones;
	}

	public void setShipperPhones(List<ContractorContactPhoneModel> shipperPhones) {
		this.shipperPhones = shipperPhones;
	}

	public ContractorModel getReceiverModel() {
		return receiverModel;
	}

	public void setReceiverModel(ContractorModel receiverModel) {
		this.receiverModel = receiverModel;
	}

	public ContractorModel getShipperModel() {
		return shipperModel;
	}

	public void setShipperModel(ContractorModel shipperModel) {
		this.shipperModel = shipperModel;
	}

	public AddressModel getReceiverAddressModel() {
		return receiverAddressModel;
	}

	public void setReceiverAddressModel(AddressModel receiverAddressModel) {
		this.receiverAddressModel = receiverAddressModel;
	}

	public AddressModel getShipperAddressModel() {
		return shipperAddressModel;
	}

	public void setShipperAddressModel(AddressModel shipperAddressModel) {
		this.shipperAddressModel = shipperAddressModel;
	}

	public AddressModel getReceiverLegalAddressModel() {
		return receiverLegalAddressModel;
	}

	public void setReceiverLegalAddressModel(AddressModel receiverLegalAddressModel) {
		this.receiverLegalAddressModel = receiverLegalAddressModel;
	}

	public AddressModel getShipperLegalAddressModel() {
		return shipperLegalAddressModel;
	}

	public void setShipperLegalAddressModel(AddressModel shipperLegalAddressModel) {
		this.shipperLegalAddressModel = shipperLegalAddressModel;
	}

	public TransportationTypeModel getTransportationTypeModel() {
		return transportationTypeModel;
	}

	public void setTransportationTypeModel(TransportationTypeModel transportationTypeModel) {
		this.transportationTypeModel = transportationTypeModel;
	}

	public LocalDateTime getDateCalcEndManual() {
		return dateCalcEndManual;
	}

	public void setDateCalcEndManual(LocalDateTime dateCalcEndManual) {
		this.dateCalcEndManual = dateCalcEndManual;
	}

	public LocalDateTime getDateCalcStartManual() {
		return dateCalcStartManual;
	}

	public void setDateCalcStartManual(LocalDateTime dateCalcStartManual) {
		this.dateCalcStartManual = dateCalcStartManual;
	}

	public Boolean getLongVehicle() {
		return longVehicle;
	}

	public void setLongVehicle(Boolean longVehicle) {
		this.longVehicle = longVehicle;
	}
}
