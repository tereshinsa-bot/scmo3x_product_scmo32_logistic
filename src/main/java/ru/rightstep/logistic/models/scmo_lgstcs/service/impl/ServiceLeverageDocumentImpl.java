package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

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

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.core.utils.TimeHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.ServiceEntity;
import ru.rightstep.scmo.domain.entity.mdm.ServiceTypeForVoucherEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageType;
import ru.rightstep.scmo.models.scmo_adm.*;
import ru.rightstep.scmo.models.scmo_mdm.TransportationType;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessageRecipient;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.*;

@Service(ServiceLeverageDocument.NAME)
public class ServiceLeverageDocumentImpl extends ServiceCommon implements ServiceLeverageDocument {

  @Autowired
  private ServiceLeverageDocument self;


  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void updatePackageFromOrder(Long logisticsorderId, Long documentId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId) || ScmoTools.isEmptyId(documentId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, documentId);
    if (document == null) {
      throw new ApplicationException("Не найден исполнительный документ.");
    }
    if (document.getStatus() != null && (document.getStatus().getIsCompleted() || document.getStatus().getIsClosed())) {
      throw new ApplicationException("Перенос тарных мест запрещен. Документ выполнен.");
    }

    Map<Long, Long> docPckMap = entityManager
      .createQuery("select e from LeverageDocumentPackageEntity e " +
        "where e.document.id = :id and e.logisticsorderPackage is not null", LeverageDocumentPackageEntity.class)
      .setParameter("id", documentId)
      .getResultStream().collect(Collectors.toMap(pck -> pck.getLogisticsorderPackage().getId(), EntityBase::getId, (f, s) -> f));

