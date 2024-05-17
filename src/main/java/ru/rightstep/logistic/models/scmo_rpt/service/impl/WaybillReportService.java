package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.WaybillModel;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service(WaybillReportService.RPT_CODE)
public class WaybillReportService extends AbstractReportDataService<WaybillModel> {

  public static final String RPT_CODE = "Waybill";

  @Override
  protected List<? extends WaybillModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {
    Long docId = (Long) params.get("id");
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    TransportationDocument docStorm = TransportationDocumentLine.findByID(TransportationDocument.class, docId);

    if (doc == null || docStorm == null) {
      return null;
    }

    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", docId));

    List<WaybillModel> data = new ArrayList<>();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    LocalDateTime dateCalcEnd = docStorm.dateCalcEnd != null ? docStorm.dateCalcEnd : docStorm.getDateCalcEndEarliestLeverage();

    if (docStorm.shipper_id == null && docStorm.receiver_id == null) {
      for (TransportationDocumentLine line : lines) {
        SystemParams systemParams = SystemParams.obtainRO();
        Long currency_id = line.currency_id != null ? line.currency_id : systemParams.currency_id;
        CurrencyEntity currency = entityManager.find(CurrencyEntity.class, currency_id);

        WaybillModel model = new WaybillModel();
        model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
        model.setNowDate(LocalDateTime.now().format(formatter));
        model.setDocNumber(doc.getCode());
        model.setIsExpeditor(doc.getOwnTransport() != null ? doc.getOwnTransport() : false);
        model.setContractorRequisites(docStorm.findContractorNameAndTaxpayerNumberAndLegalAddress());
        model.setForemanRequisites(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getForemanRequisites(doc));
        model.setContractName(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getContractName(doc, formatter));
        model.setReceiverRequisites(line.findReceiverNameAndTaxpayerNumberAndLegalAddress());
        model.setReceiverAddress(line.findReceiverAddress());
        model.setShipmentNames(line.shipment_name);
        model.setContainerPlaceTypeAndQtyPackages(line.findContainerPlaceTypeQtyPackages());
        model.setCargoCharacteristics(line.findCargoCharacteristics(getContractorOrderNumberWithDate(docStorm)));
        model.setCargoAmountAndCurrency(line.findAmount() + ", " + currency.getCodeEn());
        model.setInvoicesName(docStorm.findInvoicesNames());
        model.setRouteAndDeliveryTime(getRouteAndDeliveryTime(line));
        model.setForemanContact(docStorm.fillForemanContact());
        model.setTemperatureMinMax(getTemperatureMinMax(docStorm));
        model.setDriverContact(getDriverContact(docStorm, doc));
        model.setVehicleMake(docStorm.vehicleMake);
        model.setVehicleNo(docStorm.vehicleNo);
        model.setShipperRequisites(docStorm.findShipperNameAndTaxpayerNumberAndLegalAddress());
        model.setShipperRequisites2(docStorm.findShipperNameAndTaxpayerNumber());
        model.setShipperAddress(docStorm.findFullAddress(line.shipperAddress_id));
        model.setDateCalcStart(getDateCalcStart(docStorm, formatter));
        model.setReceiverActualAddress(docStorm.findFullAddress(docStorm.receiverAddress_id));
        model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : null);
        model.setTotalGrossWeightWithContractorOrder(getTotalGrossWeightWithContractorOrderName(line, docStorm));
        model.setTotalGrossWeight(getTotalGrossWeight(line));
        model.setQtyPackages(line.qtyPackages != null ? line.qtyPackages.toString() : "0");
        model.setDriverFullName(docStorm.driverFullName);

        data.add(model);
      }
    } else {
      CurrencyEntity currency = getCurrency(lines);
      BigDecimal cargoAmount = BigDecimal.ZERO;
      List<String> shipmentNames = new ArrayList<>();

      for (TransportationDocumentLine line : lines) {
        shipmentNames.add(line.shipmentName);
        cargoAmount = cargoAmount.add(getAmountByCurrency(currency, line));
      }

      WaybillModel model = new WaybillModel();
      model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
      model.setNowDate(LocalDateTime.now().format(formatter));
      model.setDocNumber(doc.getCode());
      model.setIsExpeditor(doc.getOwnTransport() != null ? doc.getOwnTransport() : false);
      model.setContractorRequisites(docStorm.findContractorNameAndTaxpayerNumberAndLegalAddress());
      model.setForemanRequisites(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getForemanRequisites(doc));
      model.setContractName(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getContractName(doc, formatter));
      model.setReceiverRequisites(docStorm.findRecieverNameAndTaxpayerNumberAndLegalAddress());
      model.setReceiverAddress(docStorm.findFullAddress(docStorm.receiverAddress_id));
      model.setShipmentNames(shipmentNames.stream().distinct().collect(Collectors.joining("\n")));
      model.setContainerPlaceTypeAndQtyPackages(docStorm.findContainerPlaceTypeQtyPackages());
      model.setCargoCharacteristics(getCargoCharacteristics(docStorm));
      model.setCargoAmountAndCurrency(currency != null ? decimalFormatter.format(cargoAmount) + ", " + currency.getCodeEn() : null);
      model.setInvoicesName(docStorm.findInvoicesNames());
      model.setRouteAndDeliveryTime(getRouteAndDeliveryTime(docStorm));
      model.setForemanContact(docStorm.fillForemanContact());
      model.setTemperatureMinMax(getTemperatureMinMax(docStorm));
      model.setDriverContact(getDriverContact(docStorm, doc));
      model.setVehicleMake(docStorm.vehicleMake);
      model.setVehicleNo(docStorm.vehicleNo);
      model.setShipperRequisites(docStorm.findShipperNameAndTaxpayerNumberAndLegalAddress());
      model.setShipperRequisites2(docStorm.findShipperNameAndTaxpayerNumber());
      model.setShipperAddress(docStorm.findFullAddress(docStorm.shipperAddress_id));
      model.setDateCalcStart(getDateCalcStart(docStorm, formatter));
      model.setReceiverActualAddress(docStorm.findFullAddress(docStorm.receiverAddress_id));
      model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : null);
      model.setTotalGrossWeightWithContractorOrder(getTotalGrossWeightWithContractorOrderName(docStorm));
      model.setTotalGrossWeight(getTotalGrossWeight(docStorm));
      model.setQtyPackages(docStorm.findTotalQtyPackages().toString());
      model.setDriverFullName(docStorm.driverFullName);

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
    String code = "";
    String contractClass = "";
    String date = "";
    String contractSiteContractor = "";
    String receiverName = receiver != null ? String.format("\"%s\"", receiver.getName()) : "";
    if (contract != null) {
      code = contract.getCode() != null ? contract.getCode() : "";
      contractClass = contract.getContractClass() != null ? contract.getContractClass().getStormSingleString() : "";
      date = contract.getContractDate() != null ? "от " + contract.getContractDate().format(formatter) + " г." : "";
      contractSiteContractor = contract.getSite() != null && contract.getSite().getContractor() != null
              ? String.format("\"%s\"", contract.getSite().getContractor().getName()) : "";
    }
    return String.format("%s %s %s между %s и %s", contractClass, code, date, receiverName, contractSiteContractor);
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

