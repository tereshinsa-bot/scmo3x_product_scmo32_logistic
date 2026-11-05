package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.ITransportationDocumentExchangeService;
import ru.rightstep.logistic.components.api.exchange.models.DangerClassesModel;
import ru.rightstep.logistic.components.api.exchange.models.TransportationDocumentModel;
import ru.rightstep.logistic.components.api.exchange.models.root.TransportationDocumentRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.DangerClassesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;

import jakarta.persistence.EntityManager;
import java.beans.PropertyDescriptor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Сервис загрузки Транспорт
 */
@Service(TransportationDocumentRoot.NAME)
public class TransportationDocumentExchangeService extends AbstractObjectExchangeService<TransportationDocumentRoot, TransportationDocumentModel> implements ITransportationDocumentExchangeService {

  @Override
  public Long createElement(TransportationDocumentModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getCode())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"code"}, locale));
    }

    TransportationDocument m = new TransportationDocument();
    m.str_code = element.getCode();
    m.amount = element.getAmount();
    m.arrivalArea_id = element.getArrivalArea_id();
    m.bundle_id = element.getBundle_id();
    m.bundleSequence = element.getBundleSequence();
    m.bundleStatus_id = element.getBundleStatus_id();
    m.contract_id = element.getContract_id();
    m.mainContract_id = element.getMainContract_id();
    m.topContractId = element.getTopContractId();
    m.contractor_id = element.getContractor_id();
    m.contractorContact_id = element.getContractorContact_id();
    m.contractormandate_id = element.getContractormandate_id();
    m.contractorNotification = element.getContractorNotification();
    m.contractorNotificationDate = element.getContractorNotificationDate();
    m.contractorOrderNumber = element.getContractorOrderNumber();
    m.contractorsignatory_id = element.getContractorsignatory_id();
    m.created_at = element.getCreated_at();
    m.currency_id = element.getCurrency_id();
    m.dateActualEnd = element.getDateActualEnd();
    m.dateActualStart = element.getDateActualStart();
    m.dateCalcEnd = element.getDateCalcEnd();
    m.dateCalcStart = element.getDateCalcStart();
    m.dateDocumentReceipt = element.getDateDocumentReceipt();
    m.dateDue = element.getDateDue();
    m.dateStart = element.getDateStart();
    m.dateWaybill = element.getDateWaybill();
    m.deliveryArea_id.setValLocal(element.getDepartureArea_id());
    m.departureArea_id = element.getDepartureArea_id();
    m.description = element.getDescription();
    m.documentReceipt = element.getDocumentReceipt();
    m.documentsReceived = element.getDocumentsReceived();
    m.do_not_tilt = element.getDo_not_tilt();
    m.driverContact_id = element.getDriverContact_id();
    m.driverPassportData = element.getDriverPassportData();
    m.driverPassportNumber = element.getDriverPassportNumber();
    m.driverPassportSeries = element.getDriverPassportSeries();
    m.executionTime = element.getExecutionTime();
    m.foreman_id = element.getForeman_id();
    m.foremanmandate_id = element.getForemanmandate_id();
    m.foremansignatory_id = element.getForemansignatory_id();
    m.fragile = element.getFragile();
    m.inHouseExecution = element.getInHouseExecution();
    m.reportWorkDone = element.getReportWorkDone();
    m.note = element.getNote();
    m.number_of_packages = element.getNumber_of_packages();
    m.number_stacking_tiers = element.getNumber_stacking_tiers();
    m.ownTransport = element.getOwnTransport();
    m.prevStatus_id = element.getPrevStatus_id();
    m.priceconfirmed = element.getPriceconfirmed();
    m.prone_to_broke = element.getProne_to_broke();
    m.receiverAddress_id = element.getReceiverAddress_id();
    m.receiverContact_id = element.getReceiverContact_id();
    m.receiverCountry_id = element.getReceiverCountry_id();
    m.receiver_id = element.getReceiver_id();
    m.services_currency_id = element.getServices_currency_id();
    m.services_total_amount = element.getServices_total_amount();
    m.servicesTotalAmount = element.getServicesTotalAmount();
    m.servicesTotalAmountBasicCurrency = element.getServicesTotalAmountBasicCurrency();
    m.shipperAddress_id = element.getShipperAddress_id();
    m.shipperContact_id = element.getShipperContact_id();
    m.shipperCountry_id = element.getShipperCountry_id();
    m.shipper_id = element.getShipper_id();
    m.shippingArea_id.setValLocal(element.getShippingArea_id());
    m.shippingStockNode_id = element.getShippingStockNode_id();
    m.status_id = element.getStatus_id();
    m.storingStockNode_id = element.getStoringStockNode_id();
    m.temperature_max = element.getTemperature_max();
    m.temperature_min = element.getTemperature_min();
    m.transportationType_id = element.getTransportationType_id();
    m.transportfleet_id = element.getTransportfleet_id();
    m.vehicleMake = element.getVehicleMake();
    m.waybill = element.getWaybill();

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = m.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
    return m.id;
  }

  @Override
  public void updateElement(TransportationDocumentModel element, Long id, Long appId, Long userId) throws Exception {
    TransportationDocument m = StormEntity.findByID(TransportationDocument.class, id);
    if (m == null) {
      return;
    }

    User usr = StormEntity.findByID(User.class, userId);
    Locale locale = Locale.getDefault();

    List<MetaEntityField> mefs = StormEntity.getEntityColumns(m.getClass(), usr, m.id, null, null);
    Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));

    Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

    setValIfAvail(mefMap.get("str_code"), m, element, pdMap.get("code"));
    setValIfAvail(mefMap.get("amount"), m, element, pdMap.get("amount"));
    setValIfAvail(mefMap.get("arrivalArea_id"), m, element, pdMap.get("arrivalArea_id"));
    setValIfAvail(mefMap.get("bundle_id"), m, element, pdMap.get("bundle_id"));
    setValIfAvail(mefMap.get("bundleSequence"), m, element, pdMap.get("bundleSequence"));
    setValIfAvail(mefMap.get("bundleStatus_id"), m, element, pdMap.get("bundleStatus_id"));
    setValIfAvail(mefMap.get("contract_id"), m, element, pdMap.get("contract_id"));
    setValIfAvail(mefMap.get("mainContract_id"), m, element, pdMap.get("mainContract_id"));
    setValIfAvail(mefMap.get("topContractId"), m, element, pdMap.get("topContractId"));
    setValIfAvail(mefMap.get("contractor_id"), m, element, pdMap.get("contractor_id"));
    setValIfAvail(mefMap.get("contractorContact_id"), m, element, pdMap.get("contractorContact_id"));
    setValIfAvail(mefMap.get("contractormandate_id"), m, element, pdMap.get("contractormandate_id"));
    setValIfAvail(mefMap.get("contractorNotification"), m, element, pdMap.get("contractorNotification"));
    setValIfAvail(mefMap.get("contractorNotificationDate"), m, element, pdMap.get("contractorNotificationDate"));
    setValIfAvail(mefMap.get("contractorOrderNumber"), m, element, pdMap.get("contractorOrderNumber"));
    setValIfAvail(mefMap.get("contractorsignatory_id"), m, element, pdMap.get("contractorsignatory_id"));
    setValIfAvail(mefMap.get("currency_id"), m, element, pdMap.get("currency_id"));
    setValIfAvail(mefMap.get("dateActualEnd"), m, element, pdMap.get("dateActualEnd"));
    setValIfAvail(mefMap.get("dateActualStart"), m, element, pdMap.get("dateActualStart"));
    setValIfAvail(mefMap.get("dateCalcEnd"), m, element, pdMap.get("dateCalcEnd"));
    setValIfAvail(mefMap.get("dateCalcStart"), m, element, pdMap.get("dateCalcStart"));
    setValIfAvail(mefMap.get("dateDocumentReceipt"), m, element, pdMap.get("dateDocumentReceipt"));
    setValIfAvail(mefMap.get("dateDue"), m, element, pdMap.get("dateDue"));
    setValIfAvail(mefMap.get("dateStart"), m, element, pdMap.get("dateStart"));
    setValIfAvail(mefMap.get("dateWaybill"), m, element, pdMap.get("dateWaybill"));
    setValIfAvail(mefMap.get("deliveryArea_id"), m, element, pdMap.get("deliveryArea_id"));
    setValIfAvail(mefMap.get("departureArea_id"), m, element, pdMap.get("departureArea_id"));
    setValIfAvail(mefMap.get("description"), m, element, pdMap.get("description"));
    setValIfAvail(mefMap.get("documentReceipt"), m, element, pdMap.get("documentReceipt"));
    setValIfAvail(mefMap.get("documentsReceived"), m, element, pdMap.get("documentsReceived"));
    setValIfAvail(mefMap.get("do_not_tilt"), m, element, pdMap.get("do_not_tilt"));
    setValIfAvail(mefMap.get("driverContact_id"), m, element, pdMap.get("driverContact_id"));
    setValIfAvail(mefMap.get("driverPassportData"), m, element, pdMap.get("driverPassportData"));
    setValIfAvail(mefMap.get("driverPassportNumber"), m, element, pdMap.get("driverPassportNumber"));
    setValIfAvail(mefMap.get("driverPassportSeries"), m, element, pdMap.get("driverPassportSeries"));
    setValIfAvail(mefMap.get("executionTime"), m, element, pdMap.get("executionTime"));
    setValIfAvail(mefMap.get("foreman_id"), m, element, pdMap.get("foreman_id"));
    setValIfAvail(mefMap.get("foremanmandate_id"), m, element, pdMap.get("foremanmandate_id"));
    setValIfAvail(mefMap.get("foremansignatory_id"), m, element, pdMap.get("foremansignatory_id"));
    setValIfAvail(mefMap.get("fragile"), m, element, pdMap.get("fragile"));
    setValIfAvail(mefMap.get("inHouseExecution"), m, element, pdMap.get("inHouseExecution"));
    setValIfAvail(mefMap.get("reportWorkDone"), m, element, pdMap.get("reportWorkDone"));
    setValIfAvail(mefMap.get("note"), m, element, pdMap.get("note"));
    setValIfAvail(mefMap.get("number_of_packages"), m, element, pdMap.get("number_of_packages"));
    setValIfAvail(mefMap.get("number_stacking_tiers"), m, element, pdMap.get("number_stacking_tiers"));
    setValIfAvail(mefMap.get("ownTransport"), m, element, pdMap.get("ownTransport"));
    setValIfAvail(mefMap.get("prevStatus_id"), m, element, pdMap.get("prevStatus_id"));
    setValIfAvail(mefMap.get("priceconfirmed"), m, element, pdMap.get("priceconfirmed"));
    setValIfAvail(mefMap.get("prone_to_broke"), m, element, pdMap.get("prone_to_broke"));
    setValIfAvail(mefMap.get("receiverAddress_id"), m, element, pdMap.get("receiverAddress_id"));
    setValIfAvail(mefMap.get("receiverContact_id"), m, element, pdMap.get("receiverContact_id"));
    setValIfAvail(mefMap.get("receiverCountry_id"), m, element, pdMap.get("receiverCountry_id"));
    setValIfAvail(mefMap.get("receiver_id"), m, element, pdMap.get("receiver_id"));
    setValIfAvail(mefMap.get("services_currency_id"), m, element, pdMap.get("services_currency_id"));
    setValIfAvail(mefMap.get("services_total_amount"), m, element, pdMap.get("services_total_amount"));
    setValIfAvail(mefMap.get("servicesTotalAmount"), m, element, pdMap.get("servicesTotalAmount"));
    setValIfAvail(mefMap.get("servicesTotalAmountBasicCurrency"), m, element, pdMap.get("servicesTotalAmountBasicCurrency"));
    setValIfAvail(mefMap.get("shipperAddress_id"), m, element, pdMap.get("shipperAddress_id"));
    setValIfAvail(mefMap.get("shipperContact_id"), m, element, pdMap.get("shipperContact_id"));
    setValIfAvail(mefMap.get("shipperCountry_id"), m, element, pdMap.get("shipperCountry_id"));
    setValIfAvail(mefMap.get("shipper_id"), m, element, pdMap.get("shipper_id"));
    setValIfAvail(mefMap.get("shippingArea_id"), m, element, pdMap.get("shippingArea_id"));
    setValIfAvail(mefMap.get("shippingStockNode_id"), m, element, pdMap.get("shippingStockNode_id"));
    setValIfAvail(mefMap.get("status_id"), m, element, pdMap.get("status_id"));
    setValIfAvail(mefMap.get("storingStockNode_id"), m, element, pdMap.get("storingStockNode_id"));
    setValIfAvail(mefMap.get("temperature_max"), m, element, pdMap.get("temperature_max"));
    setValIfAvail(mefMap.get("temperature_min"), m, element, pdMap.get("temperature_min"));
    setValIfAvail(mefMap.get("transportationType_id"), m, element, pdMap.get("transportationType_id"));
    setValIfAvail(mefMap.get("transportfleet_id"), m, element, pdMap.get("transportfleet_id"));
    setValIfAvail(mefMap.get("vehicleMake"), m, element, pdMap.get("vehicleMake"));
    setValIfAvail(mefMap.get("waybill"), m, element, pdMap.get("waybill"));

    m.checkRequiredFields(usr, locale);

    StormResult res = m.save(usr, true, false, null);
    if (!res.wasSuccessful()){
      throw new ApplicationException(res);
    }
  }

  @Override
  public void afterFillModelList(Long appId, EntityManager em, List<? extends EntityBase> lstE, List<? extends TransportationDocumentModel> lstM) {
    super.afterFillModelList(appId, em, lstE, lstM);
    Map<Long, TransportationDocumentModel> modelMap = lstM.stream().collect(Collectors.toMap(m -> m.getId(), Function.identity()));
    List<Long> ids = new ArrayList<>(modelMap.keySet());
    Map<Long, TransportationDocument> tds = TransportationDocument.asStream(TransportationDocument.class, null, null, new Search().in("id", ids))
        .collect(Collectors.toMap(m -> m.getId(), Function.identity()));
    Map<Long, List<Object[]>> hEs = em.createQuery("select e.id, h from TransportationDocumentEntity e join e.lines l join l.jobComponentLogistic.jcLogView.logisticsorder.hazardClass h where e.id in (:ids)", Object[].class)
        .setParameter("ids", ids).getResultStream()
        .collect(Collectors.groupingBy((o) -> (Long) o[0]));
    for (EntityBase ent : lstE) {
      TransportationDocumentEntity tdE = (TransportationDocumentEntity) ent;
      TransportationDocumentModel model = modelMap.get(tdE.getId());
      if (model != null) {
        TransportationDocument td = tds.get(tdE.getId());
        if (td != null) {
          model.setLogisticsorder_packages_volume(td.logisticsorder_packages_volume);
          model.setLogisticsorder_packages_total_gross_weight(td.logisticsorder_packages_total_gross_weight);
          model.setTemperature_max(td.temperature_max);
          model.setTemperature_min(td.temperature_min);
          model.setLogisticsorder_shipments(td.logisticsorder_shipments);
          model.setForeman_mlmNode_view_site_contractor_id(td.foreman_mlmNode_site_contractor_id);
          model.setNumber_of_packages(td.number_of_packages);
          model.setCurrency_id(td.currency_id);
          model.setAmount(td.amount);
          if (hEs.get(tdE.getId()) != null) {
            List<DangerClassesModel> hMs = new ArrayList<>();
            for (Object[] o : hEs.get(tdE.getId())) {
              DangerClassesModel hModel = dataSource.entity2Model((DangerClassesEntity) o[1], DangerClassesModel.class, null, null, em);
              hMs.add(hModel);
            }
            model.setHazard_classes(hMs);
          }
        }
      }
    }
  }

  @Override
  public Class<TransportationDocumentRoot> getRootModelClass() {
    return TransportationDocumentRoot.class;
  }

  @Override
  public Class<TransportationDocumentModel> getDataClass() {
    return TransportationDocumentModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return TransportationDocumentEntity.class;
  }
}
