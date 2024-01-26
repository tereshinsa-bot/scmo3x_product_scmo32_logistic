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
    LocalDateTime dateCalcStart = docStorm.getDateCalcStart(entityManager);
    LocalDateTime dateCalcEnd = docStorm.getDateCalcEnd(entityManager);
    long duration = dateCalcStart != null && dateCalcEnd != null ? Duration.between(dateCalcStart, dateCalcEnd).toMillis() : 0;
    String deliveryTime = String.format("%02d", TimeUnit.MILLISECONDS.toHours(duration) + 1);
    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", docId));
    StringBuilder shipmentNames = new StringBuilder();
    Integer totalQtyPackages = 0;
    BigDecimal grossWeight = BigDecimal.ZERO;
    BigDecimal grossAmount = BigDecimal.ZERO;
    BigDecimal insuranceAmount = BigDecimal.ZERO;
    BigDecimal notInsuranceAmount = BigDecimal.ZERO;
    CurrencyEntity currency = getCurrency(lines);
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
      shipmentNames.append(line.shipmentName).append("\n");
      totalQtyPackages += line.qtyPackages != null ? line.qtyPackages : 0;
      grossWeight = grossWeight.add(line.grossWeight != null ? line.grossWeight : BigDecimal.ZERO);

      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
      if (lo.getInsurance() != null) {
        insuranceAmount = insuranceAmount.add(getAmountByCurrency(currency, line));
      } else {
        notInsuranceAmount = notInsuranceAmount.add(getAmountByCurrency(currency, line));
      }
      grossAmount = grossAmount.add(getAmountByCurrency(currency, line));

      InstructionsToForwarderTableModel row = new InstructionsToForwarderTableModel();

      LogisticsOrderPackagesEntity pack = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultStream().findAny().orElse(null);

      if (pack != null) {
        Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
        Container container = Container.findByID(Container.class, containerId);
        String length = pack.getDimLength() != null ? pack.getDimLength().stripTrailingZeros().toPlainString() : null;
        String width = pack.getDimWidth() != null ? pack.getDimWidth().stripTrailingZeros().toPlainString() : null;
        String height = pack.getDimHeight() != null ? pack.getDimHeight().stripTrailingZeros().toPlainString() : null;
        String dimensions = String.format("%s * %s * %s", length, width, height);

        row.setDimensions(dimensions);
        row.setContainerSSS(container.presentAsSingleString());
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
    model.setNote(docStorm.getNote(entityManager).equals("") ? TAB : docStorm.getNote(entityManager));
    model.setTransportationType(doc.getTransportationType() != null ? doc.getTransportationType().getName() : TAB);
    model.setDeliveryTime(deliveryTime);
    model.setGovernmentContractNames(docStorm.getGovernmentContractNames(entityManager).equals("") ? docStorm.getGovernmentContractNames(entityManager) : TAB);
    model.setInvoicesName(docStorm.getInvoicesNames(entityManager).equals("") ? docStorm.getInvoicesNames(entityManager) : TAB);
    model.setTable(table);
    model.setComment(!comment.equals("") ? comment : TAB);
    model.setInsuranceAmount(insuranceAmount.toPlainString());
    model.setNotInsuranceAmount(notInsuranceAmount.toPlainString());
    model.setTotalGrossAmount(grossAmount.toPlainString());
    model.setTotalGrossWeight(grossWeight.multiply(BigDecimal.valueOf(totalQtyPackages)).stripTrailingZeros().toPlainString());
    model.setQtyPackages(totalQtyPackages.toString());
    model.setCurrencyName(currency != null ? currency.getName() : TAB);
    model.setShipmentName(shipmentNames.toString().equals("") ? TAB : shipmentNames.toString());
    model.setHasInsurance(docStorm.hasInsurance(entityManager));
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

  private BigDecimal getAmountByCurrency(CurrencyEntity currency, TransportationDocumentLine line) {
    if (currency.getCode().equals(CurrencyEntity.Codes.RUB)){
      return line.amount_basic_currency != null ? line.amount_basic_currency : BigDecimal.ZERO;
    } else {
      return line.amount != null ? line.amount : BigDecimal.ZERO;
    }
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
    stringBuilder = isFragile != null ? stringBuilder.append(isFragile).append(", \n") : stringBuilder;
    stringBuilder = isProneToBroke != null ? stringBuilder.append(isProneToBroke).append(", \n") : stringBuilder;
    stringBuilder = isDoNotTilt != null ? stringBuilder.append(isDoNotTilt).append(", \n") : stringBuilder;
    stringBuilder = hazardClassNames != null ? stringBuilder.append(hazardClassNames).append(", \n") : stringBuilder;
    stringBuilder = numberStackingTiers != null ? stringBuilder.append(numberStackingTiers).append(", \n") : stringBuilder;
    stringBuilder = temperatureMin != null ? stringBuilder.append(temperatureMin).append(", \n") : stringBuilder;
    stringBuilder = temperatureMax != null ? stringBuilder.append(temperatureMax).append(", \n") : stringBuilder;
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