  private CurrencyEntity getCurrency(List<TransportationDocumentLine> lines) {
    CurrencyEntity currency;
    Long currency_id = null;
    for (TransportationDocumentLine line : lines) {
      if (currency_id == null) {
        currency_id = line.currency_id;
      } else if (!currency_id.equals(line.currency_id)) {
        currency_id = null;
        break;
      }
    }
    if (currency_id != null) {
      currency = entityManager.find(CurrencyEntity.class, currency_id);
    } else {
      currency = entityManager.createQuery("select e from CurrencyEntity e where e.code =:code", CurrencyEntity.class)
              .setParameter("code", CurrencyEntity.Codes.RUB)
              .getResultStream().findAny().orElse(null);
    }

    return currency;
  }

  private BigDecimal getAmountByCurrency(CurrencyEntity currency, TransportationDocumentLine line) {
    if (currency.getCode().equals(CurrencyEntity.Codes.RUB)){
      return line.amount_basic_currency != null ? line.amount_basic_currency : BigDecimal.ZERO;
    } else {
      return line.amount != null ? line.amount : BigDecimal.ZERO;
    }
  }

  private String getDeliveryDays(TransportationDocument docStorm) {
    int executionTime = 0;
    LocalDateTime dateCalcStart = docStorm.findDateCalcStart();
    LocalDateTime dateCalcEnd = docStorm.dateCalcEnd != null ? docStorm.dateCalcEnd : docStorm.getDateCalcEndEarliestLeverage();
    LocalDateTime dateStart = docStorm.getDateStartEarliestLeverage();
    LocalDateTime dateDue = docStorm.getDateDueEarliestLeverage();
    if (dateCalcStart != null && dateCalcEnd != null) {
      executionTime = (int) Math.ceil(ChronoUnit.MINUTES.between(dateCalcStart, dateCalcEnd) / 60.0 / 24.0);
    } else if (dateStart != null && dateDue != null) {
      executionTime = (int) Math.ceil(ChronoUnit.MINUTES.between(dateStart, dateDue) / 60.0 / 24.0);
    }
    return String.valueOf(executionTime);
  }

  private String getDeliveryDays(TransportationDocumentLine line) {
    int executionTime = 0;
    LocalDateTime dateCalcStart = line.dateCalcStart;
    LocalDateTime dateCalcEnd = line.dateCalcEnd;
    LocalDateTime dateStart = line.dateStart;
    LocalDateTime dateDue = line.dateDue;
    if (dateCalcStart != null && dateCalcEnd != null) {
      executionTime = (int) Math.ceil(ChronoUnit.MINUTES.between(dateCalcStart, dateCalcEnd) / 60.0 / 24.0);
    } else if (dateStart != null && dateDue != null) {
      executionTime = (int) Math.ceil(ChronoUnit.MINUTES.between(dateStart, dateDue) / 60.0 / 24.0);
    }
    return String.valueOf(executionTime);
  }

