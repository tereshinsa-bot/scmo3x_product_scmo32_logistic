package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.core.utils.LocalDateTimeAdapter;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.ContractorModel;
import ru.rightstep.scmo.components.api.exchange.models.root.ContractorRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.EmployeeRoot;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.time.LocalDateTime;

public class ContractorLogisticModel extends ContractorModel {

	@KeyMapping(entity= ContractorEntity.class, internal="holding_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(label = "Холдинг")
	private RefModel holding; // Холдинг

	@JsonIgnore
	@XmlTransient
	private Long holding_id; // Холдинг

	@KeyMapping(entity= EmployeeEntity.class, internal="responsible_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(label = "Ответственный от Корпорации")
	private RefModel responsible; // Ответственный от Корпорации

	@JsonIgnore
	@XmlTransient
	private Long responsible_id; // Ответственный от Корпорации

	@XmlAttribute()
	@ModelFieldDescription(label = "Дата снятия с учета")
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateOff; // Дата снятия с учета

	@XmlAttribute()
	@ModelFieldDescription(label = "Идентификационный код поставщика")
	private String supplierCode; // Идентификационный код поставщика

	public RefModel getHolding() {
		return holding;
	}

	public void setHolding(RefModel holding) {
		this.holding = holding;
	}

	public Long getHolding_id() {
		return holding_id;
	}

	public void setHolding_id(Long holding_id) {
		this.holding_id = holding_id;
	}

	public RefModel getResponsible() {
		return responsible;
	}

	public void setResponsible(RefModel responsible) {
		this.responsible = responsible;
	}

	public Long getResponsible_id() {
		return responsible_id;
	}

	public void setResponsible_id(Long responsible_id) {
		this.responsible_id = responsible_id;
	}

	public LocalDateTime getDateOff() {
		return dateOff;
	}

	public void setDateOff(LocalDateTime dateOff) {
		this.dateOff = dateOff;
	}

	public String getSupplierCode() {
		return supplierCode;
	}

	public void setSupplierCode(String supplierCode) {
		this.supplierCode = supplierCode;
	}
}
