package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.ITransportationDocumentExchangeService;
import ru.rightstep.logistic.components.api.exchange.models.BundleModel;
import ru.rightstep.logistic.components.api.exchange.models.TransportationDocumentModel;
import ru.rightstep.logistic.components.api.exchange.models.root.BundleRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;

import jakarta.persistence.EntityManager;
import java.beans.PropertyDescriptor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Сервис загрузки Пакет
 */
@Service(BundleRoot.NAME)
public class BundleExchangeService extends AbstractObjectExchangeService<BundleRoot, BundleModel> {

  @Autowired
  private ITransportationDocumentExchangeService transportationDocumentExchangeService;

  @Override
  protected Long createElement(BundleModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getCode())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"code"}, locale));
    }

    Bundle m = new Bundle();
    m.str_code = element.getCode();
    m.contractor_id = element.getContractor_id();
    m.contract_id = element.getContract_id();
    m.mainContract_id = element.getMainContract_id();
    m.contractor_id = element.getContractor_id();
    m.contractorContact_id = element.getContractorContact_id();
    m.contractormandate_id = element.getContractormandate_id();
    m.contractorNotification = element.getContractorNotification();
    m.contractorNotificationDate = element.getContractorNotificationDate();
    m.contractorOrderNumber = element.getContractorOrderNumber();
    m.contractorsignatory_id = element.getContractorsignatory_id();
    m.dateActualEnd = element.getDateActualEnd();
    m.dateActualStart = element.getDateActualStart();
    m.dateDue = element.getDateDue();
    m.dateStart = element.getDateStart();
    m.dateWaybill = element.getDateWaybill();
    m.driverContact_id = element.getDriverContact_id();
    m.foreman_id = element.getForeman_id();
    m.foremanmandate_id = element.getForemanmandate_id();
    m.foremansignatory_id = element.getForemansignatory_id();
    m.ownTransport = element.getOwnTransport();
    m.priceconfirmed = element.getPriceconfirmed();
    m.receiverAddress_id = element.getReceiverAddress_id();
    m.receiver_id = element.getReceiver_id();
    m.reportWorkDone = element.getReportWorkDone();
    m.shipperAddress_id = element.getShipperAddress_id();
    m.shipper_id = element.getShipper_id();
    m.status_id = element.getStatus_id();
    m.transportfleet_id = element.getTransportfleet_id();
    m.waybill = element.getWaybill();

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = m.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }

    if (element.getDocuments()!=null){
      for (TransportationDocumentModel td:element.getDocuments()){
        if (td.getId() != null) {
          TransportationDocument mef = StormEntity.findByID(TransportationDocument.class, td.getId());
          if(mef!=null && !mef.bundle_id.equals(m.getId()))
            throw new ApplicationException(String.format("Невозможно привязать к новому пакету {id=%d} документы от другого пакета {id=%d}",m.getId(), mef.bundle_id));
        } else {
          td.setBundle_id(m.getId());
          Long td_id = transportationDocumentExchangeService.createElement(td, 0, appId, userId);
          if (td_id != null && td_id > 0)
            exchangeService.mapKeys(appId, TransportationDocumentEntity.class, td_id, td.getExtKey(), td.getMapToKey());
        }
      }
    }

    return m.id;
  }

  @Override
  protected void updateElement(BundleModel element, Long id, Long appId, Long userId) throws Exception {
    Bundle m = StormEntity.findByID(Bundle.class, id);
    if (m == null) {
      return;
    }

    User usr = StormEntity.findByID(User.class, userId);
    Locale locale = Locale.getDefault();

    List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
    Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));

    Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

    setValIfAvail(mefMap.get("str_code"), m, element, pdMap.get("code"));
    setValIfAvail(mefMap.get("contractor_id"), m, element, pdMap.get("contractor_id"));
    setValIfAvail(mefMap.get("contract_id"), m, element, pdMap.get("contract_id"));
    setValIfAvail(mefMap.get("mainContract_id"), m, element, pdMap.get("mainContract_id"));
    setValIfAvail(mefMap.get("contractorContact_id"), m, element, pdMap.get("contractorContact_id"));
    setValIfAvail(mefMap.get("contractormandate_id"), m, element, pdMap.get("contractormandate_id"));
    setValIfAvail(mefMap.get("contractorNotification"), m, element, pdMap.get("contractorNotification"));
    setValIfAvail(mefMap.get("contractorNotificationDate"), m, element, pdMap.get("contractorNotificationDate"));
    setValIfAvail(mefMap.get("contractorOrderNumber"), m, element, pdMap.get("contractorOrderNumber"));
    setValIfAvail(mefMap.get("contractorsignatory_id"), m, element, pdMap.get("contractorsignatory_id"));
    setValIfAvail(mefMap.get("dateActualEnd"), m, element, pdMap.get("dateActualEnd"));
    setValIfAvail(mefMap.get("dateActualStart"), m, element, pdMap.get("dateActualStart"));
    setValIfAvail(mefMap.get("dateDue"), m, element, pdMap.get("dateDue"));
    setValIfAvail(mefMap.get("dateStart"), m, element, pdMap.get("dateStart"));
    setValIfAvail(mefMap.get("dateWaybill"), m, element, pdMap.get("dateWaybill"));
    setValIfAvail(mefMap.get("driverContact_id"), m, element, pdMap.get("driverContact_id"));
    setValIfAvail(mefMap.get("foreman_id"), m, element, pdMap.get("foreman_id"));
    setValIfAvail(mefMap.get("foremanmandate_id"), m, element, pdMap.get("foremanmandate_id"));
    setValIfAvail(mefMap.get("foremansignatory_id"), m, element, pdMap.get("foremansignatory_id"));
    setValIfAvail(mefMap.get("ownTransport"), m, element, pdMap.get("ownTransport"));
    setValIfAvail(mefMap.get("priceconfirmed"), m, element, pdMap.get("priceconfirmed"));
    setValIfAvail(mefMap.get("receiverAddress_id"), m, element, pdMap.get("receiverAddress_id"));
    setValIfAvail(mefMap.get("receiver_id"), m, element, pdMap.get("receiver_id"));
    setValIfAvail(mefMap.get("reportWorkDone"), m, element, pdMap.get("reportWorkDone"));
    setValIfAvail(mefMap.get("shipperAddress_id"), m, element, pdMap.get("shipperAddress_id"));
    setValIfAvail(mefMap.get("shipper_id"), m, element, pdMap.get("shipper_id"));
    setValIfAvail(mefMap.get("status_id"), m, element, pdMap.get("status_id"));
    setValIfAvail(mefMap.get("transportfleet_id"), m, element, pdMap.get("transportfleet_id"));
    setValIfAvail(mefMap.get("waybill"), m, element, pdMap.get("waybill"));

    m.checkRequiredFields(usr, locale);

    StormResult res = m.save(usr, true, false, null);
    if (!res.wasSuccessful()){
      throw new ApplicationException(res);
    }

    if (element.getDocuments()!=null){
      for (TransportationDocumentModel td:element.getDocuments()){
        if (td.getId() != null)
          transportationDocumentExchangeService.updateElement(td, td.getId() , appId, userId);
        else {
          td.setBundle_id(m.getId());
          Long td_id = transportationDocumentExchangeService.createElement(td, 0, appId, userId);
          if (td_id != null && td_id > 0)
            exchangeService.mapKeys(appId, TransportationDocumentEntity.class, td_id, td.getExtKey(), td.getMapToKey());
        }
      }
    }
  }

  @Override
  protected void afterFillModelList(Long appId, EntityManager em, List<? extends EntityBase> lstE, List<? extends BundleModel> lstM) {
    super.afterFillModelList(appId, em, lstE, lstM);
    Map<Long, BundleModel> modelMap = lstM.stream().collect(Collectors.toMap(m->m.getId(), Function.identity()));
    List<Long> ids = new ArrayList<>(modelMap.keySet());
    if (ids.isEmpty()) {return;}
    Map<Long, List<TransportationDocumentEntity>> tdEs = em.createQuery("select e from TransportationDocumentEntity e where e.bundle.id in (:ids)", TransportationDocumentEntity.class)
        .setParameter("ids", ids).getResultStream()
        .collect(Collectors.groupingBy(o -> o.getBundle().getId()));

    for (EntityBase ent : lstE) {
      BundleEntity b = (BundleEntity) ent;
      BundleModel bModel = modelMap.get(b.getId());
      if (bModel != null) {
        List<TransportationDocumentEntity> tdEl = tdEs.get(b.getId());
        if (tdEl != null) {
          List<TransportationDocumentModel> tdMs = new ArrayList<>();
          for (TransportationDocumentEntity tdE : tdEl) {
            TransportationDocumentModel tdModel = dataSource.entity2Model(tdE, TransportationDocumentModel.class, null, null, em);
            tdModel.setBundle_id(null); //чтобы не выводилось лишнего - они и так будут в подчиненных элементах
            tdMs.add(tdModel);
          }
          transportationDocumentExchangeService.afterFillModelList(appId, em, tdEl, tdMs);
          bModel.setDocuments(tdMs);
        }
      }
    }
  }

  @Override
  public Class<BundleRoot> getRootModelClass() {
    return BundleRoot.class;
  }

  @Override
  public Class<BundleModel> getDataClass() {
    return BundleModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return BundleEntity.class;
  }
}
