package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.InsuranceModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Типы потребности" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class DeliveryObjectiveRoot extends AbstractRootModel<InsuranceModel> {

	public static final String NAME = "DeliveryObjective";

	@XmlElement(name="deliveryObjective")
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
