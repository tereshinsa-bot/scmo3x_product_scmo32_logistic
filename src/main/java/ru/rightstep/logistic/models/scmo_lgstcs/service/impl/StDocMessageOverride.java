package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class StDocMessageOverride extends LeverageDocumentMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return StoringDocument.class.equals(c);
	}

}
