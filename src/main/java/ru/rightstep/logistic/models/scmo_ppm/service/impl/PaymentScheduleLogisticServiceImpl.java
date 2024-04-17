package ru.rightstep.logistic.models.scmo_ppm.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.persistence.EntityGraph;
import javax.persistence.EntityManager;
import javax.persistence.Subgraph;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentServiceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.ppm.PaymentScheduleLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentService;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentScheduleLogisticService;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.CashFlowBidgetItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.CostCenterEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.PaymentTermsEntity;
import ru.rightstep.scmo.domain.entity.mdm.Service2ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;
import ru.rightstep.scmo.domain.entity.ppm.PaymentScheduleEntity;
import ru.rightstep.scmo.domain.entity.ppm.PaymentStatementEntity;
import ru.rightstep.scmo.events.TransactionAfterCompleteEvent;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.service.PaymentTermsService;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;
import ru.rightstep.scmo.models.scmo_ppm.service.PaymentScheduleService;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.utils.FinanceHelper;
import ru.rightstep.scmo.utils.ScmoTools;

/** Сервис для работы с журналом платежей */
@Service(PaymentScheduleLogisticServiceImpl.BEAN_NAME)
public class PaymentScheduleLogisticServiceImpl extends ServiceCommon implements PaymentScheduleLogisticService, IUpdateLang {

	public static final String BEAN_NAME = "PaymentScheduleLogisticService";
	private static final String ERR_LEVERAGEDOCUMENT_NOT_FOUND = PaymentScheduleLogisticServiceImpl.BEAN_NAME + ".ERR_LEVERAGEDOCUMENT_NOT_FOUND";
	private static final String ERR_CAN_CHANGE_LEVERAGEDOCUMENTSERVICE = PaymentScheduleLogisticServiceImpl.BEAN_NAME + ".ERR_CAN_CHANGE_LEVERAGEDOCUMENTSERVICE";

	public static final Integer LIMIT = 10000;

	@Autowired
	private IDataSource ds;

	@Autowired
	private PaymentScheduleService paymentScheduleService;

	@Autowired
	private PaymentTermsService paymentTermsService;

	/** Группировка услуг документа исполнения */
	private class LeverageDocumentServiceAggregator {
		/** Документ исполнения */
		private Long document_id;
		/** Тип платежа */
		private PaymentSchedule.PAYMENT_TYPE payment_type;
		/** Валюта */
		private Long currency_id;
		/** ПД оплаты */
		private LocalDateTime date_due;
		/** Ставка налога */
		private Long tax_id;
		/** ID платежа (в агрегации не участвует) */
		private Long paymentschedule_id;


		@SuppressWarnings("unused")
		public LeverageDocumentServiceAggregator() {
			super();
		}
		public LeverageDocumentServiceAggregator(Long documentId,PaymentSchedule.PAYMENT_TYPE paymentType, Long currencyId, LocalDateTime dateDue, Long taxId) {
			super();
			this.setDocument_id(documentId);
			this.setPayment_type(paymentType);
			this.setCurrency_id(currencyId);
			this.setDate_due(dateDue);
			this.setTax_id(taxId);
		}

		/** Документ исполнения */
		public Long getDocument_id() {
			return document_id;
		}
		/** Документ исполнения */
		public void setDocument_id(Long document_id) {
			this.document_id = document_id;
		}
		/** Тип платежа */
		public PaymentSchedule.PAYMENT_TYPE getPayment_type() {
			return payment_type;
		}
		/** Тип платежа */
		public void setPayment_type(PaymentSchedule.PAYMENT_TYPE payment_type) {
			this.payment_type = payment_type;
		}
		/** Валюта */
		public Long getCurrency_id() {
			return currency_id;
		}
		/** Валюта */
		public void setCurrency_id(Long currency_id) {
			this.currency_id = currency_id;
		}
		/** ПД оплаты */
		public LocalDateTime getDate_due() {
			return date_due;
		}
		/** ПД оплаты */
		public void setDate_due(LocalDateTime date_due) {
			this.date_due = date_due;
		}
		/** Ставка налога */
		public Long getTax_id() {
			return tax_id;
		}
		/** Ставка налога */
		public void setTax_id(Long tax_id) {
			this.tax_id = tax_id;
		}
		/** ID платежа (в агрегации не участвует) */
		public Long getPaymentschedule_id() {
			return paymentschedule_id;
		}
		/** ID платежа (в агрегации не участвует) */
		public void setPaymentschedule_id(Long paymentschedule_id) {
			this.paymentschedule_id = paymentschedule_id;
		}

		@Override
		public String toString() {
			StringBuffer sb = new StringBuffer();
			sb.append("pt:").append(this.getPayment_type().name()).append(";")
				.append("c:").append(this.getCurrency_id()).append(";")
				.append("dd:").append(this.getDate_due()).append(";")
				.append("t:").append(this.getTax_id()).append(";")
			;
			return sb.toString();
		}
		@Override
		public int hashCode() {
			return this.toString().hashCode();
		}
		@Override
		public boolean equals(Object obj) {
			return this.hashCode() == obj.hashCode();
		}
	}

