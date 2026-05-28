package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.InsuranceModel;
import ru.rightstep.logistic.components.api.exchange.models.root.InsuranceRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.InsuranceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Insurance;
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

/** Сервис загрузки "Коды имущества" */
@Service(InsuranceRoot.NAME)
public class InsuranceExchangeService extends AbstractObjectExchangeService<InsuranceRoot, InsuranceModel> {

	@Override
	protected Long createElement(InsuranceModel element, int index, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		checkElement(element, locale);

		Insurance m = new Insurance();
		m.name = element.getName();
		m.description = element.getDescription();
		m.default_value = element.getDefaultValue();
		if (element.getObsoleted() != null) {
			m.obsoleted = element.getObsoleted();
		}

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
	protected void updateElement(InsuranceModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		Insurance m = StormEntity.findByID(Insurance.class, id);
		if (m != null) {
			User usr = StormEntity.findByIDRO(User.class, userId);
			List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
			Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));
			Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

			setValIfAvail(mefMap.get("name"), m, element, pdMap.get("name"));
			setValIfAvail(mefMap.get("description"), m, element, pdMap.get("description"));
			setValIfAvail(mefMap.get("default_value"), m, element, pdMap.get("defaultValue"));
			setValIfAvail(mefMap.get("obsoleted"), m, element, pdMap.get("obsoleted"));

			// UDF
			setUDFValsIfAvail(mefMap, m, element, pdMap);

			m.checkRequiredFields(usr, locale);

			StormResult res = m.save(usr, true, false, null);
			if (!res.wasSuccessful()){
				throw new ApplicationException(res.getLastMessage());
			}
		}
	}

	private void checkElement(InsuranceModel element, Locale locale) throws Exception {
		if(StringUtils.isBlank(element.getName())) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return InsuranceEntity.class;
	}

	@Override
	public Class<InsuranceRoot> getRootModelClass() {
		return InsuranceRoot.class;
	}

	@Override
	public Class<InsuranceModel> getDataClass() {
		return InsuranceModel.class;
	}

}
