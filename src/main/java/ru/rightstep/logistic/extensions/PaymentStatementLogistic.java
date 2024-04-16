package ru.rightstep.logistic.extensions;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.ppm.PaymentStatementLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.GoodsOwner;
import ru.rightstep.logistic.models.scmo_lgstcs.ShippingReason;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.models.scmo_ppm.PaymentStatement;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;

/** Платежное заявление (расширение модуля "Логистика") */
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class PaymentStatementLogistic extends AbstractStormExtension<PaymentStatement> {

	/** Тип услуги (он же "Тип документа исполнения") */
	@StormColumn(orderNum = 35, useOnEdit = false, showOnTable = false)
	@StormLang(ru = "Тип услуги", en = "Document type")
	@StormFixedSelect(enumClass = LeverageDocument.DOCUMENT_TYPE.class)
	@StormValidator(screenRequired = true)
	public String documentType;

	@StormColumn(orderNum = 335)
	@StormLang(ru = "Назначение груза", en = "Destination of the shipment")
	@StormEntityRef(lazyLinkTo = ShippingReason.class)
	public Long shippingReason_id;

	@StormColumn(orderNum = 345, useOnTable = false)
	@StormLang(ru = "Собственник имущества", en = "Goods owner")
	@StormEntityRef(lazyLinkTo = GoodsOwner.class)
	public Long goodsOwner_id;





	/** {@inheritDoc} */
	@Override
	public Class<? extends EntityBase> getJPAEntityClass() {
		return PaymentStatementLogisticEntity.class;
	}

	/** {@inheritDoc} */
	@Override
	public String getMappedByField() {
		return "paymentstatement";
	}

}