	/** Модель данных для расчета сумм платежей по услуге */
	private class ServicePaymentAmountModel {
		/** Консолидация предоплаты */
		private LeverageDocumentServiceAggregator prepayment_aggregator; 
		/** Сумма предоплаты */
		private BigDecimal prepayment_amount; 
		/** Консолидация постоплаты */
		private LeverageDocumentServiceAggregator postpayment_aggregator; 
		/** Сумма постоплаты */
		private BigDecimal postpayment_amount;
		/** Консолидация предоплаты */
		public LeverageDocumentServiceAggregator getPrepayment_aggregator() {
			return prepayment_aggregator;
		}
		/** Консолидация предоплаты */
		public void setPrepayment_aggregator(LeverageDocumentServiceAggregator prepayment_aggregator) {
			this.prepayment_aggregator = prepayment_aggregator;
		}
		/** Сумма предоплаты */
		public BigDecimal getPrepayment_amount() {
			return prepayment_amount;
		}
		/** Сумма предоплаты */
		public void setPrepayment_amount(BigDecimal prepayment_amount) {
			this.prepayment_amount = prepayment_amount;
		}
		/** Консолидация постоплаты */
		public LeverageDocumentServiceAggregator getPostpayment_aggregator() {
			return postpayment_aggregator;
		}
		/** Консолидация постоплаты */
		public void setPostpayment_aggregator(LeverageDocumentServiceAggregator postpayment_aggregator) {
			this.postpayment_aggregator = postpayment_aggregator;
		}
		/** Сумма постоплаты */
		public BigDecimal getPostpayment_amount() {
			return postpayment_amount;
		}
		/** Сумма постоплаты */
		public void setPostpayment_amount(BigDecimal postpayment_amount) {
			this.postpayment_amount = postpayment_amount;
		}
	}





