package ru.rightstep.logistic.domain.entity.jm;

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

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.models.scmo_jm.TransportationLogConf;
import ru.rightstep.logistic.models.scmo_jm.TransportationLogConf.*;
import ru.rightstep.scmo.domain.entity.amm.AbstractMonitoringConfEntity;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Set;

/** Журнал транспортировок. Конфигурация */
@Entity
@Table(name = "jm_transportation_log_conf",
	uniqueConstraints=@UniqueConstraint(name="bk_jm_transportation_log_conf_user_id_name_idx", columnNames={"user_id", "name"})
)
public class TransportationLogConfEntity extends AbstractMonitoringConfEntity {

	@Column(name = "period_from")
	private LocalDateTime periodFrom; //Период с

	@Column(name = "period_to")
	private LocalDateTime periodTo; //Период по

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ContractorEntity supplier; //Поставщик

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "program_classification_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ClassifierEntity programClassification; //Программа

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private EmployeeEntity employee; //Ответственный

	@Enumerated(EnumType.STRING)
	@Column(name="status_mode")
	private STATUS_MODE statusMode = STATUS_MODE.TO_LAUNCH; //Режим отображения плеч

	@Enumerated(EnumType.STRING)
	@Column(name="doc_closed_mode")
	private DOC_CLOSED_MODE docClosedMode = DOC_CLOSED_MODE.NOT_CLOSED; //Режим отображения ДИ

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "shipping_stock_node_id")
	private StockNodeEntity shippingStockNode; //Склад отгрузки

	@ManyToMany()
	@JoinTable(name = "jm_transportation_log_conf_workflow_step",
		joinColumns = @JoinColumn(name = "conf_id"),
		foreignKey = @ForeignKey(foreignKeyDefinition = "foreign key (conf_id) references jm_transportation_log_conf (id) on delete cascade"),
		inverseJoinColumns = @JoinColumn(name = "workflow_step_id"),
		inverseForeignKey = @ForeignKey(foreignKeyDefinition = "foreign key (workflow_step_id) references bpm_workflow_step (id) on delete cascade")
	)
	private Set<WorkflowStepEntity> workflowSteps; //шаг рабочего процесса

	@Column(name = "own_transport")
	@Enumerated(EnumType.STRING)
	private TransportationLogConf.OWN_TRANSPORT ownTransport = OWN_TRANSPORT.ALL; //Собственный транспорт

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "storing_stock_node_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private StockNodeEntity storingStockNode; //Склад поставки

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "logisticorder_type", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private LogisticsOrderTypeEntity logisticsorderType; //Вид заявки

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private LogisticsOrderEntity logisticsorder; //Логистическая заявка

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private LeverageDocumentEntity document; //Документ исполнения

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private BundleEntity bundle; //Пакет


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

	public ContractorEntity getSupplier() {
		return supplier;
	}

	public void setSupplier(ContractorEntity supplier) {
		this.supplier = supplier;
	}

	public ClassifierEntity getProgramClassification() {
		return programClassification;
	}

	public void setProgramClassification(ClassifierEntity programClassification) {
		this.programClassification = programClassification;
	}

	public EmployeeEntity getEmployee() {
		return employee;
	}

	public void setEmployee(EmployeeEntity employee) {
		this.employee = employee;
	}

	public STATUS_MODE getStatusMode() {
		return statusMode;
	}

	public void setStatusMode(STATUS_MODE statusMode) {
		this.statusMode = statusMode;
	}

	public DOC_CLOSED_MODE getDocClosedMode() {
		return docClosedMode;
	}

	public void setDocClosedMode(DOC_CLOSED_MODE docClosedMode) {
		this.docClosedMode = docClosedMode;
	}

	public StockNodeEntity getShippingStockNode() {
		return shippingStockNode;
	}

	public void setShippingStockNode(StockNodeEntity shippingStockNode) {
		this.shippingStockNode = shippingStockNode;
	}

	public Set<WorkflowStepEntity> getWorkflowSteps() {
		return workflowSteps;
	}

	public void setWorkflowSteps(Set<WorkflowStepEntity> workflowSteps) {
		this.workflowSteps = workflowSteps;
	}

	public OWN_TRANSPORT getOwnTransport() {
		return ownTransport;
	}

	public void setOwnTransport(OWN_TRANSPORT ownTransport) {
		this.ownTransport = ownTransport;
	}

	public StockNodeEntity getStoringStockNode() {
		return storingStockNode;
	}

	public void setStoringStockNode(StockNodeEntity storingStockNode) {
		this.storingStockNode = storingStockNode;
	}

	public LogisticsOrderTypeEntity getLogisticsorderType() {
		return logisticsorderType;
	}

	public void setLogisticsorderType(LogisticsOrderTypeEntity logisticsorderType) {
		this.logisticsorderType = logisticsorderType;
	}

	public LogisticsOrderEntity getLogisticsorder() {
		return logisticsorder;
	}

	public void setLogisticsorder(LogisticsOrderEntity logisticsorder) {
		this.logisticsorder = logisticsorder;
	}

	public LeverageDocumentEntity getDocument() {
		return document;
	}

	public void setDocument(LeverageDocumentEntity document) {
		this.document = document;
	}

	public BundleEntity getBundle() {
		return bundle;
	}

	public void setBundle(BundleEntity bundle) {
		this.bundle = bundle;
	}

}
