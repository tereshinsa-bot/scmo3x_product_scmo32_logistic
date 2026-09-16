package ru.rightstep.logistic.models.scmo_lgstcs.bgtasks;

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

import ru.rightstep.core.bgtasks.BackgroundProcess;
import ru.rightstep.core.bgtasks.IBackgroundProcess;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_pln.bgtasks.Planning;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;

import jakarta.persistence.EntityManager;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/** Фоновый процесс для создания ДИ транспортировки для плеч с типом услуги Транспортировка и с видом транспорта с Самовывоз = Да */
public class CreateTransportationDocumentAsync extends BackgroundProcess<CreateTransportationDocumentAsync.Config> {

	public static class Config implements Serializable{
		private List<Long> ids;
		private Long userId;

		public Config() { //Пустой конструктор нужен для десериализации из JSON #14338
		}

		public Config(List<Long> ids, UserBase usr){
			this(usr);
			setIds(ids);
		}

		public Config(UserBase usr){
			if(usr!=null) {
				setUserId(usr.id);
			}
		}

		public List<Long> getIds() {
			return ids;
		}

		public void setIds(List<Long> ids) {
			this.ids = ids;
		}

		public Long getUserId() {
			return userId;
		}

		public void setUserId(Long userId) {
			this.userId = userId;
		}
	}

	@Override
	public boolean isShouldPersist() {
		return true;
	}

	@Override
	public boolean isLockedBy(IBackgroundProcess otherProcess) {
		return Planning.PLANNER_PROC_LIST.contains(otherProcess.getClass().getSimpleName()) || // Не может одновременно выполняться с планированием
			(this.getClass().getSimpleName().contains(otherProcess.getClass().getSimpleName()) && // и с самим собой
				Objects.equals(getCurrentUserLogin(), getProcessStartedBy(otherProcess))); // под одним пользователем
	}

	@Override
	public boolean isLocks(IBackgroundProcess otherProcess) {
		return Planning.PLANNER_PROC_LIST.contains(otherProcess.getClass().getSimpleName()) || // Не может одновременно выполняться с планированием
			(this.getClass().getSimpleName().contains(otherProcess.getClass().getSimpleName()) && // и с самим собой
				Objects.equals(getCurrentUserLogin(), getProcessStartedBy(otherProcess))); // под одним пользователем
	}

	@Override
	public void execute(Config config, EntityManager em) throws Exception {
		if (config == null || config.getIds() == null) {
			return;
		}
		UserBase usr = StormEntity.findByIDRO(UserBase.class, config.getUserId());
		try {
			List<Long> ids = config.getIds();
			List<TransportationLog> models = TransportationLog.asList(TransportationLog.class, usr, "",
				new Search().in("id", ids));
			JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
			jobLeverageService.createTransportationDocuments(models, usr);
		} catch (Exception e) {
			if (usr!= null) {
				usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
			}
			log.error(e.getLocalizedMessage(), e);
			throw new ApplicationException(e.getLocalizedMessage());
		}
	}

	private String getCurrentUserLogin(){
    return Security.getInstance().getUser(null);
	}

	private static String getProcessStartedBy(IBackgroundProcess process) {
		return process != null && process.getProgressState() != null ? process.getProgressState().getStartedBy() : null;
	}

}
