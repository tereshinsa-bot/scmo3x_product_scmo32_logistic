package ru.rightstep.logistic.components.api.exchange.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.ILogisticsOrderInvoiceExchangeService;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderInvoiceModel;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderInvoiceRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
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

/** Сервис загрузки "Товарные накладные/инвойсы" */
@Service(LogisticsOrderInvoiceRoot.NAME)
public class LogisticsOrderInvoiceExchangeService extends AbstractObjectExchangeService<LogisticsOrderInvoiceRoot, LogisticsOrderInvoiceModel> implements ILogisticsOrderInvoiceExchangeService {

	@Override
	public Long createElement(LogisticsOrderInvoiceModel element, int index, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		checkElement(element, locale);

		LogisticsOrderInvoice m = new LogisticsOrderInvoice();
		m.amount = element.getAmount();
		m.amount_basic_currency = element.getAmount_basic_currency();
		m.classifier_id = element.getClassifier_id();
		m.currency_id = element.getCurrency_id();
		m.date_document = element.getDate_document();
		m.document_number = element.getDocument_number();
		m.logisticsorder_id = element.getLogisticsOrder_id();
		m.number = element.getNumber();
		m.tax_id = element.getTax_id();
		m.total_amount = element.getTotal_amount();
		m.totalamount_basic_currency = element.getTotalamount_basic_currency();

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
	public void updateElement(LogisticsOrderInvoiceModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		LogisticsOrderInvoice m = StormEntity.findByID(LogisticsOrderInvoice.class, id);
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
			setValIfAvail(mefMap.get("logisticsorder_id"), m, element, pdMap.get("logisticsOrder_id"));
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

	private void checkElement(LogisticsOrderInvoiceModel element, Locale locale) throws Exception {
		if(element.getLogisticsOrder_id() == null) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"logisticsOrder"}, locale));
		}
		if(element.getNumber() == null) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"number"}, locale));
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return LogisticsOrderInvoiceEntity.class;
	}

	@Override
	public Class<LogisticsOrderInvoiceRoot> getRootModelClass() {
		return LogisticsOrderInvoiceRoot.class;
	}

	@Override
	public Class<LogisticsOrderInvoiceModel> getDataClass() {
		return LogisticsOrderInvoiceModel.class;
	}

}
