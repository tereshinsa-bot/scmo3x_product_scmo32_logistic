package ru.rightstep.logistic.domain.entity.ppm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ShippingReasonEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.domain.entity.ppm.PaymentStatementEntity;

/** Платежное заявление (расширение модуля "Логистика") */
@Entity
@Table(
		name="ppm_paymentstatement_logistic",
		uniqueConstraints = @UniqueConstraint(columnNames = {"paymentstatement_id"})
		)
public class PaymentStatementLogisticEntity extends EntityBase {

	/** Референс на основную строку платежного заявления (от кого идет расширение) */
	@OneToOne(fetch = FetchType.LAZY)
	private PaymentStatementEntity paymentstatement;

	/** Тип услуги (он же "Тип документа исполнения") */
	@Column(name = "document_type")
	@Enumerated(EnumType.STRING)
	private LeverageDocument.DOCUMENT_TYPE documentType;

	/** Назначение груза */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "shipping_reason_id")
	private ShippingReasonEntity shippingReason;

	/** Собственник имущества */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "goods_owner_id")
	private GoodsOwnerEntity goodsOwner;





	/** Референс на основную строку платежного заявления (от кого идет расширение) */
	public PaymentStatementEntity getPaymentstatement() {
		return paymentstatement;
	}
	/** Референс на основную строку платежного заявления (от кого идет расширение) */
	public void setPaymentstatement(PaymentStatementEntity paymentstatement) {
		this.paymentstatement = paymentstatement;
	}

	/** Тип услуги (он же "Тип документа исполнения") */
	public LeverageDocument.DOCUMENT_TYPE getDocumentType() {
		return documentType;
	}
	/** Тип услуги (он же "Тип документа исполнения") */
	public void setDocumentType(LeverageDocument.DOCUMENT_TYPE documentType) {
		this.documentType = documentType;
	}

	/** Назначение груза */
	public ShippingReasonEntity getShippingReason() {
		return shippingReason;
	}
	/** Назначение груза */
	public void setShippingReason(ShippingReasonEntity shippingReason) {
		this.shippingReason = shippingReason;
	}

	/** Собственник имущества */
	public GoodsOwnerEntity getGoodsOwner() {
		return goodsOwner;
	}
	/** Собственник имущества */
	public void setGoodsOwner(GoodsOwnerEntity goodsOwner) {
		this.goodsOwner = goodsOwner;
	}

}
