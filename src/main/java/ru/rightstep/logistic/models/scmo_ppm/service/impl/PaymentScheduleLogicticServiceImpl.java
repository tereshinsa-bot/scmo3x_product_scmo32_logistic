package ru.rightstep.logistic.models.scmo_ppm.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.persistence.EntityGraph;
import javax.persistence.EntityManager;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentServiceEntity;
import ru.rightstep.logistic.domain.entity.ppm.PaymentScheduleLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentService;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentScheduleLogicticService;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.PaymentTermsEntity;
import ru.rightstep.scmo.domain.entity.mdm.Service2ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;
import ru.rightstep.scmo.domain.entity.ppm.PaymentScheduleEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule.PAYMENT_TYPE;
import ru.rightstep.scmo.models.scmo_ppm.service.PaymentScheduleService;
import ru.rightstep.scmo.utils.ScmoTools;

/** Сервис для работы с журналом платежей */
@Service(PaymentScheduleLogicticServiceImpl.BEAN_NAME)
public class PaymentScheduleLogicticServiceImpl extends ServiceCommon implements PaymentScheduleLogicticService {

	public static final String BEAN_NAME = "PaymentScheduleLogicticService";

	public static final Integer LIMIT = 10000;

	@Autowired
	private PaymentScheduleService paymentScheduleService;

	@Autowired
	private IDataSource ds;

	/** Группировка услуг документа исполнения */
	private class LeverageDocumentServiceAggregator {
		/** Валюта */
		private Long currency_id;
		/** ПД оплаты */
		private LocalDateTime date_due;
		/** Ставка налога */
		private Long tax_id;
		/** НДС включен */
		private Boolean is_vat_included;


		public LeverageDocumentServiceAggregator() {
			super();
		}
		public LeverageDocumentServiceAggregator(Long currencyId, LocalDateTime dateDue, Long taxId, Boolean isVatIncluded) {
			super();
			this.setCurrency_id(currencyId);
			this.setDate_due(dateDue);
			this.setTax_id(taxId);
			this.setIs_vat_included(isVatIncluded);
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
		/** НДС включен */
		public Boolean getIs_vat_included() {
			return is_vat_included;
		}
		/** НДС включен */
		public void setIs_vat_included(Boolean is_vat_included) {
			this.is_vat_included = is_vat_included;
		}

		@Override
		public String toString() {
			StringBuffer sb = new StringBuffer();
			sb.append("c:").append(this.getCurrency_id()).append(";")
				.append("dd:").append(this.getDate_due()).append(";")
				.append("t:").append(this.getTax_id()).append(";")
				.append("tinc:").append(this.getIs_vat_included()).append(";")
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

		/** Налог включен в стоимость или нет */
		Boolean isVatIncluded = false; // Со слов Толкачева Г.Ю. не используется (всегда false)

		// Авансовые платежи 
		Map<LeverageDocumentServiceAggregator,BigDecimal> mapPrepayment = new HashMap<LeverageDocumentServiceAggregator, BigDecimal>();
		// Окончательные платежи 
		Map<LeverageDocumentServiceAggregator,BigDecimal> mapFinalpayment = new HashMap<LeverageDocumentServiceAggregator, BigDecimal>();

		List<LeverageDocumentServiceEntity> listLeverageDocumentServiceEntity = entityManager
				.createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :pDocId", LeverageDocumentServiceEntity.class)
				.setParameter("pDocId", leverageDocumentId)
				.getResultList()
				;
		for (LeverageDocumentServiceEntity enLeverageDocumentService : listLeverageDocumentServiceEntity) {

			Service2ContractEntity enService2Contract = enLeverageDocumentService.getService2Contract();
			if (enService2Contract == null) {
				String msg = String.format(
						"Услуга \"%s\" документа исполнения \"%s\" - отсутствует спецификация.",
						enLeverageDocumentService.getStormSingleString(),
						enLeverageDocument.getStormSingleString()
						);
				log.warn(msg);
				if (usr != null) {
					usr.createMessage(UserMessageLevel.WARN, msg);
				}
				continue;
			}

			/** Контракт привязанной услуги */
			ContractEntity enContract = enService2Contract.getContract();
			if (enContract == null) {
				String msg = String.format(
						"Услуга \"%s\" документа исполнения \"%s\" не привязана к контракту.",
						enLeverageDocumentService.getStormSingleString(),
						enLeverageDocument.getStormSingleString()
						);
				log.warn(msg);
				if (usr != null) {
					usr.createMessage(UserMessageLevel.WARN, msg);
				}
				continue;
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
				log.warn(msg);
				if (usr != null) {
					usr.createMessage(UserMessageLevel.WARN, msg);
				}
				continue;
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
				log.warn(msg);
				if (usr != null) {
					usr.createMessage(UserMessageLevel.WARN, msg);
				}
				continue;
			}

			// Чтобы получить расчетные значения сумм, делаю так
			LeverageDocumentService mLeverageDocumentService = ds.entity2Model(enLeverageDocumentService, LeverageDocumentService.class, null /*locale*/, null /*context*/, entityManager);
			BigDecimal totalAmount = mLeverageDocumentService.total_amount;
			if (totalAmount == null) {
				totalAmount = BigDecimal.ZERO;
			}

			// Формирования списка авансовых платежей
			if ((paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.PREPAYMENT, paymentType)) && prepaymentPct.compareTo(BigDecimal.ZERO) > 0) {
				if (enLeverageDocumentService.getDateDuePrepayment() == null) {
					String msg = String.format(
							"Для услуги \"%s\" документа исполнения \"%s\" не указана плановая дата авансовго платежа.",
							enLeverageDocumentService.getStormSingleString(),
							enLeverageDocument.getStormSingleString()
							);
					log.warn(msg);
					if (usr != null) {
						usr.createMessage(UserMessageLevel.WARN, msg);
					}
					continue;
				}
				BigDecimal paymentAmount = BigDecimal.ZERO;
				LeverageDocumentServiceAggregator aggregator = new LeverageDocumentServiceAggregator(currencyId, enLeverageDocumentService.getDateDuePrepayment(), taxId, isVatIncluded);
				if (mapPrepayment.containsKey(aggregator)) {
					paymentAmount = mapPrepayment.get(aggregator);
				}
				BigDecimal prepaymentAmount = totalAmount.multiply(prepaymentPct).divide(NumbersHelper.ONE_HUNDRED, 8, BigDecimal.ROUND_HALF_UP);
				paymentAmount = paymentAmount.add(prepaymentAmount);
				mapPrepayment.put(aggregator, paymentAmount);
			}

			// Формирование списка окончательных платежей
			if ((paymentType == null || Objects.equals(PaymentSchedule.PAYMENT_TYPE.POSTPAYMENT, paymentType)) && finalpaymentPct.compareTo(BigDecimal.ZERO) > 0) {
				if (enLeverageDocumentService.getDateDuePostpayment() == null) {
					String msg = String.format(
							"Для услуги \"%s\" документа исполнения \"%s\" не указана плановая дата окончательного платежа.",
							enLeverageDocumentService.getStormSingleString(),
							enLeverageDocument.getStormSingleString()
							);
					log.warn(msg);
					if (usr != null) {
						usr.createMessage(UserMessageLevel.WARN, msg);
					}
					continue;
				}
				LeverageDocumentServiceAggregator aggregator = new LeverageDocumentServiceAggregator(currencyId, enLeverageDocumentService.getDateDuePostpayment(), taxId, isVatIncluded);
				BigDecimal paymentAmount = BigDecimal.ZERO;
				if (mapFinalpayment.containsKey(aggregator)) {
					paymentAmount = mapFinalpayment.get(aggregator);
				}
				BigDecimal finalpaymentAmount = totalAmount.multiply(finalpaymentPct).divide(NumbersHelper.ONE_HUNDRED, 8, BigDecimal.ROUND_HALF_UP);
				paymentAmount = paymentAmount.add(finalpaymentAmount);
				mapFinalpayment.put(aggregator, paymentAmount);
			}

		}

		// Создание анвансовых платежей
		for (LeverageDocumentServiceAggregator aggregator : mapPrepayment.keySet()) {
			BigDecimal paymentAmount = mapPrepayment.get(aggregator);
			if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
				continue;
			}
			createPaymentScheduleLogistic(PAYMENT_TYPE.PREPAYMENT,aggregator.getDate_due(),aggregator.getCurrency_id(),aggregator.getTax_id(),paymentAmount,enLeverageDocument,entityManager,usr);
		}

