package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.TransportationDocumentModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Пакет" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class TransportationDocumentRoot extends AbstractRootModel<TransportationDocumentModel> {

	public static final String NAME = "TransportationDocument";

	@XmlElement(name="transportationDocumentModel")
	private List<TransportationDocumentModel> data;

	@Override
	public List<TransportationDocumentModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<TransportationDocumentModel> data) {
		this.data = data;
	}

}
