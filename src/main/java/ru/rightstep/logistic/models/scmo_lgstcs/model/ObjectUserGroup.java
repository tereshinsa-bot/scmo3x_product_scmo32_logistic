package ru.rightstep.logistic.models.scmo_lgstcs.model;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

import ru.rightstep.scmo.storm.base.StormEntity;

/** Модель для работы с группами адресатов рассылок */
public class ObjectUserGroup {
	
	private String code;
	private Function<StormEntity, List<Long>> usersFunction;
	private BiFunction<StormEntity, List<Long>, List<Long>> usersBiFunction;





	public ObjectUserGroup(String code, Function<StormEntity, List<Long>> func) {
		setCode(code);
		setUsersFunction(func);
	}

	public ObjectUserGroup(String code, BiFunction<StormEntity, List<Long>, List<Long>> func) {
		setCode(code);
		setUsersBiFunction(func);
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
	public BiFunction<StormEntity, List<Long>, List<Long>> getUsersBiFunction() {
		return usersBiFunction;
	}
	public void setUsersBiFunction(BiFunction<StormEntity, List<Long>, List<Long>> getUsersBiFunction) {
		this.usersBiFunction = getUsersBiFunction;
	}

}
