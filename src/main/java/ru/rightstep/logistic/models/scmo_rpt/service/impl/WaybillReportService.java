package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_rpt.service.models.WaybillModel;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service(WaybillReportService.RPT_CODE)
public class WaybillReportService extends AbstractReportDataService<WaybillModel> {

  public static final String RPT_CODE = "Waybill";

  @Override
  protected List<? extends WaybillModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {
    Long id = (Long) params.get("id");

    List<WaybillModel> data = new ArrayList<>();

    BundleEntity bundle = entityManager.find(BundleEntity.class, id);
    List<Long> docIds = new ArrayList<>();

    if (bundle == null) {
      docIds.add(id);
    } else {
      docIds = bundle.getDocuments() != null ? bundle.getDocuments().stream().map(EntityBase::getId).collect(Collectors.toList()) : Collections.emptyList();
    }

    for (Long docId : docIds) {
      data.addAll(getDocData(docId));
    }

    return data;
  }

  private List<WaybillModel> getDocData(Long id) {
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, id);
    TransportationDocument docStorm = TransportationDocumentLine.findByID(TransportationDocument.class, id);
    List<WaybillModel> data = new ArrayList<>();
    if (doc == null || docStorm == null) {
      return data;
    }

    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", id));

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    LocalDateTime dateCalcEnd = docStorm.dateCalcEnd != null ? docStorm.dateCalcEnd : docStorm.findDateCalcEnd();

    for (TransportationDocumentLine line : lines) {
      SystemParams systemParams = SystemParams.obtainRO();
      Long currency_id = line.currency_id != null ? line.currency_id : systemParams.currency_id;
      CurrencyEntity currency = entityManager.find(CurrencyEntity.class, currency_id);

      WaybillModel model = new WaybillModel();
      model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
      model.setNowDate(getNowDate(docStorm, formatter));
      model.setDocNumber(getDocNumber(docStorm));
      model.setDocTrNumber(docStorm.str_code);
      model.setIsExpeditor(doc.getOwnTransport() != null && doc.getContractorNotification() != null && !doc.getOwnTransport() && doc.getContractorNotification());
      model.setContractorRequisites(getContractorRequisites(docStorm));
      model.setForemanRequisites(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getForemanRequisites(doc));
      model.setContractName(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getContractName(doc, formatter));
      model.setReceiverRequisites(line.findReceiverNameAndTaxpayerNumberAndLegalAddress());
      model.setReceiverAddress(line.findReceiverAddress());
      model.setShipmentNames(line.shipmentName);
      model.setContainerPlaceTypeAndQtyPackages(line.findContainerPlaceTypeQtyPackages());
      model.setCargoCharacteristics(line.findCargoCharacteristics(getContractorOrderNumberWithDate(docStorm)));
      model.setCargoAmountAndCurrency(line.findAmount() + ", " + currency.getCodeEn());
      model.setInvoicesName(docStorm.findInvoicesNames());
      model.setRouteAndDeliveryTime(getRouteAndDeliveryTime(line, docStorm));
      model.setForemanContact(docStorm.fillForemanContact());
      model.setTemperatureMinMax(getTemperatureMinMax(docStorm));
      model.setDriverContact(getDriverContact(docStorm, doc));
      model.setVehicleMake(docStorm.vehicleMake);
      model.setVehicleNo(docStorm.fillVehicleNo());
      model.setShipperRequisites(line.findShipperNameAndTaxpayerNumberAndLegalAddress());
      model.setShipperRequisites2(line.findShipperNameAndTaxpayerNumber());
      model.setShipperAddress(docStorm.findFullAddress(line.shipperAddress_id));
      model.setDateCalcStart(getDateCalcStart(docStorm, formatter));
      model.setReceiverActualAddress(docStorm.findFullAddress(docStorm.receiverAddress_id));
      model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : null);
      model.setTotalGrossWeightWithContractorOrder(getTotalGrossWeightWithContractorOrderName(line, docStorm));
      model.setTotalGrossWeight(getTotalGrossWeight(line));
      model.setQtyPackages(line.qtyPackages != null ? line.qtyPackages.toString() : "0");
      model.setDriverFullName(docStorm.fillDriverContact());

