package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.DeliveryObjectiveModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Типы потребности" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class DeliveryObjectiveRoot extends AbstractRootModel<DeliveryObjectiveModel> {

	public static final String NAME = "DeliveryObjective";

	@XmlElement(name="deliveryObjective")
	private List<DeliveryObjectiveModel> data;

	@Override
	public List<DeliveryObjectiveModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<DeliveryObjectiveModel> data) {
		this.data = data;
	}

}
