package ru.rightstep.logistic.components.api.exchange.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.IJobLeverageExchangeService;
import ru.rightstep.logistic.components.api.exchange.models.JobLeverageModel;
import ru.rightstep.logistic.components.api.exchange.models.root.JobLeverageRoot;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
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

/** Сервис загрузки "Товарные накладные/инвойсы" */
@Service(JobLeverageRoot.NAME)
public class JobLeverageExchangeService extends AbstractObjectExchangeService<JobLeverageRoot, JobLeverageModel> implements IJobLeverageExchangeService {

	@Override
	public Long createElement(JobLeverageModel element, int index, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		checkElement(element, locale);

		JobLeverage m = new JobLeverage();
		m.index = element.getIndex();
		m.waybill = element.getWaybill();
		m.shipperAddress_id = element.getShipperAddress_id();
		m.receiverAddress_id = element.getReceiverAddress_id();
		m.transportationType_id = element.getTransportationType_id();
		m.shipper_id = element.getShipper_id();
		m.receiver_id = element.getReceiver_id();
		m.date_start = element.getDate_start();
		m.date_due = element.getDate_due();
		m.date_calc_start = element.getDate_calc_start();
		m.date_calc_end = element.getDate_calc_end();
		m.date_actual_start = element.getDate_actual_start();
		m.date_actual_end = element.getDate_actual_end();
		m.date_approval_start = element.getDate_approval_start();
		m.production_time_edit = element.getProduction_time_edit();
		m.status_id = element.getStatus_id();
		m.totalServicesAmount = element.getTotalServicesAmount();
		m.totalServicesAmountBasicCurrency = element.getTotalServicesAmountBasicCurrency();
		m.serviceType_id = element.getServiceType_id();
		m.logisticsorder_id = element.getPrimarydemand_id();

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
	public void updateElement(JobLeverageModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		JobLeverage m = StormEntity.findByID(JobLeverage.class, id);
		if (m != null) {
			User usr = StormEntity.findByIDRO(User.class, userId);
			List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
			Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));
			Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

			setValIfAvail(mefMap.get("amount"), m, element, pdMap.get("amount"));
			setValIfAvail(mefMap.get("amount_basic_currency"), m, element, pdMap.get("amount_basic_currency"));
			setValIfAvail(mefMap.get("classifier_id"), m, element, pdMap.get("classifier_id"));
			setValIfAvail(mefMap.get("currency_id"), m, element, pdMap.get("currency_id"));
			setValIfAvail(mefMap.get("date_document"), m, element, pdMap.get("date_document"));
			setValIfAvail(mefMap.get("document_number"), m, element, pdMap.get("document_number"));
			setValIfAvail(mefMap.get("primarydemand_id"), m, element, pdMap.get("primarydemand_id"));
			setValIfAvail(mefMap.get("number"), m, element, pdMap.get("number"));
			setValIfAvail(mefMap.get("tax_id"), m, element, pdMap.get("tax_id"));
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

	private void checkElement(JobLeverageModel element, Locale locale) throws Exception {
		if(element.getPrimarydemand_id() == null) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"logisticsOrder"}, locale));
		}
		if(element.getIndex() == null) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"index"}, locale));
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return JobComponentEntity.class;
	}

	@Override
	public Class<JobLeverageRoot> getRootModelClass() {
		return JobLeverageRoot.class;
	}

	@Override
	public Class<JobLeverageModel> getDataClass() {
		return JobLeverageModel.class;
	}

}
