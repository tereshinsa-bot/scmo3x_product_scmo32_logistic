package ru.rightstep.logistic.models.scmo_ppm.service;

import java.time.LocalDateTime;

import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentService;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;

/** Интерфейс для работы с журналом платежей */
public interface PaymentScheduleLogisticService {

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

	/**
	 * Внесение изменений в график платежей по документу исполнения
	 * @param leverageDocumentId - ID документа исполнения
	 */
	void updatePaymentScheduleByLeverageDocument(Long leverageDocumentId, UserBase usr);

	/**
	 * Получение даты для авансового платежа
	 * @param leverageDocumentId - ID документа исполнения
	 * @param service2ContractId - ID спецификации услуги
	 * @param usr - пользователь
	 */
	LocalDateTime getPrepaymentDate(Long leverageDocumentId, Long service2ContractId, UserBase usr);

	/**
	 * Получение даты для постоплаты (окончательного платежа)
	 * @param leverageDocumentId - ID документа исполнения
	 * @param service2ContractId - ID спецификации услуги
	 * @param usr - пользователь
	 */
	LocalDateTime getPostpaymentDate(Long leverageDocumentId, Long service2ContractId, UserBase usr);

	/**
	 * Проверка возможность изменения, удаления услуги документа исполнения
	 * @param mLeverageDocumentService - услуга документа исполнения для проверки
	 */
	void canChangeOrDeleteLeverageDocumentService(LeverageDocumentService mLeverageDocumentService);

}
