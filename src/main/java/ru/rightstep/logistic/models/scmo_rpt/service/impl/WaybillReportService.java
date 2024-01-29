package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.WaybillModel;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;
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
    Character checkmark = '\u2713';
    CurrencyEntity currency = getCurrency(lines);
    BigDecimal cargoAmount = BigDecimal.ZERO;
    List<String> shipmentNames = new ArrayList<>();
    StringBuilder totalCargoСharacteristics = new StringBuilder();

    for (TransportationDocumentLine line : lines) {
      shipmentNames.add(line.shipmentName);
      List<Integer> numbers = new ArrayList<>();
      Integer qtyPackages = line.qtyPackages != null ? line.qtyPackages : 0;
      BigDecimal totalLength = BigDecimal.ZERO;
      BigDecimal totalWidth = BigDecimal.ZERO;
      BigDecimal totalHeight = BigDecimal.ZERO;
      BigDecimal totalVolume = BigDecimal.ZERO;
      BigDecimal totalGrossWeight = BigDecimal.ZERO;
      BigDecimal totalNetWeight = BigDecimal.ZERO;

      cargoAmount = cargoAmount.add(getAmountByCurrency(currency, line));

              LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
      List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultList();

      for (LogisticsOrderPackagesEntity pack : packages) {
        totalGrossWeight = totalGrossWeight.add(pack.getTotalGrossWeight());
        totalNetWeight = totalNetWeight.add(pack.getTotalNetWeight());
        numbers.add(pack.getNumber());

        BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().divide(new BigDecimal(100), RoundingMode.UP) : BigDecimal.ZERO;
        totalLength = totalLength.add(length.setScale(2, RoundingMode.UP));
        BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth() : BigDecimal.ZERO;
        totalWidth = totalWidth.add(width.setScale(2, RoundingMode.UP));
        BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight() : BigDecimal.ZERO;
        totalHeight = totalHeight.add(height.setScale(2, RoundingMode.UP));
        BigDecimal volume = length.multiply(width).multiply(height);
        totalVolume = totalVolume.add(volume);
      }

      String lengthString = totalLength.toPlainString();
      String widthString = totalWidth.toPlainString();
      String heightString = totalHeight.toPlainString();
      String dimensions = String.format("%s м х %s м х %s м x", lengthString, widthString, heightString);

      String сargoСharacteristics = String.format("Места №№ %s - %s : %s кг (нетто) / %s кг (брутто) ; В x Ш x Д * мест: %s %s мест; объем: %s м3\n",
              numbers.stream().max(Integer::compareTo).orElse(0), numbers.stream().filter(Objects::nonNull).min(Integer::compareTo).orElse(0),
              totalNetWeight, totalGrossWeight, dimensions, qtyPackages, totalVolume);

      totalCargoСharacteristics.append(сargoСharacteristics).append("\n");
    }

    WaybillModel model = new WaybillModel();
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
    model.setDocNumber(doc.getCode());
    model.setIsExpeditor(doc.getOwnTransport() != null && doc.getOwnTransport() ? String.valueOf(checkmark) : null);
    model.setContractorRequisites(getContractorRequisites(doc));
    model.setForemanName(doc.getOwnTransport() != null && doc.getOwnTransport() ? null : getForemanName(doc));
    model.setForemanRequisites(getForemanRequisites(doc));
    model.setContractName(contract != null ? contract.getName() : null);
    model.setRecieverRequisites(getRecieverRequisites(doc));
    model.setRecieverAddress(getRecieverAddress(doc));
    model.setShipmentNames(shipmentNames.stream().distinct().collect(Collectors.joining("\n")));
    model.setContainerPlaceTypeQtyPackages(getContainerPlaceTypeQtyPackages(lines));
    model.setTotalCargoCharacteristics(totalCargoСharacteristics.toString());
    model.setCargoAmountAndCurrency(currency != null ? cargoAmount.toPlainString() + ", " + currency.getName() : null);
    model.setInvoicesName(docStorm.getInvoicesNames(entityManager));
    model.setRouteAndDeliveryTime(getRouteAndDeliveryTime(docStorm, doc));
    model.setForemanContact(getForemanContact(docStorm, doc));
    model.setTemperatureMinMax(getTemperatureMinMax(docStorm));
    model.setDriverContact(getDriverContact(docStorm, doc));
    model.setVehicleMake(doc.getVehicleMake());
    model.setVehicleNo(doc.getVehicleNo());
    model.setShipperRequisites(getShipperRequisites(doc));
    model.setShipperAddress(shipper != null ? getFullActualAddress(shipper.getId()) : null);
    model.setDateCalcStart(docStorm.getDateCalcStart(entityManager) != null ? docStorm.getDateCalcStart(entityManager).format(formatter) : null);
    model.setReceiverAddress(receiver != null ? getFullActualAddress(receiver.getId()) : null);
    model.setDateCalcEnd(docStorm.getDateCalcEnd(entityManager) != null ? docStorm.getDateCalcEnd(entityManager).format(formatter) : null);

    data.add(model);

    return data;
  }

  private String getContainerPlaceTypeQtyPackages(List<TransportationDocumentLine> lines) {
    Map<String, Integer> сontainerPlaceTypeQtyPackages = new HashMap<>();
    for (TransportationDocumentLine line : lines) {
      Integer qtyPackages = line.qtyPackages != null ? line.qtyPackages : 0;
      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
      List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultList();

      for (LogisticsOrderPackagesEntity pack : packages) {
        Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
        Container container = Container.findByID(Container.class, containerId);

        if (container != null) {
          if (сontainerPlaceTypeQtyPackages.containsKey(container.сontainerPlaceType)) {
            сontainerPlaceTypeQtyPackages.put(container.сontainerPlaceType, сontainerPlaceTypeQtyPackages.get(container.сontainerPlaceType) + qtyPackages);
          } else {
            сontainerPlaceTypeQtyPackages.put(container.сontainerPlaceType, qtyPackages);
          }
        }
      }
    }
    return сontainerPlaceTypeQtyPackages.entrySet().stream()
            .map(pair -> pair.getKey() + " - " + pair.getValue())
            .collect(Collectors.joining(", "));
  }

  private String getFullLegalAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  private String getFullActualAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.ACTUAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  private String getContractorRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getContractor();
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    builder = name != null ? builder.append(name).append("\n") : builder;
    builder = taxpayerNumber != null ? builder.append(taxpayerNumber).append("\n") : builder;
    builder = legalAddress != null ? builder.append(legalAddress) : builder;

    return builder.toString();
  }

  private String getForemanRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = getForemanContractor(doc);
    StringBuilder builder = new StringBuilder();
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    builder = taxpayerNumber != null ? builder.append(taxpayerNumber).append("\n") : builder;
    builder = legalAddress != null ? builder.append(legalAddress) : builder;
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

  private String getRecieverRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getReceiver();
    return getRequisites(contractor);
  }

  private String getShipperRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getShipper();
    return getRequisites(contractor);
  }

  private String getRequisites(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    builder = name != null ? builder.append(name).append(", ") : builder;
    builder = taxpayerNumber != null ? builder.append(taxpayerNumber) : builder;
    return builder.toString();
  }

  private String getRecieverAddress(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getReceiver();
    return contractor != null ? getFullActualAddress(contractor.getId()) : null;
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

  private String getRoute(TransportationDocumentEntity doc) {
    ContractorEntity shipper = doc.getShipper();
    ContractorEntity receiver = doc.getReceiver();

    String shipperActualAddress = shipper != null ? getFullActualAddress(shipper.getId()) : null;
    String receiverActualAddress = shipper != null ? getFullActualAddress(receiver.getId()) : null;
    return shipperActualAddress != null && receiverActualAddress != null ? shipperActualAddress + " - " + receiverActualAddress : "";
  }

  private String getDeliveryTime(TransportationDocument docStorm) {
    LocalDateTime dateCalcStart = docStorm.getDateCalcStart(entityManager);
    LocalDateTime dateCalcEnd = docStorm.getDateCalcEnd(entityManager);
    Long duration = dateCalcEnd != null && dateCalcStart != null ? Duration.between(dateCalcStart, dateCalcEnd).toMillis() : null;
    return duration != null ? String.format("%02d", TimeUnit.MILLISECONDS.toDays(duration) + 1) : "";
  }

  private String getRouteAndDeliveryTime(TransportationDocument docStorm, TransportationDocumentEntity doc) {
    return String.format("Организация перевозки груза по маршруту: %s, сроки доставки груза : %s", getRoute(doc), getDeliveryTime(docStorm));
  }

  private String getForemanContact(TransportationDocument docStorm, TransportationDocumentEntity doc) {
    EmployeeEntity foreman = doc.getForeman();
    String name = foreman != null ? getEmployeeShortFullName(foreman) : null;
    StringBuilder builder = new StringBuilder();
    builder = name != null ? builder.append(name) : builder;
    builder = name != null && docStorm.foremanPhone != null ? builder.append(", тел. ") : builder;
    builder = docStorm.foremanPhone != null ? builder.append(docStorm.foremanPhone) : builder;
    return builder.toString();
  }

  private String getDriverContact(TransportationDocument docStorm, TransportationDocumentEntity doc) {
    StringBuilder builder = new StringBuilder();
    builder = doc.getDriverFullName() != null ? builder.append(doc.getDriverFullName()) : builder;
    builder = doc.getDriverFullName() != null && docStorm.driverPhone != null ? builder.append(", тел. ") : builder;
    builder = docStorm.driverPhone != null ? builder.append(docStorm.driverPhone) : builder;
    return builder.toString();
  }

  private String getEmployeeShortFullName(EmployeeEntity employee) {
    return String.format("%s%s%s",
            employee.getLastName() != null ? employee.getLastName() : StormEntity.STR_EMPTY,
            employee.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + employee.getFirstName().charAt(0) + Storm.STR_DOT,
            employee.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + employee.getMiddleName().charAt(0) + Storm.STR_DOT);
  }

  private String getTemperatureMinMax(TransportationDocument docStorm) {
    List<LogisticsOrderEntity> logisticsOrders = docStorm.getLogisticsOrders(entityManager);
    String temperatureMin = docStorm.getTemperatureMin(logisticsOrders) != null ? "Минимальная температура, °C: " + docStorm.getTemperatureMin(logisticsOrders).toPlainString() : null;
    String temperatureMax = docStorm.getTemperatureMax(logisticsOrders) != null ? "Максимальная температура, °C: " + docStorm.getTemperatureMax(logisticsOrders).toPlainString() : null;
    StringBuilder builder = new StringBuilder();
    builder = temperatureMin != null ? builder.append(temperatureMin) : builder;
    builder = temperatureMin != null && temperatureMax != null ? builder.append(", \n") : builder;
    builder = temperatureMax != null ? builder.append(temperatureMax) : builder;
    return builder.toString();
  }
}
