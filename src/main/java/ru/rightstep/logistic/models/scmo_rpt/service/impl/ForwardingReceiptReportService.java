package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.ForwardingReceiptModel;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service(ForwardingReceiptReportService.RPT_CODE)
public class ForwardingReceiptReportService extends AbstractReportDataService<ForwardingReceiptModel> {

  public static final String RPT_CODE = "ForwardingReceipt";

  @Override
  protected List<? extends ForwardingReceiptModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {
    Long docId = (Long) params.get("id");
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    TransportationDocument docStorm = TransportationDocumentLine.findByID(TransportationDocument.class, docId);

    if (doc == null || docStorm == null) {
      return null;
    }

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    ContractEntity contract = doc.getContract();
    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", docId));

    List<ForwardingReceiptModel> data = new ArrayList<>();

    ForwardingReceiptModel model = new ForwardingReceiptModel();
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : "");
    model.setDocNumber(doc.getCreateDate() != null ? doc.getCode() : "");
    model.setContractName(contract != null ? contract.getName() : null);
    model.setContractDate(contract != null && contract.getContractDate() != null ? contract.getContractDate().format(formatter) : null);
    model.setShipperRequisites(getShipperRequisites(doc));
    model.setForemanRequisites(getForemanRequisites(doc));
    model.setContractorRequisites(getContractorRequisites(doc));
    model.setContainerPlaceTypeQtyPackages(getContainerPlaceTypeQtyPackages(lines));
    model.setTotalGrossWeight(getTotalGrossWeight(lines).stripTrailingZeros().toPlainString());
    model.setTotalVolume(getTotalVolume(lines).stripTrailingZeros().toPlainString());
    model.setCargoAmountAndCurrency(getTotalCargoAmountAndCurrency(lines, docStorm));
    model.setRoute(getRoute(doc));
    model.setComment(getComment(docStorm));
    model.setFullContractorRequisites(getFullContractorRequisites(doc));

    data.add(model);

