package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

import org.springframework.stereotype.Service;

import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.scmo.storm.base.StormEntity;

@Service
public class TLogMessageOverride extends LeverageLogMessageOverride {

	@Override
	public boolean isSuitableFor(Class<? extends StormEntity> c) {
		return TransportationLog.class.equals(c);
	}

}
