package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderServiceModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderTableModel;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.dm.CustomerOrderLineEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.ContractorContactEmail;
import ru.rightstep.scmo.models.scmo_mdm.ContractorContactPhone;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.FinanceHelper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA_SPACE;

@Service(InstructionsToForwarderReportService.RPT_CODE)
public class InstructionsToForwarderReportService extends AbstractReportDataService<InstructionsToForwarderModel> {

  public static final String RPT_CODE = "InstructionsToForwarder";
  public static final String TAB = "  ";

  @Autowired
  protected IEmployeeService empService;

  @Override
  protected List<? extends InstructionsToForwarderModel> makeReportData(ScmoReport scmoReport, Map<String, Object> params, Long usrId) {

    Long docId = (Long) params.get("id");
    TransportationDocumentEntity doc = entityManager.find(TransportationDocumentEntity.class, docId);
    TransportationDocument docStorm = TransportationDocument.findByID(TransportationDocument.class, docId);
    if (doc == null || docStorm == null) {
      return null;
    }

    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(docId);

    Map<Integer, TransportationDocumentLine> mapLines = lines.stream()
            .collect(Collectors.toMap(line -> line.number, line -> line));

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    ContractEntity contract = doc.getContract();
    List<LeverageDocumentServiceEntity> insuranceServices = getServices(docId, false);
    Map<String, BigDecimal> totalCurrencyAmountIns = getTotalCurrencyAmount(insuranceServices);
    String amountInsurance = totalCurrencyAmountIns.entrySet().stream()
            .map(pair -> String.format("%s %s", decimalFormatter.format(pair.getValue()), pair.getKey()))
            .collect(Collectors.joining("\n"));

    List<LeverageDocumentServiceEntity> notInsuranceServices = getServices(docId, true);
    Map<String, BigDecimal> totalCurrencyAmountNotIns = getTotalCurrencyAmount(notInsuranceServices);
    String amountNotInsurance = totalCurrencyAmountNotIns.entrySet().stream()
            .map(pair -> String.format("%s %s", decimalFormatter.format(pair.getValue()), pair.getKey()))
            .collect(Collectors.joining("\n"));
    LogisticDefaults defaults = LogisticDefaults.obtainRO();


    //Грузоотправитель
    Map<Integer, ContractorEntity> shippers = findShippers(mapLines);
    Map<Integer, ContractorContactEntity> shippersContacts = findShippersContacts(mapLines);
    Map<Integer, ContractorAddressEntity> shippersAddresses = findShippersAddresses(mapLines);

    //Грузополучатель
    Map<Integer, ContractorEntity> receivers = findReceivers(mapLines);
    Map<Integer, ContractorContactEntity> receiversContacts = findReceiversContacts(mapLines);
    Map<Integer, ContractorAddressEntity> receiversAddresses = findReceiversAddresses(mapLines);

    //ТЭК
    ContractorEntity contractor = doc.getContractor();
    ContractorContactEntity contractorContact = doc.getContractorContact();
    ContractorContactEntity contractorSignatory = doc.getContractorsignatory();
    PowerOfAttorneyEntity contractorMandate = doc.getContractormandate();

    //Исполнитель
    ContractorContactEntity foremanSignatory = doc.getForemansignatory();
    PowerOfAttorneyEntity foremanMandate = doc.getForemanmandate();
    Long foremanUserId = empService.getUserByEmployee(docStorm.foreman_id);
    UserEntity foremanUser = (foremanUserId == null) ? null : entityManager.find(UserEntity.class, foremanUserId);
    EmployeeEntity foremanEmpl = doc.getForeman();

    List<InstructionsToForwarderModel> data = new ArrayList<>();
    InstructionsToForwarderModel model = new InstructionsToForwarderModel();
    model.setDocDate(doc.getContractorNotificationDate() != null ? doc.getContractorNotificationDate().format(formatter) : LocalDateTime.now().format(formatter));
    model.setDocNumber(doc.getContractorOrderNumber() != null ? doc.getContractorOrderNumber() : TAB);
    model.setDateCalcStart(findDateCalcStart(docStorm, formatter));
    model.setDateCalcEnd(findDateCalcEnd(docStorm, formatter));
    model.setNote(findNotes(mapLines));
    model.setReportWorkDone(docStorm.reportWorkDone);
    model.setTransportationType(doc.getTransportationType() != null ? doc.getTransportationType().getName() : TAB);
    model.setDeliveryTime(findDeliveryTime(docStorm) + " д.");
    model.setGovernmentContractNames(docStorm.getGovernmentContractNames());
    model.setInvoicesName(docStorm.findInvoicesNames());
    model.setTable(getTable(docId, mapLines));
    model.setServices(getNotInsurenceServiceModels(notInsuranceServices, amountNotInsurance));
    model.setComment(docStorm.findShipmentInformation(", \n", null));
    model.setInsuranceAmount(amountInsurance);
    model.setNotInsuranceAmount(amountNotInsurance);
    model.setTotalGrossAmount(findTotalGrossAmount(docStorm, mapLines, decimalFormatter));
    model.setTotalGrossWeight(decimalFormatter.format(docStorm.findTotalGrossWeight().setScale(2, RoundingMode.HALF_UP)));
    model.setQtyPackages(!model.getTable().isEmpty() ? String.valueOf(model.getTable().size()) : null);
    model.setCurrencyNames(findCurrency(docStorm, mapLines));
    model.setCurrencyName(findCurrencyCodeService(docId).getCodeEn());
    model.setShipmentName(findShipmentName(mapLines));

    model.setHasInsurance(!insuranceServices.isEmpty());
    model.setContractName(contract != null ? getContractName(contract, formatter) : TAB);
    model.setContractDate(contract != null && contract.getContractDate() != null ? contract.getContractDate().format(formatter) : TAB);
    model.setContractSiteName(getContractSiteName(contract));
    model.setContractorName(contractor != null ? String.format("\"%s\"", contractor.getName()) : TAB);

    model.setShipperNameAndTaxpayerNumber(findNamesAndTaxpayerNumbers(shippers));
    model.setShipperLegalAddress(findFullLegalAddress(shippers));
    model.setShipperFullName(findContactShortFullName(shippersContacts));
    model.setShipperPhone(findShipperPhone(shippersContacts, mapLines));
    model.setShipperPosition(findContactPosition(shippersContacts));
    model.setShipperEmail(findShipperEmail(shippersContacts, mapLines));
    model.setShipperAddress(findAddress(shippersAddresses));

    model.setReceiverNameAndTaxpayerNumber(findNamesAndTaxpayerNumbers(receivers));
    model.setReceiverLegalAddress(findFullLegalAddress(receivers));
    model.setReceiverFullName(findContactShortFullName(receiversContacts));
    model.setReceiverPhone(findReceiverPhone(receiversContacts, mapLines));
    model.setReceiverPosition(findContactPosition(receiversContacts));
    model.setReceiverEmail(findReceiverEmail(receiversContacts, mapLines));
    model.setReceiverAddress(findAddress(receiversAddresses));

    model.setContractorFullName(docStorm.findContractorContactFullName());
    model.setContractorPhone(contractorContact != null ? contractorContact.getPhones().stream()
            .map(this::getPhoneNumberWithExtension)
            .collect(Collectors.joining(", "))
            : TAB);
    model.setContractorEmail(contractorContact != null ? contractorContact.getEmails().stream()
            .map(ContractorContactEmailEntity::getEmail)
            .collect(Collectors.joining(", "))
            : TAB);
    model.setContractorPosition(contractorContact != null ? contractorContact.getPosition() : TAB);
    model.setContractorSignatoryPosition(contractorSignatory != null ? contractorSignatory.getPosition() : TAB);
    model.setForemanSignatoryPosition(foremanSignatory != null ? foremanSignatory.getPosition() : TAB);
    model.setForemanFullName(docStorm.findEmployeeFullName());
    model.setForemanPhone(foremanUser != null && foremanUser.getPhone() != null ? foremanUser.getPhone() : TAB);
    model.setForemanEmail(foremanUser != null && foremanUser.getEmail() != null ? foremanUser.getEmail() : TAB);
    model.setForemanPosition(foremanEmpl != null && foremanEmpl.getPosition() != null ? foremanEmpl.getPosition() : TAB);
    model.setContractorSignatory(doc.getContractorsignatory() != null ? doc.getContractorsignatory().getStormSingleString() : TAB);
    model.setForemanSignatory(doc.getForemansignatory() != null ? doc.getForemansignatory().getStormSingleString() : TAB);
    model.setForemanMandate(foremanMandate != null ? getMandate(foremanMandate, formatter) : TAB);
    model.setContractorMandate(contractorMandate != null ? getMandate(contractorMandate, formatter) : TAB);
    model.setRouts(docStorm.findRoute());
    model.setLogisticOrdersAndProjects(getLogisticOrdersAndProjects(docStorm));
    model.setNoteDefault(defaults.noteDefault);

    data.add(model);

    return data;
  }

