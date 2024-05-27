package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class TDocMessageOverride extends LeverageDocumentMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return TransportationDocument.class.equals(c);
	}

}