		// Создание окончательных платежей
		for (LeverageDocumentServiceAggregator aggregator : mapFinalpayment.keySet()) {
			BigDecimal paymentAmount = mapFinalpayment.get(aggregator);
			if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
				continue;
			}
			createPaymentScheduleLogistic(PAYMENT_TYPE.POSTPAYMENT,aggregator.getDate_due(),aggregator.getCurrency_id(),aggregator.getTax_id(),paymentAmount,enLeverageDocument,entityManager,usr);
		}

	}

	/**
	 * Создание платежа в журнале платежей
	 */
	private void createPaymentScheduleLogistic(
			PAYMENT_TYPE paymentType,
			LocalDateTime dateDue,
			Long currencyId,
			Long taxId,
			BigDecimal paymentAmount,
			LeverageDocumentEntity enLeverageDocument,
			EntityManager em,
			UserBase usr
			) 
	{
		PaymentScheduleEntity enPaymentSchedule = new PaymentScheduleEntity();
		enPaymentSchedule.setCode(paymentScheduleService.getStrCode(null, usr));
		enPaymentSchedule.setPaymentType(paymentType);
		enPaymentSchedule.setDateDue(dateDue);
		enPaymentSchedule.setCurrency(JPAHelper.getReference(CurrencyEntity.class, currencyId, em));
		enPaymentSchedule.setPaymentAmount(paymentAmount);
		enPaymentSchedule.setContractor(enLeverageDocument.getContractor());
		ContractEntity enContract = enLeverageDocument.getContract(); // Контракт ДИ
		if (enContract.getContract() != null) {
			enContract = enContract.getContract(); // Головной контракт
		}
		enPaymentSchedule.setContract(enContract);
		enPaymentSchedule.setTax(JPAHelper.getReference(TaxEntity.class, taxId, em));
		em.persist(enPaymentSchedule);

		PaymentScheduleLogisticEntity enPaymentScheduleLogistic = new PaymentScheduleLogisticEntity();
		enPaymentScheduleLogistic.setPaymentschedule(enPaymentSchedule);
		enPaymentScheduleLogistic.setDocument(enLeverageDocument);
		em.persist(enPaymentScheduleLogistic);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
	public void deletePaymentScheduleLogisticByLeverageDocument(Long leverageDocumentId, PAYMENT_TYPE paymentType, UserBase usr) {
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
		eg.addSubgraph("paymentschedule").addSubgraph("paymentorderList");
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
				.filter((e) -> e.getPaymentschedule().getPaymentorderList() != null && e.getPaymentschedule().getPaymentorderList().size() > 0)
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
		
	}

	/**
	 * Удаление записей журнала платежей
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
			} else if (cls.equals(PaymentScheduleEntity.class)){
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

}