  protected String getPhoneNumberWithExtension(ContractorContactPhoneEntity phone) {
    return String.format("%s%s", phone.getPhone(), phone.getExtention() != null ? " доб. " + phone.getExtention() : "");
  }

  protected Map<Integer, ContractorEntity> findReceivers(Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, ContractorEntity> receivers = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().receiver_id != null) {
        ContractorEntity receiverEnt = entityManager.find(ContractorEntity.class, pair.getValue().receiver_id);
        receivers.put(pair.getKey(), receiverEnt);
      }
    }
    return receivers;
  }

  protected Map<Integer, ContractorEntity> findShippers(Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, ContractorEntity> shippers = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().shipper_id != null) {
        ContractorEntity shipperEnt = entityManager.find(ContractorEntity.class, pair.getValue().shipper_id);
        shippers.put(pair.getKey(), shipperEnt);
      }
    }
    return shippers;
  }

  protected Map<Integer, ContractorContactEntity> findShippersContacts(Map<Integer, TransportationDocumentLine> mapLines) {

    Map<Integer, ContractorContactEntity> shippersContacts = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      ContractorContactEntity contact = null;
//      if (pair.getValue().orderShipperContact_id != null) {
//        contact = entityManager.find(ContractorContactEntity.class, pair.getValue().orderShipperContact_id);
//      } else {
      if (pair.getValue().shipperContact_id != null) {
        contact = entityManager.find(ContractorContactEntity.class, pair.getValue().shipperContact_id);
      }
//      }
      if (contact != null) {
        shippersContacts.put(pair.getKey(), contact);
      }
    }
    return shippersContacts;
  }

  protected Map<Integer, ContractorContactEntity> findReceiversContacts(Map<Integer, TransportationDocumentLine> mapLines) {

    Map<Integer, ContractorContactEntity> receiversContacts = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      ContractorContactEntity contact = null;
//      if (pair.getValue().orderReceiverContact_id != null) {
//        contact = entityManager.find(ContractorContactEntity.class, pair.getValue().orderReceiverContact_id);
//      } else {
      if (pair.getValue().receiverContact_id != null) {
        contact = entityManager.find(ContractorContactEntity.class, pair.getValue().receiverContact_id);
      }
//      }
      if (contact != null) {
        receiversContacts.put(pair.getKey(), contact);
      }
    }
    return receiversContacts;
  }

  protected Map<Integer, ContractorAddressEntity> findReceiversAddresses(Map<Integer, TransportationDocumentLine> mapLines) {

    Map<Integer, ContractorAddressEntity> receiversAddresses = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().receiverAddress_id != null) {
        ContractorAddressEntity address = entityManager.find(ContractorAddressEntity.class, pair.getValue().receiverAddress_id);
        receiversAddresses.put(pair.getKey(), address);
      }
    }
    return receiversAddresses;
  }

  protected Map<Integer, ContractorAddressEntity> findShippersAddresses(Map<Integer, TransportationDocumentLine> mapLines) {

    Map<Integer, ContractorAddressEntity> shippersAddresses = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().receiverAddress_id != null) {
        ContractorAddressEntity address = entityManager.find(ContractorAddressEntity.class, pair.getValue().shipperAddress_id);
        shippersAddresses.put(pair.getKey(), address);
      }
    }
    return shippersAddresses;
  }


  protected String findNamesAndTaxpayerNumbers(Map<Integer, ContractorEntity> contractors) {
    Map<Integer, String> namesAndTaxpayerNumbers = new HashMap<>();
    for (Map.Entry<Integer, ContractorEntity> pair : contractors.entrySet()) {
      String taxpayerNumber = pair.getValue().getTaxpayerNumber() != null ? ", ИНН № " + pair.getValue().getTaxpayerNumber() : "";
      String nameAndTaxpayerNumber = String.format("\"%s\"%s", pair.getValue().getName(), taxpayerNumber);
      namesAndTaxpayerNumbers.put(pair.getKey(), nameAndTaxpayerNumber);
    }
    return listToStringWithCount(namesAndTaxpayerNumbers);
  }

  protected String findFullLegalAddress(Map<Integer, ContractorEntity> contractors) {
    Map<Integer, String> legalAddresses = new HashMap<>();
    for (Map.Entry<Integer, ContractorEntity> pair : contractors.entrySet()) {
      String legalAddress = getFullLegalAddress(pair.getValue().getId());
      legalAddresses.put(pair.getKey(), legalAddress);
    }
    return listToStringWithCount(legalAddresses);
  }

  protected String findContactShortFullName(Map<Integer, ContractorContactEntity> contacts) {
    Map<Integer, String> contactShortFullNames = new HashMap<>();
    for (Map.Entry<Integer, ContractorContactEntity> pair : contacts.entrySet()) {
      String contactShortFullName = String.format("%s%s%s",
              pair.getValue().getLastName() != null ? pair.getValue().getLastName() : StormEntity.STR_EMPTY,
              pair.getValue().getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + pair.getValue().getFirstName(),
              pair.getValue().getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + pair.getValue().getMiddleName());
//              pair.getValue().getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + pair.getValue().getFirstName().charAt(0) + Storm.STR_DOT,
//              pair.getValue().getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + pair.getValue().getMiddleName().charAt(0) + Storm.STR_DOT);
      contactShortFullNames.put(pair.getKey(), contactShortFullName);
    }
    return listToStringWithCount(contactShortFullNames);
  }

  protected String findContactShortFullName(ContractorContactEntity contact) {
    if (contact == null) {
      return null;
    }
    return String.format("%s%s%s",
            contact.getLastName() != null ? contact.getLastName() : StormEntity.STR_EMPTY,
            contact.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getFirstName(),
            contact.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getMiddleName());
  }

  protected String findShipperPhone(Map<Integer, ContractorContactEntity> contacts, Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, String> contactPhones = new HashMap<>();
    for (Map.Entry<Integer, ContractorContactEntity> pair : contacts.entrySet()) {
      TransportationDocumentLine line = mapLines.get(pair.getKey());
      LeverageDocumentLineEntity lineEnt = entityManager.find(LeverageDocumentLineEntity.class, line.id);
      String contactPhone = lineEnt.getJobComponentLogistic() != null && lineEnt.getJobComponentLogistic().getShipperPhones() != null ? lineEnt.getJobComponentLogistic().getShipperPhones().stream()
              .map(ContractorContactPhoneEntity::getStormSingleString)
              .collect(Collectors.joining(", ")) : null;
      if (contactPhone != null && !contactPhone.equals("")) {
        contactPhones.put(pair.getKey(), contactPhone);
      }
    }
    return listToStringWithCount(contactPhones);
  }

  protected String findReceiverPhone(Map<Integer, ContractorContactEntity> contacts, Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, String> contactPhones = new HashMap<>();
    for (Map.Entry<Integer, ContractorContactEntity> pair : contacts.entrySet()) {
      TransportationDocumentLine line = mapLines.get(pair.getKey());
      LeverageDocumentLineEntity lineEnt = entityManager.find(LeverageDocumentLineEntity.class, line.id);
      String contactPhone = lineEnt.getJobComponentLogistic() != null && lineEnt.getJobComponentLogistic().getReceiverPhones() != null ? lineEnt.getJobComponentLogistic().getReceiverPhones().stream()
              .map(ContractorContactPhoneEntity::getStormSingleString)
              .collect(Collectors.joining(", ")) : null;
      if (contactPhone != null && !contactPhone.equals("")) {
        contactPhones.put(pair.getKey(), contactPhone);
      }
    }
    return listToStringWithCount(contactPhones);
  }

  protected String getPhoneNumbers(Collection<ContractorContactPhoneEntity> phones) {
    return phones != null ? phones.stream()
            .map(this::getPhoneNumberWithExtension)
            .collect(Collectors.joining(", ")) : null;
  }

  protected String findContactPosition(Map<Integer, ContractorContactEntity> contacts) {
    Map<Integer, String> contactPositions = new HashMap<>();
    for (Map.Entry<Integer, ContractorContactEntity> pair : contacts.entrySet()) {
      String contactPosition = pair.getValue().getPosition();
      if (contactPosition != null) {
        contactPositions.put(pair.getKey(), contactPosition);
      }
    }
    return listToStringWithCount(contactPositions);
  }

  protected String findReceiverEmail(Map<Integer, ContractorContactEntity> contacts, Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, String> contactEmails = new HashMap<>();
    for (Map.Entry<Integer, ContractorContactEntity> pair : contacts.entrySet()) {
      TransportationDocumentLine line = mapLines.get(pair.getKey());
      LeverageDocumentLineEntity lineEnt = entityManager.find(LeverageDocumentLineEntity.class, line.id);
      String contactEmail = lineEnt.getJobComponentLogistic() != null && lineEnt.getJobComponentLogistic().getReceiverEmails() != null ? lineEnt.getJobComponentLogistic().getReceiverEmails().stream()
              .map(ContractorContactEmailEntity::getStormSingleString)
              .collect(Collectors.joining(", ")) : null;
      if (contactEmail != null) {
        contactEmails.put(pair.getKey(), contactEmail);
      }
    }
    return listToStringWithCount(contactEmails);
  }

  protected String findShipperEmail(Map<Integer, ContractorContactEntity> contacts, Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, String> contactEmails = new HashMap<>();
    for (Map.Entry<Integer, ContractorContactEntity> pair : contacts.entrySet()) {
      TransportationDocumentLine line = mapLines.get(pair.getKey());
      LeverageDocumentLineEntity lineEnt = entityManager.find(LeverageDocumentLineEntity.class, line.id);
      String contactEmail = lineEnt.getJobComponentLogistic() != null && lineEnt.getJobComponentLogistic().getShipperEmails() != null ? lineEnt.getJobComponentLogistic().getShipperEmails().stream()
              .map(ContractorContactEmailEntity::getStormSingleString)
              .collect(Collectors.joining(", ")) : null;
      if (contactEmail != null) {
        contactEmails.put(pair.getKey(), contactEmail);
      }
    }
    return listToStringWithCount(contactEmails);
  }

  protected String findEmails(Long contractorContactId) {
    if (contractorContactId == null) {
      return null;
    }
    return ContractorContactEmail.asStream(ContractorContactEmail.class, null, "",
                    new Search().eqUnquoted("contractorContact_id", contractorContactId).eqUnquoted("obsoleted", false))
            .map(StormEntity::presentAsSingleString)
            .collect(Collectors.joining(Storm.ORDERBY_COL_SEP));
  }

  protected String findPhones(Long contractorContactId) {
    if (contractorContactId == null) {
      return null;
    }
    return ContractorContactPhone.asStream(ContractorContactPhone.class, null, "",
                    new Search().eqUnquoted("contractorContact_id", contractorContactId).eqUnquoted("obsoleted", false))
            .map(StormEntity::presentAsSingleString)
            .collect(Collectors.joining(Storm.ORDERBY_COL_SEP));
  }

  protected String findAddress(Map<Integer, ContractorAddressEntity> addresses) {
    Map<Integer, String> fullAddresses = new HashMap<>();
    for (Map.Entry<Integer, ContractorAddressEntity> pair : addresses.entrySet()) {
      String fullAddress = pair.getValue().getFullAddress();
      fullAddresses.put(pair.getKey(), fullAddress);
    }
    return listToStringWithCount(fullAddresses);
  }

  protected String listToStringWithCount(Map<Integer, String> map) {
    if (map.isEmpty()) {
      return null;
    }
    if (map.size() > 1) {
      StringBuilder sb = new StringBuilder();
      Map<String, List<Integer>> map2 = new HashMap<>();
      for (Map.Entry<Integer, String> pair : map.entrySet()) {
        List<Integer> numbers;
        if (!map2.containsKey(pair.getValue())) {
          numbers = new ArrayList<>();
        } else {
          numbers = map2.get(pair.getValue());
        }
        numbers.add(pair.getKey());
        map2.put(pair.getValue(), numbers);
      }

      Map<Integer, Map.Entry<String, List<Integer>>> map3 = new TreeMap<>();
      for (Map.Entry<String, List<Integer>> pair : map2.entrySet()) {
        map3.put(Collections.min(pair.getValue()), pair);
      }

      for (Map.Entry<Integer, Map.Entry<String, List<Integer>>> pair : map3.entrySet()) {
        String numbers = createStringFromIntegerList(pair.getValue().getValue());
        sb.append(numbers).append(". ").append(pair.getValue().getKey()).append("\n");
      }

      return sb.deleteCharAt(sb.length() - 1).toString();
    } else {
      return String.format("%s", map.values().stream().filter(Objects::nonNull).findAny().orElse(""));
    }
  }

  public static String createStringFromIntegerList(List<Integer> list) {
    StringBuilder result = new StringBuilder();

    int start = list.get(0);
    int end = list.get(0);
    for (int i = 1; i < list.size(); i++) {
      if (list.get(i) == end + 1) {
        end = list.get(i);
      } else {
        if (start == end) {
          result.append(start).append(",");
        } else {
          result.append(start).append("-").append(end).append(",");
        }
        start = list.get(i);
        end = list.get(i);
      }
    }

    if (start == end) {
      result.append(start);
    } else {
      result.append(start).append("-").append(end);
    }

    return result.toString();
  }

  protected String findShipmentName(Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, String> shipmentNames = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().logisticsorder_id != null) {
        LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, pair.getValue().logisticsorder_id);
        String shipmentName = findShipmentNameAndCOLs(logisticsOrder);
        shipmentNames.put(pair.getKey(), shipmentName);
      }
    }
    return listToStringWithCount(shipmentNames);
  }

  protected String findShipmentNameAndCOLs(LogisticsOrderEntity logisticsOrderEntity) {
    String result = "";
    if (logisticsOrderEntity != null) {
      Set<CustomerOrderLineEntity> cols = logisticsOrderEntity.getColList();
      String shipmentName = logisticsOrderEntity.getShipmentName();
      String colsNames = cols.stream()
              .map(EntityBase::getStormSingleString)
              .collect(Collectors.joining(StormEntity.STR_COMMA_SPACE));
      String gcNumber = null;
      if (logisticsOrderEntity.getGovernmentContracts() != null) {
        gcNumber = logisticsOrderEntity.getGovernmentContracts().stream()
                .map(EntityBase::getStormSingleString).filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(STR_COMMA_SPACE));
      }
      if (shipmentName != null) {
        result += shipmentName;
      }
      if (!colsNames.equals("")) {
        result += (", № ВС " + colsNames);
      }
      if (gcNumber != null && !gcNumber.equals("")) {
        result += (", № идентификатора " + gcNumber);
      }
    }
    return result.equals("") ? null : result;
  }

  protected String findTotalGrossAmount(TransportationDocument docStorm, Map<Integer, TransportationDocumentLine> mapLines, DecimalFormat decimalFormatter) {
    String totalAmount = decimalFormatter.format(docStorm.findTotalAmount().setScale(2, RoundingMode.HALF_UP));

    if (docStorm.receiver_id == null || docStorm.shipper_id == null) {
      StringBuilder sb = new StringBuilder();
      String amountsFromLines = findAmountFromLines(mapLines, decimalFormatter);
      sb.append(amountsFromLines).append("\n").append("ИТОГО ").append(totalAmount);
      return sb.toString();
    } else {
      return totalAmount;
    }
  }

  protected String findAmountFromLines(Map<Integer, TransportationDocumentLine> mapLines, DecimalFormat decimalFormatter) {
    Map<Integer, String> amounts = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().logisticsorder_id != null) {
        BigDecimal amount;
        List<LogisticsOrderInvoiceEntity> invoices = entityManager.createQuery("select e from LogisticsOrderInvoiceEntity e " +
                        "where e.logisticsOrder.id = :id", LogisticsOrderInvoiceEntity.class)
                .setParameter("id", pair.getValue().logisticsorder_id)
                .getResultList();
        List<Long> currs = invoices.stream()
                .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
                .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
        if (currs.size() == 1) {
          amount = invoices.stream()
                  .map(LogisticsOrderInvoiceEntity::getTotalAmount)
                  .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
          amount = StormEntity.asList(LogisticsOrderInvoice.class, null, "",
                          new Search().eqUnquoted("logisticsorder_id", pair.getValue().logisticsorder_id)).stream()
                  .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        amounts.put(pair.getKey(), decimalFormatter.format(amount.setScale(2, RoundingMode.HALF_UP)));
      }
    }
    return listToStringWithCount(amounts);
  }

  protected String findCurrency(TransportationDocument docStorm, Map<Integer, TransportationDocumentLine> mapLines) {

    StringBuilder sb = new StringBuilder();
    SystemParams systemParams = SystemParams.obtainRO();
    CurrencyEntity basicCurrency = entityManager.find(CurrencyEntity.class, systemParams.currency_id);
    Map<Integer, String> currencies = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      Long currency_id;
      List<LogisticsOrderInvoiceEntity> invoices = entityManager.createQuery("select e from LogisticsOrderInvoiceEntity e " +
                      "where e.logisticsOrder.id = :id", LogisticsOrderInvoiceEntity.class)
              .setParameter("id", pair.getValue().logisticsorder_id)
              .getResultList();
      List<Long> currs = invoices.stream()
              .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
              .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
      if (currs.size() == 1) {
        currency_id = currs.get(0);
      } else {
        currency_id = systemParams.currency_id;
      }
      CurrencyEntity currency = entityManager.find(CurrencyEntity.class, currency_id);
      currencies.put(pair.getKey(), currency.getCodeEn());
    }
    String totalCurr;
    if (currencies.entrySet().size() == 1) {
      totalCurr = currencies.get(1);
    } else {
      totalCurr = basicCurrency.getCodeEn();
    }

    if (docStorm.receiver_id == null || docStorm.shipper_id == null) {
      String curStr = listToStringWithCount(currencies);
      sb.append(curStr).append("\n").append("ИТОГО ").append(totalCurr);
      return sb.toString();
    } else {
      return totalCurr;
    }
  }

  protected String getContractName(ContractEntity contract, DateTimeFormatter formatter) {
    String code = contract.getCode() != null ? contract.getCode() : "";
    String contractType = contract.getContractClass() != null ? contract.getContractClass().getStormSingleString() : "";
    String date = contract.getContractDate() != null ? "от " + contract.getContractDate().format(formatter) + " г." : "";
    return String.format("%s %s %s", contractType, code, date);
  }

  protected String getMandate(PowerOfAttorneyEntity mandate, DateTimeFormatter formatter) {
    String code = mandate.getCode();
    String date = mandate.getDateDocument() != null ? "от " + mandate.getDateDocument().format(formatter) + " г." : null;
    ClassifierEntity classifier = mandate.getClassifier();
    String documentType = classifier != null ? classifier.getName() : "";
    return String.format("%s %s %s", documentType, code, date);
  }

  protected String getLogisticOrdersAndProjects(TransportationDocument docStorm) {
    List<LogisticsOrderEntity> logisticOrders = docStorm.findLogisticsOrders();
    String logisticOrdersSSS = logisticOrders.stream()
            .map(EntityBase::getStormSingleString)
            .collect(Collectors.joining(", "));
    List<ClassifierEntity> projects = logisticOrders.stream()
            .map(LogisticsOrderEntity::getProjectClassification)
            .filter(Objects::nonNull).distinct()
            .collect(Collectors.toList());
    String projectsSSS = projects.stream()
            .map(EntityBase::getStormSingleString)
            .collect(Collectors.joining(", "));
    String order = logisticOrders.size() > 1 ? "Заявки" : "Заявка";
    String project = projects.size() > 1 ? "Проекты" : "Проект";
    return String.format("%s:  %s   %s:  %s", order, logisticOrdersSSS, project, projectsSSS);
  }

  protected String getDimensions(LeverageDocumentPackageEntity pack) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,###.##");
    BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    return String.format("%s x %s x %s", decimalFormatter.format(length), decimalFormatter.format(width), decimalFormatter.format(height));
  }

  protected String getFullLegalAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
  }

  protected List<InstructionsToForwarderTableModel> getTable(Long docId, Map<Integer, TransportationDocumentLine> mapLines) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    List<InstructionsToForwarderTableModel> table = new ArrayList<>();

    Comparator<LeverageDocumentPackageEntity> comparator = Comparator.comparing(s -> s.getLogisticsOrder().getCode());
    comparator = comparator.thenComparing(LeverageDocumentPackageEntity::getNumber);
    List<LeverageDocumentPackageEntity> packs = entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                    "where p.document.id =:docId", LeverageDocumentPackageEntity.class)
            .setParameter("docId", docId)
            .getResultStream().sorted(comparator).collect(Collectors.toList());

    Map<Integer, Long> map = mapLines.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, pair -> pair.getValue().logisticsorder_id));

    for (LeverageDocumentPackageEntity pack : packs) {
      Long loId = pack.getLogisticsOrder() != null ? pack.getLogisticsOrder().getId() : null;
      Integer numberOfLine = !map.isEmpty() ? map.entrySet().stream().filter(pair -> pair.getValue().equals(loId)).findAny().get().getKey() : 0;
      String number = numberOfLine.equals(0) || numberOfLine.equals(1) ? "" : numberOfLine + ". ";
      BigDecimal grossWeight = pack.getGrossWeight() != null ? pack.getGrossWeight().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
      InstructionsToForwarderTableModel row = new InstructionsToForwarderTableModel();
      Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
      Container container = Container.findByID(Container.class, containerId);
      row.setContainerIdentifier(pack.getContainerIdentifier());
      row.setHeight(pack.getDimHeight() != null ? pack.getDimHeight().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
      row.setWidth(pack.getDimWidth() != null ? pack.getDimWidth().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
      row.setLength(pack.getDimLength() != null ? pack.getDimLength().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
      row.setContainerSSS(container != null ? number + container.presentAsSingleString() : null);
      row.setGrossWeight(decimalFormatter.format(grossWeight));
      row.setQtyPackages(pack.getCode());
      row.setNumberOfLine(numberOfLine);
      table.add(row);
    }

    table.sort(Comparator.comparing(InstructionsToForwarderTableModel::getNumberOfLine));

    if (table.isEmpty()) {
      table.add(new InstructionsToForwarderTableModel());
    }
    return table;
  }

  protected CurrencyEntity findCurrencyCodeService(Long docId) {
    SystemParams systemParams = SystemParams.obtainRO();
    List<LeverageDocumentServiceEntity> services = entityManager.createQuery("select s from LeverageDocumentServiceEntity s " +
                    "where s.document.id =:docId ", LeverageDocumentServiceEntity.class)
            .setParameter("docId", docId)
            .getResultList();
    if (!services.isEmpty()) {
      LeverageDocumentServiceEntity serviceDoc = services.get(0);
      Service2ContractEntity s2c = serviceDoc.getService2Contract();
      CurrencyEntity currency = s2c != null && s2c.getContract() != null ? s2c.getContract().getCurrency() : null;
      if (currency != null) {
        return currency;
      }
    }
    return entityManager.find(CurrencyEntity.class, systemParams.currency_id);
  }

  protected List<InstructionsToForwarderServiceModel> getNotInsurenceServiceModels(List<LeverageDocumentServiceEntity> services, String amountNotInsurance) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    List<InstructionsToForwarderServiceModel> table = new ArrayList<>();
    int count = 0;
    for (LeverageDocumentServiceEntity serviceDoc : services) {
      LeverageDocumentService serviceDocStorm = LeverageDocumentService.findByID(LeverageDocumentService.class, serviceDoc.getId());
      Service2ContractEntity s2c = serviceDoc.getService2Contract();
      LeverageDocumentService serviceStorm = LeverageDocumentService.findByID(LeverageDocumentService.class, serviceDoc.getId());
      LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
      SystemParams systemParams = SystemParams.obtainRO();
      ServiceEntity serviceEnt = s2c != null ? s2c.getService() : null;
      InstructionsToForwarderServiceModel serviceModel = new InstructionsToForwarderServiceModel();
      UnitMeasureEntity um = s2c != null ? s2c.getUnitmeasure() : null;
      CurrencyEntity currency = findCurrency(serviceDoc);
      TaxEntity tax = s2c != null && s2c.getContract() != null ? s2c.getContract().getTax() : null;
      BigDecimal taxAmount = null;
      BigDecimal total_amount = null;
      if (serviceDocStorm != null) {
        if (tax != null && currency != null) {
          taxAmount = FinanceHelper.calcTax(serviceDocStorm.amount, false, tax.getTaxRate(), BigDecimal.ONE, currency.getPlacesStore());
        }
        BigDecimal amount = serviceDocStorm.amount != null ? serviceDocStorm.amount : BigDecimal.ZERO;
        total_amount = amount.add(taxAmount != null ? taxAmount : BigDecimal.ZERO);
      }
      if (currency != null && currency.getId().equals(systemParams.currency_id)) {
        total_amount = invoiceService.getAmountBasicCurrency(serviceStorm.total_amount, serviceStorm.currency_id, serviceStorm.created_at, systemParams.currency_id);
      }

      Map<String, BigDecimal> currencyTotalAmount = getCurrencyTotalAmount(serviceDoc);

      serviceModel.setServiceName(serviceEnt != null ? serviceEnt.getStormSingleString() : null);
      serviceModel.setUnitmeasure(um != null ? um.getStormSingleString() : null);
      serviceModel.setQty(serviceDoc.getQty() != null ? serviceDoc.getQty().setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(0, RoundingMode.HALF_UP));
      serviceModel.setCurrencyCode(currencyTotalAmount.keySet().stream().findAny().orElse(null));
      serviceModel.setCost(serviceDocStorm != null && serviceDocStorm.cost != null ? serviceDocStorm.cost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
      serviceModel.setTax(tax != null ? tax.getStormSingleString() : null);
      serviceModel.setTotalAmount(total_amount != null ? total_amount.setScale(2, RoundingMode.HALF_UP) : null);
      serviceModel.setNumber(String.valueOf(++count));
      serviceModel.setAmountNotInsurance(amountNotInsurance);
      table.add(serviceModel);
    }
//    if (table.isEmpty()) {
//      InstructionsToForwarderServiceModel serviceModel = new InstructionsToForwarderServiceModel();
//      table.add(serviceModel);
//    }
    return table;
  }

  protected List<LeverageDocumentServiceEntity> getServices(Long docId, boolean IsNotInsurance) {
    List<LeverageDocumentServiceEntity> services = entityManager.createQuery("select s from LeverageDocumentServiceEntity s " +
                    "where s.document.id =:docId ", LeverageDocumentServiceEntity.class)
            .setParameter("docId", docId)
            .getResultList();
    List<LeverageDocumentServiceEntity> resultServices = new ArrayList<>();
    for (LeverageDocumentServiceEntity serviceDoc : services) {
      Service2ContractEntity s2c = serviceDoc.getService2Contract();
      ServiceEntity serviceEnt = s2c != null ? s2c.getService() : null;
      ru.rightstep.scmo.models.scmo_mdm.Service service = null;
      if (serviceEnt != null) {
        service = StormEntity.findByID(ru.rightstep.scmo.models.scmo_mdm.Service.class, serviceEnt.getId());
      }
      Boolean isIns = false;
      if (service != null && service.externalCols.containsKey("insurance")) {
        isIns = (Boolean) service.externalCols.get("insurance");
      }
      if (!isIns && IsNotInsurance) {
        resultServices.add(serviceDoc);
      }
      if (isIns && !IsNotInsurance) {
        resultServices.add(serviceDoc);
      }
    }
    return resultServices;
  }

  protected Map<String, BigDecimal> getCurrencyTotalAmount(LeverageDocumentServiceEntity service) {
    Service2ContractEntity s2c = service.getService2Contract();
    LeverageDocumentService serviceStorm = LeverageDocumentService.findByID(LeverageDocumentService.class, service.getId());
    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();
    TaxEntity tax = s2c != null && s2c.getContract() != null ? s2c.getContract().getTax() : null;
    BigDecimal taxAmount = null;
    BigDecimal total_amount = null;
    CurrencyEntity currency = findCurrency(service);
    LeverageDocumentService serviceDocStorm = LeverageDocumentService.findByID(LeverageDocumentService.class, service.getId());
    if (serviceDocStorm != null) {
      if (tax != null && currency != null) {
        taxAmount = FinanceHelper.calcTax(serviceDocStorm.amount, false, tax.getTaxRate(), BigDecimal.ONE, currency.getPlacesStore());
      }
      BigDecimal amount = serviceDocStorm.amount != null ? serviceDocStorm.amount : BigDecimal.ZERO;
      total_amount = amount.add(taxAmount != null ? taxAmount : BigDecimal.ZERO);
    }
    if (currency != null && currency.getId().equals(systemParams.currency_id)) {
      total_amount = invoiceService.getAmountBasicCurrency(serviceStorm.total_amount, serviceStorm.currency_id, serviceStorm.created_at, systemParams.currency_id);
    }
    Map<String, BigDecimal> map = new HashMap<>();
    map.put(currency.getCodeEn(), total_amount != null ? total_amount : BigDecimal.ZERO);
    return map;
  }

  protected CurrencyEntity findCurrency(LeverageDocumentServiceEntity service) {
    SystemParams systemParams = SystemParams.obtainRO();
    Service2ContractEntity s2c = service.getService2Contract();
    CurrencyEntity currency = s2c != null && s2c.getContract() != null ? s2c.getContract().getCurrency() : null;
    if (currency != null) {
      return currency;
    }
    return entityManager.find(CurrencyEntity.class, systemParams.currency_id);
  }

  protected Map<String, BigDecimal> getTotalCurrencyAmount(List<LeverageDocumentServiceEntity> services) {
    Map<String, BigDecimal> totalCurrencyAmount = new HashMap<>();
    for (LeverageDocumentServiceEntity service : services) {
      Map<String, BigDecimal> currencyAmount = getCurrencyTotalAmount(service);
      String currCode = currencyAmount.keySet().stream().findAny().orElse(null);
      BigDecimal amount = currencyAmount.values().stream().findAny().orElse(BigDecimal.ZERO);
      if (!totalCurrencyAmount.containsKey(currCode)) {
        totalCurrencyAmount.put(currCode, amount);
      } else {
        totalCurrencyAmount.put(currCode, totalCurrencyAmount.get(currCode).add(amount));
      }
    }
    return totalCurrencyAmount;
  }

  protected String findNotes(Map<Integer, TransportationDocumentLine> mapLines) {
    Map<Integer, String> notes = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : mapLines.entrySet()) {
      if (pair.getValue().logisticsorder_id != null) {
        LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, pair.getValue().logisticsorder_id);
        if (logisticsOrder != null && logisticsOrder.getNote() != null) {
          notes.put(pair.getKey(), logisticsOrder.getNote());
        }
      }
    }
    return listToStringWithCount(notes);
  }

  protected String findDeliveryTime(TransportationDocument docStorm) {
    ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
    Integer days = serviceLeverageDocument.calcExecutionTime(docStorm.id);
    return days != null ? String.valueOf(days) : null;
  }

  protected String findDateCalcStart(TransportationDocument docStorm, DateTimeFormatter formatter) {
    LocalDateTime dateCalcStart = docStorm.findDateCalcStart();
    return dateCalcStart != null ? dateCalcStart.format(formatter) : null;
  }

  protected String findDateCalcEnd(TransportationDocument docStorm, DateTimeFormatter formatter) {
    LocalDateTime dateCalcEnd = docStorm.findDateCalcEnd();
    return dateCalcEnd != null ? dateCalcEnd.format(formatter) : null;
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

  protected String getContractSiteName(ContractEntity contract) {
    return contract != null && contract.getSite() != null && contract.getSite().getContractor() != null
            ? String.format("\"%s\"", contract.getSite().getContractor().getName())
            : null;
  }
}
