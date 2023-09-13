package ru.rightstep.logistic.init;

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.scmo.init.AbstractInitScmoClass;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Инициализация данных модуля Логистика */
public class InitLogisticData extends AbstractInitScmoClass {

	@Override
	public int getRank() {
		return 3;
	}

	@Override
	protected void init(String appName) throws Exception {
		log.info("InitLogisticData");

		// Добавляем классификаторы
		syncClassifier();
	}

	private void syncClassifier() {
		em.getTransaction().begin();

		List<ClassifierEntity> existingClassifiers = em.createQuery("select e from ClassifierEntity e", ClassifierEntity.class).getResultList();
		Set<String> existCodes = existingClassifiers.stream().map(ClassifierEntity::getCode).collect(Collectors.toSet());

		ClassifierEntity logistic = new ClassifierEntity(
			"LOGISTIC_ROUTE",
			"Конфигуратор логистического маршрута",
			"Конфигуратор логистического маршрута",
			0);
		addClassifierIfNotExist(logistic, existCodes);

		em.getTransaction().commit();
	}

	private boolean addClassifierIfNotExist(ClassifierEntity element, Set<String> existCodes) {
		if (!existCodes.contains(element.getCode())){
			em.persist(element);
			return true;
		}
		return false;
	}

}
