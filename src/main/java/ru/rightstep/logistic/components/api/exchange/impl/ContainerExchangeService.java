package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.ContainerModel;
import ru.rightstep.logistic.components.api.exchange.models.root.ContainerRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.ContainerEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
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
@Service(ContainerRoot.NAME)
public class ContainerExchangeService extends AbstractObjectExchangeService<ContainerRoot, ContainerModel> {

	@Override
	protected Long createElement(ContainerModel element, int index, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		checkElement(element, locale);

		Container m = new Container();
		m.containerPlaceType = element.getContainerPlaceType();
		m.material_id = element.getMaterial_id();
		m.isDoNotStack = element.getIsDoNotStack();
		m.isDoNotTurnOver = element.getIsDoNotTurnOver();
		m.isFolding = element.getIsFolding();
		m.isReusable = element.getIsReusable();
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
	protected void updateElement(ContainerModel element, Long id, Long appId, Long userId) throws Exception {
		Locale locale = Locale.getDefault();
		Container m = StormEntity.findByID(Container.class, id);
		if (m != null) {
			User usr = StormEntity.findByIDRO(User.class, userId);
			List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
			Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));
			Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

			setValIfAvail(mefMap.get("containerPlaceType"), m, element, pdMap.get("containerPlaceType"));
			setValIfAvail(mefMap.get("material_id"), m, element, pdMap.get("material_id"));
			setValIfAvail(mefMap.get("isDoNotStack"), m, element, pdMap.get("isDoNotStack"));
			setValIfAvail(mefMap.get("isDoNotTurnOver"), m, element, pdMap.get("isDoNotTurnOver"));
			setValIfAvail(mefMap.get("isFolding"), m, element, pdMap.get("isFolding"));
			setValIfAvail(mefMap.get("isReusable"), m, element, pdMap.get("isReusable"));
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

	private void checkElement(ContainerModel element, Locale locale) throws Exception {
		if(StringUtils.isBlank(element.getContainerPlaceType())) {
			throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"containerPlaceType"}, locale));
		}

	}

	@Override
	public Class<? extends EntityBase> getEntityClass() {
		return ContainerEntity.class;
	}

	@Override
	public Class<ContainerRoot> getRootModelClass() {
		return ContainerRoot.class;
	}

	@Override
	public Class<ContainerModel> getDataClass() {
		return ContainerModel.class;
	}

}
