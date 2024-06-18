package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.NotificationModel;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service(UnloadingNotificationReportService.RPT_CODE)
public class UnloadingNotificationReportService extends AbstractReportDataService<NotificationModel> {

  public static final String RPT_CODE = "UnloadingNotification";

  @Override
  protected List<? extends NotificationModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {
    Long docId = (Long) params.get("id");
    if (docId == null) {
      return null;
    }
    setLogo(params);

    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    TransportationDocument docStorm = TransportationDocument.findByID(TransportationDocument.class, docId);

    if (doc == null || docStorm == null) {
      return null;
    }

    List<TransportationDocumentLine> lines = docStorm.lstTransportationDocumentLine();
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    List<NotificationModel> data = new ArrayList<>();
    String logisticsOrders;
    String shipperAddress;
    String shipperName;
    String receiverAddress;
    String receiverName;
    String shipmentName;
    String qtyPackages;
    String totalGrossWeight;

    if (docStorm.shipper_id == null || docStorm.receiver_id == null) {
      if (lines != null) {
        for (TransportationDocumentLine line : lines) {
          LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
          logisticsOrders = logisticsOrder != null ? logisticsOrder.getCode() : null;
          shipperAddress = line.findShipperAddress();
          shipperName = line.findShipperNameAndTaxpayerNumberAndLegalAddress();
          receiverAddress = line.findReceiverAddress();
          receiverName = line.findReceiverNameAndTaxpayerNumberAndLegalAddress();
          shipmentName = logisticsOrder != null ? logisticsOrder.getShipmentName() : null;
          qtyPackages = line.qtyPackages != null ? line.qtyPackages.toString() : null;
          totalGrossWeight = line.grossWeight != null ? decimalFormatter.format(line.grossWeight.setScale(2, RoundingMode.HALF_UP)) : null;

          NotificationModel model = fillModel(docStorm, doc, logisticsOrders, shipperAddress, shipperName, receiverAddress, receiverName,
                  shipmentName, qtyPackages, totalGrossWeight);

          data.add(model);
        }
      }
    } else {
      logisticsOrders = docStorm.findLogisticOrdersCodes(", ");
      shipperAddress = doc.getShipperAddress() != null ? doc.getShipperAddress().getFullAddress() : null;
      shipperName = docStorm.findShipperNameAndTaxpayerNumberAndLegalAddress();
      receiverAddress = doc.getReceiverAddress() != null ? doc.getReceiverAddress().getFullAddress() : null;
      receiverName = docStorm.findRecieverNameAndTaxpayerNumberAndLegalAddress();
      shipmentName = docStorm.findShipmentNames();
      qtyPackages = String.valueOf(docStorm.findTotalQtyPackages());
      totalGrossWeight = decimalFormatter.format(docStorm.findTotalGrossWeight().setScale(2, RoundingMode.HALF_UP));

      NotificationModel model = fillModel(docStorm, doc, logisticsOrders, shipperAddress, shipperName, receiverAddress, receiverName,
              shipmentName, qtyPackages, totalGrossWeight);

      data.add(model);
    }

    return data;
  }

  private NotificationModel fillModel(TransportationDocument docStorm, TransportationDocumentEntity doc, String logisticsOrders,
                                      String shipperAddress, String shipperName, String receiverAddress, String receiverName,
                                      String shipmentName, String qtyPackages, String totalGrossWeight) {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    LocalDateTime dateCalcEnd = docStorm.dateCalcEnd != null ? docStorm.dateCalcEnd : docStorm.findDateCalcEnd();
    LocalDateTime dateCalcStart = docStorm.dateCalcStart != null ? docStorm.dateCalcStart : docStorm.findDateCalcStart();

    NotificationModel model = new NotificationModel();
    model.setDateActualStart(dateCalcStart != null ? dateCalcStart.format(formatter) : null);
    model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : null);
    model.setLogisticOrdersCodes(logisticsOrders);
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
    model.setDocNumber(doc.getContractorOrderNumber());
    model.setShipperAddress(shipperAddress);
    model.setShipperName(shipperName);
    model.setReceiverName(receiverName);
    model.setReceiverAddress(receiverAddress);
//    model.setDriverFullName(doc.getDriverFullName());
    model.setDriverFullName(doc.getDriverContact() == null ? null : doc.getDriverContact().getFillDriverContact());
    model.setDriverPassportSeries(doc.getDriverPassportSeries());
    model.setDriverPassportNumber(doc.getDriverPassportNumber());
    model.setDriverPassportData(doc.getDriverPassportData());
    model.setDriverPhone(doc.getDriverPhone());
    model.setVehicleMake(doc.getVehicleMake());
//    model.setVehicleNo(doc.getVehicleNo());
    model.setVehicleNo(doc.getTransportfleet() == null ? null : doc.getTransportfleet().getFillVehicleNo());
    model.setShipmentName(shipmentName);
    model.setQtyPackages(qtyPackages);
    model.setTotalGrossWeight(totalGrossWeight);

    return model;
  }

  @Override
  public String getReportFileName(ScmoReport scmoReport, Map<String, Object> params) {
    Long docId = (Long) params.get("id");
    if (docId != null) {
      TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
      if (doc != null) {
        return scmoReport.name + "_" + doc.getCode();
      }
    }
    return super.getReportFileName(scmoReport, params);
  }

  protected void setLogo(Map<String, Object> params) {
  }
}
