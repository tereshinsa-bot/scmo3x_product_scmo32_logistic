package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.ForwardingReceiptModel;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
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
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");

    ContractEntity contract = doc.getContract();
    LocalDateTime dateCalcStart = docStorm.dateCalcStart != null ? docStorm.dateCalcStart : docStorm.findDateCalcStart();

    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(docId);
    Map<Integer, TransportationDocumentLine> mapLines = lines.stream().collect(Collectors.toMap(line -> lines.indexOf(line) + 1, obj -> obj));

    List<ForwardingReceiptModel> data = new ArrayList<>();

    ForwardingReceiptModel model = new ForwardingReceiptModel();
    model.setDocDate(dateCalcStart != null ? dateCalcStart.format(formatter) : "");
    model.setDocNumber(doc.getContractorOrderNumber());
    model.setContractCode(contract != null ? contract.getCode() : null);
    model.setContractDate(contract != null && contract.getContractDate() != null ? contract.getContractDate().format(formatter) : null);
    model.setShipperRequisites(docStorm.findShipperNameAndTaxpayerNumberAndLegalAddressFromLines());
    model.setForemanRequisites(docStorm.findForemanNameAndTaxpayerNumberAndLegalAddress());
    model.setContractorRequisites(docStorm.findContractorNameAndTaxpayerNumberAndLegalAddress());
    model.setContainerPlaceTypeQtyPackages(docStorm.findContainerPlaceTypeQtyPackages());
    model.setTotalGrossWeight(decimalFormatter.format(docStorm.findTotalGrossWeight()));
    model.setTotalVolume(getTotalVolumeInCubicMeter(mapLines, docStorm));
    model.setCargoAmountAndCurrency(findAmounts(docStorm, mapLines));
    model.setRoute(docStorm.findRoute());
    model.setComment(docStorm.findShipmentInformation(", "));
    model.setFullContractorRequisites(getFullContractorRequisites(doc));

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

  private String getTotalVolumeInCubicMeter(Map<Integer, TransportationDocumentLine> mapLines, TransportationDocument docStorm) {

    String volumesFromLines = findVolumes(mapLines);
    volumesFromLines = volumesFromLines.replace("0.", "ИТОГО");
    String lines = volumesFromLines.substring(volumesFromLines.lastIndexOf("1."));
    String totalVolume = volumesFromLines.substring(volumesFromLines.lastIndexOf("ИТОГО "), volumesFromLines.indexOf("м³"));
    if (docStorm.receiver_id == null && docStorm.shipper_id == null) {
      return lines + "\n" + totalVolume;
    } else {
      return totalVolume.substring(totalVolume.indexOf(" "));
    }
  }

  private String findVolumes(Map<Integer, TransportationDocumentLine> mapLines) {
    DecimalFormat decimalFormatterVolume = new DecimalFormat("###,##0.000");
    Map<Integer, String> volumes = new HashMap<>();
    BigDecimal totalVolume = BigDecimal.ZERO;
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      BigDecimal volume = BigDecimal.ZERO;
      List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", pair.getValue().logisticsorder_id)
              .getResultList();

      for (LogisticsOrderPackagesEntity pack : packages) {
        BigDecimal lengthMetre = pack.getDimLength() != null ? pack.getDimLength().divide(BigDecimal.valueOf(1000), RoundingMode.UP) : BigDecimal.ZERO;
        BigDecimal widthMetre = pack.getDimWidth() != null ? pack.getDimWidth().divide(BigDecimal.valueOf(1000), RoundingMode.UP) : BigDecimal.ZERO;
        BigDecimal heightMetre = pack.getDimHeight() != null ? pack.getDimHeight().divide(BigDecimal.valueOf(1000), RoundingMode.UP) : BigDecimal.ZERO;
        BigDecimal volumeMetre = lengthMetre.multiply(widthMetre).multiply(heightMetre);
        volume = volume.add(volumeMetre);
      }
      totalVolume = totalVolume.add(volume);
      volumes.put(pair.getKey(), decimalFormatterVolume.format(volume));
    }
    volumes.put(0, decimalFormatterVolume.format(totalVolume));
    return mapToStringWithCount(volumes, "м³");
  }

  private String findAmounts(TransportationDocument docStorm, Map<Integer, TransportationDocumentLine> mapLines) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    String totalAmount = decimalFormatter.format(docStorm.findTotalAmount().setScale(2, RoundingMode.HALF_UP));

    CurrencyEntity finalCurrency = docStorm.findFinalCurrency();
    String totalAmountWithCurrency = totalAmount + " " + finalCurrency.getCodeEn();


    if (docStorm.receiver_id == null && docStorm.shipper_id == null) {
      StringBuilder sb = new StringBuilder();
      String amountsFromLines = findAmountFromLines(decimalFormatter, mapLines);
      sb.append(amountsFromLines).append("\n").append("ИТОГО ").append(totalAmountWithCurrency);
      return sb.toString();
    } else {
      return totalAmount;
    }
  }

  public String findAmountFromLines(DecimalFormat decimalFormatter, Map<Integer, TransportationDocumentLine> linesWithNumber) {
    Map<Integer, String> amountsWithCurrency = new HashMap<>();
    SystemParams systemParams = SystemParams.obtainRO();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
      if (pair.getValue().logisticsorder_id != null) {
        BigDecimal amount;
        Long currency_id;
        List<LogisticsOrderInvoiceEntity> invoices = Storm.getBean(IDataSource.class)
                .executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery("select e from LogisticsOrderInvoiceEntity e " +
                                "where e.logisticsOrder.id = :id", LogisticsOrderInvoiceEntity.class)
                        .setParameter("id", pair.getValue().logisticsorder_id)
                        .getResultList(), null);
        List<Long> currs = invoices.stream()
                .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
                .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
        if (currs.size() == 1) {
          currency_id = currs.get(0);
          amount = invoices.stream()
                  .map(LogisticsOrderInvoiceEntity::getTotalAmount)
                  .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
          currency_id = systemParams.currency_id;
          amount = StormEntity.asList(LogisticsOrderInvoice.class, null, "",
                          new Search().eqUnquoted("logisticsorder_id", pair.getValue().logisticsorder_id)).stream()
                  .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        CurrencyEntity currency = Storm.getBean(IDataSource.class)
                .executeInCommonTransaction((entityManager, locale) -> entityManager.find(CurrencyEntity.class, currency_id), null);
        amountsWithCurrency.put(pair.getKey(), decimalFormatter.format(amount.setScale(2, RoundingMode.HALF_UP)) + " " + currency.getCodeEn());
      }
    }
    return mapToStringWithCount(amountsWithCurrency);
  }