      data.add(model);
    }

    return data;
  }

  private String getFullLegalAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  private String getContractName(TransportationDocumentEntity doc, DateTimeFormatter formatter) {
    ContractEntity contract = doc.getContract();
    ContractorEntity receiver = doc.getContractor();
    String code = null;
    String contractClass = null;
    String date = null;
    String contractSiteContractor = null;
    String receiverName = receiver != null ? String.format("\"%s\"", receiver.getName()) : null;
    if (contract != null) {
      code = contract.getCode() != null ? contract.getCode() : "";
      contractClass = contract.getContractClass() != null ? contract.getContractClass().getStormSingleString() : "";
      date = contract.getContractDate() != null ? "от " + contract.getContractDate().format(formatter) + " г." : "";
      contractSiteContractor = contract.getSite() != null && contract.getSite().getContractor() != null
              ? String.format("\"%s\"", contract.getSite().getContractor().getName()) : "";
    }
    StringBuilder sb = new StringBuilder();
    if (contractClass != null) {
      sb.append(contractClass);
    }
    if (code != null) {
      sb.append(" ").append(code);
    }
    if (date != null) {
      sb.append(" ").append(date);
    }
    if (receiverName != null && contractSiteContractor != null) {
      sb.append(" между ").append(receiverName).append(" и ").append(contractSiteContractor);
    }
    return sb.toString();
  }

  private String getForemanRequisites(TransportationDocumentEntity doc) {
    ContractorEntity foreman = getForemanContractor(doc);
    return getRequisites(foreman);
  }

  private String getRequisites(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    if (name != null) {
      builder.append(name);
    }
    if (taxpayerNumber != null) {
      builder.append("\n").append(taxpayerNumber);
    }
    if (legalAddress != null) {
      builder.append("\n").append(legalAddress);
    }

    return builder.toString();
  }

  private ContractorEntity getForemanContractor(TransportationDocumentEntity doc) {
    EmployeeEntity foreman = doc.getForeman();
    return foreman != null
            && foreman.getMlmNode() != null
            && foreman.getMlmNode().getSite() != null ? foreman.getMlmNode().getSite().getContractor() : null;
  }

  private String getDeliveryDays(TransportationDocument docStorm) {
    ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
    Integer days = serviceLeverageDocument.calcExecutionTime(docStorm.id);
    return days != null ? String.valueOf(days) : null;
  }

  private String getRouteAndDeliveryTime(TransportationDocumentLine line, TransportationDocument docStorm) {
    return String.format("%s,\n срок доставки груза %s д.", line.findRoute(), getDeliveryDays(docStorm));
  }

  private String getDriverContact(TransportationDocument docStorm, TransportationDocumentEntity doc) {
    StringBuilder builder = new StringBuilder();
    String driverFullName = (doc.getDriverContact() == null ? null : doc.getDriverContact().getFillDriverContact());
    if (driverFullName != null) {
      builder.append(driverFullName);
    }
    if (driverFullName != null && docStorm.driverPhone != null) {
      builder.append(", тел. ");
    }
    if (docStorm.driverPhone != null) {
      builder.append(docStorm.driverPhone);
    }
    return builder.toString();
  }

  private String getTemperatureMinMax(TransportationDocument docStorm) {
    List<LogisticsOrderEntity> logisticsOrders = docStorm.findLogisticsOrders();
    String temperatureMin = docStorm.findTemperatureMin(logisticsOrders) != null ? "Минимальная температура, °C: " + docStorm.findTemperatureMin(logisticsOrders).toPlainString() : null;
    String temperatureMax = docStorm.findTemperatureMax(logisticsOrders) != null ? "Максимальная температура, °C: " + docStorm.findTemperatureMax(logisticsOrders).toPlainString() : null;
    StringBuilder builder = new StringBuilder();
    if (temperatureMin != null) {
      builder.append(temperatureMin);
    }
    if (temperatureMin != null && temperatureMax != null) {
      builder.append(", \n");
    }
    if (temperatureMax != null) {
      builder.append(temperatureMax);
    }
    return builder.toString();
  }

  private String getContractorOrderNumberWithDate(TransportationDocument docStorm) {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    return String.format("(На основании Поручения Экспедитору № %s от %s г.)",
            docStorm.contractorOrderNumber != null ? docStorm.contractorOrderNumber : "-", LocalDateTime.now().format(formatter));
  }

  private String getTotalGrossWeightWithContractorOrderName(TransportationDocumentLine line, TransportationDocument docStorm) {
    String totalGrossWeight = getTotalGrossWeight(line);
    String contractorOrderNumber = getContractorOrderNumberWithDate(docStorm);
    return String.format("%s\n %s", totalGrossWeight, contractorOrderNumber);
  }

  private String getTotalGrossWeight(TransportationDocumentLine line) {
    DecimalFormat decimalFormatterVolume = new DecimalFormat("###,##0.000");
    String totalGrossWeight = decimalFormatterVolume.format(line.grossWeight != null ? line.grossWeight : BigDecimal.ZERO);
    return String.format("Общий вес брутто %s кг", totalGrossWeight);
  }

  @Override
  public String getReportFileName(ScmoReport scmoReport, Map<String, Object> params) {
    Long docId = (Long) params.get("id");
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    if (doc == null) {
      return super.getReportFileName(scmoReport, params);
    }
    return scmoReport.name + "_" + doc.getCode();
  }

  protected String getDateCalcStart(TransportationDocument docStorm, DateTimeFormatter formatter) {
    LocalDateTime dateCalcStart = docStorm.findDateCalcStart();
    return dateCalcStart != null ? dateCalcStart.format(formatter) : null;
  }

  protected String getContractorRequisites(TransportationDocument docStorm) {
    return docStorm.findContractorNameAndTaxpayerNumberAndLegalAddress();
  }

  protected String getNowDate(TransportationDocument docStorm, DateTimeFormatter formatter) {
    return LocalDateTime.now() != null ? LocalDateTime.now().format(formatter) : null;
  }

  protected String getDocNumber(TransportationDocument docStorm) {
    return docStorm.str_code;
  }
}
