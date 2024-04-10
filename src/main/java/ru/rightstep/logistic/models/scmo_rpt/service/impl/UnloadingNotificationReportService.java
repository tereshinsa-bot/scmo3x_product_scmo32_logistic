package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_rpt.service.models.NotificationModel;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;

import java.io.IOException;
import java.io.InputStream;
import java.math.RoundingMode;
import java.net.URL;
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

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    LocalDateTime dateCalcEnd = docStorm.dateCalcEnd != null ? docStorm.dateCalcEnd : docStorm.getDateCalcEndEarliestLeverage();
    LocalDateTime dateCalcStart = docStorm.dateCalcStart != null ? docStorm.dateCalcStart : docStorm.findDateCalcStart();

    List<NotificationModel> data = new ArrayList<>();

    NotificationModel model = new NotificationModel();
    model.setDateActualStart(dateCalcStart != null ? dateCalcStart.format(formatter) : null);
    model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : null);
    model.setLogisticOrdersCodes(docStorm.findLogisticOrdersCodes(", "));
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : null);
    model.setDocNumber(doc.getContractorOrderNumber());
    model.setShipperAddress(doc.getShipperAddress() != null ? doc.getShipperAddress().getFullAddress() : null);
    model.setShipperName(docStorm.findShipperNameAndTaxpayerNumberAndLegalAddress());
    model.setReceiverName(docStorm.findRecieverNameAndTaxpayerNumberAndLegalAddress());
    model.setReceiverAddress(doc.getReceiverAddress() != null ? doc.getReceiverAddress().getFullAddress() : null);
    model.setDriverFullName(doc.getDriverFullName());
    model.setDriverPassportSeries(doc.getDriverPassportSeries());
    model.setDriverPassportNumber(doc.getDriverPassportNumber());
    model.setDriverPassportData(doc.getDriverPassportData());
    model.setDriverPhone(doc.getDriverPhone());
    model.setVehicleMake(doc.getVehicleMake());
    model.setVehicleNo(doc.getVehicleNo());
    model.setShipmentName(docStorm.findShipmentNames("\n"));
    model.setQtyPackages(String.valueOf(docStorm.findTotalQtyPackages()));
    model.setTotalGrossWeight(decimalFormatter.format(docStorm.findTotalGrossWeight().setScale(2, RoundingMode.HALF_UP)));

    data.add(model);

    return data;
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
