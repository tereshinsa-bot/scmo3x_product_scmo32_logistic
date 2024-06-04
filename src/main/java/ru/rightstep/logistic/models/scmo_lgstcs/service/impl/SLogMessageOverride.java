package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;

import ru.rightstep.logistic.models.scmo_jm.StoringLog;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class SLogMessageOverride extends LeverageLogMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return StoringLog.class.equals(c);
	}

}