  private String getRouteAndDeliveryTime(TransportationDocumentLine line) {
    return String.format("%s,\n срок доставки груза %s д.", line.findRoute(), getDeliveryDays(line));
  }

  private String getRouteAndDeliveryTime(TransportationDocument docStorm) {
    return String.format("%s,\n срок доставки груза %s д.", docStorm.findRoute(), getDeliveryDays(docStorm));
  }

  private String getDriverContact(TransportationDocument docStorm, TransportationDocumentEntity doc) {
    StringBuilder builder = new StringBuilder();
    if (doc.getDriverFullName() != null) {
      builder.append(doc.getDriverFullName());
    }
    if (doc.getDriverFullName() != null && docStorm.driverPhone != null) {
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

  private String getCargoCharacteristics(TransportationDocument docStorm) {
    StringBuilder totalCargoCharacteristics = new StringBuilder();
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    DecimalFormat decimalFormatterVolume = new DecimalFormat("###,##0.000");
    List<LeverageDocumentPackageEntity> packs = entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                    "where p.document.id =:docId", LeverageDocumentPackageEntity.class)
            .setParameter("docId", docStorm.id)
            .getResultList();
    LinkedList<LeverageDocumentPackageEntity> lst = new LinkedList<>(packs);
    while (!lst.isEmpty()) {
      LeverageDocumentPackageEntity pack = lst.poll();
      List<LeverageDocumentPackageEntity> packsLike = lst.stream()
              .filter(packInternal -> Objects.equals(packInternal.getContainer(), pack.getContainer()))
              .filter(packInternal -> Objects.equals(packInternal.getGrossWeight(), pack.getGrossWeight()))
              .filter(packInternal -> Objects.equals(packInternal.getDimHeight(), pack.getDimHeight()))
              .filter(packInternal -> Objects.equals(packInternal.getDimLength(), pack.getDimLength()))
              .filter(packInternal -> Objects.equals(packInternal.getDimWidth(), pack.getDimWidth()))
              .collect(Collectors.toList());
      lst.removeIf(packsLike::contains);
      packsLike.add(pack);

      int qtyPackages = packsLike.stream().mapToInt(LeverageDocumentPackageEntity::getQty).sum();
      BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth().setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight().setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      String totalVolume = decimalFormatterVolume.format((length.divide(BigDecimal.valueOf(1000), RoundingMode.UP))
              .multiply(width.divide(BigDecimal.valueOf(1000), RoundingMode.UP))
              .multiply(height.divide(BigDecimal.valueOf(1000), RoundingMode.UP))
              .multiply(BigDecimal.valueOf(qtyPackages)).setScale(3, RoundingMode.UP));
      String lengthString = decimalFormatter.format(length);
      String widthString = decimalFormatter.format(width);
      String heightString = decimalFormatter.format(height);
      String dimensions = String.format("%s мм х %s мм х %s мм x", lengthString, widthString, heightString);
      String totalGrossWeight = decimalFormatter.format(packsLike.stream().map(LeverageDocumentPackageEntity::getTotalGrossWeight).filter(Objects::nonNull)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
      String totalNetWeight = decimalFormatter.format(packsLike.stream().map(LeverageDocumentPackageEntity::getTotalNetWeight).filter(Objects::nonNull)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO));

      String cargoCharacteristics = String.format("%s кг (нетто) / %s кг (брутто) ; %s %s мест; объем: %s м³\n",
              totalNetWeight, totalGrossWeight, dimensions, qtyPackages, totalVolume);

      totalCargoCharacteristics.append(cargoCharacteristics);
    }

    totalCargoCharacteristics.append("\n");
    totalCargoCharacteristics.append(getContractorOrderNumberWithDate(docStorm));
    return totalCargoCharacteristics.toString();
  }

  private String getContractorOrderNumberWithDate(TransportationDocument docStorm) {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    return String.format("(На основании Поручения Экспедитору № %s от %s г.)",
            docStorm.contractorOrderNumber != null ? docStorm.contractorOrderNumber : "-", LocalDateTime.now().format(formatter));
  }

  private String getTotalGrossWeightWithContractorOrderName(TransportationDocument docStorm) {
    String totalGrossWeight = getTotalGrossWeight(docStorm);
    String contractorOrderNumber = getContractorOrderNumberWithDate(docStorm);
    return String.format("%s\n %s", totalGrossWeight, contractorOrderNumber);
  }

  private String getTotalGrossWeightWithContractorOrderName(TransportationDocumentLine line, TransportationDocument docStorm) {
    String totalGrossWeight = getTotalGrossWeight(line);
    String contractorOrderNumber = getContractorOrderNumberWithDate(docStorm);
    return String.format("%s\n %s", totalGrossWeight, contractorOrderNumber);
  }

  private String getTotalGrossWeight(TransportationDocument docStorm) {
    DecimalFormat decimalFormatterVolume = new DecimalFormat("###,##0.000");
    String totalGrossWeight = decimalFormatterVolume.format(docStorm.findTotalGrossWeight());
    return String.format("Общий вес брутто %s кг", totalGrossWeight);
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


}
