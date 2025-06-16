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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceOfBundleEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentService;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceOfBundle;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.logistic.models.scmo_ppm.service.VoucherLogisticService;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageLinkEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusService;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;

@Service(BundleService.NAME)
public class BundleServiceImpl extends ServiceCommon implements BundleService {

  @Autowired
  private IDataSource ds;

  @Autowired
  private StatusService statusService;

  @Autowired
  private VoucherLogisticService voucherLogisticService;


  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteEmptyBundles(List<Long> bundleIds, UserBase usr) {
    if (bundleIds == null || bundleIds.isEmpty()) {
      return;
    }
    StormResult res;
    Long obsoleteStatusId = statusService.getObsoleteStatusId();
    // Удалить пустые пакеты
    List<BundleEntity> budles = bundleIds.stream()
      .filter(Objects::nonNull)
      .map(id -> entityManager.find(BundleEntity.class, id)).filter(Objects::nonNull)
      .peek(b -> entityManager.refresh(b)) //если ДИ удалили из Пакета в этой же транзакции, то список ДИ может быть не пуст
      .filter(b -> b.getDocuments() == null || b.getDocuments().isEmpty())
      .collect(Collectors.toList());
    for (BundleEntity bundleE : budles) {
      Bundle bundle = ds.entity2Model(bundleE, Bundle.class, null, null, entityManager);
      if (needObsoleteBundle(bundle.id)) {
        bundle.status_id = obsoleteStatusId;
        res = bundle.save(usr, true, false, null);
      } else {
        res = bundle.delete(usr, true, false, null);
      }
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void combineTransportationDocumentsIntoBundle(Long bundleId, List<Long> documentIds, UserBase usr) {
    if (ScmoTools.isEmptyId(bundleId) || documentIds == null || documentIds.isEmpty()) {
      return;
    }
    BundleEntity bundleE = entityManager.find(BundleEntity.class, bundleId);
    if (bundleE == null) {
      throw new ApplicationException(String.format("Не найден Пакет с ID=%s.", bundleId));
    }
    List<LeverageDocumentEntity> documents = documentIds.stream()
      .map(docId -> entityManager.find(LeverageDocumentEntity.class, docId))
      .collect(Collectors.toList());
    long cntForemans = documents.stream()
      .map(LeverageDocumentEntity::getForeman).filter(Objects::nonNull)
      .map(EntityBase::getId).distinct().count();
    if (cntForemans > 1) {
      throw new ApplicationException("Объединение в пакет Документов Исполнения с разными исполнителями невозможно.");
    }
    long cnt = documents.stream()
      .map(LeverageDocumentEntity::getServicesCurrency).filter(Objects::nonNull)
      .map(EntityBase::getId).distinct().count();
    if (cnt > 1) {
      throw new ApplicationException("Объединение в пакет Документов Исполнения с разными валютами услуг невозможно.");
    }
    cnt = documents.stream()
      .map(LeverageDocumentEntity::getContractor).filter(Objects::nonNull)
      .map(EntityBase::getId).distinct().count();
    if (cnt > 1) {
      throw new ApplicationException("Объединение в пакет Документов Исполнения с разными ТЭК невозможно.");
    }
    cnt = documents.stream()
      .map(LeverageDocumentEntity::getContract).filter(Objects::nonNull)
      .map(EntityBase::getId).distinct().count();
    if (cnt > 1) {
      throw new ApplicationException("Объединение в пакет Документов Исполнения с разными договорами ТЭК невозможно.");
    }
    documents.stream()
      .filter(doc -> doc != null && doc.getStatus() != null && doc.getStatus().getIsObsolete())
      .findAny().ifPresent(b -> {
        throw new ApplicationException("Нельзя добавлять в Пакет ДИ транспортировки в статусе Аннулирован.");
      });
    documents.stream()
      .map(LeverageDocumentEntity::getBundle)
      .filter(b -> b != null && b.getStatus() != null && b.getStatus().getIsCompleted())
      .findAny().ifPresent(b -> {
        throw new ApplicationException("Нельзя объединять ДИ транспортировки из выполненного Пакета.");
      });

    Set<Long> service2ContractIds = new HashSet<>();
    if (bundleE.getServices() != null) {
      service2ContractIds = bundleE.getServices().stream()
        .map(ServiceOfBundleEntity::getService2Contract).filter(Objects::nonNull)
        .map(EntityBase::getId)
        .collect(Collectors.toSet());
    }

    StormResult res;
    Bundle bundle = ds.entity2Model(bundleE, Bundle.class, null, null, entityManager);
    Integer num = bundleE.getDocuments().stream()
      .map(LeverageDocumentEntity::getBundleSequence).filter(Objects::nonNull).max(Integer::compareTo).orElse(0);
    Set<Long> oldBundleIds = new HashSet<>();

    for (Long docId : documentIds) {
      TransportationDocument doc = StormEntity.findByID(TransportationDocument.class, docId);
      if (doc != null) {
        if (!bundleId.equals(doc.bundle_id)) {
          oldBundleIds.add(doc.bundle_id);

          // Перенести документ в Пакет
          doc.bundle_id = bundleId;
          doc.contractor_id = bundle.contractor_id;
          doc.contract_id = bundle.contract_id;
          doc.contractorOrderNumber = bundle.contractorOrderNumber;
          doc.contractorNotification = bundle.contractorNotification;
          doc.contractorNotificationDate = doc.contractorNotification != null && doc.contractorNotification ? LocalDateTime.now() : doc.contractorNotificationDate;
          doc.contractorContact_id = bundle.contractorContact_id;
          doc.contractorPhones_ids = bundle.contractorPhones_ids;
          doc.contractorEmails_ids = bundle.contractorEmails_ids;
          doc.contractorsignatory_id = bundle.contractorsignatory_id;
          doc.contractormandate_id = bundle.contractormandate_id;
          doc.driverContact_id = bundle.driverContact_id;
          doc.driverPhones_ids = bundle.driverPhones_ids;
          doc.transportfleet_id = bundle.transportfleet_id;
          doc.foreman_id = bundle.foreman_id;
          doc.foremansignatory_id = bundle.foremansignatory_id;
          doc.foremanmandate_id = bundle.foremanmandate_id;
          doc.documentReceipt = bundle.documentReceipt;
          doc.dateDocumentReceipt = bundle.dateDocumentReceipt;
          doc.bundleSequence = ++num;
          doc.updateBundle = false;
          doc.contractorNotificationDate = bundle.contractorNotificationDate;
          res = doc.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }

        // Перенести услуги в Пакет
        List<LeverageDocumentService> docServices = doc.lstLeverageDocumentService();
        for (LeverageDocumentService docService : docServices) {
          if (!service2ContractIds.contains(docService.service2Contract_id)) {
            ServiceOfBundle bundleService = new ServiceOfBundle();
            bundleService.bundle_id = bundleId;
            bundleService.service2Contract_id = docService.service2Contract_id;
            bundleService.qty = docService.qty;
            bundleService.date_due_prepayment = docService.date_due_prepayment;
            bundleService.date_due_postpayment = docService.date_due_postpayment;
            bundleService.cost = docService.cost;
            bundleService.priceconfirmed = docService.priceconfirmed;
            bundleService.comment = docService.comment;
            res = bundleService.save(usr, true, false, null);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res);
            }
            service2ContractIds.add(docService.service2Contract_id);
          }

          res = docService.delete(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }
      }

    }

    deleteEmptyBundles(new ArrayList<>(oldBundleIds), usr);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void removeTransportationDocumentFromBundle(Long documentId, UserBase usr) {
    TransportationDocument doc = StormEntity.findByID(TransportationDocument.class, documentId);
    if (doc == null || doc.bundle_id == null) {
      return;
    }
    BundleEntity bundle = entityManager.find(BundleEntity.class, doc.bundle_id);
    if (bundle == null || bundle.getDocuments().size() < 2) {
      return;
    }
    if (bundle.getDocuments().size() == 2) {
      Long lastDocId = bundle.getDocuments().stream()
        .map(EntityBase::getId).filter(id -> !id.equals(documentId)).findAny().orElse(null);
      // Перенести услуги в последний оставшийся в Пакете ДИ
      List<ServiceOfBundle> services = StormEntity.asList(ServiceOfBundle.class, usr, "",
        new Search().eqUnquoted("bundle_id", bundle.getId()));
      for (ServiceOfBundle bundleService : services) {
        LeverageDocumentService docService = new LeverageDocumentService();
        docService.document_id = lastDocId;
        docService.service2Contract_id = bundleService.service2Contract_id;
        docService.qty = bundleService.qty;
        docService.date_due_prepayment = bundleService.date_due_prepayment;
        docService.date_due_postpayment = bundleService.date_due_postpayment;
        docService.cost = bundleService.cost;
        docService.priceconfirmed = bundleService.priceconfirmed;
        docService.comment = bundleService.comment;
        StormResult res = docService.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }

        res = bundleService.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }
    doc.bundle_id = null;
    doc.updateBundle = true;
    StormResult res = doc.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public boolean needObsoleteBundle(Long objectId) {
    // Есть сообщения
    boolean toObsolete = entityManager
      .createQuery("select e.id from ObjectMessageEntity e where e.objectId = :objectId", Long.class)
      .setParameter("objectId", objectId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    // Есть вложения
    toObsolete = toObsolete || entityManager
      .createQuery("select e.id from FileToEntityBaseEntity e where e.entityId = :entityId", Long.class)
      .setParameter("entityId", objectId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    return toObsolete;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void saveObjectMessageLink(ObjectMessage objectMessage, Set<BundleEntity> bundles) {
    if (bundles == null || bundles.isEmpty()) {
      return;
    }
    ObjectMessageEntity msg = entityManager.getReference(ObjectMessageEntity.class, objectMessage.getId());
    Long meId = MetaEntity.getForEntityClass(Bundle.class).getId();
    StormMetaEntity me = entityManager.getReference(StormMetaEntity.class, meId);
    for (BundleEntity bundle : bundles) {
      ObjectMessageLinkEntity link = new ObjectMessageLinkEntity();
      link.setMessage(msg);
      link.setMe(me);
      link.setObjectId(bundle.getId());
      entityManager.persist(link);
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs, Bundle model) {
    return false;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void completeBundle(Long bundleId, UserBase usr) {
    Bundle bundle = StormEntity.findByID(Bundle.class, bundleId);
    if (bundle == null || !TRUE.equals(bundle.priceconfirmed) ) {
      return;
    }
    Long statusCompletedId = StormCache.findIDByStr(Status.class, Status.COMPLETED); //statusService.getProcessingStatusId();
    if (statusCompletedId == null) {
      throw new ApplicationException(LangRU.get(StatusTransition.ERR_STATUS_COMPLETED));
    }
    if (statusCompletedId.equals(bundle.status_id)) {
      return;
    }

    BundleEntity bundleE = entityManager.find(BundleEntity.class, bundleId);
    boolean docsUnCompleted = bundleE.getDocuments().stream()
      .anyMatch(doc -> doc.getStatus() == null || !doc.getStatus().getIsCompleted());
    if (!docsUnCompleted) {
      bundle.status_id = statusCompletedId;
      StormResult res = bundle.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      voucherLogisticService.syncBundleVoucherLines(bundleId, usr);
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void uncompleteBundle(Long bundleId, UserBase usr) {
    Bundle bundle = StormEntity.findByID(Bundle.class, bundleId);
    if (bundle == null || TRUE.equals(bundle.priceconfirmed)) {
      return;
    }
    Status status = StormEntity.findByID(Status.class, bundle.status_id);
    if (status == null || !status.is_completed) {
      return;
    }
    Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING); //statusService.getProcessingStatusId();
    if (statusProcessingId == null) {
      throw new ApplicationException(LangRU.get(StatusTransition.ERR_STATUS_PROCESSING));
    }

    bundle.status_id = statusProcessingId;
    StormResult res = bundle.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
  }

}