	@Override
	public void updateLang() {
		LangRU.put(ERR_LEVERAGEDOCUMENT_NOT_FOUND, "Документ исполнения по ID %d не найден.", "Leverage document with ID %d not found.");
		LangRU.put(ERR_CAN_CHANGE_LEVERAGEDOCUMENTSERVICE, "Нельзя изменить услугу, т.к. имеются платежные заявления.", "You cannot change the leverage document service, because there are payment statements.");
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
	public void createPaymentScheduleLogisticByLeverageDocument(Long leverageDocumentId, PaymentSchedule.PAYMENT_TYPE paymentType, UserBase usr) {
		if (ScmoTools.isEmptyId(leverageDocumentId)) {
			log.debug("CreatePaymentScheduleLogisticByLeverageDocument: parameter leverageDocumentId is empty.");
			return;
		}

		LeverageDocumentEntity enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, leverageDocumentId);
		if (enLeverageDocument == null) {
			String msg = String.format("Документ исполнения с ID %d не найден.", leverageDocumentId);
			throw new ApplicationException(msg);
		}

		// Имеющийся график
		Map<LeverageDocumentServiceAggregator,BigDecimal> mapPaymentScheduleCurrent = new HashMap<LeverageDocumentServiceAggregator, BigDecimal>();

		// График платежей для создания 
		Map<LeverageDocumentServiceAggregator,BigDecimal> mapPaymentScheduleNew = getMapPaymentScheduleByLeverageDocument(enLeverageDocument,paymentType,usr);

		doCreateOrUpdateOrDeletePaymentScheduleLogistic(mapPaymentScheduleCurrent,mapPaymentScheduleNew,usr);

		if (paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, paymentType)) {
			enLeverageDocument.setCreatedPrepayment(true);
		} 
		if (paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, paymentType)) {
			enLeverageDocument.setCreatedPostpayment(true);
		}

	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
	public void updatePaymentScheduleByLeverageDocument(Long leverageDocumentId, UserBase usr) {
		if (ScmoTools.isEmptyId(leverageDocumentId)) {
			throw new ApplicationException("Для изменения необходимо указать ID документа исполнения.");
		}

		LeverageDocumentEntity enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, leverageDocumentId);
		if (enLeverageDocument == null) {
			String msg = String.format("Документ исполнения с ID %d не найден.", leverageDocumentId);
			throw new ApplicationException(msg);
		}

		Boolean createdPrepayment = enLeverageDocument.getCreatedPrepayment();
		if (createdPrepayment == null) {
			createdPrepayment = false;
		}
		Boolean createdPostpayment = enLeverageDocument.getCreatedPostpayment();
		if (createdPostpayment == null) {
			createdPostpayment = false;
		}
		if (!createdPrepayment && !createdPostpayment) {
			// Документ исполнения еще не работает с графиком платежей - ничего не делаем
			return;
		}

		String msg = String.format("Начало изменений платежей по ДИ \"%s\".", enLeverageDocument.getStormSingleString());
		log.debug(msg);

		// Имеющийся график
		Boolean finalCreatedPrepayment = createdPrepayment;
		Boolean finalCreatedPostpayment = createdPostpayment;
		EntityGraph<PaymentScheduleLogisticEntity> eg = entityManager.createEntityGraph(PaymentScheduleLogisticEntity.class);
		eg.addSubgraph("paymentschedule");
		List<PaymentScheduleLogisticEntity> listPaymentScheduleLogisticEntity = entityManager
				.createQuery("select e from PaymentScheduleLogisticEntity e where e.document.id = :pDocId", PaymentScheduleLogisticEntity.class)
				.setParameter("pDocId", enLeverageDocument.getId())
				.setHint(QueryMeta.QUERY_HINT_FETCHGRAPH, eg)
				.getResultStream()
				.filter((e) -> 
					finalCreatedPrepayment && Objects.equals(e.getPaymentschedule().getPaymentType(), PaymentSchedule.PAYMENT_TYPE.PREPAYMENT)
					||
					finalCreatedPostpayment && Objects.equals(e.getPaymentschedule().getPaymentType(), PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT)
					)
				.collect(Collectors.toList())
				;
		for (PaymentScheduleLogisticEntity enPaymentScheduleLogistic : listPaymentScheduleLogisticEntity) {
			PaymentSchedule mPaymentSchedule = PaymentSchedule.findByID(PaymentSchedule.class, enPaymentScheduleLogistic.getPaymentschedule().getId());
			if (!mPaymentSchedule.tryLock()) {
				StormResult stormResult = StormResult.lockError(StormResult.Action.SAVE, usr, true /*isSilent*/, mPaymentSchedule.presentAsSingleString());
				throw new ApplicationException(stormResult.getLastMessage());
			}
			appContext.publishEvent(new TransactionAfterCompleteEvent(Arrays.asList(mPaymentSchedule::unlock)));
		}

		// Подъем данных по сервисам документа исполнения
		EntityGraph<LeverageDocumentServiceEntity> egLeverageDocumentService = entityManager.createEntityGraph(LeverageDocumentServiceEntity.class);
		Subgraph<Service2ContractEntity> sgService2Contract = egLeverageDocumentService.addSubgraph("service2Contract", Service2ContractEntity.class);
		sgService2Contract.addSubgraph("paymentTerms");
		Subgraph<ContractEntity> sgContract = sgService2Contract.addSubgraph("contract", ContractEntity.class);
		sgContract.addSubgraph("tax");
		sgContract.addSubgraph("currency");
		sgContract.addSubgraph("paymentTerms");
		entityManager
			.createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :pDocId", LeverageDocumentServiceEntity.class)
			.setHint(QueryMeta.QUERY_HINT_FETCHGRAPH, egLeverageDocumentService)
			.setParameter("pDocId", enLeverageDocument.getId())
			.getResultList()
			;

		// Имеющийся график платежей
		Map<LeverageDocumentServiceAggregator,BigDecimal> mapPaymentScheduleCurrent = new HashMap<LeverageDocumentServiceAggregator, BigDecimal>();
		listPaymentScheduleLogisticEntity.forEach((e) -> {
			PaymentScheduleEntity enPaymentSchedule = e.getPaymentschedule();
			TaxEntity enTax = enPaymentSchedule.getTax();
			LeverageDocumentServiceAggregator aggregator = new LeverageDocumentServiceAggregator(
					e.getDocument().getId(),
					enPaymentSchedule.getPaymentType(),
					enPaymentSchedule.getCurrency().getId(),
					enPaymentSchedule.getDateDue(),
					(enTax == null ? null : enTax.getId())
					);
			aggregator.setPaymentschedule_id(enPaymentSchedule.getId());
			BigDecimal paymentAmount = enPaymentSchedule.getPaymentAmount();
			mapPaymentScheduleCurrent.put(aggregator, paymentAmount);
		});

		// График платежей для изменения 
		Map<LeverageDocumentServiceAggregator,BigDecimal> mapPaymentScheduleNew = new HashMap<LeverageDocumentServiceAggregator, BigDecimal>();

		if (createdPrepayment) {
			Map<LeverageDocumentServiceAggregator,BigDecimal> mapPaymentSchedule = getMapPaymentScheduleByLeverageDocument(enLeverageDocument, PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, usr);
			if (!mapPaymentSchedule.isEmpty()) {
				mapPaymentScheduleNew.putAll(mapPaymentSchedule);
			}
		}

		if (createdPostpayment) {
			Map<LeverageDocumentServiceAggregator,BigDecimal> mapPaymentSchedule = getMapPaymentScheduleByLeverageDocument(enLeverageDocument, PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, usr);
			if (!mapPaymentSchedule.isEmpty()) {
				mapPaymentScheduleNew.putAll(mapPaymentSchedule);
			}
		}

		doCreateOrUpdateOrDeletePaymentScheduleLogistic(mapPaymentScheduleCurrent,mapPaymentScheduleNew,usr);

		msg = String.format("Окончание изменений платежей по ДИ \"%s\".", enLeverageDocument.getStormSingleString());
		log.debug(msg);

	}

	/**
	 * Получение мапы графика платежей по документу исполнения
	 */
	private Map<LeverageDocumentServiceAggregator, BigDecimal> getMapPaymentScheduleByLeverageDocument(
			LeverageDocumentEntity enLeverageDocument,
			PaymentSchedule.PAYMENT_TYPE paymentType,
			UserBase usr
			) 
	{
		Map<LeverageDocumentServiceAggregator, BigDecimal> ret = new HashMap<LeverageDocumentServiceAggregator, BigDecimal>();

		List<LeverageDocumentServiceEntity> listLeverageDocumentServiceEntity = enLeverageDocument.getLeverageDocumentServices();

		for (LeverageDocumentServiceEntity enLeverageDocumentService : listLeverageDocumentServiceEntity) {

			ServicePaymentAmountModel modelServicePaymentAmount = calculateLeverageDocumentServiceAmount(enLeverageDocumentService,paymentType,usr);
//			if (modelServicePaymentAmount == null) {
//				// что-то пошло не так при расчете
//				continue;
//			}

			// Формирования списка авансовых платежей
			if (paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, paymentType)) {

				if (modelServicePaymentAmount.getPrepayment_aggregator() != null) {
					LeverageDocumentServiceAggregator aggregator = modelServicePaymentAmount.getPrepayment_aggregator();
					BigDecimal prepaymentAmount = modelServicePaymentAmount.getPrepayment_amount();

					BigDecimal paymentAmount = BigDecimal.ZERO;
					if (ret.containsKey(aggregator)) {
						paymentAmount = ret.get(aggregator);
					}
					paymentAmount = paymentAmount.add(prepaymentAmount);
					ret.put(aggregator, paymentAmount);
				}

			}

			// Формирования списка окончательных платежей
			if ((paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, paymentType))) {

				if (modelServicePaymentAmount.getPostpayment_aggregator() != null) {
					LeverageDocumentServiceAggregator aggregator = modelServicePaymentAmount.getPostpayment_aggregator();
					BigDecimal finalpaymentAmount = modelServicePaymentAmount.getPostpayment_amount();

					BigDecimal paymentAmount = BigDecimal.ZERO;
					if (ret.containsKey(aggregator)) {
						paymentAmount = ret.get(aggregator);
					}
					paymentAmount = paymentAmount.add(finalpaymentAmount);
					ret.put(aggregator, paymentAmount);
				}
			}

		}

		return ret;
	}

	/**
	 * Расчет сумм платежей по услуге
	 * @param enLeverageDocumentService - услуга 
	 * @param paymentType - тип платежа для расчета
	 */
	private ServicePaymentAmountModel calculateLeverageDocumentServiceAmount(
			LeverageDocumentServiceEntity enLeverageDocumentService,
			PaymentSchedule.PAYMENT_TYPE paymentType, 
			UserBase usr
			) 
	{

		LeverageDocumentEntity enLeverageDocument = enLeverageDocumentService.getDocument();

		Service2ContractEntity enService2Contract = enLeverageDocumentService.getService2Contract();
		if (enService2Contract == null) {
			String msg = String.format(
					"Услуга \"%s\" документа исполнения \"%s\" - отсутствует спецификация.",
					enLeverageDocumentService.getStormSingleString(),
					enLeverageDocument.getStormSingleString()
					);
//			log.warn(msg);
//			if (usr != null) {
//				usr.createMessage(UserMessageLevel.WARN, msg);
//			}
////			continue;
//			return null;
			throw new ApplicationException(msg);
		}

		/** Контракт привязанной услуги */
		ContractEntity enContract = enService2Contract.getContract();
		if (enContract == null) {
			String msg = String.format(
					"Услуга \"%s\" документа исполнения \"%s\" не привязана к контракту.",
					enLeverageDocumentService.getStormSingleString(),
					enLeverageDocument.getStormSingleString()
					);
//			log.warn(msg);
//			if (usr != null) {
//				usr.createMessage(UserMessageLevel.WARN, msg);
//			}
////			continue;
//			return null;
			throw new ApplicationException(msg);
		}

		/** Налог контракта услуги */
		TaxEntity enTax = enContract.getTax();
		Long taxId = (enTax == null ? null : enTax.getId());
		/** Валюта контракта услуги */
		CurrencyEntity enCurrency = enContract.getCurrency();
		Long currencyId = (enCurrency == null ? null : enCurrency.getId());
		/** Условия оплаты услуги */
		PaymentTermsEntity enPaymentTerms = enService2Contract.getPaymentTermsInh();
		if (enPaymentTerms == null) {
			String msg = String.format(
					"В контракте \"%s\" услуги \"%s\" документа исполнения \"%s\" не указаны условия оплаты.",
					enContract.getStormSingleString(),
					enLeverageDocumentService.getStormSingleString(),
					enLeverageDocument.getStormSingleString()
					);
//			log.warn(msg);
//			if (usr != null) {
//				usr.createMessage(UserMessageLevel.WARN, msg);
//			}
////			continue;
//			return null;
			throw new ApplicationException(msg);
		}

		// % предоплаты
		BigDecimal prepaymentPct = enPaymentTerms.getPrepaymentPct();
		if (prepaymentPct == null) {
			prepaymentPct = BigDecimal.ZERO;
		}
		// % окончательного расчета
		BigDecimal finalpaymentPct = enPaymentTerms.getFinalpaymentPct();
		if (finalpaymentPct == null) {
			finalpaymentPct = BigDecimal.ZERO;
		}

		BigDecimal totalPrc = prepaymentPct.add(finalpaymentPct);
		if (totalPrc.compareTo(NumbersHelper.ONE_HUNDRED) > 0) {
			String msg = String.format(
					"В условиях оплаты \"%s\" контракта \"%s\" услуги \"%s\" документа исполнения \"%s\" процент расчета сумм предоплаты и окончательного расчета больше 100%.",
					enPaymentTerms.getStormSingleString(),
					enContract.getStormSingleString(),
					enLeverageDocumentService.getStormSingleString(),
					enLeverageDocument.getStormSingleString()
			);
			log.warn(msg);
			if (usr != null) {
				usr.createMessage(UserMessageLevel.WARN, msg);
			}
		}

		if (totalPrc.compareTo(BigDecimal.ZERO) <= 0) {
			String msg = String.format(
					"В условиях оплаты \"%s\" контракта \"%s\" услуги \"%s\" документа исполнения \"%s\" не указаны проценты расчета сумм предоплаты и окончательного расчета.",
					enPaymentTerms.getStormSingleString(),
					enContract.getStormSingleString(),
					enLeverageDocumentService.getStormSingleString(),
					enLeverageDocument.getStormSingleString()
			);
//			log.warn(msg);
//			if (usr != null) {
//				usr.createMessage(UserMessageLevel.WARN, msg);
//			}
////			continue;
//			return null;
			throw new ApplicationException(msg);
		}

		ServicePaymentAmountModel ret = new ServicePaymentAmountModel();

		// Чтобы получить расчетные значения сумм, делаю так
		LeverageDocumentService mLeverageDocumentService = ds.entity2Model(enLeverageDocumentService, LeverageDocumentService.class, null /*locale*/, null /*context*/, entityManager);
		BigDecimal totalAmount = mLeverageDocumentService.total_amount;
		if (totalAmount == null) {
			totalAmount = BigDecimal.ZERO;
		}

		// Расчет авансового платежа
		if ((paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, paymentType)) && prepaymentPct.compareTo(BigDecimal.ZERO) > 0) {
			if (enLeverageDocumentService.getDateDuePrepayment() == null) {
				String msg = String.format(
						"Для услуги \"%s\" документа исполнения \"%s\" не указана плановая дата авансовго платежа.",
						enLeverageDocumentService.getStormSingleString(),
						enLeverageDocument.getStormSingleString()
						);
//				log.warn(msg);
//				if (usr != null) {
//					usr.createMessage(UserMessageLevel.WARN, msg);
//				}
////				continue;
//				return null;
				throw new ApplicationException(msg);
			}

			LeverageDocumentServiceAggregator aggregator = new LeverageDocumentServiceAggregator(
					enLeverageDocument.getId(),
					PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, 
					currencyId, 
					enLeverageDocumentService.getDateDuePrepayment(), 
					taxId);
			BigDecimal prepaymentAmount = totalAmount.multiply(prepaymentPct).divide(NumbersHelper.ONE_HUNDRED, 8, BigDecimal.ROUND_HALF_UP);
			ret.setPrepayment_aggregator(aggregator);
			ret.setPrepayment_amount(prepaymentAmount);
		}

		// Расчет окончательного платежа
		if ((paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, paymentType)) && finalpaymentPct.compareTo(BigDecimal.ZERO) > 0) {
			if (enLeverageDocumentService.getDateDuePostpayment() == null) {
				String msg = String.format(
						"Для услуги \"%s\" документа исполнения \"%s\" не указана плановая дата окончательного платежа.",
						enLeverageDocumentService.getStormSingleString(),
						enLeverageDocument.getStormSingleString()
						);
//				log.warn(msg);
//				if (usr != null) {
//					usr.createMessage(UserMessageLevel.WARN, msg);
//				}
////				continue;
//				return null;
				throw new ApplicationException(msg);
			}
			LeverageDocumentServiceAggregator aggregator = new LeverageDocumentServiceAggregator(
					enLeverageDocument.getId(),
					PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, 
					currencyId, 
					enLeverageDocumentService.getDateDuePostpayment(), 
					taxId
					);
			BigDecimal finalpaymentAmount = totalAmount.multiply(finalpaymentPct).divide(NumbersHelper.ONE_HUNDRED, 8, BigDecimal.ROUND_HALF_UP);
			ret.setPostpayment_aggregator(aggregator);
			ret.setPostpayment_amount(finalpaymentAmount);
		}

		return ret;
	}

	/**
	 * Непосредственно корректировка записей в графике платежей по документу исполнения
	 * @param mapPaymentScheduleCurrent - текущий график платежей (при создании пустой)
	 * @param mapPaymentScheduleNew - обновленный график платежей
	 */
	private void doCreateOrUpdateOrDeletePaymentScheduleLogistic(
			Map<LeverageDocumentServiceAggregator, BigDecimal> mapPaymentScheduleCurrent,
			Map<LeverageDocumentServiceAggregator, BigDecimal> mapPaymentScheduleNew,
			UserBase usr
			)
	{
		if (mapPaymentScheduleCurrent == null) {
			String msg = "Не определены данные имеющиегося графика платежей по документу исполнения.";
			throw new ApplicationException(msg);
		}
		if (mapPaymentScheduleNew == null) {
			String msg = "Не определены данные графика платежей по документу исполнения.";
			throw new ApplicationException(msg);
		}

		// Список ID платежей на удаление
		List<Long> listPaymentScheduleIdsForDelete = new ArrayList<Long>();

		// Вначале вносим изменения в имеющиеся платежи
		for (LeverageDocumentServiceAggregator aggregator : mapPaymentScheduleCurrent.keySet()) {
			Long paymentscheduleId = aggregator.getPaymentschedule_id();
			BigDecimal paymentAmountCurrent = mapPaymentScheduleCurrent.get(aggregator);
			BigDecimal paymentAmountNew = mapPaymentScheduleNew.get(aggregator);
			if (paymentAmountNew == null) {
				// Платеж отсутствует в списке новых платежей - на удаление
				listPaymentScheduleIdsForDelete.add(paymentscheduleId);
				String msg = String.format(
						"Платеж %s на сумму %s отсутствует в списке новых платежей - на удаление.",
						aggregator.toString(),
						paymentAmountCurrent.stripTrailingZeros().toPlainString()
						);
				log.debug(msg);
				continue;
			}
			if (paymentAmountCurrent.compareTo(paymentAmountNew) != 0) {
				// Изменилась сумма платежа
				String msg = String.format(
						"Платеж %s. Изменилась сумма платежа с %s на сумму %s.",
						aggregator.toString(),
						paymentAmountCurrent.stripTrailingZeros().toPlainString(),
						paymentAmountNew.stripTrailingZeros().toPlainString()
						);
				log.debug(msg);
				PaymentScheduleEntity enPaymentScheduleEntity = entityManager.find(PaymentScheduleEntity.class, paymentscheduleId);
				enPaymentScheduleEntity.setPaymentAmount(paymentAmountNew);
			}
			mapPaymentScheduleNew.remove(aggregator); // Отработанные платежи сразу удаляю из списка новых платежей
		}

		if (!listPaymentScheduleIdsForDelete.isEmpty()) {
			// Удаление платежей из графика
			deletePaymentScheduleLogistic(listPaymentScheduleIdsForDelete, entityManager);
		}

		// Добавляем новые платежи
		for (LeverageDocumentServiceAggregator aggregator : mapPaymentScheduleNew.keySet()) {
			if (mapPaymentScheduleCurrent.containsKey(aggregator)) {
				// Платеж уже обработан
				continue;
			}
			BigDecimal paymentAmount = mapPaymentScheduleNew.get(aggregator);
			if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
				continue;
			}
			String msg = String.format(
					"Добавлен платеж %s на сумму %s.",
					aggregator.toString(),
					paymentAmount.stripTrailingZeros().toPlainString()
					);
			log.debug(msg);
			createPaymentScheduleLogistic(
					aggregator.getPayment_type(),
					aggregator.getDate_due(),
					aggregator.getCurrency_id(),
					aggregator.getTax_id(),
					paymentAmount,
					aggregator.getDocument_id(),
					usr
					);
		}
	}

	/**
	 * Создание платежа в журнале платежей
	 */
	private void createPaymentScheduleLogistic(
			PaymentSchedule.PAYMENT_TYPE paymentType,
			LocalDateTime dateDue,
			Long currencyId,
			Long taxId,
			BigDecimal paymentAmount,
			Long documentId,
			UserBase usr
			) 
	{
		LeverageDocumentEntity enLeverageDocument = entityManager
				.createQuery(""
						+ "select "
							+ "e "
						+ "from LeverageDocumentEntity e"
						+ " left join fetch e.lines lines"
						+ " left join fetch lines.logisticsorder logisticsorder"
						+ " left join fetch logisticsorder.costcenter"
						+ " left join fetch logisticsorder.cashflowbidgetitem"
						+ " where e.id = :pDocId"
						, LeverageDocumentEntity.class)
				.setParameter("pDocId", documentId)
				.getResultStream()
				.findAny()
				.orElse(null)
				;

		PaymentScheduleEntity enPaymentSchedule = new PaymentScheduleEntity();
		enPaymentSchedule.setCode(paymentScheduleService.getStrCode(null, usr));
		enPaymentSchedule.setPaymentType(paymentType);
		enPaymentSchedule.setDateDue(dateDue);
		CurrencyEntity enCurrency = JPAHelper.getReference(CurrencyEntity.class, currencyId, entityManager);
		enPaymentSchedule.setCurrency(enCurrency);
		enPaymentSchedule.setPaymentAmount(paymentAmount);
		enPaymentSchedule.setContractor(enLeverageDocument.getContractor());
		ContractEntity enContract = enLeverageDocument.getContract(); // Контракт ДИ
		if (enContract.getContract() != null) {
			enContract = enContract.getContract(); // Головной контракт
		}
		enPaymentSchedule.setContract(enContract);
		TaxEntity enTax = JPAHelper.getReference(TaxEntity.class, taxId, entityManager);
		enPaymentSchedule.setTax(enTax);

		// Определение МВЗ и статьи БДДС
		Long costCenterId = null;
		Long cashFlowBidgetItemId = null;
		for (TransportationLogViewEntity enTransportationLogView : enLeverageDocument.getLines()) {
			LogisticsOrderEntity enLogisticsOrder = enTransportationLogView.getLogisticsorder();
			if (enLogisticsOrder == null) {
				continue; // Какая-то фигня
			}

			if (!Objects.equals(costCenterId, -1L)) {
				Long docCostCenterId = null;
				CostCenterEntity enCostCenter = enLogisticsOrder.getCostcenter();
				if (enCostCenter != null) {
					docCostCenterId = enCostCenter.getId();
				}
				if (costCenterId == null) {
					costCenterId = docCostCenterId;
				} else if (!Objects.equals(docCostCenterId, costCenterId)) {
					costCenterId = -1L; // Признак того, что значения МВЗ разные
				}
			}

			if (!Objects.equals(cashFlowBidgetItemId, -1L)) {
				Long docCashFlowBidgetItemId = null;
				CashFlowBidgetItemEntity enCashFlowBidgetItem = enLogisticsOrder.getCashflowbidgetitem();
				if (enCashFlowBidgetItem != null) {
					docCashFlowBidgetItemId = enCashFlowBidgetItem.getId();
				}
				if (cashFlowBidgetItemId == null) {
					cashFlowBidgetItemId = docCashFlowBidgetItemId;
				} else if (!Objects.equals(docCashFlowBidgetItemId, cashFlowBidgetItemId)) {
					cashFlowBidgetItemId = -1L; // Признак того, что значения Статья БДДС разные
				}
			}

			if (Objects.equals(costCenterId, -1L) && Objects.equals(cashFlowBidgetItemId, -1L)) {
				break; // Больше нечего искать
			}
		}
		enPaymentSchedule.setCostcenter(JPAHelper.getReference(CostCenterEntity.class, costCenterId, entityManager));
		enPaymentSchedule.setCashflowbidgetitem(JPAHelper.getReference(CashFlowBidgetItemEntity.class, cashFlowBidgetItemId, entityManager));

		BigDecimal amount = BigDecimal.ZERO;
		/*
		 * #16081
		 * Значение поля "Сумма без налога" рассчитывается как "Сумма, итого" деленная на (1+ (ставка налога из "НДС, %")/100).
		 * Если ставка налога пустая, то считать ее 0.
		 */
		if (enTax != null) {
			Integer placesStore = Currency.PLACES_STORE;
			if (enCurrency != null) {
				placesStore = enCurrency.getPlacesStore();
			}
			amount = FinanceHelper.getPriceWOTax(paymentAmount, true /*is_vat_included*/, enTax.getTaxRate(), placesStore);
		}
		enPaymentSchedule.setAmount(amount);
		entityManager.persist(enPaymentSchedule);

		PaymentScheduleLogisticEntity enPaymentScheduleLogistic = new PaymentScheduleLogisticEntity();
		enPaymentScheduleLogistic.setPaymentschedule(enPaymentSchedule);
		enPaymentScheduleLogistic.setDocument(enLeverageDocument);
		entityManager.persist(enPaymentScheduleLogistic);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
	public void deletePaymentScheduleLogisticByLeverageDocument(Long leverageDocumentId, PaymentSchedule.PAYMENT_TYPE paymentType, UserBase usr) {
		if (ScmoTools.isEmptyId(leverageDocumentId)) {
			log.debug("DeletePaymentScheduleLogisticByLeverageDocument: parameter leverageDocumentId is empty.");
			return;
		}

		LeverageDocumentEntity enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, leverageDocumentId);
		if (enLeverageDocument == null) {
			String msg = String.format("Документ исполнения с ID %d не найден.", leverageDocumentId);
			log.debug(msg);
			return;
		}

		EntityGraph<PaymentScheduleLogisticEntity> eg = entityManager.createEntityGraph(PaymentScheduleLogisticEntity.class);
		eg.addSubgraph("paymentschedule"); // .addSubgraph("paymentorderList")
		List<PaymentScheduleLogisticEntity> listPaymentScheduleLogisticEntity = entityManager
				.createQuery("select e from PaymentScheduleLogisticEntity e where e.document.id = :pDocId", PaymentScheduleLogisticEntity.class)
				.setParameter("pDocId", leverageDocumentId)
				.setHint(QueryMeta.QUERY_HINT_FETCHGRAPH, eg)
				.getResultList()
				;

		List<PaymentScheduleLogisticEntity> listObjectsForDelete = listPaymentScheduleLogisticEntity
				.stream()
				.filter((e) -> (
						paymentType == null
						||
						Objects.equals(e.getPaymentschedule().getPaymentType(), paymentType)
						))
				.distinct()
				.collect(Collectors.toList())
				;
		PaymentScheduleLogisticEntity enPaymentScheduleLogisticEntity = listObjectsForDelete
				.stream()
				.filter((e) -> e.getPaymentschedule().getListPaymentStatement() != null && e.getPaymentschedule().getListPaymentStatement().size() > 0)
				.findAny()
				.orElse(null)
				;
		if (enPaymentScheduleLogisticEntity != null) {
			String msg = String.format("Оплата услуг по документу исполнения \"%s\" добавлена в журнал платежей, удалите платежное заявление и тогда возможен откат документа.", enLeverageDocument.getStormSingleString());
			throw new ApplicationException(msg);
		}
		List<Long> listIds = listObjectsForDelete
				.stream()
				.map((e) -> e.getPaymentschedule().getId())
				.collect(Collectors.toList())
				;
		deletePaymentScheduleLogistic(listIds,entityManager);

		if (paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, paymentType)) {
			enLeverageDocument.setCreatedPrepayment(false);
		} 
		if (paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, paymentType)) {
			enLeverageDocument.setCreatedPostpayment(false);
		}

	}

	/**
	 * Удаление записей журнала платежей
	 * @param listIds - список ID объектов PaymentScheduleEntity
	 * */
	private void deletePaymentScheduleLogistic(List<Long> listIds, EntityManager em) {
		if (listIds == null || listIds.isEmpty()) {
			return;
		}

		int limit = LIMIT;

		JPAHelper.splitInQuery("delete from PaymentScheduleLogisticEntity e where e.paymentschedule.id in (:ids)", false, "ids", listIds, limit, null, em);
		JPAHelper.splitInQuery("delete from PaymentScheduleEntity e where e.id in (:ids)", false, "ids", listIds, limit, null, em);

		Map<Class<?>, List<Object>> getManagedEntitiesMap = JPAHelper.getManagedEntitiesMap(em);
		for (Class<?> cls:getManagedEntitiesMap.keySet()){

			if (cls.equals(PaymentScheduleLogisticEntity.class)){
				List<Object> l = getManagedEntitiesMap.get(cls);
				detachEntityByFilter(PaymentScheduleLogisticEntity.class, (e) -> listIds.contains(e.getPaymentschedule().getId()), l, em);
			}

			else if (cls.equals(PaymentScheduleEntity.class)){
				List<Object> l = getManagedEntitiesMap.get(cls);
				detachEntityByFilter(PaymentScheduleEntity.class, (e) -> listIds.contains(e.getId()), l, em);
			}

		}
	}

	@SuppressWarnings("unchecked")
	private <T extends EntityBase > void detachEntityByFilter(Class<T> cls, Predicate<T> filter, List<Object> managedList, EntityManager em){
		managedList
			.stream()
			.map(o->(T)o)
			.filter(filter)
			.forEach(ent->em.detach(ent))
			;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public LocalDateTime getPrepaymentDate(Long leverageDocumentId, Long service2ContractId, UserBase usr) {
		LocalDateTime ret = null;

		if (ScmoTools.isEmptyId(leverageDocumentId)) {
//			log.debug("getPrepaymentDate: parameter leverageDocumentId is empty.");
			String msg = "Для определения плановой даты авансового платежа необходимо передать ID документа исполнения";
			throw new ApplicationException(msg);
		}

		LeverageDocumentEntity enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, leverageDocumentId);
		if (enLeverageDocument == null) {
			String msg = String.format("Документ исполнения с ID %d не найден.", leverageDocumentId);
//			log.debug(msg);
//			return ret;
			throw new ApplicationException(msg);
		}

		Boolean createdPrepayment = enLeverageDocument.getCreatedPrepayment();
		if (createdPrepayment == null) {
			createdPrepayment = false;
		}
		if (!createdPrepayment) {
			// Документ исполнения еще не работает с графиком платежей - ничего не делаем
			return ret;
		}

		if (ScmoTools.isEmptyId(service2ContractId)) {
			String msg = "Для определения плановой даты авансового платежа необходимо передать ID спецификации услуги документа исполнения.";
			throw new ApplicationException(msg);
		}

		Service2ContractEntity enService2Contract = entityManager.find(Service2ContractEntity.class, service2ContractId);
		if (enService2Contract == null) {
			String msg = String.format(
					"Спецификация услуги с ID %d документа исполнения \"%s\" не найдена.",
					service2ContractId,
					enLeverageDocument.getStormSingleString()
					);
			throw new ApplicationException(msg);
		}

		PaymentTermsEntity enPaymentTerms = enService2Contract.getPaymentTermsInh();
		if (enPaymentTerms == null) {
			String msg = String.format(
					"По услуге \"%s\" контракта \"%s\" не настроены условия оплаты.",
					enService2Contract.getService().getStormSingleString(),
					enService2Contract.getContract().getStormSingleString()
					);
			throw new ApplicationException(msg);
		}

		TransportationLogViewEntity earliestLeverage = entityManager
				.createQuery("select e from TransportationLogViewEntity e where e.document.id = :pDocId order by e.dateStart", TransportationLogViewEntity.class)
				.setParameter("pDocId", leverageDocumentId)
				.getResultStream()
				.findAny()
				.orElse(null)
				;
		if (earliestLeverage == null) {
			String msg = String.format(
					"В документе исполнения \"%s\" отсутствуют строки.",
					enLeverageDocument.getStormSingleString()
					);
			throw new ApplicationException(msg);
		}

		ret = paymentTermsService.getPrepaymentDate(earliestLeverage.getDateStart(),enPaymentTerms.getId());

		return ret;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public LocalDateTime getPostpaymentDate(Long leverageDocumentId, Long service2ContractId, UserBase usr) {
		LocalDateTime ret = null;

		if (ScmoTools.isEmptyId(leverageDocumentId)) {
//			log.debug("getPrepaymentDate: parameter leverageDocumentId is empty.");
//			return ret;
			String msg = "Для определения плановой даты постоплаты необходимо передать ID документа исполнения";
			throw new ApplicationException(msg);
		}

		LeverageDocumentEntity enLeverageDocument = entityManager.find(LeverageDocumentEntity.class, leverageDocumentId);
		if (enLeverageDocument == null) {
			String msg = String.format("Документ исполнения с ID %d не найден.", leverageDocumentId);
//			log.debug(msg);
//			return ret;
			throw new ApplicationException(msg);
		}

		Boolean createdPostpayment = enLeverageDocument.getCreatedPostpayment();
		if (createdPostpayment == null) {
			createdPostpayment = false;
		}
		if (!createdPostpayment) {
			// Документ исполнения еще не работает с графиком платежей - ничего не делаем
			return ret;
		}

		if (ScmoTools.isEmptyId(service2ContractId)) {
			String msg = "Для определения плановой даты постоплаты необходимо передать ID спецификации услуги документа исполнения.";
			throw new ApplicationException(msg);
		}

		Service2ContractEntity enService2Contract = entityManager.find(Service2ContractEntity.class, service2ContractId);
		if (enService2Contract == null) {
			String msg = String.format(
					"Спецификация услуги с ID %d документа исполнения \"%s\" не найдена.",
					service2ContractId,
					enLeverageDocument.getStormSingleString()
					);
			throw new ApplicationException(msg);
		}

		PaymentTermsEntity enPaymentTerms = enService2Contract.getPaymentTermsInh();
		if (enPaymentTerms == null) {
			String msg = String.format(
					"По услуге \"%s\" контракта \"%s\" не настроены условия оплаты.",
					enService2Contract.getService().getStormSingleString(),
					enService2Contract.getContract().getStormSingleString()
					);
			throw new ApplicationException(msg);
		}

		ret = paymentTermsService.getPostpaymentDate(enLeverageDocument.getDateActualEnd(),enPaymentTerms.getId());

		return ret;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public void canChangeOrDeleteLeverageDocumentService(LeverageDocumentService mLeverageDocumentService) {
		if (mLeverageDocumentService == null || ScmoTools.isEmptyId(mLeverageDocumentService.document_id)) {
			return;
		}

		Long documentId = mLeverageDocumentService.document_id;

		LeverageDocumentEntity enLeverageDocument = entityManager
				.createQuery(""
						+ "select"
							+ " e"
						+ " from LeverageDocumentEntity e"
						+ " left join fetch e.listPaymentScheduleLogistic list"
						+ " left join list.paymentschedule"
						+ " where e.id = :pId"
						, LeverageDocumentEntity.class)
				.setParameter("pId", documentId)
				.getResultStream()
				.findAny()
				.orElse(null)
				;
		if (enLeverageDocument == null) {
			String msg = String.format(LangRU.get(ERR_LEVERAGEDOCUMENT_NOT_FOUND), documentId);
			throw new ApplicationException(msg);
		}

		List<Long> listPScIds = enLeverageDocument
				.getListPaymentScheduleLogistic()
				.parallelStream()
				.map((e) -> e.getPaymentschedule().getId())
				.collect(Collectors.toList())
				;
		if (listPScIds.isEmpty()) {
			return;
		}

		List<PaymentScheduleEntity> listPaymentSchedule = JPAHelper.splitInSelect(
				PaymentScheduleEntity.class,
				"select"
						+ " e"
				+ " from PaymentScheduleEntity e"
				+ " left join fetch e.listPaymentStatement list"
				+ " left join fetch list.paymentstatement pst"
				+ " left join fetch pst.status"
				+ " where e.id in (:ids)",
				"ids", listPScIds, LIMIT, null, null, entityManager
				);

		boolean notCanChange = listPaymentSchedule
				.parallelStream()
				.flatMap((e) -> e.getListPaymentStatement().parallelStream())
				.filter((enPSt2PSc) -> {
					// Статус Утвержден, Выполняется - запрещается изменение услуг в ДИ, если Платежное заявление не на авансовый платеж
					PaymentStatementEntity enPaymentStatement = enPSt2PSc.getPaymentstatement();
					if (Objects.equals(enPaymentStatement.getPaymentType(), PaymentSchedule.PAYMENT_TYPE.PREPAYMENT)) {
						return false; // Авансовый платеж - исключаем
					}
					StatusEntity enStatus = enPaymentStatement.getStatus();
					if (enStatus == null || enStatus.getIsApproved() || enStatus.getIsProcessing()) {
						return true; // Статус Утвержден, Выполняется - попадает в список
					}
					return false; // Другие статусы исключаем
				})
				.findAny()
				.isPresent()
				;
		if (notCanChange) {
			String msg = LangRU.get(ERR_CAN_CHANGE_LEVERAGEDOCUMENTSERVICE);
			throw new ApplicationException(msg);
		}
	}

}
