package ru.rightstep.logistic.models.scmo_ppm.service;

import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;

/** Интерфейс для работы с журналом платежей */
public interface PaymentScheduleLogicticService {

	/** 
	 * Создание журнала платежей по документу исполнения
	 * @param leverageDocumentId - ID документа исполнения
	 * @param paymentType - тип платежей, которые будут созданы. Если null, то будут созданы все виды платежей.
	 * @param usr - пользователь
	 */
	void createPaymentScheduleLogisticByLeverageDocument(Long leverageDocumentId, PaymentSchedule.PAYMENT_TYPE paymentType, UserBase usr);

	/** 
	 * Удаление журнала платежей по документу исполнения
	 * @param leverageDocumentId - ID документа исполнения
	 * @param paymentType - тип платежей, которые будут удалены. Если null, то будут удалены все виды платежей.
	 * @param usr - пользователь
	 */
	void deletePaymentScheduleLogisticByLeverageDocument(Long leverageDocumentId, PaymentSchedule.PAYMENT_TYPE paymentType, UserBase usr);

}
