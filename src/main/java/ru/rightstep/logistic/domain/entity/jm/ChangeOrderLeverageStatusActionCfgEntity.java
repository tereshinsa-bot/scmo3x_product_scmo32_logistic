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

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusTransitionEntity;

import jakarta.persistence.*;

@Entity
@Table(name="jm_change_orderleverage_status_action")
public class ChangeOrderLeverageStatusActionCfgEntity extends ActionAbstractEntity {

	/** Переход статуса */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "status_transition_id")
	private StatusTransitionEntity statusTransition;

	/** Установить дату начала согласования */
	@Column(name = "change_date_approval_start", nullable = false)
	@ColumnDefault("false")
	private Boolean changeDateApprovalStart = false;

	/** Удалить плечи заявки из ДИ при откате */
	@Column(name = "remove_doclines_on_revert", nullable = false)
	@ColumnDefault("false")
	private Boolean removeDocLinesOnRevert = false;


	public StatusTransitionEntity getStatusTransition() {
		return statusTransition;
	}

	public void setStatusTransition(StatusTransitionEntity statusTransition) {
		this.statusTransition = statusTransition;
	}

	public Boolean getChangeDateApprovalStart() {
		return changeDateApprovalStart;
	}

	public void setChangeDateApprovalStart(Boolean changeDateApprovalStart) {
		this.changeDateApprovalStart = changeDateApprovalStart;
	}

	public Boolean getRemoveDocLinesOnRevert() {
		return removeDocLinesOnRevert;
	}

	public void setRemoveDocLinesOnRevert(Boolean removeDocLinesOnRevert) {
		this.removeDocLinesOnRevert = removeDocLinesOnRevert;
	}

}
