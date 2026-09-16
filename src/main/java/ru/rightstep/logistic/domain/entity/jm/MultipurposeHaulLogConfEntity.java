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
import ru.rightstep.logistic.models.scmo_jm.MultipurposeHaulLogConf.STATUS_MODE;
import ru.rightstep.scmo.domain.entity.amm.AbstractMonitoringConfEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Журнал универсальных плеч. Конфигурация */
@Entity
@Table(name = "jm_multipurpose_haul_log_conf",
	uniqueConstraints=@UniqueConstraint(name="bk_jm_multipurpose_haul_log_conf_user_id_name_idx", columnNames={"user_id", "name"})
)
public class MultipurposeHaulLogConfEntity extends AbstractMonitoringConfEntity {

	@Column(name = "period_from")
	private LocalDateTime periodFrom; //Период с

	@Column(name = "period_to")
	private LocalDateTime periodTo; //Период по

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ContractorEntity contractor; //Исполнитель

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "program_classification_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private ClassifierEntity programClassification; //Программа

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
	private EmployeeEntity foreman; //Ответственный

	@Enumerated(EnumType.STRING)
	@Column(name="status_mode")
	private STATUS_MODE statusMode = STATUS_MODE.TO_LAUNCH; //Режим отображения плеч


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

	public ContractorEntity getContractor() {
		return contractor;
	}

	public void setContractor(ContractorEntity contractor) {
		this.contractor = contractor;
	}

	public ClassifierEntity getProgramClassification() {
		return programClassification;
	}

	public void setProgramClassification(ClassifierEntity programClassification) {
		this.programClassification = programClassification;
	}

	public EmployeeEntity getForeman() {
		return foreman;
	}

	public void setForeman(EmployeeEntity foreman) {
		this.foreman = foreman;
	}

	public STATUS_MODE getStatusMode() {
		return statusMode;
	}

	public void setStatusMode(STATUS_MODE statusMode) {
		this.statusMode = statusMode;
	}

}