//  private String getTotalCargoAmountAndCurrency(TransportationDocument docStorm) {
//    CurrencyEntity finalCurrency = docStorm.findFinalCurrency();
//    BigDecimal cargoAmount = docStorm.findTotalAmount();
//    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
//    String totalAmount = decimalFormatter.format(cargoAmount != null ? cargoAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
//    return totalAmount + " " + finalCurrency.getCodeEn();
//  }

  private String getFullContractorRequisites(TransportationDocumentEntity doc) {
    ContractorEntity contractor = doc.getContractor();
    ContractorContactEntity contact = doc.getContractorContact();
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String legalAddress = contractor != null ? getFullLegalAddress(contractor.getId()) : null;
    String position = contact != null ? contact.getPosition() : null;
    PowerOfAttorneyEntity mandate = doc.getContractormandate();
    String mandateStr = null;
    if (mandate != null) {
      DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
      String code = mandate.getCode() != null ? mandate.getCode() : "";
      String date_document = mandate.getDateDocument() != null ? mandate.getDateDocument().format(formatter) : "";
      String expiration_date = mandate.getExpirationDate() != null ? mandate.getExpirationDate().format(formatter) : "";
      ClassifierEntity classifier = mandate.getClassifier();
      String documentType = classifier != null ? classifier.getName() : "";
//      mandateStr = String.format("%s %s от %s, срок действия по %s", documentType, code, date_document, expiration_date);
      mandateStr = String.format("%s %s от %s г.", documentType, code, date_document, expiration_date);
    }

    String signatory = doc.getContractorsignatory() != null ? doc.getContractorsignatory().getStormSingleString() : null;
    if (name != null) {
      builder.append(name).append("\n");
    }
    if (legalAddress != null) {
      builder.append(legalAddress).append("\n");
    }
    if (position != null) {
      builder.append(position).append("\n");
    }
    if (mandateStr != null) {
      builder.append(mandateStr).append("\n");
    }
    if (signatory != null) {
      builder.append(signatory).append("\n");
    }

    return builder.toString();
  }

  private String mapToStringWithCount(Map<Integer, String> map) {
    return mapToStringWithCount(map, "");
  }

  private String mapToStringWithCount(Map<Integer, String> map, String postfix) {
    if (map.isEmpty()) {
      return null;
    }
    if (map.size() > 1) {
      StringBuilder sb = new StringBuilder();
      for (Map.Entry<Integer, String> pair : map.entrySet()) {
        sb.append(pair.getKey()).append(". ").append(pair.getValue()).append(" ").append(postfix).append("\n");
      }
      return sb.deleteCharAt(sb.length() - 1).toString();
    } else {
      return String.format("%s %s", map.values().stream().findAny().orElse(""), postfix);
    }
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
