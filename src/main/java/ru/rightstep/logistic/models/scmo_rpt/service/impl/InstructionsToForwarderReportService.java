package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderTableModel;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service(InstructionsToForwarderReportService.RPT_CODE)
public class InstructionsToForwarderReportService extends AbstractReportDataService<InstructionsToForwarderModel> {

  public static final String RPT_CODE = "InstructionsToForwarder";
  public static final String TAB = "  ";

  @Override
  protected List<? extends InstructionsToForwarderModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {

    Long docId = (Long) params.get("id");
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    TransportationDocument docStorm = TransportationDocumentLine.findByID(TransportationDocument.class, docId);

    if (doc == null || docStorm == null) {
      return null;
    }

    List<InstructionsToForwarderModel> data = new ArrayList<>();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    LocalDateTime dateCalcStart = docStorm.getDateCalcStart();
    LocalDateTime dateCalcEnd = docStorm.getDateCalcEnd();
    long duration = dateCalcStart != null && dateCalcEnd != null ? Duration.between(dateCalcStart, dateCalcEnd).toMillis() : 0;
    String deliveryTime = String.format("%02d", TimeUnit.MILLISECONDS.toHours(duration) + 1);
    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", docId));
    CurrencyEntity currency = docStorm.getFinalCurrency();
    ContractEntity contract = doc.getContract();
    ContractorEntity shipper = doc.getShipper();
    ContractorEntity receiver = doc.getContractor();
    EmployeeEntity foreman = doc.getForeman();
    ContractorAddressEntity receiverAddress = doc.getReceiverAddress();
    ContractorContactEntity receiverContact = doc.getReceiverContact();
    ContractorContactEntity shipperContact = doc.getShipperContact();
    ContractorAddressEntity shipperAddress = doc.getShipperAddress();
    List<InstructionsToForwarderTableModel> table = new ArrayList<>();
    String comment = getComment(docStorm);

    for (TransportationDocumentLine line : lines) {
      InstructionsToForwarderTableModel row = new InstructionsToForwarderTableModel();
      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
      LogisticsOrderPackagesEntity pack = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultStream().findAny().orElse(null);
      if (pack != null) {
        Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
        Container container = Container.findByID(Container.class, containerId);
        row.setDimensions(getDimensions(pack));
        row.setContainerSSS(container != null ? container.presentAsSingleString() : null);
      }
      row.setGrossWeight(line.grossWeight != null ? line.grossWeight.stripTrailingZeros().toPlainString() : BigDecimal.ZERO.toPlainString());
      row.setQtyPackages(line.qtyPackages != null ? line.qtyPackages.toString() : null);
      table.add(row);
    }

    InstructionsToForwarderModel model = new InstructionsToForwarderModel();
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : TAB);
    model.setDocNumber(doc.getCreateDate() != null ? doc.getCode() : TAB);
    model.setDateCalcStart(dateCalcStart != null ? dateCalcStart.format(formatter) : TAB);
    model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : TAB);
    model.setNote(docStorm.getNote());
    model.setTransportationType(doc.getTransportationType() != null ? doc.getTransportationType().getName() : TAB);
    model.setDeliveryTime(deliveryTime);
    model.setGovernmentContractNames(docStorm.getGovernmentContractNames());
    model.setInvoicesName(docStorm.getInvoicesNames());
    model.setTable(table);
    model.setComment(comment);
    model.setInsuranceAmount(docStorm.getAmountByInsurance(true).stripTrailingZeros().toPlainString());
    model.setNotInsuranceAmount(docStorm.getAmountByInsurance(false).stripTrailingZeros().toPlainString());
    model.setTotalGrossAmount(docStorm.getTotalAmount().toPlainString());
    model.setTotalGrossWeight(docStorm.getTotalGrossWeight().stripTrailingZeros().toPlainString());
    model.setQtyPackages(docStorm.getTotalQtyPackages().toString());
    model.setCurrencyName(currency.getName());
    model.setShipmentName(docStorm.getShipmentNames("\n"));
    model.setHasInsurance(docStorm.hasInsurance());
    model.setContractName(contract != null ? contract.getName() : TAB);
    model.setContractDate(contract != null && contract.getContractDate() != null ? contract.getContractDate().format(formatter) : TAB);
    model.setContractSiteName(contract != null && contract.getSite() != null && contract.getSite().getContractor() != null
            ? String.format("\"%s\"", contract.getSite().getContractor().getName())
            : TAB);
    model.setShipperName(shipper != null ? String.format("\"%s\"", shipper.getName()) : TAB);
    model.setShipperTaxpayerNumber(shipper != null ? shipper.getTaxpayerNumber() : TAB);
    model.setShipperLegalAddress(shipper != null ? getFullAddress(shipper.getId()) : TAB);
    model.setShipperFullName(shipperContact != null ? getContactShortFullName(shipperContact) : TAB);
    model.setShipperPhone(shipperContact != null ? shipperContact.getPhone() : TAB);
    model.setShipperPosition(shipperContact != null ? shipperContact.getPosition() : TAB);
    model.setShipperEmail(shipperContact != null ? shipperContact.getEmail() : TAB);
    model.setShipperAddress(shipperAddress != null ? shipperAddress.getFullAddress() : TAB);
    model.setReceiverName(receiver != null ? String.format("\"%s\"", receiver.getName()) : TAB);
    model.setReceiverLegalAddress(receiver != null ? getFullAddress(receiver.getId()) : TAB);
    model.setReceiverFullName(receiverContact != null ? getContactShortFullName(receiverContact) : TAB);
    model.setReceiverPhone(receiverContact != null ? receiverContact.getPhone() : TAB);
    model.setReceiverPosition(receiverContact != null ? receiverContact.getPosition() : TAB);
    model.setReceiverEmail(receiverContact != null ? receiverContact.getEmail() : TAB);
    model.setReceiverAddress(receiverAddress != null ? receiverAddress.getFullAddress() : TAB);
    model.setDriverFullName(doc.getDriverFullName() != null ? doc.getDriverFullName() : TAB);
    model.setDriverPhone(docStorm.driverPhone != null ? docStorm.driverPhone : TAB);
    model.setForemanFullName(foreman != null ? getEmployeeShortFullName(foreman) : TAB);
    model.setForemanPhone(docStorm.foremanPhone != null ? docStorm.foremanPhone : TAB);
    model.setForemanEmail(docStorm.foremanEmail != null ? docStorm.foremanEmail : TAB);
    model.setContractorSignatory(doc.getContractorSignatory() != null ? doc.getContractorSignatory() : TAB);
    model.setForemanSignatory(doc.getForemanSignatory() != null ? doc.getForemanSignatory() : TAB);
    model.setForemanMandate(doc.getForemanMandate() != null ? doc.getForemanMandate() : TAB);
    model.setContractorMandate(doc.getContractorMandate() != null ? doc.getContractorMandate() : TAB);

    data.add(model);

    return data;
  }

  private String getDimensions(LogisticsOrderPackagesEntity pack) {
    String length = pack.getDimLength() != null ? pack.getDimLength().stripTrailingZeros().toPlainString() : "";
    String width = pack.getDimWidth() != null ? pack.getDimWidth().stripTrailingZeros().toPlainString() : "";
    String height = pack.getDimHeight() != null ? pack.getDimHeight().stripTrailingZeros().toPlainString() : "";
    return String.format("%s * %s * %s", length, width, height);
  }

  private String getContactShortFullName(ContractorContactEntity contact) {
    return String.format("%s%s%s",
            contact.getLastName() != null ? contact.getLastName() : StormEntity.STR_EMPTY,
            contact.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getFirstName().charAt(0) + Storm.STR_DOT,
            contact.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getMiddleName().charAt(0) + Storm.STR_DOT);
  }

  private String getEmployeeShortFullName(EmployeeEntity employee) {
    return String.format("%s%s%s",
            employee.getLastName() != null ? employee.getLastName() : StormEntity.STR_EMPTY,
            employee.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + employee.getFirstName().charAt(0) + Storm.STR_DOT,
            employee.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + employee.getMiddleName().charAt(0) + Storm.STR_DOT);
  }

  private String getFullAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  private String getComment(TransportationDocument docStorm) {
    List<LogisticsOrderEntity> logisticsOrders = docStorm.getLogisticsOrders();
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
      stringBuilder.append(isFragile).append(", \n");
    }
    if (isProneToBroke != null) {
      stringBuilder.append(isProneToBroke).append(", \n");
    }
    if (isDoNotTilt != null) {
      stringBuilder.append(isDoNotTilt).append(", \n");
    }
    if (hazardClassNames != null) {
      stringBuilder.append(hazardClassNames).append(", \n");
    }
    if (numberStackingTiers != null) {
      stringBuilder.append(numberStackingTiers).append(", \n");
    }
    if (temperatureMin != null) {
      stringBuilder.append(temperatureMin).append(", \n");
    }
    if (temperatureMax != null) {
      stringBuilder.append(temperatureMax).append(", \n");
    }
    String result = stringBuilder.toString();
    if (result.contains(",")) {
      result = result.substring(0, result.lastIndexOf(","));
    }
    return result;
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
