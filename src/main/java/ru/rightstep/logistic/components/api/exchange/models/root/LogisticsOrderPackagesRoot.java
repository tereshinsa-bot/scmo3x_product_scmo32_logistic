package ru.rightstep.logistic.components.api.exchange.models.root;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 * 
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 * 
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderPackagesModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class LogisticsOrderPackagesRoot extends AbstractRootModel<LogisticsOrderPackagesModel> {
	public static final String NAME = "LogisticsOrderPackages";

	@XmlElement(name="order")
	private List<LogisticsOrderPackagesModel> data;

	public List<LogisticsOrderPackagesModel> getData() {
		return data;
	}

	public void setData(List<LogisticsOrderPackagesModel> data) {
		this.data = data;
	}

}
