package ru.rightstep.logistic.domain.entity.lgstcs;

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

import ru.rightstep.core.annotations.ReferenceSearchIgnored;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderConf;
import ru.rightstep.scmo.domain.entity.amm.AbstractMonitoringConfEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Set;

/** Логистическая заявка. Конфигурация */
@Entity
@Table(name = "lgstcs_logisticsorder_conf",
	uniqueConstraints=@UniqueConstraint(name="bk_lgstcs_logisticsorder_conf_user_id_name_idx", columnNames={"user_id", "name"})
)
public class LogisticsOrderConfEntity extends AbstractMonitoringConfEntity {

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ContractorEntity contractor; // Заказчик

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ContractorEntity shipper; // Грузоотправитель

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ContractorEntity receiver; // Грузополучатель

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ContractorEntity supplier; // Поставщик

	@ManyToMany
	@ReferenceSearchIgnored
	@JoinTable(
		joinColumns=@JoinColumn(name="conf_id"),
		foreignKey=@ForeignKey(foreignKeyDefinition="foreign key (conf_id) references lgstcs_logisticsorder_conf (id) on delete cascade"),
		inverseJoinColumns=@JoinColumn(name="status_id"),
		inverseForeignKey=@ForeignKey(foreignKeyDefinition="foreign key (status_id) references mdm_status (id) on delete cascade")
	)
	private Set<StatusEntity> statusList; // Статус (множественный выбор)

	@ManyToMany
	@ReferenceSearchIgnored
	@JoinTable(
		joinColumns=@JoinColumn(name="conf_id"),
		foreignKey=@ForeignKey(foreignKeyDefinition="foreign key (conf_id) references lgstcs_logisticsorder_conf (id) on delete cascade"),
		inverseJoinColumns=@JoinColumn(name="logisticsorder_type_id"),
		inverseForeignKey=@ForeignKey(foreignKeyDefinition="foreign key (logisticsorder_type_id) references lgstcs_order_type (id) on delete cascade")
	)
	private Set<LogisticsOrderTypeEntity> logisticsOrderTypeList; // Вид заявки (множественный выбор)

	@Column(name = "period_from")
	private LocalDateTime periodFrom; // Период с

	@Column(name = "period_to")
	private LocalDateTime periodTo; // Период по

	@ManyToMany
	@ReferenceSearchIgnored
	@JoinTable(
		joinColumns=@JoinColumn(name="conf_id"),
		foreignKey=@ForeignKey(foreignKeyDefinition="foreign key (conf_id) references lgstcs_logisticsorder_conf (id) on delete cascade"),
		inverseJoinColumns=@JoinColumn(name="project_id"),
		inverseForeignKey=@ForeignKey(foreignKeyDefinition="foreign key (project_id) references mdm_classifier (id) on delete cascade")
	)
	private Set<ClassifierEntity> projectClassificationList; // Проект (множественный выбор)

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private EmployeeEntity employee; // Ответственный

	@Enumerated(EnumType.STRING)
	@Column(name = "view_mode")
	private LogisticsOrderConf.VIEW_MODE viewMode; // Режим отбора заявок


	public ContractorEntity getContractor() {
		return contractor;
	}

	public void setContractor(ContractorEntity contractor) {
		this.contractor = contractor;
	}

	public ContractorEntity getShipper() {
		return shipper;
	}

	public void setShipper(ContractorEntity shipper) {
		this.shipper = shipper;
	}

	public ContractorEntity getReceiver() {
		return receiver;
	}

	public void setReceiver(ContractorEntity receiver) {
		this.receiver = receiver;
	}

	public ContractorEntity getSupplier() {
		return supplier;
	}

	public void setSupplier(ContractorEntity supplier) {
		this.supplier = supplier;
	}

	public Set<StatusEntity> getStatusList() {
		return statusList;
	}

	public void setStatusList(Set<StatusEntity> statusList) {
		this.statusList = statusList;
	}

	public Set<LogisticsOrderTypeEntity> getLogisticsOrderTypeList() {
		return logisticsOrderTypeList;
	}

	public void setLogisticsOrderTypeList(Set<LogisticsOrderTypeEntity> logisticsOrderTypeList) {
		this.logisticsOrderTypeList = logisticsOrderTypeList;
	}

	public LocalDateTime getPeriodFrom() {
		return periodFrom;
	}

	public void setPeriodFrom(LocalDateTime periodFrom) {
		this.periodFrom = periodFrom;
	}

	public LocalDateTime getPeriodTo() {
		return periodTo;
	}

	public void setPeriodTo(LocalDateTime periodTo) {
		this.periodTo = periodTo;
	}

	public Set<ClassifierEntity> getProjectClassificationList() {
		return projectClassificationList;
	}

	public void setProjectClassificationList(Set<ClassifierEntity> projectClassificationList) {
		this.projectClassificationList = projectClassificationList;
	}

	public EmployeeEntity getEmployee() {
		return employee;
	}

	public void setEmployee(EmployeeEntity employee) {
		this.employee = employee;
	}

	public LogisticsOrderConf.VIEW_MODE getViewMode() {
		return viewMode;
	}

	public void setViewMode(LogisticsOrderConf.VIEW_MODE viewMode) {
		this.viewMode = viewMode;
	}

}
