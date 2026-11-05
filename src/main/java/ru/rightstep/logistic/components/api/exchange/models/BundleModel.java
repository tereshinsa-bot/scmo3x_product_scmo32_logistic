package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.core.utils.LocalDateTimeAdapter;
import ru.rightstep.logistic.components.api.exchange.models.root.TransportFleetRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportFleetEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.ContractorContactPhoneModel;
import ru.rightstep.scmo.components.api.exchange.models.root.*;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;

import jakarta.xml.bind.annotation.*;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.time.LocalDateTime;
import java.util.List;

/** Модель "Пакет" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= BundleEntity.class)
@ModelDescription(stormClass = Bundle.class)
public class BundleModel extends AbstractExchangeModel {

	@XmlAttribute()
	@ModelFieldDescription(stormColumn = "str_code")
	private String code;

	@KeyMapping(entity = ContractorEntity.class, internal = "contractor_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractor_id")
	private RefModel contractor; //Контрагент
	@JsonIgnore
	@XmlTransient
	private Long contractor_id; //Контрагент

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

	@KeyMapping(entity = ContractorContactEntity.class, internal = "contractorContact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractorContact_id")
	private RefModel contractorContact; //Контакт ТЭК (исполнителя)
	@JsonIgnore
	@XmlTransient
	private Long contractorContact_id; //Контакт ТЭК (исполнителя)

	@KeyMapping(entity = PowerOfAttorneyEntity.class, internal = "contractormandate_id", refObject = PowerOfAttorneyRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractormandate_id")
	private RefModel contractormandate; //Доверенность ТЭК (исполнителя)
	@JsonIgnore
	@XmlTransient
	private Long contractormandate_id; //Доверенность ТЭК (исполнителя)

	@XmlAttribute()
	private Boolean contractorNotification; //Уведомление ТЭК

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime contractorNotificationDate; //Дата Поручения экспедитору

	@XmlAttribute()
	private String contractorOrderNumber; //Поручение экспедитору

	@KeyMapping(entity = ContractorContactEntity.class, internal = "contractorsignatory_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractorsignatory_id")
	private RefModel contractorsignatory; //Подписант ТЭК (исполнителя)
	@JsonIgnore
	@XmlTransient
	private Long contractorsignatory_id; //Подписант ТЭК (исполнителя)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateActualEnd; //Дата доставки (факт)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateActualStart; //Дата отгрузки (факт)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateDue; //Дата доставки (план)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateStart; //Дата отгрузки (план)

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateWaybill; //Дата ТН

	@KeyMapping(entity = ContractorContactEntity.class, internal = "driverContact_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "driverContact_id")
	private RefModel driverContact; //ФИО водителя
	@JsonIgnore
	@XmlTransient
	private Long driverContact_id; //ФИО водителя

	@KeyMapping(entity = EmployeeEntity.class, internal = "foreman_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "foreman_id")
	private RefModel foreman; //Ответственный исполнитель
	@JsonIgnore
	@XmlTransient
	private Long foreman_id; //Ответственный исполнитель

	@KeyMapping(entity = PowerOfAttorneyEntity.class, internal = "foremanmandate_id", refObject = PowerOfAttorneyRoot.NAME)
	@ModelFieldDescription(stormColumn = "foremanmandate_id")
	private RefModel foremanmandate; //Доверенность ответственного
	@JsonIgnore
	@XmlTransient
	private Long foremanmandate_id; //Доверенность ответственного

	@KeyMapping(entity = ContractorEntity.class, internal = "foreman_mlmNode_view_site_contractor_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "foreman_mlmNode_view_site_contractor_id")
	private RefModel foreman_mlmNode_site_contractor;
	@JsonIgnore
	@XmlTransient
	private Long foreman_mlmNode_view_site_contractor_id;

	@KeyMapping(entity = ContractorContactEntity.class, internal = "foremansignatory_id", refObject = ContractorContactRoot.NAME)
	@ModelFieldDescription(stormColumn = "foremansignatory_id")
	private RefModel foremansignatory; //Подписант ответственного
	@JsonIgnore
	@XmlTransient
	private Long foremansignatory_id; //Подписант ответственного

	@XmlAttribute()
	private Boolean ownTransport; //Собственный транспорт

	@XmlAttribute()
	private Boolean priceconfirmed; //Ставка согласована

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "receiverAddress_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverAddress_id")
	private RefModel receiverAddress; //Адрес доставки
	@JsonIgnore
	@XmlTransient
	private Long receiverAddress_id; //Адрес доставки

	@KeyMapping(entity = ContractorEntity.class, internal = "receiver_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiver_id")
	private RefModel receiver; //Грузополучатель
	@JsonIgnore
	@XmlTransient
	private Long receiver_id; //Грузополучатель

	@XmlAttribute()
	private String reportWorkDone; //Комментарии

	@KeyMapping(entity = ContractorAddressEntity.class, internal = "shipperAddress_id", refObject = ContractorAddressRoot.NAME)
	@ModelFieldDescription(stormColumn = "receiverAddress_id")
	private RefModel shipperAddress; //Адрес отгрузки
	@JsonIgnore
	@XmlTransient
	private Long shipperAddress_id; //Адрес отгрузки

	@KeyMapping(entity = ContractorEntity.class, internal = "shipper_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "shipper_id")
	private RefModel shipper; //Грузоотправитель
	@JsonIgnore
	@XmlTransient
	private Long shipper_id; //Грузоотправитель

	@KeyMapping(entity = StatusEntity.class, internal = "status_id", refObject = StatusRoot.NAME)
	@ModelFieldDescription(stormColumn = "status_id")
	private RefModel status; //Статус пакета
	@JsonIgnore
	@XmlTransient
	private Long status_id; //Статус пакета

	@KeyMapping(entity = TransportFleetEntity.class, internal = "transportfleet_id", refObject = TransportFleetRoot.NAME)
	@ModelFieldDescription(stormColumn = "transportfleet_id")
	private RefModel transportfleet; //№ а/м
	@JsonIgnore
	@XmlTransient
	private Long transportfleet_id; //№ а/м

	@XmlAttribute()
	private String waybill;

	@XmlElementWrapper
	@XmlElement(name = "contractorPhone")
	@ModelFieldDescription(stormColumn = "contractorPhones_ids")
	private List<ContractorContactPhoneModel> contractorPhones; //Телефон отв. исполнителя ТЭК

	@XmlElementWrapper
	@XmlElement(name = "driverPhone")
	@ModelFieldDescription(stormColumn = "driverPhones_ids")
	private List<ContractorContactPhoneModel> driverPhones; //Телефон водителя

	@XmlElementWrapper
	@XmlElement(name = "document")
	@ModelFieldDescription(stormColumn = "documents_ids")
	private List<TransportationDocumentModel> documents; //Документы исполнения

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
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

	public Boolean getOwnTransport() {
		return ownTransport;
	}

	public void setOwnTransport(Boolean ownTransport) {
		this.ownTransport = ownTransport;
	}

	public Boolean getPriceconfirmed() {
		return priceconfirmed;
	}

	public void setPriceconfirmed(Boolean priceconfirmed) {
		this.priceconfirmed = priceconfirmed;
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

	public String getReportWorkDone() {
		return reportWorkDone;
	}

	public void setReportWorkDone(String reportWorkDone) {
		this.reportWorkDone = reportWorkDone;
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

	public String getWaybill() {
		return waybill;
	}

	public void setWaybill(String waybill) {
		this.waybill = waybill;
	}

	public List<ContractorContactPhoneModel> getContractorPhones() {
		return contractorPhones;
	}

	public void setContractorPhones(List<ContractorContactPhoneModel> contractorPhones) {
		this.contractorPhones = contractorPhones;
	}

	public List<ContractorContactPhoneModel> getDriverPhones() {
		return driverPhones;
	}

	public void setDriverPhones(List<ContractorContactPhoneModel> driverPhones) {
		this.driverPhones = driverPhones;
	}

	public List<TransportationDocumentModel> getDocuments() {
		return documents;
	}

	public void setDocuments(List<TransportationDocumentModel> documents) {
		this.documents = documents;
	}
}
