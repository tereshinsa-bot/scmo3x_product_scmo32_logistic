package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentServiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.CreatePaymentScheduleActionConfig;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentScheduleLogicticService;
import ru.rightstep.scmo.domain.entity.mdm.PaymentTermsEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.service.PaymentTermsService;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;

/** Действие "Добавить в Журнал платежей" */
@Service(CreatePaymentScheduleActionImpl.SERVICE_CODE)
public class CreatePaymentScheduleActionImpl extends ServiceCommon implements IWorkflowAction<CreatePaymentScheduleActionConfig, LeverageDocument> {

	public static final String SERVICE_CODE = "CreatePaymentScheduleAction";

	@Autowired
	private PaymentScheduleLogicticService paymentScheduleLogicticService;

	@Autowired
	private PaymentTermsService paymentTermsService;





	@Override
	public Long getActionClassId() {
		return new Integer(CreatePaymentScheduleActionImpl.class.getSimpleName().hashCode()).longValue();
	}

	@Override
	public Class<CreatePaymentScheduleActionConfig> getActionClass() {
		return CreatePaymentScheduleActionConfig.class;
	}

	@Override
	public boolean isSuitableFor(Class<?> c) {
		Object o = null;
		try {
			o = c.newInstance();
		} catch (Exception ex) {
			log.debug(ex.getLocalizedMessage(),ex);
		}
		return (o != null && o instanceof LeverageDocument);
	}

