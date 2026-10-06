package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.ILogisticsOrderPackagesExchangeService;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderPackagesModel;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderPackagesRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderPackages;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.beans.PropertyDescriptor;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Сервис загрузки "Тарные места" */
@Service(LogisticsOrderPackagesRoot.NAME)
public class LogisticsOrderPackagesExchangeService extends AbstractObjectExchangeService<LogisticsOrderPackagesRoot, LogisticsOrderPackagesModel> implements ILogisticsOrderPackagesExchangeService {

	@Override
	public Long createElement(LogisticsOrderPackagesModel element, int index, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		checkElement(element, locale);

		LogisticsOrderPackages m = new LogisticsOrderPackages();
		m.logisticsorder_id = element.getLogisticsOrder_id();
		m.number = element.getNumber();
		m.str_code = element.getCode();
		m.container_id = element.getContainer_id();
		m.containerIdentifier = element.getContainerIdentifier();
		m.dim_height = element.getDim_height();
		m.dim_length = element.getDim_length();
		m.dim_width = element.getDim_width();
		m.gross_weight = element.getGross_weight();
		m.net_weight = element.getNet_weight();
		m.paid_weight = element.getPaid_weight();
		m.volume = element.getVolume();
		m.mark = element.getMark();
		m.qty = element.getQty();
		m.totalServicesAmount = element.getTotalServicesAmount();
		m.totalServicesAmountBasicCurrency = element.getTotalServicesAmountBasicCurrency();

		// UDF
		setUDFVals(element, m);

		User usr = StormEntity.findByIDRO(User.class, userId);
		StormResult res = m.save(usr, true, false, null);
		if(!res.wasSuccessful()){
			throw new ApplicationException(res.getLastMessage());
		}

		return m.id;
	}

	@Override
	public void updateElement(LogisticsOrderPackagesModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		LogisticsOrderPackages m = StormEntity.findByID(LogisticsOrderPackages.class, id);
		if (m != null) {
			User usr = StormEntity.findByIDRO(User.class, userId);
			List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
			Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));
			Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

			setValIfAvail(mefMap.get("logisticsorder_id"), m, element, pdMap.get("logisticsOrder_id"));
			setValIfAvail(mefMap.get("number"), m, element, pdMap.get("number"));
			setValIfAvail(mefMap.get("str_code"), m, element, pdMap.get("code"));
			setValIfAvail(mefMap.get("container_id"), m, element, pdMap.get("container_id"));
			setValIfAvail(mefMap.get("containerIdentifier"), m, element, pdMap.get("containerIdentifier"));
			setValIfAvail(mefMap.get("dim_height"), m, element, pdMap.get("dim_height"));
			setValIfAvail(mefMap.get("dim_length"), m, element, pdMap.get("dim_length"));
			setValIfAvail(mefMap.get("dim_width"), m, element, pdMap.get("dim_width"));
			setValIfAvail(mefMap.get("gross_weight"), m, element, pdMap.get("gross_weight"));
			setValIfAvail(mefMap.get("net_weight"), m, element, pdMap.get("net_weight"));
			setValIfAvail(mefMap.get("paid_weight"), m, element, pdMap.get("paid_weight"));
			setValIfAvail(mefMap.get("volume"), m, element, pdMap.get("volume"));
			setValIfAvail(mefMap.get("mark"), m, element, pdMap.get("mark"));
			setValIfAvail(mefMap.get("qty"), m, element, pdMap.get("qty"));
			setValIfAvail(mefMap.get("total_amount"), m, element, pdMap.get("total_amount"));
			setValIfAvail(mefMap.get("totalamount_basic_currency"), m, element, pdMap.get("totalamount_basic_currency"));

			// UDF
			setUDFValsIfAvail(mefMap, m, element, pdMap);

			m.checkRequiredFields(usr, locale);

			StormResult res = m.save(usr, true, false, null);
			if (!res.wasSuccessful()){
				throw new ApplicationException(res.getLastMessage());
			}
		}
	}

	private void checkElement(LogisticsOrderPackagesModel element, Locale locale) throws Exception {
		if(element.getLogisticsOrder_id() == null) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"logisticsOrder"}, locale));
		}
		if(element.getNumber() == null) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"number"}, locale));
		}
		if(StringUtils.isBlank(element.getCode())) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"code"}, locale));
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return LogisticsOrderPackagesEntity.class;
	}

	@Override
	public Class<LogisticsOrderPackagesRoot> getRootModelClass() {
		return LogisticsOrderPackagesRoot.class;
	}

	@Override
	public Class<LogisticsOrderPackagesModel> getDataClass() {
		return LogisticsOrderPackagesModel.class;
	}

}
