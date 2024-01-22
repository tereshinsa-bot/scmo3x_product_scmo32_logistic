package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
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

  @Override
  protected List<? extends InstructionsToForwarderModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {

    Long docId = (Long) params.get("id");
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    TransportationDocument docStorm = TransportationDocumentLine.findByID(TransportationDocument.class, docId);

    if (doc == null || docStorm == null) {
      return null;
    }

    List<InstructionsToForwarderModel> data = new ArrayList<>();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd.MM.yyyy");
    LocalDateTime dateCalcStart = docStorm.getDateCalcStart(entityManager);
    LocalDateTime dateCalcEnd = docStorm.getDateCalcEnd(entityManager);
    long duration = Duration.between(dateCalcStart, dateCalcEnd).toMillis();
    String deliveryTime = String.format("%02d:%02d",
            TimeUnit.MILLISECONDS.toHours(duration),
            TimeUnit.MILLISECONDS.toMinutes(duration) - TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(duration)));

    InstructionsToForwarderModel model = new InstructionsToForwarderModel();
    model.setDocDate(doc.getCreateDate().format(formatter));
    model.setDocNumber(doc.getCode());
    model.setDateCalcStart(dateCalcStart.format(formatter));
    model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : null);
    model.setNote(docStorm.getNote(entityManager));
    model.setTransportationType(doc.getTransportationType() != null ? doc.getTransportationType().getName() : null);
    model.setDeliveryTime(deliveryTime);
    model.setGovernmentContractNames(docStorm.getGovernmentContractNames(entityManager));
    model.setInvoicesName(docStorm.getInvoicesNames(entityManager));

    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", docId));
    StringBuilder builder = new StringBuilder();
    Integer totalQtyPackages = 0;
    BigDecimal grossWeight = BigDecimal.ZERO;
    BigDecimal grossAmount = BigDecimal.ZERO;
    BigDecimal insuranceAmount = BigDecimal.ZERO;
    BigDecimal notInsuranceAmount = BigDecimal.ZERO;

    CurrencyEntity currency = getCurrency(lines);
    List<InstructionsToForwarderTableModel> table = new ArrayList<>();

    for (TransportationDocumentLine line : lines) {
      builder.append(line.shipmentName).append("\n");
      totalQtyPackages += line.qtyPackages != null ? line.qtyPackages : 0;
      grossWeight = grossWeight.add(line.grossWeight != null ? line.grossWeight : BigDecimal.ZERO);

      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id);
//      if (LogisticsOrder.INSURANCE.NOT.equals(lo.getInsurance())) {
//        insuranceAmount = insuranceAmount.add(getAmountByCurrency(currency, line));
//      } else {
//        notInsuranceAmount = notInsuranceAmount.add(getAmountByCurrency(currency, line));
//      }
      grossAmount = grossAmount.add(getAmountByCurrency(currency, line));

      InstructionsToForwarderTableModel row = new InstructionsToForwarderTableModel();

      LogisticsOrderPackagesEntity pack = entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultStream().findAny().orElse(null);

      if (pack != null) {
        Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
        Container container = Container.findByID(Container.class, containerId);
        String length = pack.getDimLength() != null ? pack.getDimLength().toPlainString() : null;
        String width = pack.getDimWidth() != null ? pack.getDimWidth().toPlainString() : null;
        String height = pack.getDimHeight() != null ? pack.getDimHeight().toPlainString() : null;
        String dimensions = String.format("%s * %s * %s", length, width, height);

        row.setDimensions(dimensions);
        row.setContainerSSS(container.presentAsSingleString());
      }

      row.setGrossWeight(line.grossWeight != null ? line.grossWeight.toPlainString() : BigDecimal.ZERO.toPlainString());
      row.setQtyPackages(line.qtyPackages != null ? line.qtyPackages.toString() : null);
      table.add(row);
    }

    model.setTable(table);
    model.setComment(getComment(docStorm));
    model.setInsuranceAmount(insuranceAmount.toPlainString());
    model.setNotInsuranceAmount(notInsuranceAmount.toPlainString());
    model.setTotalGrossAmount(grossAmount.toPlainString());
    model.setTotalGrossWeight(grossWeight.multiply(BigDecimal.valueOf(totalQtyPackages)).toPlainString());
    model.setQtyPackages(totalQtyPackages.toString());
    model.setCurrencyName(currency.getName());
    model.setShipmentName(builder.toString());
