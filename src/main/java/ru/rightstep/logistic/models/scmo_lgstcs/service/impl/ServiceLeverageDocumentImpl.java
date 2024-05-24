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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageType;
import ru.rightstep.scmo.models.scmo_adm.*;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessageRecipient;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_EMPTY;
import static ru.rightstep.scmo.storm.base.StormEntity.copyEntity;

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
    List<LogisticsOrderEntity> orders = entityManager
      .createQuery("select distinct lo from TransportationLogViewEntity e " +
        "join e.logisticsorder lo " +
        "where e.document.id = :docId " +
        "  and e.jobComponentLogistic.extensionType = :type", LogisticsOrderEntity.class)
      .setParameter("docId", documentId)
      .setParameter("type", LEVERAGE)
      .getResultList();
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
        StringUtils.isNotBlank(document.getVehicleNo()) ? ", " + document.getVehicleNo() : STR_EMPTY,
        ScmoTools.coalesce(document.getDriverFullName(), STR_EMPTY),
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
  public void findAndAddMetaEntityRefByLeverage(Long leverageId, String leverageType, List<MetaEntityRef> refs) {
/*TODO переделать с учетом, что у плеча м.б. несколько ДИ. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
    refs.clear();
    if (leverageId == null) {
      return;
    }
    TransportationLogViewEntity leverage = entityManager.find(TransportationLogViewEntity.class, leverageId);
    if (leverage == null || leverage.getDocument() == null) {
      return;
    }

    // Если по какой-то причине тип плеча не подтянулся
    if (leverageType == null) {
      if (leverage.getItemLogistic() != null && leverage.getItemLogistic().getServiceType() != null &&
        leverage.getItemLogistic().getServiceType().getLeverageType() != null) {
        leverageType = leverage.getItemLogistic().getServiceType().getLeverageType().name();
      }
    }

    LeverageDocument.DOCUMENT_TYPE documentType = null;
    if (ServiceType.LEVERAGE_TYPE.TRANSPORT.name().equals(leverageType)) {
      documentType = LeverageDocument.DOCUMENT_TYPE.TR;
    } else if (ServiceType.LEVERAGE_TYPE.MULTIPURPOSE.name().equals(leverageType)) {
      documentType = LeverageDocument.DOCUMENT_TYPE.MH;
    } else if (ServiceType.LEVERAGE_TYPE.STORING.name().equals(leverageType)) {
      documentType = LeverageDocument.DOCUMENT_TYPE.ST;
    } //TODO прочие типы плечей надо тоже добавить? когда будут для них экраны

    MetaEntityRef ref = self.getPublicator(documentType, leverage.getDocument().getId());
    if (ref != null) {
      refs.add(ref);
    }
*/
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public MetaEntityRef getPublicator(LeverageDocument.DOCUMENT_TYPE documentType, Long documentId) {
    if (documentId == null) {
      return null;
    }

    Class<? extends StormEntity> pubClass = getaDocumentClass(documentType);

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
    JobComponentLogisticEntity earliestLeverage = LeverageDocument.findEarliestLeverage(document.getLeverages());
    LocalDateTime dateStart = earliestLeverage.getJobcomponent().getDateStart();
    LocalDateTime dateCalcStart = earliestLeverage.getJobcomponent().getDateCalcStart();
    LocalDateTime dateEnd = earliestLeverage.getJobcomponent().getDateDue();
    LocalDateTime dateCalcEnd = document.getDatePromisedEnd();
    if (dateCalcStart != null && dateCalcEnd != null) {
      ret = (int) Math.ceil(ChronoUnit.MINUTES.between(dateCalcStart, dateCalcEnd) / 60.0 / 24.0);
    } else if (dateStart != null && dateEnd != null) {
      ret = (int) Math.ceil(ChronoUnit.MINUTES.between(dateStart, dateEnd) / 60.0 / 24.0);
    }
    return ret;
  }

  private static Class<? extends StormEntity> getaDocumentClass(LeverageDocument.DOCUMENT_TYPE documentType) {
    Class<? extends StormEntity> pubClass;
    if (LeverageDocument.DOCUMENT_TYPE.TR.equals(documentType)) {
      pubClass = TransportationDocument.class;
    } else if (LeverageDocument.DOCUMENT_TYPE.MH.equals(documentType)) {
      pubClass = MultipurposeHaulDocument.class;
    } else if (LeverageDocument.DOCUMENT_TYPE.ST.equals(documentType)) {
      pubClass = StoringDocument.class;
    } else {
      pubClass = LeverageDocument.class;
    } //TODO прочие типы документов надо тоже добавить? когда будут для них экраны
    return pubClass;
  }

}
