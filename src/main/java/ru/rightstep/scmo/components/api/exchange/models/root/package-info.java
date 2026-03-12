@XmlJavaTypeAdapters({
		@XmlJavaTypeAdapter(value = ContractorAdapter.class, type = ContractorModel.class),
})
package ru.rightstep.scmo.components.api.exchange.models.root;

import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapters;

import ru.rightstep.logistic.components.api.exchange.adapter.ContractorAdapter;
import ru.rightstep.scmo.components.api.exchange.models.ContractorModel;
