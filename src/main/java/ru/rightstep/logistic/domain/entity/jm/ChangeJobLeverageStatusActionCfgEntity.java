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

import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusTransitionEntity;

import jakarta.persistence.*;

import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name="jm_change_jobleverage_status_action")
public class ChangeJobLeverageStatusActionCfgEntity extends ActionAbstractEntity {

	/** Переход статуса */
	@ManyToOne(fetch=FetchType.LAZY)
	@JoinColumn(name = "status_transition_id")
	private StatusTransitionEntity statusTransition;

	/** Закрывать логистическую заявку */
	@Column(name="complete_logisticsorder")
	@ColumnDefault("false")
	private Boolean completeLogisticsorder = false;





	/** Переход статуса */
	public StatusTransitionEntity getStatusTransition() {
		return statusTransition;
	}
	/** Переход статуса */
	public void setStatusTransition(StatusTransitionEntity statusTransition) {
		this.statusTransition = statusTransition;
	}

	/** Закрывать логистическую заявку */
	public Boolean getCompleteLogisticsorder() {
		return completeLogisticsorder;
	}
	/** Закрывать логистическую заявку */
	public void setCompleteLogisticsorder(Boolean completeLogisticsorder) {
		this.completeLogisticsorder = completeLogisticsorder;
	}

}
