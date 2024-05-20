package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.ForwardingReceiptModel;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(docId);
    DecimalFormat decimalFormatterVolume = new DecimalFormat("###,##0.000");
    List<ForwardingReceiptModel> data = new ArrayList<>();
    String shipperName;
    String containerPlaceTypeQtyPackages;
    String totalVolume;
    String cargoAmountAndCurrency;
    String route;

    if (docStorm.shipper_id == null && docStorm.receiver_id == null) {
      if (lines != null) {
        for (TransportationDocumentLine line : lines) {
          shipperName = line.findShipperNameAndTaxpayerNumberAndLegalAddress();
          containerPlaceTypeQtyPackages = line.findContainerPlaceTypeQtyPackages();
          totalVolume = decimalFormatterVolume.format(getTotalVolumeInCubicMeter(line));
          cargoAmountAndCurrency = getTotalCargoAmountAndCurrency(line);
          route = line.findRoute();

          ForwardingReceiptModel model = fillModel(docStorm, doc, containerPlaceTypeQtyPackages, totalVolume, shipperName, cargoAmountAndCurrency, route);

          data.add(model);
        }
      }
    } else {
      shipperName = docStorm.findShipperNameAndTaxpayerNumberAndLegalAddress();
      containerPlaceTypeQtyPackages = docStorm.findContainerPlaceTypeQtyPackages();
      totalVolume = decimalFormatterVolume.format(getTotalVolumeInCubicMeter(lines));
      cargoAmountAndCurrency = getTotalCargoAmountAndCurrency(docStorm);
      route = docStorm.findRoute();

      ForwardingReceiptModel model = fillModel(docStorm, doc, containerPlaceTypeQtyPackages, totalVolume, shipperName, cargoAmountAndCurrency, route);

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

  private BigDecimal getTotalVolumeInCubicMeter(List<TransportationDocumentLine> lines) {
    BigDecimal totalVolume = BigDecimal.ZERO;
    for (TransportationDocumentLine line : lines) {
      totalVolume = totalVolume.add(getTotalVolumeInCubicMeter(line));
    }
    return totalVolume;
  }

  private BigDecimal getTotalVolumeInCubicMeter(TransportationDocumentLine line) {
    BigDecimal totalVolume = BigDecimal.ZERO;
    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
    List<LogisticsOrderPackagesEntity> packages = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                    "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
            .setParameter("loId", lo.getId())
            .getResultList();

    for (LogisticsOrderPackagesEntity pack : packages) {
      BigDecimal lengthMetre = pack.getDimLength() != null ? pack.getDimLength().divide(BigDecimal.valueOf(1000), RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal widthMetre = pack.getDimWidth() != null ? pack.getDimWidth().divide(BigDecimal.valueOf(1000), RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal heightMetre = pack.getDimHeight() != null ? pack.getDimHeight().divide(BigDecimal.valueOf(1000), RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal volumeMetre = lengthMetre.multiply(widthMetre).multiply(heightMetre);
      totalVolume = totalVolume.add(volumeMetre);
    }
    return totalVolume;
  }

  private String getTotalCargoAmountAndCurrency(TransportationDocument docStorm) {
    CurrencyEntity finalCurrency = docStorm.findFinalCurrency();
    BigDecimal cargoAmount = docStorm.findTotalAmount();
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    String totalAmount = decimalFormatter.format(cargoAmount != null ? cargoAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
    return totalAmount + " " + finalCurrency.getCodeEn();
  }

  private String getTotalCargoAmountAndCurrency(TransportationDocumentLine line) {
    SystemParams systemParams = SystemParams.obtainRO();
    Long currency_id = line.currency_id != null ? line.currency_id : systemParams.currency_id;
    CurrencyEntity currency = entityManager.find(CurrencyEntity.class, currency_id);
    String cargoAmount = line.findAmount();
    return cargoAmount + " " + currency.getCodeEn();
  }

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

  private ForwardingReceiptModel fillModel(TransportationDocument docStorm, TransportationDocumentEntity doc, String containerPlaceTypeQtyPackages,
                                      String totalVolume, String shipperName, String cargoAmountAndCurrency, String route) {

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    ContractEntity contract = doc.getContract();
    LocalDateTime dateCalcStart = docStorm.dateCalcStart != null ? docStorm.dateCalcStart : docStorm.findDateCalcStart();

    ForwardingReceiptModel model = new ForwardingReceiptModel();
    model.setDocDate(dateCalcStart != null ? dateCalcStart.format(formatter) : "");
    model.setDocNumber(doc.getContractorOrderNumber());
    model.setContractCode(contract != null ? contract.getCode() : null);
    model.setContractDate(contract != null && contract.getContractDate() != null ? contract.getContractDate().format(formatter) : null);
    model.setShipperRequisites(shipperName);
    model.setForemanRequisites(docStorm.findForemanNameAndTaxpayerNumberAndLegalAddress());
    model.setContractorRequisites(docStorm.findContractorNameAndTaxpayerNumberAndLegalAddress());
    model.setContainerPlaceTypeQtyPackages(containerPlaceTypeQtyPackages);
    model.setTotalGrossWeight(decimalFormatter.format(docStorm.findTotalGrossWeight()));
    model.setTotalVolume(totalVolume);
    model.setCargoAmountAndCurrency(cargoAmountAndCurrency);
    model.setRoute(route);
    model.setComment(docStorm.findShipmentInformation(", "));
    model.setFullContractorRequisites(getFullContractorRequisites(doc));

    return model;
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