	@Override
	public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
		LeverageDocumentEntity enLeverageDocument = null;
		if (objectId != null) {
			enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, objectId);
		}
		if (enLeverageDocument == null) {
			String msg = String.format("Action \"%s\": leverage document not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		log.debug(String.format("Action \"%s\" perform start. Leverage document \"%s\".", SERVICE_CODE, enLeverageDocument.getStormSingleString()));

		if (action == null){
			String msg = String.format("Action \"%s\" settings not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		CreatePaymentScheduleActionConfig actionConfig = (CreatePaymentScheduleActionConfig) action;
		if (actionConfig.payment_type == null) {
			String msg = String.format("Action \"%s\": parameter \"Payment type\" is empty!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		TransportationLogViewEntity earliestLeverage = null;
		if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT.name(), actionConfig.payment_type)) {
			earliestLeverage = entityManager
					.createQuery("select e from TransportationLogViewEntity e where e.document.id = :pDocId order by e.dateStart", TransportationLogViewEntity.class)
					.setParameter("pDocId", objectId)
					.getResultStream()
					.findAny()
					.orElse(null)
					;
			}

		/** Расчет плановых дат оплат (при необходимости) */
		List<LeverageDocumentServiceEntity> listLeverageDocumentServiceEntity = entityManager
				.createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :pDocId", LeverageDocumentServiceEntity.class)
				.setParameter("pDocId", objectId)
				.getResultList()
				;
		for (LeverageDocumentServiceEntity enLeverageDocumentService : listLeverageDocumentServiceEntity) {
			if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT.name(), actionConfig.payment_type)) {
				/**
				 * #16081
				 * Если действие задано на переходе шага на шаг с флагом, не равным "Выполнен", то определить для всех услуг, 
				 * у которых в условиях оплаты указано значение "% предоплаты">0 сумму аванса, валюту, ПД аванса и ставку налога, 
				 * заполнить услугам ПД аванса и создать строки графика платежей.
				 * */
				if (enLeverageDocumentService.getDateDuePrepayment() == null) {
					PaymentTermsEntity enPaymentTerms = enLeverageDocumentService.getService2Contract().getPaymentTermsInh();
					if (enPaymentTerms == null) {
						String msg = String.format(
								"В контракте услуги \"%s\" документа исполнения \"%s\" не указаны условия оплаты.",
								enLeverageDocumentService.getStormSingleString(),
								enLeverageDocument.getStormSingleString()
								);
						log.warn(msg);
						if (usr != null) {
							usr.createMessage(UserMessageLevel.WARN, msg);
						}
						continue;
					}
					LocalDateTime date = paymentTermsService.getPrepaymentDate(earliestLeverage.getDateStart(),enPaymentTerms.getId());
					enLeverageDocumentService.setDateDuePrepayment(date);
				}
			} else if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT.name(), actionConfig.payment_type)) {
				/**
				 * #16081
				 * Если действие задано на переходе шага на шаг с флагом, равным "Выполнен", то определить для всех услуг, 
				 * у которых в условиях оплаты указано значение "% предоплаты"&lt;100 сумму аванса, валюту, ПД постоплаты и ставку налога, 
				 * заполнить услугам ПД аванса и создать строки графика платежей.
				 * */
				if (enLeverageDocumentService.getDateDuePostpayment() == null) {
					PaymentTermsEntity enPaymentTerms = enLeverageDocumentService.getService2Contract().getPaymentTermsInh();
					if (enPaymentTerms == null) {
						String msg = String.format(
								"В контракте услуги \"%s\" документа исполнения \"%s\" не указаны условия оплаты.",
								enLeverageDocumentService.getStormSingleString(),
								enLeverageDocument.getStormSingleString()
								);
						log.warn(msg);
						if (usr != null) {
							usr.createMessage(UserMessageLevel.WARN, msg);
						}
						continue;
					}
					LocalDateTime date = paymentTermsService.getPostpaymentDate(enLeverageDocument.getDateActualEnd(),enPaymentTerms.getId());
					enLeverageDocumentService.setDateDuePostpayment(date);
				}
			} 
		}

		if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT.name(), actionConfig.payment_type)) {
			/** Создание графика авансовых платежей */
			paymentScheduleLogicticService.createPaymentScheduleLogisticByLeverageDocument(objectId,PaymentSchedule.PAYMENT_TYPE.PREPAYMENT,usr);
		} else if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT.name(), actionConfig.payment_type)) {
			/** Создание графика окончательных платежей */
			paymentScheduleLogicticService.createPaymentScheduleLogisticByLeverageDocument(objectId,PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT,usr);
		}

		log.debug(String.format("Action \"%s\" perform end. Leverage document\"%s\".", SERVICE_CODE, enLeverageDocument.getStormSingleString()));
	}

	@Override
	public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
		LeverageDocumentEntity enLeverageDocument = null;
		if (objectId != null) {
			enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, objectId);
		}
		if (enLeverageDocument == null) {
			String msg = String.format("Action \"%s\": leverage document not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		log.debug(String.format("Action \"%s\" revert start. Leverage document\"%s\".", SERVICE_CODE, enLeverageDocument.getStormSingleString()));

		if (action == null){
			String msg = String.format("Action \"%s\" settings not found!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		CreatePaymentScheduleActionConfig actionConfig = (CreatePaymentScheduleActionConfig) action;
		if (actionConfig.payment_type == null) {
			String msg = String.format("Action \"%s\": parameter \"Payment type\" is empty!", SERVICE_CODE);
			throw new ApplicationException(msg);
		}

		if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT.name(), actionConfig.payment_type)) {
			/** Удаление графика авансовых платежей */
			paymentScheduleLogicticService.deletePaymentScheduleLogisticByLeverageDocument(objectId,PaymentSchedule.PAYMENT_TYPE.PREPAYMENT,usr);
		} else if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT.name(), actionConfig.payment_type)) {
			/** Удаление графика окончательных платежей */
			paymentScheduleLogicticService.deletePaymentScheduleLogisticByLeverageDocument(objectId,PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT,usr);
		}

		List<LeverageDocumentServiceEntity> listLeverageDocumentServiceEntity = entityManager
				.createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :pDocId", LeverageDocumentServiceEntity.class)
				.setParameter("pDocId", objectId)
				.getResultList()
				;
		for (LeverageDocumentServiceEntity enLeverageDocumentService : listLeverageDocumentServiceEntity) {
			// Убираю плановые даты оплат
			if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT.name(), actionConfig.payment_type)) {
				enLeverageDocumentService.setDateDuePrepayment(null);
			} else if (Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT.name(), actionConfig.payment_type)) {
				enLeverageDocumentService.setDateDuePostpayment(null);
			}
		}

		log.debug(String.format("Action \"%s\" revert end. Leverage document\"%s\".", SERVICE_CODE, enLeverageDocument.getStormSingleString()));
	}

}
