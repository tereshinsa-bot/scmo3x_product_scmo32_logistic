package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Table;

import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;

/** Конфигурация действия "Добавить в Журнал платежей" */
@Entity
@Table(name="lgstcs_create_payment_schedule_action_config")
public class CreatePaymentScheduleActionConfigEntity extends ActionAbstractEntity {

	/** Тип платежа */
	@Enumerated(EnumType.STRING)
	@Column(name="payment_type")
	private PaymentSchedule.PAYMENT_TYPE paymentType;





	/** Тип платежа */
	public PaymentSchedule.PAYMENT_TYPE getPaymentType() {
		return paymentType;
	}
	/** Тип платежа */
	public void setPaymentType(PaymentSchedule.PAYMENT_TYPE paymentType) {
		this.paymentType = paymentType;
	}

}
