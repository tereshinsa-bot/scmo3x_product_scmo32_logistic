package ru.rightstep.logistic.domain.entity.ppm;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.scmo.domain.entity.ppm.PaymentScheduleEntity;

/** Журнал платежей (расширение модуля "Логистика") */
@Entity
@Table(
		name="ppm_paymentschedule_logistic",
		uniqueConstraints = @UniqueConstraint(columnNames = {"paymentschedule_id"})
		)
public class PaymentScheduleLogisticEntity extends EntityBase {

	/** Референс на основную строку графика платежей (от кого идет расширение) */
	@OneToOne(fetch = FetchType.LAZY)
	private PaymentScheduleEntity paymentschedule;

	/** Документ исполнения */
	@ManyToOne(fetch = FetchType.LAZY)
	private LeverageDocumentEntity document;





	/** Референс на основную строку графика платежей (от кого идет расширение) */
	public PaymentScheduleEntity getPaymentschedule() {
		return paymentschedule;
	}
	/** Референс на основную строку графика платежей (от кого идет расширение) */
	public void setPaymentschedule(PaymentScheduleEntity paymentschedule) {
		this.paymentschedule = paymentschedule;
	}

	/** Документ исполнения */
	public LeverageDocumentEntity getDocument() {
		return document;
	}
	/** Документ исполнения */
	public void setDocument(LeverageDocumentEntity document) {
		this.document = document;
	}

}
