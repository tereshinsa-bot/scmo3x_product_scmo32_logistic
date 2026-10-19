package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.BundleModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

/** Модель "Пакет" для использования в интеграционном модуле*/
@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class BundleRoot extends AbstractRootModel<BundleModel> {

	public static final String NAME = "Bundle";

	@XmlElement(name="bundle")
	private List<BundleModel> data;

	@Override
	public List<BundleModel> getData() {
		return this.data;
	}
	@Override
	public void setData(List<BundleModel> data) {
		this.data = data;
	}

}
