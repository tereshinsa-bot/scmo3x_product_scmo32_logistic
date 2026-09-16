package ru.rightstep.logistic.extensions;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.ppm.PaymentScheduleLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.domain.entity.ppm.PaymentStatement2PaymentScheduleEntity;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule2PaymentStatement;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormSmartPack;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

/** График платежей по платежному заявлению (расширение для модуля "Логистика") */
@StormSmartPack(depthPackShift = 1, shortPackRef = true)
public class PaymentSchedule2PaymentStatementLogistic extends AbstractStormExtension<PaymentSchedule2PaymentStatement> {

	@StormColumn(orderNum = 55, useOnEdit = false, isPersisted = false)
	@StormLang(ru = "ГП №", en = "Leverage document")
	@StormEntityRef(lazyLinkTo = LeverageDocument.class, forceShortPack = true)
	public Long document_id;





	@Override
	public void afterFillModelList(EntityManager em, List<? extends EntityBase> entities, List<?> models, Contexts context) {
		super.afterFillModelList(em, entities, models, context);

		if (models == null || models.isEmpty()) {
			return;
		}

		List<Long> ids = entities.stream().map(e -> e.getId()).collect(Collectors.toList());
		if (ids.isEmpty()) {
			return;
		}

		int limit = 10000;

		JPAHelper.splitInSelect(
				PaymentStatement2PaymentScheduleEntity.class,
				"select"
						+ " e"
				+ " from PaymentStatement2PaymentScheduleEntity e"
				+ " left join fetch e.paymentschedule"
				+ " where e.id in (:ids)",
				"ids", ids, limit, null, null, em
				);
		List<Long> listPScIds = entities.stream().map(e -> ((PaymentStatement2PaymentScheduleEntity) e).getPaymentschedule().getId()).collect(Collectors.toList());

		Map<Long, Long> mapDocument = JPAHelper.splitInSelect(
				PaymentScheduleLogisticEntity.class,
				"select"
						+ " e"
				+ " from PaymentScheduleLogisticEntity e"
				+ " left join fetch e.document"
				+ " where e.paymentschedule.id in (:ids)",
				"ids", listPScIds, limit, null, null, em
				)
				.parallelStream()
				.collect(Collectors.toMap(
						(e) -> e.getPaymentschedule().getId(),
						(e) -> e.getDocument().getId()
						))
				;
		for (Object m : models) {
			if (m instanceof PaymentSchedule2PaymentStatement) {
				PaymentSchedule2PaymentStatement mPSc2PSt = (PaymentSchedule2PaymentStatement) m;
				if (mapDocument.containsKey(mPSc2PSt.paymentschedule_id)) {
					mPSc2PSt.externalCols.put("document_id",mapDocument.get(mPSc2PSt.paymentschedule_id));
				}
			}
		}
	}

}
