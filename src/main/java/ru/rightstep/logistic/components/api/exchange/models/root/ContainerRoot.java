package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.ContainerModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Тара" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class ContainerRoot extends AbstractRootModel<ContainerModel> {

	public static final String NAME = "Container";

	@XmlElement(name="container")
	private List<ContainerModel> data;

	@Override
	public List<ContainerModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<ContainerModel> data) {
		this.data = data;
	}

}
