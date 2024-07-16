package ru.rightstep.logistic.extensions;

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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.mlm.WarehouseLogisticEntity;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mlm.WarehouseEntity;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorAddress;
import ru.rightstep.scmo.models.scmo_mlm.Warehouse;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class WarehouseLogistic extends AbstractStormExtension<WarehouseLog> {

	@StormColumn(orderNum = 250, showOnTable = false, useOnEdit = false)
	@StormLang(ru = "Контрагент", en = "Contractor")
	@StormEntityRef(lazyLinkTo = Contractor.class)
	@StormJPA(value = "warehouse_mlmNode_view_site_contractor_id", queryField = "mlmNode_view_site_contractor_id") //Система считает, что указанный в @StormJPA.queryField атрибут относится к основной сущности, а не расширению.
	public Long contractor_id;

	@StormColumn(orderNum = 260)
	@StormLang(ru = "Адрес", en = "Address")
	@StormEntityRef(lazyLinkTo = ContractorAddress.class,
		backFilterJS = "bf()" +
			".eqUnq('!contractor_id', (O.contractor_id || 0))" +
			".eqUnq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "')" +
			".eqUnq('!active', true)" +
			".endBf")
//	@StormJPA("contractorAddress_id") //Использование @StormJPA ломает фильтрацию. Система считает, что указанный в @StormJPA атрибут относится к основной сущности, а не расширению.
	public Long contractorAddress_id;

	@StormColumn(useOnTable = false, isPersisted = false)
	@StormJPA(value = "warehouse_mlmNode_view_site_id", queryField = "mlmNode_view_site_id") //Система считает, что указанный в @StormJPA.queryField атрибут относится к основной сущности, а не расширению.
	public Long site_id;


	@Override
	public Class<? extends EntityBase> getJPAEntityClass() {
		return WarehouseLogisticEntity.class;
	}

	@Override
	public String getMappedByField() {
		return "warehouse";
	}

	@Override
	public void afterFillModelList(EntityManager em, List<? extends EntityBase> entities, List<?> models, StormWidgetParamsMeta.Contexts context) {
		if (models == null || models.isEmpty()) return;

		List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
		if (ids.isEmpty()) return;

		// Если не создана запись расширения WarehouseLogisticEntity, то аннотация @StormJPA для вычисляемых полей не работает. Поэтому заполняем их здесь.
		Map<Long, Long> contractorMap = em
			.createQuery(
				"select n.id, c.id" +
					" from StockNodeEntity n" +
					" join n.mlmNode m" +
					" join m.view v" +
					" join v.site s" +
					" join s.contractor c" +
					" where n.id in (:pIds)"
				, Object[].class)
			.setParameter("pIds", ids)
			.getResultStream()
			.collect(Collectors.toMap((o) -> (Long) o[0], (o) -> (Long) o[1]));

		Map<Long, Long> siteMap = entities.stream()
			.map(e -> (WarehouseEntity) e)
			.filter(wh -> wh.getMlmNode() != null && wh.getMlmNode().getSite() != null)
			.collect(Collectors.toMap(EntityBase::getId, wh -> wh.getMlmNode().getSite().getId(), (f, s) -> f));

		for (Object m : models) {
			Warehouse model = (Warehouse) m;
			if (contractorMap.containsKey(model.getId())) {
				model.externalCols.put("contractor_id", contractorMap.get(model.getId()));
			}
			if (siteMap.containsKey(model.getId())) {
				model.externalCols.put("site_id", siteMap.get(model.getId()));
			}
		}
	}
}