//    model.setHasInsurance(docStorm.hasInsurance(entityManager));

    ContractEntity contract = doc.getContract();

    model.setContractName(contract != null ? contract.getName() : null);
    model.setContractDate(contract != null ? contract.getContractDate().format(formatter) : null);
    model.setContractSiteName(contract != null && contract.getSite() != null && contract.getSite().getContractor() != null
            ? String.format("\"%s\"", contract.getSite().getContractor().getName())
            : null);

    ContractorEntity shipper = doc.getShipper();

    model.setShipperName(shipper != null ? String.format("\"%s\"", shipper.getName()) : null);
    model.setShipperTaxpayerNumber(shipper != null ? shipper.getTaxpayerNumber() : null);
    model.setShipperLegalAddress(shipper != null ? getFullAddress(shipper.getId()) : null);

    ContractorContactEntity shipperContact = doc.getShipperContact();

    model.setShipperFullName(shipperContact != null ? getContactShortFullName(shipperContact) : null);
    model.setShipperPhone(shipperContact != null ? shipperContact.getPhone() : null);
    model.setShipperPosition(shipperContact != null ? shipperContact.getPosition() : null);
    model.setShipperEmail(shipperContact != null ? shipperContact.getEmail() : null);

    ContractorAddressEntity shipperAddress = doc.getShipperAddress();

    model.setShipperAddress(shipperAddress != null ? shipperAddress.getFullAddress() : null);

    ContractorEntity receiver = doc.getContractor();

    model.setReceiverName(receiver != null ? String.format("\"%s\"", receiver.getName()) : null);
    model.setReceiverLegalAddress(receiver != null ? getFullAddress(receiver.getId()) : null);

    ContractorContactEntity receiverContact = doc.getReceiverContact();

    model.setReceiverFullName(receiverContact != null ? getContactShortFullName(receiverContact) : null);
    model.setReceiverPhone(receiverContact != null ? receiverContact.getPhone() : null);
    model.setReceiverPosition(receiverContact != null ? receiverContact.getPosition() : null);
    model.setReceiverEmail(receiverContact != null ? receiverContact.getEmail() : null);

    ContractorAddressEntity receiverAddress = doc.getReceiverAddress();

    model.setReceiverAddress(receiverAddress != null ? receiverAddress.getFullAddress() : null);

    model.setDriverFullName(doc.getDriverFullName());
    model.setDriverPhone(docStorm.driverPhone);

    EmployeeEntity foreman = doc.getForeman();

    model.setForemanFullName(foreman != null ? getEmployeeShortFullName(foreman) : null);
    model.setForemanPhone(docStorm.foremanPhone);
    model.setForemanEmail(docStorm.foremanEmail);

    model.setContractorSignatory(doc.getContractorSignatory());
    model.setForemanSignatory(doc.getForemanSignatory());

    model.setForemanMandate(doc.getForemanMandate());
    model.setContractorMandate(doc.getContractorMandate());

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
    String isDoNotTilt = docStorm.isDoNotTilt(logisticsOrders) != null ? (docStorm.isDoNotTilt(logisticsOrders) ? "Запрещено кантовать - Да": "Запрещено кантовать - Нет") : null;
    String hazardClassNames = docStorm.getHazardClassNames(logisticsOrders) != null && !docStorm.getHazardClassNames(logisticsOrders).equals("")
            ? "Класс опасности - " + docStorm.getHazardClassNames(logisticsOrders) : null;
    String numberStackingTiers = docStorm.getNumberStackingTiers(logisticsOrders) != null ? "Кол-во ярусов штабелирования - " + docStorm.getNumberStackingTiers(logisticsOrders) : null;
    String temperatureMin = docStorm.getTemperatureMin(logisticsOrders) != null ? "Минимальная температура, °C: " + docStorm.getTemperatureMin(logisticsOrders).toPlainString() : null;
    String temperatureMax = docStorm.getTemperatureMax(logisticsOrders) != null ? "Максимальная температура, °C: " + docStorm.getTemperatureMax(logisticsOrders).toPlainString() : null;
    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder = isFragile != null ? stringBuilder.append(isFragile).append(", ") : stringBuilder;
    stringBuilder = isProneToBroke != null ? stringBuilder.append(isProneToBroke).append(", ") : stringBuilder;
    stringBuilder = isDoNotTilt != null ? stringBuilder.append(isDoNotTilt).append(", ") : stringBuilder;
    stringBuilder = hazardClassNames != null ? stringBuilder.append(hazardClassNames).append(", ") : stringBuilder;
    stringBuilder = numberStackingTiers != null ? stringBuilder.append(numberStackingTiers).append(", ") : stringBuilder;
    stringBuilder = temperatureMin != null ? stringBuilder.append(temperatureMin).append(", ") : stringBuilder;
    stringBuilder = temperatureMax != null ? stringBuilder.append(temperatureMax).append(", ") : stringBuilder;
    String result = stringBuilder.toString();
    if (result.contains(",")) {
      result = result.substring(0, result.lastIndexOf(","));
    }
    return result;
  }
}
