package ru.rightstep.logistic.models.scmo_ppm.service;

import java.util.List;

import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;

/** Интерфейс для работы с платежными заявлениями (модуль "Логистика") */
public interface PaymentStatementLogisticService {

	/**
	 * Создание платежных заявлений по выбранным записям журнала платежей
	 */
	void createPaymentStatementByPaymentSchedule(List<PaymentSchedule> listPaymentSchedule, UserBase usr);

}