    return data;
  }

  private String getShipperRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getShipper();
    return getRequisites(contractor);
  }

  private String getForemanRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = getForemanContractor(doc);
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    if (name != null) {
      builder.append(name).append(", ");
    }
    if (taxpayerNumber != null) {
      builder.append(taxpayerNumber).append(", ");
    }
    if (legalAddress != null) {
      builder.append(legalAddress);
    }
    return trimLastComma(builder.toString());
  }

  private String getContractorRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getContractor();
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    if (name != null) {
      builder.append(name);
    }
    if (name != null && legalAddress != null) {
      builder.append(", ");
    }
    if (legalAddress != null) {
      builder.append(legalAddress);
    }
    return trimLastComma(builder.toString());
  }

  private String getRequisites(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    if (name != null) {
      builder.append(name).append(", ");
    }
    if (taxpayerNumber != null) {
      builder.append(taxpayerNumber);
    }
    return trimLastComma(builder.toString());
  }

  private ContractorEntity getForemanContractor(TransportationDocumentEntity doc) {
    EmployeeEntity foreman = doc.getForeman();
    return foreman != null
            && foreman.getMlmNode() != null
            && foreman.getMlmNode().getSite() != null ? foreman.getMlmNode().getSite().getContractor() : null;
  }

  private String getFullLegalAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  private String getContainerPlaceTypeQtyPackages(List<TransportationDocumentLine> lines) {
    Map<String, Integer> containerPlaceTypeQtyPackages = new HashMap<>();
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
          if (containerPlaceTypeQtyPackages.containsKey(container.сontainerPlaceType)) {
            containerPlaceTypeQtyPackages.put(container.сontainerPlaceType, containerPlaceTypeQtyPackages.get(container.сontainerPlaceType) + qtyPackages);
          } else {
            containerPlaceTypeQtyPackages.put(container.сontainerPlaceType, qtyPackages);
          }
        }
      }
    }
    return containerPlaceTypeQtyPackages.entrySet().stream()
            .map(pair -> pair.getKey() + " - " + pair.getValue())
            .collect(Collectors.joining(", "));
  }

  private BigDecimal getTotalVolume(List<TransportationDocumentLine> lines) {
    BigDecimal totalVolume = BigDecimal.ZERO;
    for (TransportationDocumentLine line : lines) {
      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
      List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultList();

      for (LogisticsOrderPackagesEntity pack : packages) {
        BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().divide(new BigDecimal(100), RoundingMode.UP) : BigDecimal.ZERO;
        BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth().divide(new BigDecimal(100), RoundingMode.UP) : BigDecimal.ZERO;
        BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight().divide(new BigDecimal(100), RoundingMode.UP) : BigDecimal.ZERO;
        BigDecimal volume = length.multiply(width).multiply(height);
        totalVolume = totalVolume.add(volume);
      }
    }
    totalVolume = totalVolume.setScale(2, RoundingMode.FLOOR);
    return totalVolume;
  }

  private BigDecimal getTotalGrossWeight(List<TransportationDocumentLine> lines) {
    BigDecimal totalWeight = BigDecimal.ZERO;
    for (TransportationDocumentLine line : lines) {

      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
      List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultList();

      for (LogisticsOrderPackagesEntity pack : packages) {
        totalWeight = totalWeight.add(pack.getTotalGrossWeight() != null ? pack.getTotalGrossWeight() : BigDecimal.ZERO);
      }
    }
    return totalWeight;
  }

  private String getTotalCargoAmountAndCurrency(List<TransportationDocumentLine> lines, TransportationDocument docStorm) {
    CurrencyEntity finalCurrency = getFinalCurrency(lines);
    SystemParams systemParams = SystemParams.obtainRO();
    Boolean isNotBaseCurrency = !systemParams.currency_id.equals(finalCurrency.getId());
    BigDecimal cargoAmount = BigDecimal.ZERO;
    for (TransportationDocumentLine line : lines) {
      cargoAmount = cargoAmount.add(getAmountByCurrency(line, docStorm, isNotBaseCurrency));
    }
    return cargoAmount.stripTrailingZeros().toPlainString() + ", " + finalCurrency.getName();
  }

  private BigDecimal getAmountByCurrency(TransportationDocumentLine line, TransportationDocument docStorm, Boolean isNotBaseCurrency) {
    SystemParams systemParams = SystemParams.obtainRO();
    Long currency_id = line.currency_id;
    if (currency_id == null || currency_id.equals(systemParams.currency_id)){
      return line.amount != null ? line.amount : BigDecimal.ZERO;
    } else {
      BigDecimal amountNotBaseCurrancy = line.amount != null ? line.amount : BigDecimal.ZERO;
      if (isNotBaseCurrency) {
        return amountNotBaseCurrancy;
      }
      ExchangeRatesService exchRatesService = Storm.getBean(ExchangeRatesService.class);
      LocalDateTime dateCalcEnd = docStorm.getDateCalcEnd(entityManager);
      ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(currency_id, dateCalcEnd);
      if (exchangeRate != null) {
        BigDecimal ratio = exchangeRate.getRatio() != null ? BigDecimal.valueOf(exchangeRate.getRatio()) : BigDecimal.ONE;
        BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
        int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null ? exchangeRate.getCurrencybase().getPlacesStore() : 2;
        return exchangeRateValue != null ? amountNotBaseCurrancy.multiply(exchangeRateValue).divide(ratio, places, RoundingMode.HALF_UP) : null;
      }
      else {
        throw new ApplicationException("На дату отгрузки отсутствует обменный курс валюты");
      }
    }
  }

  private CurrencyEntity getFinalCurrency(List<TransportationDocumentLine> lines) {
    Long currency_id = null;
    for (TransportationDocumentLine line : lines) {
      if (currency_id == null) {
        currency_id = line.currency_id;
      } else if (!currency_id.equals(line.currency_id)) {
        currency_id = null;
        break;
      }
    }
    return findCurrency(currency_id);
  }

  private CurrencyEntity findCurrency(Long currency_id) {
    SystemParams systemParams = SystemParams.obtainRO();
    currency_id = currency_id == null ? systemParams.currency_id : currency_id;
    return entityManager.find(CurrencyEntity.class, currency_id);
  }

  private String getRoute(TransportationDocumentEntity doc) {
    ContractorEntity shipper = doc.getShipper();
    ContractorEntity receiver = doc.getReceiver();

    String shipperActualAddress = shipper != null && getFullActualAddress(shipper.getId()) != null ? getFullActualAddress(shipper.getId()) : "";
    String receiverActualAddress = receiver != null && getFullActualAddress(receiver.getId()) != null ? getFullActualAddress(receiver.getId()) : "";
    return shipperActualAddress.equals("") && receiverActualAddress.equals("") ? null : shipperActualAddress + " - " + receiverActualAddress;
  }

  private String getFullActualAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.ACTUAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  private String getComment(TransportationDocument docStorm) {
    List<LogisticsOrderEntity> logisticsOrders = docStorm.getLogisticsOrders(entityManager);
    String isFragile = docStorm.isFragile(logisticsOrders) != null ? (docStorm.isFragile(logisticsOrders) ? "Хрупкий - Да": "Хрупкий - Нет") : null;
    String isProneToBroke = docStorm.isProneToBroke(logisticsOrders) != null ? (docStorm.isProneToBroke(logisticsOrders) ? "Подвержен бою - Да": "Подвержен бою - Нет") : null;
    String isDoNotTilt = docStorm.isDoNotTilt(logisticsOrders) != null ? (docStorm.isDoNotTilt(logisticsOrders) ? "Не кантовать - Да": "Запрещено кантовать - Нет") : null;
    String hazardClassNames = docStorm.getHazardClassNames(logisticsOrders) != null && !docStorm.getHazardClassNames(logisticsOrders).equals("")
            ? "Класс опасности - " + docStorm.getHazardClassNames(logisticsOrders) : null;
    String numberStackingTiers = docStorm.getNumberStackingTiers(logisticsOrders) != null ? "Кол-во ярусов штабелирования - " + docStorm.getNumberStackingTiers(logisticsOrders) : null;
    String temperatureMin = docStorm.getTemperatureMin(logisticsOrders) != null ? "Минимальная t, °C: " + docStorm.getTemperatureMin(logisticsOrders).toPlainString() : null;
    String temperatureMax = docStorm.getTemperatureMax(logisticsOrders) != null ? "Максимальная t, °C: " + docStorm.getTemperatureMax(logisticsOrders).toPlainString() : null;
    StringBuilder stringBuilder = new StringBuilder();
    if (isFragile != null) {
      stringBuilder.append(isFragile).append(", ");
    }
    if (isProneToBroke != null) {
      stringBuilder.append(isProneToBroke).append(", ");
    }
    if (isDoNotTilt != null) {
      stringBuilder.append(isDoNotTilt).append(", ");
    }
    if (hazardClassNames != null) {
      stringBuilder.append(hazardClassNames).append(", ");
    }
    if (numberStackingTiers != null) {
      stringBuilder.append(numberStackingTiers).append(", ");
    }
    if (temperatureMin != null) {
      stringBuilder.append(temperatureMin).append(", ");
    }
    if (temperatureMax != null) {
      stringBuilder.append(temperatureMax).append(", ");
    }
    return trimLastComma(stringBuilder.toString());
  }

  private String getFullContractorRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getContractor();
    ContractorContactEntity contact = doc.getContractorContact();
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    String position = contact != null ? contact.getPosition() : null;
    String mandate = doc.getContractorMandate();
    String signatory = doc.getContractorSignatory();
    if (name != null) {
      builder.append(name).append("\n");
    }
    if (legalAddress != null) {
      builder.append(legalAddress).append("\n");
    }
    if (position != null) {
      builder.append(position).append("\n");
    }
    if (mandate != null) {
      builder.append(mandate).append("\n");
    }
    if (signatory != null) {
      builder.append(signatory).append("\n");
    }

    return builder.toString();
  }

  private String trimLastComma(String str) {
    if (str.contains(",")) {
      return str.substring(0, str.lastIndexOf(","));
    }
    return str;
  }
}
