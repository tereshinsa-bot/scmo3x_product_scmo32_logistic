package ru.rightstep.logistic.init;

import ru.rightstep.scmo.init.AbstractInitScmoClass;

/** Инициализация данных модуля Логистика */
public class InitLogisticData extends AbstractInitScmoClass {

	@Override
	public int getRank() {
		return 3;
	}

	@Override
	protected void init(String appName) throws Exception {
		log.info("InitLogisticData");
	}

}
