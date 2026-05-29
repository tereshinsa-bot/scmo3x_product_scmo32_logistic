package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.DeliveryObjectiveModel;
import ru.rightstep.logistic.components.api.exchange.models.root.DeliveryObjectiveRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.DeliveryObjectiveEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.DeliveryObjective;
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
@Service(DeliveryObjectiveRoot.NAME)
public class DeliveryObjectiveExchangeService extends AbstractObjectExchangeService<DeliveryObjectiveRoot, DeliveryObjectiveModel> {

	@Override
	protected Long createElement(DeliveryObjectiveModel element, int index, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		checkElement(element, locale);

		DeliveryObjective m = new DeliveryObjective();
		m.str_code = element.getCode();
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
	protected void updateElement(DeliveryObjectiveModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		DeliveryObjective m = StormEntity.findByID(DeliveryObjective.class, id);
		if (m != null) {
			User usr = StormEntity.findByIDRO(User.class, userId);
			List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
			Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));
			Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

			setValIfAvail(mefMap.get("str_code"), m, element, pdMap.get("code"));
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

	private void checkElement(DeliveryObjectiveModel element, Locale locale) throws Exception {
		if(StringUtils.isBlank(element.getCode())) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"code"}, locale));
		}

		if(StringUtils.isBlank(element.getName())) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return DeliveryObjectiveEntity.class;
	}

	@Override
	public Class<DeliveryObjectiveRoot> getRootModelClass() {
		return DeliveryObjectiveRoot.class;
	}

	@Override
	public Class<DeliveryObjectiveModel> getDataClass() {
		return DeliveryObjectiveModel.class;
	}

}
