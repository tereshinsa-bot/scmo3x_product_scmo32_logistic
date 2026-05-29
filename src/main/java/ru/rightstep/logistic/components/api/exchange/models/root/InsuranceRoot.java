package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.InsuranceModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Коды имущества" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class InsuranceRoot extends AbstractRootModel<InsuranceModel> {

	public static final String NAME = "Insurance";

	@XmlElement(name="insurance")
	private List<InsuranceModel> data;

	@Override
	public List<InsuranceModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<InsuranceModel> data) {
		this.data = data;
	}

}