    LeverageDocumentPackage docPck;
    List<LogisticsOrderPackages> loPckList = StormEntity.asList(LogisticsOrderPackages.class, null, "",
      new Search().eqUnquoted("!logisticsorder_id", logisticsorderId));
    if (loPckList.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN, "Нет тарных мест для переноса.");
      return;
    }
    for (LogisticsOrderPackages loPck : loPckList) {
      if (docPckMap.containsKey(loPck.id)) {
        docPck = StormEntity.findByID(LeverageDocumentPackage.class, docPckMap.get(loPck.id));
        docPck.str_code = loPck.str_code;
        docPck.container_id = loPck.container_id;
        docPck.dim_length = loPck.dim_length;
        docPck.dim_width = loPck.dim_width;
        docPck.dim_height = loPck.dim_height;
        docPck.net_weight = loPck.net_weight;
        docPck.gross_weight = loPck.gross_weight;
        docPck.paid_weight = loPck.paid_weight;
        docPck.qty = loPck.qty;
      } else {
        docPck = copyEntity(loPck, new LeverageDocumentPackage(), mef -> true);
        docPck.document_id = documentId;
        docPck.logisticsorderPackage_id = loPck.id;
        docPck.number = null;
      }
      StormResult res = docPck.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    usr.createMessage(UserMessageLevel.INFO, "Данные тарных мест перенесены.");
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void messageToCustomer(Long documentId, UserBase usr) {
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, documentId);
    if (document == null) {
      return;
    }
    List<LogisticsOrderEntity> orders = document.getLogisticsOrders();
    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    for (LogisticsOrderEntity lo : orders) {
      ObjectMessage msg = new ObjectMessage();
      msg.objectId = lo.getId();
      msg.me_id = me.id;
      msg.messageType = ObjectMessageType.NOTIFICATION.name();
      msg.subject = String.format("Ожидаемая отгрузка на %s по заявке №%s",
        document.getDatePromisedEnd().toLocalDate().format(DateTimeFormatter.ofPattern("dd.MM.uuuu")), lo.getCode());
      msg.body = String.format("Перевозка %s экспедитором %s, транспортное средство %s %s, водитель %s %s",
        ScmoTools.coalesce(lo.getShipmentName(), STR_EMPTY),
        document.getContractor() != null ? document.getContractor().getStormSingleString() : STR_EMPTY,
        ScmoTools.coalesce(document.getVehicleMake(), STR_EMPTY),
//        StringUtils.isNotBlank(document.getVehicleNo()) ? ", " + document.getVehicleNo() : STR_EMPTY,
        document.getTransportfleet() != null ? ", " + document.getTransportfleet().getFillVehicleNo() : STR_EMPTY,
//        ScmoTools.coalesce(document.getDriverFullName(), STR_EMPTY),
        document.getDriverContact() == null ? STR_EMPTY : document.getDriverContact().getFillDriverContact(),
        StringUtils.isNotBlank(document.getDriverPhone()) ? ", " + document.getDriverPhone() : STR_EMPTY
      );
      StormResult res = msg.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }

      if (lo.getCreatedById() != null) {
        ObjectMessageRecipient rcpt = new ObjectMessageRecipient();
        rcpt.message_id = msg.getId();
        rcpt.user_id = lo.getCreatedById();
        res = rcpt.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public void findAndAddMetaEntityRef(Long documentId, String documentType, List<MetaEntityRef> refs) {
    refs.clear();
    if (documentId == null) {
      return;
    }
    // Если по какой-то причине тип плеча не подтянулся
    if (documentType == null) {
      LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, documentId);
      if (document == null) {
        return;
      }
      documentType = document.getDocumentType().name();
    }
    LeverageDocument.DOCUMENT_TYPE type = LeverageDocument.DOCUMENT_TYPE.valueOf(documentType);
    MetaEntityRef ref = self.getPublicator(type, documentId);
    if (ref != null) {
      refs.add(ref);
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public void findAndAddMetaEntityRefByLeverage(Long leverageId, List<MetaEntityRef> refs) {
    refs.clear();
    if (leverageId == null) {
      return;
    }
    TransportationLogViewEntity leverage = entityManager.find(TransportationLogViewEntity.class, leverageId);
    if (leverage == null|| leverage.getDocument() == null) {
      return;
    }

    Long documentId = leverage.getJobComponentLogistic().getLastDocument().getId();
    LeverageDocument.DOCUMENT_TYPE documentType = leverage.getJobComponentLogistic().getLastDocument().getDocumentType();

    MetaEntityRef ref = self.getPublicator(documentType, documentId);
    if (ref != null) {
      refs.add(ref);
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public MetaEntityRef getPublicator(LeverageDocument.DOCUMENT_TYPE documentType, Long documentId) {
    if (documentId == null) {
      return null;
    }

    Class<? extends StormEntity> pubClass = getDocumentClass(documentType);

    MetaEntity me = MetaEntity.getForEntityClass(pubClass);
    MetaEntityRef ref = new MetaEntityRef();
    ref.name = me.descr;
    ref.targetEntity_id = me.getId();
    ref.url = Storm.getDetailURL(me, documentId);
    ref.order_num = 10;
    ref.useAsAction = false;
    ref.in_new_tab = true;
    ref.typeDevice = TypeDevice.PC.name();

    return ref;
  }

  private static Class<? extends StormEntity> getDocumentClass(LeverageDocument.DOCUMENT_TYPE documentType) {
    Class<? extends StormEntity> pubClass;
    if (LeverageDocument.DOCUMENT_TYPE.TR.equals(documentType)) {
      pubClass = TransportationDocument.class;
    } else if (LeverageDocument.DOCUMENT_TYPE.MH.equals(documentType)) {
      pubClass = MultipurposeHaulDocument.class;
    } else if (LeverageDocument.DOCUMENT_TYPE.ST.equals(documentType)) {
      pubClass = StoringDocument.class;
    } else if (LeverageDocument.DOCUMENT_TYPE.SH.equals(documentType)) {
      pubClass = ShipmentDocument.class;
    } else {
      pubClass = LeverageDocument.class;
    } //TODO прочие типы документов надо тоже добавить? когда будут для них экраны
    return pubClass;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public Integer calcExecutionTime(Long documentId) {
    Integer ret = null;
    if (ScmoTools.isEmptyId(documentId)) {
      return ret;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, documentId);
    if (document == null || document.getLines() == null || document.getLines().isEmpty()) {
      return ret;
    }
    LocalDateTime dateStart = document.getDateStart();
    LocalDateTime dateCalcStart = document.getDateCalcStart();
    LocalDateTime dateEnd = document.getDateDue();
    LocalDateTime dateCalcEnd = document.getDatePromisedEnd();
    if (dateCalcStart != null && dateCalcEnd != null) {
      ret = (int) Math.ceil((double) ChronoUnit.MINUTES.between(dateCalcStart, dateCalcEnd) / TimeHelper.MINUTES_IN_DAY_LONG);
    } else if (dateStart != null && dateEnd != null) {
      ret = (int) Math.ceil((double) ChronoUnit.MINUTES.between(dateStart, dateEnd) / TimeHelper.MINUTES_IN_DAY_LONG);
    }
    return ret;
  }

  /** {@inheritDoc} */
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  @Override
  public void updateShipperAndReceiverByLines(Long documentId, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId)) {
      return;
    }
    TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, documentId);
    if (document == null || document.getLeverages().isEmpty()) {
      return;
    }
    List<JobComponentLogisticEntity> leverages = document.getLeverages();

    long cntShippers = leverages.stream()
      .map(JobComponentLogisticEntity::getItemLogistic).filter(Objects::nonNull)
      .map(ItemLogisticEntity::getShipper).filter(Objects::nonNull).distinct().count();
    long cntShipperAddresses = leverages.stream()
      .map(JobComponentLogisticEntity::getItemLogistic).filter(Objects::nonNull)
      .map(ItemLogisticEntity::getShipperAddress).filter(Objects::nonNull).distinct().count();
    long cntShipperContacts = leverages.stream()
      .map(jcl -> jcl != null && jcl.getShipperContact() != null ? jcl.getShipperContact().getId() : EMPTY_ID).filter(Objects::nonNull)
      .distinct().count();
    long cntShipperEmails = leverages.stream().map(jcl -> toHashSet(jcl.getShipperEmails())).distinct().count();
    long cntShipperPhones = leverages.stream().map(jcl -> toHashSet(jcl.getShipperPhones())).distinct().count();
    long cntReceivers = leverages.stream().map(JobComponentLogisticEntity::getItemLogistic).filter(Objects::nonNull)
      .map(ItemLogisticEntity::getReceiver).filter(Objects::nonNull).distinct().count();
    long cntReceiverAddresses = leverages.stream().map(JobComponentLogisticEntity::getItemLogistic).filter(Objects::nonNull)
      .map(ItemLogisticEntity::getReceiverAddress).filter(Objects::nonNull).distinct().count();
    long cntReceiverContacts = leverages.stream()
      .map(jcl -> jcl != null && jcl.getReceiverContact() != null ? jcl.getReceiverContact().getId() : EMPTY_ID).filter(Objects::nonNull)
      .distinct().count();
    long cntReceiverEmails = leverages.stream().map(jcl -> toHashSet(jcl.getReceiverEmails())).distinct().count();
    long cntReceiverPhones = leverages.stream().map(jcl -> toHashSet(jcl.getReceiverPhones())).distinct().count();

    Long leverageId = leverages.stream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(EntityBase::getId).findAny().orElse(null);
    JobLeverage leverage = StormEntity.findByIDRO(JobLeverage.class, leverageId);
    TransportationDocument doc = findByID(TransportationDocument.class, documentId);
    if (leverage != null && doc != null) {
      doc.shipper_id = cntShippers == 1 ? leverage.shipper_id : null;
      doc.shipperAddress_id = cntShipperAddresses == 1 ? leverage.shipperAddress_id : null;
      doc.shipperContact_id = cntShipperContacts == 1 ? leverage.shipperContact_id : null;
      doc.shipperEmails_ids = cntShipperEmails == 1 ? leverage.shipperEmails_ids : null;
      doc.shipperPhones_ids = cntShipperPhones == 1 ? leverage.shipperPhones_ids : null;
      doc.receiver_id = cntReceivers == 1 ? leverage.receiver_id : null;
      doc.receiverAddress_id = cntReceiverAddresses == 1 ? leverage.receiverAddress_id : null;
      doc.receiverContact_id = cntReceiverContacts == 1 ? leverage.receiverContact_id : null;
      doc.receiverEmails_ids = cntReceiverEmails == 1 ? leverage.receiverEmails_ids : null;
      doc.receiverPhones_ids = cntReceiverPhones == 1 ? leverage.receiverPhones_ids : null;
      StormResult res = doc.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  private <T> HashSet<T> toHashSet(Set<T> set) {
    return set != null ? new HashSet<>(set) : new HashSet<>();
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public Long getWorkflowStepId(Long documentId, Long toStatusId) {
    Long ret = null;
    if (ScmoTools.isEmptyId(documentId) || ScmoTools.isEmptyId(toStatusId)) {
      return ret;
    }
    LeverageDocumentEntity leverageDocument = entityManager.find(LeverageDocumentEntity.class, documentId);
    if (leverageDocument == null) {
      return ret;
    }
    WorkflowStepEntity enWorkflowStep = leverageDocument.getWorkflowStep();
    if (enWorkflowStep == null) {
      return ret;
    }
    AbstractWorkflowEntity enWorkflow = enWorkflowStep.getWorkflow();
    if (enWorkflow == null) {
      return ret;
    }
    List<WorkflowStepEntity> listWorkflowStepEntity = enWorkflow.getSteps();
    if (listWorkflowStepEntity == null || listWorkflowStepEntity.isEmpty()) {
      return ret;
    }
    WorkflowStepEntity enWorkflowStepEntity = listWorkflowStepEntity.stream()
      .filter((e) -> e.getChangeStatusTo() != null && Objects.equals(e.getChangeStatusTo().getId(), toStatusId))
      .findFirst().orElse(null);
    if (enWorkflowStepEntity == null) {
      StatusEntity enStatus = entityManager.find(StatusEntity.class, toStatusId);
      String msg = String.format("Шаг с переходом на статус \"%s\" не найден в рабочем процессе \"%s\".", enStatus.getName(), enWorkflow.getName());
      log.warn(msg);
      return ret;
    }
    ret = enWorkflowStepEntity.getId();
    return ret;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void recalcLineNumbers(Long documentId, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId)) {
      return;
    }
    LeverageDocumentEntity doc = entityManager.find(LeverageDocumentEntity.class, documentId);
    if (doc == null || doc.getLines() == null || doc.getLines().isEmpty()) {
      return;
    }

    List<LeverageDocumentLineEntity> lines = doc.getLines().stream()
      .sorted(Comparator
        .comparing(m -> ((LeverageDocumentLineEntity) m).getLogisticsOrder() != null
          ? ((LeverageDocumentLineEntity) m).getLogisticsOrder().getId() : null, Comparator.nullsLast(Comparator.naturalOrder()))
        .thenComparing(m -> ((LeverageDocumentLineEntity) m).getId(), Comparator.nullsLast(Comparator.naturalOrder())))
      .collect(Collectors.toList());
    int num = 0;
    for (LeverageDocumentLineEntity line : lines) {
      line.setNumber(++num);
//      entityManager.persist(line);
    }
//    entityManager.flush();
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public <T extends LeverageDocument> boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs, T model) {
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
      documentService.findAndAddMetaEntityRef(model.document_id, model.documentType, refs);
      return true;
    }
    return false;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void allocateServicesAmountByPackageAction(Long bundleId, Long documentId, UserBase usr) {
    allocateServicesAmountByPackage(bundleId, documentId, usr);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void allocateServicesAmountByPackage(Long bundleId, Long documentId, UserBase usr) {
    if (documentId == null && bundleId == null) {
      return;
    }
    BundleEntity bundle;
    LeverageDocumentEntity document = null;
    if (bundleId != null) {
      bundle = entityManager.find(BundleEntity.class, bundleId);
      if (bundle == null) {
        throw new ApplicationException(String.format("Пакет %s не найден.", bundleId));
      }
    } else {
      document = entityManager.find(LeverageDocumentEntity.class, documentId);
      if (document == null) {
        throw new ApplicationException(String.format("Документ исполнения %s не найден.", documentId));
      }
      bundle = document.getBundle();
    }
    boolean isBundle = bundle != null;
    // Стоимость услуг ДИ универсального плеча распределяется пропорционально общему весу БРУТТО.
    // Для ДИ транспортировки согласно виду траспорта.
    boolean byPaidWeight = false;
    if (isBundle || !LeverageDocument.DOCUMENT_TYPE.MH.equals(document.getDocumentType())) {
      Set<Long> ttIds = new HashSet<>();
      if (isBundle) {
        ttIds = bundle.getDocuments().stream()
          .map(LeverageDocumentEntity::getTransportationType).filter(Objects::nonNull)
          .map(EntityBase::getId).collect(Collectors.toSet());
      } else if (document.getTransportationType() != null) {
        ttIds.add(document.getTransportationType().getId());
      }
      ttIds.add(StormEntity.EMPTY_ID);
      byPaidWeight = 0 < entityManager
        .createQuery("select count(e) from TransportationTypeEntity e " +
          "where e.id in (:ids) and e.serviceAllocation = :srvcAlloc", Long.class)
        .setParameter("ids", ttIds)
        .setParameter("srvcAlloc", TransportationType.SERVICE_ALLOCATION.PAID_WEIGHT)
        .getSingleResult();
    }
    Long id = isBundle ? bundle.getId() : documentId;
    Map<Long, Map<Long, BigDecimal>> mapAmountBasicCurrency = calcPackageAmount(id, isBundle, true, byPaidWeight); //<ID LeverageDocumentPackage, Amount>
    Map<Long, Map<Long, BigDecimal>> mapAmount = calcPackageAmount(id, isBundle, false, byPaidWeight); //<ID LeverageDocumentPackage, Amount>
    if (isBundle) {
      for (LeverageDocumentEntity doc : bundle.getDocuments()) {
        Map<Long, Map<Long, BigDecimal>> mapByDocBasicCurrency = calcPackageAmount(doc.getId(), false, true, byPaidWeight);
        mapAmountBasicCurrency = mergeMaps(mapAmountBasicCurrency, mapByDocBasicCurrency);
        Map<Long, Map<Long, BigDecimal>> mapByDoc = calcPackageAmount(doc.getId(), false, false, byPaidWeight);
        mapAmount = mergeMaps(mapAmount, mapByDoc);
      }
    }
    setPackageServicesAmount(mapAmountBasicCurrency, true, usr);
    setPackageServicesAmount(mapAmount, false, usr);
  }

  private static Map<Long, Map<Long, BigDecimal>> mergeMaps(Map<Long, Map<Long, BigDecimal>> map1, Map<Long, Map<Long, BigDecimal>> map2) {
    Map<Long, Map<Long, BigDecimal>> result = new HashMap<>(map1);

    map2.forEach((key, subMap) ->
      result.merge(key, subMap, (subMap1, subMap2) -> {
        Map<Long, BigDecimal> map = new HashMap<>(subMap1);
        subMap2.forEach((subKey, value) -> map.merge(subKey, value, BigDecimal::add));
        return map;
      })
    );

    return result;
  }

  private void setPackageServicesAmount(Map<Long, Map<Long, BigDecimal>> mapAmountByPackage, boolean isBasicCurrency, UserBase usr) {
    if (mapAmountByPackage.isEmpty()) {
      return;
    }

    entityManager
      .createQuery("delete from LeverageDocumentPackageAmountEntity e where e.documentPackage.id in (:ids)")
      .setParameter("ids", mapAmountByPackage.keySet())
      .executeUpdate();

    for (Map.Entry<Long, Map<Long, BigDecimal>> entry : mapAmountByPackage.entrySet()) {
      LeverageDocumentPackageEntity pckEn = entityManager.find(LeverageDocumentPackageEntity.class, entry.getKey());
      assert pckEn != null;
      BigDecimal currAmount = isBasicCurrency ? pckEn.getTotalServicesAmountBasicCurrency() : pckEn.getTotalServicesAmount();
      if (currAmount == null) {
        currAmount = BigDecimal.ZERO;
      }
      BigDecimal amount = entry.getValue().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
      if (currAmount.compareTo(amount) != 0) {
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
          amount = null;
        }
        if (isBasicCurrency) {
          pckEn.setTotalServicesAmountBasicCurrency(amount);
        } else {
          pckEn.setTotalServicesAmount(amount);
        }
        entityManager.merge(pckEn);
      }

      for (Map.Entry<Long, BigDecimal> subentry : entry.getValue().entrySet()) {
        LeverageDocumentPackageAmountEntity docpckAmount = new LeverageDocumentPackageAmountEntity();
        docpckAmount.setDocumentPackage(JPAHelper.getReference(LeverageDocumentPackageEntity.class, entry.getKey(), entityManager));
        docpckAmount.setServiceTypeForVoucher(JPAHelper.getReference(ServiceTypeForVoucherEntity.class, subentry.getKey(), entityManager));
        if (isBasicCurrency) {
          docpckAmount.setTotalServicesAmountBasicCurrency(subentry.getValue());
        } else {
          docpckAmount.setTotalServicesAmount(subentry.getValue());
        }
        entityManager.persist(docpckAmount);
      }
    }
  }

  /**
   * Распределение суммы услуг объекта (Пакет или ДИ) на тарные места этого объекта
   *
   * @param id               ID объекта, для которого распределяется сумма услуг по тарным местам
   * @param isBundle         TRUE - объект Пакет, FALSE - объект ДИ
   * @param useBasicCurrency TRUE - сумма услуг в базовой валюте, FALSE - сумма услуг в валюте Контракта
   * @param byPaidWeight     TRUE - распределение суммы пропорционально платному весу, FALSE - пропорционально общему весу БРУТТО
   * @return Мап &lt;ID тарного места, Мап &lt;ID вида услуг для Актов, Сумма услуг распределенная на тарное место&gt;&gt;
   */
  private Map<Long, Map<Long, BigDecimal>> calcPackageAmount(Long id, boolean isBundle, boolean useBasicCurrency, boolean byPaidWeight) {
    Map<Long, Map<Long, BigDecimal>> ret = new HashMap<>();
    Search search = new Search();
    if (isBundle) {
      search.eqUnquoted("bundle_id", id);
    } else {
      search.eqUnquoted("document_id", id);
    }

    List<LeverageDocumentPackage> pcks = LeverageDocumentPackage.asList(LeverageDocumentPackage.class, null, null, search.clone());
    if (pcks == null) {
      return ret;
    }

    Map<Long, BigDecimal> serviceTotalAmountMap = getServiceTotalAmountBasicCurrency(search.clone(), isBundle, useBasicCurrency);

    BigDecimal sumWeight = pcks.stream()
      .map(l -> byPaidWeight ? l.paid_weight : l.total_gross_weight).filter(Objects::nonNull)
      .reduce(BigDecimal.ZERO, BigDecimal::add);

    int i = 0;
    for (LeverageDocumentPackage pck : pcks) {
      i++;

      Map<Long, BigDecimal> subMap = new HashMap<>(); //Мап <ID вида услуг для Актов, Сумма услуг распределенная на тарное место>
      BigDecimal weight = byPaidWeight ? pck.paid_weight : pck.total_gross_weight;

      for (Map.Entry<Long, BigDecimal> entry : serviceTotalAmountMap.entrySet()) {
        BigDecimal serviceAmount = entry.getValue();
        BigDecimal total_amount;
        if (i == pcks.size()) {
          BigDecimal otherAmount = ret.values().stream()
            .map(map -> map.get(entry.getKey())).filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
          total_amount = serviceAmount.subtract(otherAmount);
        } else {
          BigDecimal coef = sumWeight.compareTo(BigDecimal.ZERO) > 0
            ? serviceAmount.divide(sumWeight, 8, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;
          total_amount = weight.multiply(coef).setScale(2, RoundingMode.HALF_DOWN);
        }
        subMap.put(entry.getKey(), total_amount);
      }

      ret.put(pck.id, subMap);
    }
    return ret;
  }

  /**
   * Расчет сумм услуг объекта (Пакет или ДИ) в разрезе Видов услуг для Актов
   *
   * @param search           фильтр для поиска услуг объекта
   * @param isBundle         TRUE - объект Пакет, FALSE - объект ДИ
   * @param useBasicCurrency TRUE - сумма услуг в базовой валюте, FALSE - сумма услуг в валюте Контракта
   * @return Мап &lt;ID вида услуг для Актов, Сумма услуг по объекту&gt;
   */
  private Map<Long, BigDecimal> getServiceTotalAmountBasicCurrency(Search search, boolean isBundle, boolean useBasicCurrency) {
    if (isBundle) {
      return StormEntity.asStream(ServiceOfBundle.class, null, null, search)
        .filter(l -> (useBasicCurrency ? l.total_amount_basic_currency : l.total_amount) != null)
        .collect(Collectors.groupingBy(
          s -> s.service_id == null
            ? EMPTY_ID
            : Optional
            .ofNullable(entityManager.find(ServiceEntity.class, s.service_id))
            .map(ServiceEntity::getServiceTypeForVoucher)
            .map(EntityBase::getId).orElse(EMPTY_ID),
          Collectors.mapping(s -> useBasicCurrency ? s.total_amount_basic_currency : s.total_amount,
            Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
    }
    return StormEntity.asStream(LeverageDocumentService.class, null, null, search)
      .filter(l -> (useBasicCurrency ? l.total_amount_basic_currency : l.total_amount) != null)
      .collect(Collectors.groupingBy(
        s -> s.service_id == null
          ? EMPTY_ID
          : Optional
          .ofNullable(entityManager.find(ServiceEntity.class, s.service_id))
          .map(ServiceEntity::getServiceTypeForVoucher)
          .map(EntityBase::getId).orElse(EMPTY_ID),
        Collectors.mapping(s -> useBasicCurrency ? s.total_amount_basic_currency : s.total_amount,
          Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
  }

}
