package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.ContractorModel;
import ru.rightstep.scmo.components.api.exchange.models.root.ContractorRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.EmployeeRoot;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlTransient;
import java.time.LocalDateTime;

public class ContractorLogisticModel extends ContractorModel {

	@KeyMapping(entity= ContractorEntity.class, internal="holding_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "holding_id")
	private RefModel holding; // Холдинг

	@JsonIgnore
	@XmlTransient
	private Long holding_id; // Холдинг

	@KeyMapping(entity= EmployeeEntity.class, internal="responsible_id", refObject = EmployeeRoot.NAME)
	@ModelFieldDescription(stormColumn = "responsible_id")
	private RefModel responsible; // Ответственный от Корпорации

	@JsonIgnore
	@XmlTransient
	private Long responsible_id; // Ответственный от Корпорации

	@XmlAttribute()
	private LocalDateTime date_off; // Дата снятия с учета

	@XmlAttribute()
	private String supplier_code; // Идентификационный код поставщика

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

	public LocalDateTime getDate_off() {
		return date_off;
	}

	public void setDate_off(LocalDateTime date_off) {
		this.date_off = date_off;
	}

	public String getSupplier_code() {
		return supplier_code;
	}

	public void setSupplier_code(String supplier_code) {
		this.supplier_code = supplier_code;
	}
}
