package ru.rightstep.logistic.components.api.exchange.models.root;

import java.util.List;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.PropertyCodesModel;

/** Модель "Коды имущества" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class PropertyCodesRoot extends AbstractRootModel<PropertyCodesModel> {

	public static final String NAME = "PropertyCodes";

	@XmlElement(name="codes")
	private List<PropertyCodesModel> data;





	@Override
	public List<PropertyCodesModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<PropertyCodesModel> data) {
		this.data = data;
	}

}
