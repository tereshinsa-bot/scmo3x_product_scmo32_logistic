package ru.rightstep.logistic.models.scmo_ppm.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentStatementLogisticService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.ExchangeRates;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule2PaymentStatement;
import ru.rightstep.scmo.models.scmo_ppm.PaymentStatement;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.utils.ScmoTools;

/** Сервис для работы с платежными заявлениями (модуль "Логистика") */
@Service(PaymentStatementLogisticServiceImpl.BEAN_NAME)
public class PaymentStatementLogisticServiceImpl extends ServiceCommon implements PaymentStatementLogisticService, IUpdateLang {

	public static final String BEAN_NAME = "PaymentStatementLogisticService";
	private static final String OK_CREATE_PAYMENTSTATEMENT = PaymentStatementLogisticServiceImpl.BEAN_NAME + ".OK_CREATE_PAYMENTSTATEMENT";
	private static final String ERR_WORKFLOW = PaymentStatementLogisticServiceImpl.BEAN_NAME + ".ERR_WORKFLOW";
	private static final String ERR_WORKFLOWSTEP_NOT_FOUND_FIRST_STEP = PaymentStatementLogisticServiceImpl.BEAN_NAME + ".ERR_WORKFLOWSTEP_NOT_FOUND";
	private static final String ERR_WORKFLOWSTEP_INIT_STATUS = PaymentStatementLogisticServiceImpl.BEAN_NAME + ".ERR_WORKFLOWSTEP_INIT_STATUS";

	@Autowired
	private ExchangeRatesService exchangeRatesService;

	@Autowired
	private IWorkflowService wfService;

	/** Группировка графиков платежей */
	private class PaymentScheduleAggregator {

		/** Тип платежа */
		private String payment_type;
		/** Тип услуг */
		private LeverageDocument.DOCUMENT_TYPE document_type;
		/** Контрагент */
		private Long contractor_id;
		/** Договор (рамочный) */
		private Long contract_id;
		/** Валюта */
		private Long currency_id;
		/** НДС, % */
		private Long tax_id;
		/** МВЗ */
		private Long costcenter_id;
		/** Статья БДДС */
		private Long cashflowbidgetitem_id;

		@SuppressWarnings("unused")
		public PaymentScheduleAggregator() {
			super();
		}

		@SuppressWarnings("unused")
		public PaymentScheduleAggregator(
				String paymentType,
				String documentType,
				Long contractorId,
				Long contractId,
				Long currencyId,
				Long taxId,
				Long costcenterId,
				Long cashflowbidgetitemId
				)
		{
			super();
			this.setPayment_type(paymentType);
			this.setDocument_type(LeverageDocument.DOCUMENT_TYPE.valueOf(documentType));
			this.setContractor_id(contractorId);
			this.setContract_id(contractId);
			this.setCurrency_id(currencyId);
			this.setTax_id(taxId);
			this.setCostcenter_id(costcenterId);
			this.setCashflowbidgetitem_id(cashflowbidgetitemId);
		}

		/** Тип платежа */
		public String getPayment_type() {
			return payment_type;
		}
		/** Тип платежа */
		public void setPayment_type(String payment_type) {
			this.payment_type = payment_type;
		}

		/** Тип услуг */
		public LeverageDocument.DOCUMENT_TYPE getDocument_type() {
			return document_type;
		}
		/** Тип услуг */
		public void setDocument_type(LeverageDocument.DOCUMENT_TYPE document_type) {
			this.document_type = document_type;
		}

		/** Контрагент */
		public Long getContractor_id() {
			return contractor_id;
		}
		/** Контрагент */
		public void setContractor_id(Long contractor_id) {
			this.contractor_id = contractor_id;
		}

		/** Договор (рамочный) */
		public Long getContract_id() {
			return contract_id;
		}
		/** Договор (рамочный) */
		public void setContract_id(Long contract_id) {
			this.contract_id = contract_id;
		}

		/** Валюта */
		public Long getCurrency_id() {
			return currency_id;
		}
		/** Валюта */
		public void setCurrency_id(Long currency_id) {
			this.currency_id = currency_id;
		}

		/** НДС, % */
		public Long getTax_id() {
			return tax_id;
		}
		/** НДС, % */
		public void setTax_id(Long tax_id) {
			this.tax_id = tax_id;
		}

