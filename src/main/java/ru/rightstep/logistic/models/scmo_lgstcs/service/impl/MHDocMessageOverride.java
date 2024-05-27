package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class MHDocMessageOverride extends LeverageDocumentMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return MultipurposeHaulDocument.class.equals(c);
	}

}
