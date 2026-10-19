package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.core.utils.LocalDateTimeAdapter;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.ServiceTypeRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.root.ContractorAddressRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.ContractorRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.StatusRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.TransportationTypeRoot;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.domain.entity.mdm.TransportationTypeEntity;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = JobComponentEntity.class)
@ModelDescription(stormClass = JobLeverage.class)
public class JobLeverageModel extends AbstractExchangeModel {

	@XmlAttribute()
	private Integer index; //№ п/п

	@XmlAttribute()
	private String waybill; //№ ТН

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "shipperAddress_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipperAddress_id")
	private RefModel shipperAddress; //Адрес грузоотправителя
	@JsonIgnore
	@XmlTransient
	private Long shipperAddress_id; //Адрес грузоотправителя

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "receiverAddress_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverAddress_id")
	private RefModel receiverAddress; //Адрес грузополучателя
	@JsonIgnore
	@XmlTransient
	private Long receiverAddress_id; //Адрес грузополучателя

	@KeyMapping(entity = TransportationTypeEntity.class, internal = "transportationType_id", refObject = TransportationTypeRoot.NAME)
	@ModelFieldDescription(stormColumn = "transportationType_id")
	private RefModel transportationType; //Вид транспорта
	@JsonIgnore
	@XmlTransient
	private Long transportationType_id; //Вид транспорта

	@KeyMapping(entity = ContractorEntity.class, internal = "shipper_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_id")
	private RefModel shipper; //Грузоотправитель
	@JsonIgnore
	@XmlTransient
	private Long shipper_id; //Грузоотправитель

	@KeyMapping(entity = ContractorEntity.class, internal = "receiver_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_id")
	private RefModel receiver; //Грузополучатель
	@JsonIgnore
	@XmlTransient
	private Long receiver_id; //Грузополучатель

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_start; //Дата начала

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_due; //Дата завершения

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_calc_start; //РД начала

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_calc_end; //РД завершения

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_actual_start; //ФД начала

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_actual_end; //ФД завершения

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime date_approval_start; //Дата начала согласования

	@XmlAttribute()
	private BigDecimal production_time_edit; //Срок исполнения, дней

	@KeyMapping(entity = StatusEntity.class, internal = "status_id", refObject = StatusRoot.NAME)
	@ModelFieldDescription(stormColumn = "status_id")
	private RefModel status; //Статус заявки
	@JsonIgnore
	@XmlTransient
	private Long status_id; //Статус заявки

	@XmlAttribute()
	private BigDecimal totalServicesAmount; //Стоимость услуг с НДС в валюте

	@XmlAttribute()
	private BigDecimal totalServicesAmountBasicCurrency; //Сумма услуг в рублях с НДС в рублях

	@KeyMapping(entity = ServiceTypeEntity.class, internal = "serviceType_id", refObject = ServiceTypeRoot.NAME)
	@ModelFieldDescription(stormColumn = "serviceType_id")
	private RefModel serviceType; //Тип услуги
	@JsonIgnore
	@XmlTransient
	private Long serviceType_id; //Тип услуги

	@XmlAttribute(name = "logisticsOrder")
	@JsonProperty("logisticsOrder")
	@KeyMapping(entity = LogisticsOrderEntity.class, internal = "primarydemand_id", refObject = LogisticsOrderRoot.NAME)
	@ModelFieldDescription(stormColumn = "logisticsorder_id")
	private RefModel primarydemand; //Логистическая заявка
	@JsonIgnore
	@XmlTransient
	private Long primarydemand_id; //Логистическая заявка

	public Integer getIndex() {
		return index;
	}

	public void setIndex(Integer index) {
		this.index = index;
	}

	public String getWaybill() {
		return waybill;
	}

	public void setWaybill(String waybill) {
		this.waybill = waybill;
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

	public LocalDateTime getDate_start() {
		return date_start;
	}

	public void setDate_start(LocalDateTime date_start) {
		this.date_start = date_start;
	}

	public LocalDateTime getDate_due() {
		return date_due;
	}

	public void setDate_due(LocalDateTime date_due) {
		this.date_due = date_due;
	}

	public LocalDateTime getDate_calc_start() {
		return date_calc_start;
	}

	public void setDate_calc_start(LocalDateTime date_calc_start) {
		this.date_calc_start = date_calc_start;
	}

	public LocalDateTime getDate_calc_end() {
		return date_calc_end;
	}

	public void setDate_calc_end(LocalDateTime date_calc_end) {
		this.date_calc_end = date_calc_end;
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

	public LocalDateTime getDate_approval_start() {
		return date_approval_start;
	}

	public void setDate_approval_start(LocalDateTime date_approval_start) {
		this.date_approval_start = date_approval_start;
	}

	public BigDecimal getProduction_time_edit() {
		return production_time_edit;
	}

	public void setProduction_time_edit(BigDecimal production_time_edit) {
		this.production_time_edit = production_time_edit;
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

	public BigDecimal getTotalServicesAmount() {
		return totalServicesAmount;
	}

	public void setTotalServicesAmount(BigDecimal totalServicesAmount) {
		this.totalServicesAmount = totalServicesAmount;
	}

	public BigDecimal getTotalServicesAmountBasicCurrency() {
		return totalServicesAmountBasicCurrency;
	}

	public void setTotalServicesAmountBasicCurrency(BigDecimal totalServicesAmountBasicCurrency) {
		this.totalServicesAmountBasicCurrency = totalServicesAmountBasicCurrency;
	}

	public RefModel getServiceType() {
		return serviceType;
	}

	public void setServiceType(RefModel serviceType) {
		this.serviceType = serviceType;
	}

	public Long getServiceType_id() {
		return serviceType_id;
	}

	public void setServiceType_id(Long serviceType_id) {
		this.serviceType_id = serviceType_id;
	}

	public RefModel getPrimarydemand() {
		return primarydemand;
	}

	public void setPrimarydemand(RefModel primarydemand) {
		this.primarydemand = primarydemand;
	}

	public Long getPrimarydemand_id() {
		return primarydemand_id;
	}

	public void setPrimarydemand_id(Long primarydemand_id) {
		this.primarydemand_id = primarydemand_id;
	}
}