		/** МВЗ */
		public Long getCostcenter_id() {
			return costcenter_id;
		}
		/** МВЗ */
		public void setCostcenter_id(Long costcenter_id) {
			this.costcenter_id = costcenter_id;
		}

		/** Статья БДДС */
		public Long getCashflowbidgetitem_id() {
			return cashflowbidgetitem_id;
		}
		/** Статья БДДС */
		public void setCashflowbidgetitem_id(Long cashflowbidgetitem_id) {
			this.cashflowbidgetitem_id = cashflowbidgetitem_id;
		}

	}





	@Override
	public void updateLang() {
		LangRU.put(OK_CREATE_PAYMENTSTATEMENT, "Создано платежное заявление \"%s\".", "Payment statement created \"%s\".");
		LangRU.put(ERR_WORKFLOW, "Для платежного заявления не настроен рабочий процесс.", "The workflow is not configured for the payment statement.");
		LangRU.put(ERR_WORKFLOWSTEP_NOT_FOUND_FIRST_STEP, "Не найден первый шаг рабочего процесса \"%s\".", "The first step of the workflow \"%s\" was not found.");
		LangRU.put(ERR_WORKFLOWSTEP_INIT_STATUS, "На первом шаге рабочего процесса \"%s\" не указан статус.", "The status is not specified in the first step of the workflow \"%s\".");
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
	public void createPaymentStatementByPaymentSchedule(List<PaymentSchedule> listPaymentSchedule, UserBase usr) {
		if (listPaymentSchedule == null || listPaymentSchedule.isEmpty()) {
			return;
		}

		if (usr == null) {
			String msg = String.format("Для создания платежных заявлений необходимо указать пользователя.");
			throw new ApplicationException(msg);
		}
		User user = User.findByIDRO(User.class, usr.getId());
		if (user == null) {
			String msg = String.format("Пользователь с ID %d не найден.", usr.getId());
			throw new ApplicationException(msg);
		}
		if (ScmoTools.isEmptyId(user.employee_id)) {
			String msg = String.format("Для создания платежных заявлений необходимо у пользователя \"%s\" указать сотрудника.", user.presentAsSingleString());
			throw new ApplicationException(msg);
		}

		Long currencyBaseId = getSystemParams().currency_id;
		if (ScmoTools.isEmptyId(currencyBaseId)) {
			String msg = LangRU.get(ExchangeRates.ERR_EMPTY_BASECURRENCY);
			throw new ApplicationException(msg);
		}

		listPaymentSchedule.removeIf((m) -> m.for_payment_amount == null || m.for_payment_amount.compareTo(BigDecimal.ZERO) <= 0);

		Map<PaymentScheduleAggregator,List<PaymentSchedule>> mapPaymentSchedule = new HashMap<PaymentScheduleAggregator, List<PaymentSchedule>>();
		mapPaymentSchedule = listPaymentSchedule
				.parallelStream()
				.collect(Collectors.groupingBy((m) -> new PaymentScheduleAggregator(
						m.payment_type,
						m.externalCols.get("document_documentType").toString(),
						m.contractor_id, 
						m.contract_id,
						m.currency_id, 
						m.tax_id, 
						m.costcenter_id, 
						m.cashflowbidgetitem_id
				)));

		Long workflowId = wfService.getDefaultWorkflow(PaymentStatement.class);
		if (ScmoTools.isEmptyId(workflowId)) {
			String msg = LangRU.get(ERR_WORKFLOW);
			throw new ApplicationException(msg);
		}
		Long workflowFirstStepId = wfService.getFirstStep(workflowId);
		WorkflowStepEntity enWorkflowFirstStep = JPAHelper.getReference(WorkflowStepEntity.class, workflowFirstStepId, entityManager);
		if (enWorkflowFirstStep == null) {
			AbstractWorkflowEntity enWorkflow = entityManager.find(AbstractWorkflowEntity.class, workflowId);
			String msg = String.format(LangRU.get(ERR_WORKFLOWSTEP_NOT_FOUND_FIRST_STEP), enWorkflow.getName());
			throw new ApplicationException(msg);
		}
		Long initStatusId = (enWorkflowFirstStep.getChangeStatusTo() == null ? null : enWorkflowFirstStep.getChangeStatusTo().getId());
		if (initStatusId == null) {
			AbstractWorkflowEntity enWorkflow = entityManager.find(AbstractWorkflowEntity.class, workflowId);
			String msg = String.format(LangRU.get(ERR_WORKFLOWSTEP_INIT_STATUS), enWorkflow.getName());
			throw new ApplicationException(msg);
		}

		StormResult stormResult = StormResult.emptySuccess();
		for (PaymentScheduleAggregator aggregator : mapPaymentSchedule.keySet()) {

			List<PaymentSchedule> list = mapPaymentSchedule.get(aggregator);

			LocalDateTime dateDue = null;
			BigDecimal forPaymentAmount = BigDecimal.ZERO;
			for (PaymentSchedule mPaymentSchedule : list) {
				if (dateDue == null || dateDue.isAfter(mPaymentSchedule.date_due)) {
					dateDue = mPaymentSchedule.date_due;
				}
				forPaymentAmount = forPaymentAmount.add(mPaymentSchedule.for_payment_amount);
			}

			PaymentStatement mPaymentStatement = new PaymentStatement();
			if (workflowId != null) {
				mPaymentStatement.workflowStep_workflow_id = workflowId;
				mPaymentStatement.workflowStep_id = wfService.getFirstStep(workflowId);
			}
			if (enWorkflowFirstStep != null) {
				mPaymentStatement.workflowStep_workflow_id = workflowId;
				mPaymentStatement.workflowStep_id = workflowFirstStepId;
				mPaymentStatement.status_id = initStatusId;
			}
			mPaymentStatement.date_document = LocalDateTime.now();
			mPaymentStatement.externalCols.put("documentType", aggregator.getDocument_type().name());
			mPaymentStatement.responsible_id = user.employee_id;
			mPaymentStatement.date_due = dateDue;
			mPaymentStatement.contractor_id = aggregator.getContractor_id();
			mPaymentStatement.contract_id = aggregator.getContract_id();
			mPaymentStatement.currency_id = aggregator.getCurrency_id();
			mPaymentStatement.for_payment_amount = forPaymentAmount;
			mPaymentStatement.contractor_act_amount.setValLocal(forPaymentAmount);
			BigDecimal paymentAmount = forPaymentAmount;
			if (!Objects.equals(currencyBaseId, mPaymentStatement.currency_id)) {
				paymentAmount = exchangeRatesService.convertToBase(forPaymentAmount,mPaymentStatement.currency_id,mPaymentStatement.date_document);
			}
			mPaymentStatement.payment_amount = paymentAmount;
			mPaymentStatement.tax_id = aggregator.getTax_id();
			mPaymentStatement.date_due_paymentschedule = dateDue;
			mPaymentStatement.cashFlowBidgetItem_id = aggregator.getCashflowbidgetitem_id();
			mPaymentStatement.costcenter_id = aggregator.getCostcenter_id();
			mPaymentStatement.payment_type = aggregator.getPayment_type();

			mPaymentStatement.externalCols.put("documentType",aggregator.getDocument_type().name().toString());

			stormResult = mPaymentStatement.save(usr, true /*isSilent*/, true /*disableSec*/, null /*contextWp*/);
			if (!stormResult.wasSuccessful()) {
				throw new ApplicationException(stormResult.getLastMessage());
			}

			for (PaymentSchedule mPaymentSchedule : list) {

				PaymentSchedule2PaymentStatement mPSc2PSt = new PaymentSchedule2PaymentStatement();
				mPSc2PSt.paymentschedule_id = mPaymentSchedule.getId();
				mPSc2PSt.paymentstatement_id = mPaymentStatement.getId();
				mPSc2PSt.payment_amount.setValLocal(mPaymentSchedule.payment_amount);

				stormResult = mPSc2PSt.save(usr, true /*isSilent*/, true /*disableSec*/, null /*contextWp*/);
				if (!stormResult.wasSuccessful()) {
					throw new ApplicationException(stormResult.getLastMessage());
				}
			}

			if (usr != null) {
				String msg = String.format(LangRU.get(OK_CREATE_PAYMENTSTATEMENT), mPaymentStatement.str_code);
				usr.createMessage(UserMessageLevel.INFO, msg);
			}
		}
	}

	private SystemParams getSystemParams() {
		return SystemParams.obtain();
	}

}
