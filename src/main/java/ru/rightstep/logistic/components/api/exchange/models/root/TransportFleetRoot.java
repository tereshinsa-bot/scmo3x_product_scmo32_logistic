package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.TransportFleetModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Транспорт" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class TransportFleetRoot extends AbstractRootModel<TransportFleetModel> {

	public static final String NAME = "TransportFleet";

	@XmlElement(name="transportFleet")
	private List<TransportFleetModel> data;

	@Override
	public List<TransportFleetModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<TransportFleetModel> data) {
		this.data = data;
	}

}
