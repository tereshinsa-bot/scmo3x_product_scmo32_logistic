package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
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
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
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
    ContractEntity contract = doc.getContract();
    ContractorEntity shipper = doc.getShipper();
    ContractorEntity receiver = doc.getReceiver();
//    Character checkmark = '\u2713';
    CurrencyEntity currency = getCurrency(lines);
    BigDecimal cargoAmount = BigDecimal.ZERO;
    List<String> shipmentNames = new ArrayList<>();

    for (TransportationDocumentLine line : lines) {
      shipmentNames.add(line.shipmentName);
      cargoAmount = cargoAmount.add(getAmountByCurrency(currency, line));
    }

    WaybillModel model = new WaybillModel();
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
    model.setDocNumber(doc.getCode());
//    model.setIsExpeditor(doc.getOwnTransport() != null && doc.getOwnTransport() ? String.valueOf(checkmark) : null);
    model.setIsExpeditor(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : "+");
    model.setContractorRequisites(getContractorRequisites(doc));
    model.setForemanName(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getForemanName(doc));
    model.setForemanRequisites(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getForemanRequisites(doc));
    model.setContractName(contract != null ? contract.getName() : null);
    model.setReceiverRequisites(docStorm.findRecieverNameAndTaxpayerNumber());
    model.setReceiverAddress(getFullAddress(docStorm.receiverAddress_id));
    model.setShipmentNames(shipmentNames.stream().distinct().collect(Collectors.joining("\n")));
    model.setContainerPlaceTypeAndQtyPackages(docStorm.findContainerPlaceTypeQtyPackages());
    model.setCargoCharacteristics(getCargoCharacteristics(docId));
    model.setCargoAmountAndCurrency(currency != null ? cargoAmount.toPlainString() + ", " + currency.getName() : null);
    model.setInvoicesName(docStorm.findInvoicesNames());
    model.setRouteAndDeliveryTime(getRouteAndDeliveryTime(docStorm, doc));
    model.setForemanContact(docStorm.getForemanContact());
    model.setTemperatureMinMax(getTemperatureMinMax(docStorm));
    model.setDriverContact(getDriverContact(docStorm, doc));
    model.setVehicleMake(docStorm.vehicleMake);
    model.setVehicleNo(docStorm.vehicleNo);
    model.setShipperRequisites(docStorm.findShipperNameAndTaxpayerNumber());
    model.setShipperAddress(shipper != null ? getFullAddress(docStorm.shipperAddress_id) : null);
    model.setDateCalcStart(docStorm.findDateCalcStart() != null ? docStorm.findDateCalcStart().format(formatter) : null);
    model.setReceiverActualAddress(receiver != null ? getFullAddress(receiver.getId()) : null);
    model.setDateCalcEnd(docStorm.findDateCalcEnd() != null ? docStorm.findDateCalcEnd().format(formatter) : null);

    data.add(model);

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

  private String getFullAddress(Long address_id) {
    ContractorAddressEntity address = entityManager.find(ContractorAddressEntity.class, address_id);
    return address != null ? address.getFullAddress() : null;
  }

  private String getContractorRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getContractor();
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    if (name != null) {
      builder.append(name).append("\n");
    }
    if (taxpayerNumber != null) {
      builder.append(taxpayerNumber).append("\n");
    }
    if (legalAddress != null) {
      builder.append(legalAddress);
    }

    return builder.toString();
  }

  private String getForemanRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = getForemanContractor(doc);
    StringBuilder builder = new StringBuilder();
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    if (taxpayerNumber != null) {
      builder.append(taxpayerNumber).append("\n");
    }
    if (legalAddress != null) {
      builder.append(legalAddress);
    }
    return builder.toString();
  }

  private String getForemanName(TransportationDocumentEntity doc) {
    ContractorEntity contractor = getForemanContractor(doc);
    return contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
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

  private String getRoute(TransportationDocument docStorm) {
    String shipperAddress = getFullAddress(docStorm.shipperAddress_id) != null ? getFullAddress(docStorm.shipperAddress_id) : null;
    String receiverAddress = getFullAddress(docStorm.receiverAddress_id) != null ? getFullAddress(docStorm.receiverAddress_id) : null;
    return shipperAddress != null && receiverAddress != null ? shipperAddress + " - " + receiverAddress : "";
  }

  private String getDeliveryTime(TransportationDocument docStorm) {
    LocalDateTime dateCalcStart = docStorm.findDateCalcStart();
    LocalDateTime dateCalcEnd = docStorm.findDateCalcEnd();
    Long duration = dateCalcEnd != null && dateCalcStart != null ? Duration.between(dateCalcStart, dateCalcEnd).toMillis() : null;
    return duration != null ? String.format("%02d", TimeUnit.MILLISECONDS.toDays(duration) + 1) : "";
  }

  private String getRouteAndDeliveryTime(TransportationDocument docStorm, TransportationDocumentEntity doc) {
    return String.format("Организация перевозки груза по маршруту: %s, сроки доставки груза : %s ч.", getRoute(docStorm), getDeliveryTime(docStorm));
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

  private String getCargoCharacteristics(Long docId) {
    StringBuilder totalCargoCharacteristics = new StringBuilder();
    List<LeverageDocumentPackageEntity> packs = entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                    "where p.document.id =:docId", LeverageDocumentPackageEntity.class)
            .setParameter("docId", docId)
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
      BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().divide(new BigDecimal(100)).setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth().divide(new BigDecimal(100)).setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight().divide(new BigDecimal(100)).setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      String totalVolume = String.valueOf(length.multiply(width).multiply(height).multiply(BigDecimal.valueOf(qtyPackages)).setScale(2, RoundingMode.UP));
      String lengthString = length.toPlainString();
      String widthString = width.toPlainString();
      String heightString = height.toPlainString();
      String dimensions = String.format("%s м х %s м х %s м x", lengthString, widthString, heightString);
      String codes = packsLike.stream().map(LeverageDocumentPackageEntity::getCode).collect(Collectors.joining(", "));
      String totalGrossWeight = packsLike.stream().map(LeverageDocumentPackageEntity::getTotalGrossWeight).filter(Objects::nonNull)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO).stripTrailingZeros().toPlainString();
      String totalNetWeight = packsLike.stream().map(LeverageDocumentPackageEntity::getTotalNetWeight).filter(Objects::nonNull)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO).stripTrailingZeros().toPlainString();

      String cargoCharacteristics = String.format("Места №№ %s : %s кг (нетто) / %s кг (брутто) ; В x Ш x Д * мест: %s %s мест; объем: %s м3\n",
              codes, totalNetWeight, totalGrossWeight, dimensions, qtyPackages, totalVolume);

      totalCargoCharacteristics.append(cargoCharacteristics);
    }
    return totalCargoCharacteristics.toString();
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
}
