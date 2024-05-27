package ru.rightstep.logistic.models.scmo_lgstcs.model;

import java.util.List;
import java.util.function.Function;

import ru.rightstep.scmo.storm.base.StormEntity;

/** Модель для работы с группами адресатов рассылок */
public class ObjectUserGroup {
	
	private String code;
	private Function<StormEntity, List<Long>> usersFunction;





	public ObjectUserGroup(String code, Function<StormEntity, List<Long>> func) {
		setCode(code);
		setUsersFunction(func);
	}

	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
	public Function<StormEntity, List<Long>> getUsersFunction() {
		return usersFunction;
	}
	public void setUsersFunction(Function<StormEntity, List<Long>> getUsersFunction) {
		this.usersFunction = getUsersFunction;
	}

}
