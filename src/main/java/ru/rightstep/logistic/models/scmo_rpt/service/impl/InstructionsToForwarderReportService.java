package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentService;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderServiceModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderTableModel;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.FinanceHelper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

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

    List<InstructionsToForwarderModel> data = new ArrayList<>();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    LocalDateTime dateCalcStart = docStorm.findDateCalcStart();
    LocalDateTime dateCalcEnd = docStorm.dateCalcEnd != null ? docStorm.dateCalcEnd : docStorm.getDateCalcEndEarliestLeverage();
    long duration = dateCalcStart != null && dateCalcEnd != null ? Duration.between(dateCalcStart, dateCalcEnd).toMillis() : 0;
    String deliveryTime = String.format("%2d", TimeUnit.MILLISECONDS.toDays(duration));
    CurrencyEntity currency = findCurrency(docStorm);
    ContractEntity contract = doc.getContract();
    ContractorEntity shipper = doc.getShipper();
    ContractorEntity receiver = doc.getReceiver();
    ContractorEntity contractor = doc.getContractor();
    ContractorAddressEntity receiverAddress = doc.getReceiverAddress();
    ContractorContactEntity receiverContact = doc.getReceiverContact();
    ContractorContactEntity shipperContact = doc.getShipperContact();
    ContractorContactEntity contractorContact = doc.getContractorContact();
    ContractorContactEntity contractorSignatory = doc.getContractorsignatory();
    ContractorContactEntity foremanSignatory = doc.getForemansignatory();
    ContractorAddressEntity shipperAddress = doc.getShipperAddress();
    String receiverCity = receiverAddress != null && receiverAddress.getAddress() != null ? receiverAddress.getAddress().getCity() : null;
    String shipperCity = shipperAddress != null && shipperAddress.getAddress() != null ? shipperAddress.getAddress().getCity() : null;
    PowerOfAttorneyEntity foremanMandate = doc.getForemanmandate();
    PowerOfAttorneyEntity contractorMandate = doc.getContractormandate();

    Long foremanUserId = empService.getUserByEmployee(docStorm.foreman_id);

    UserEntity foremanUser = (foremanUserId==null)? null : entityManager.find(UserEntity.class, foremanUserId);

    EmployeeEntity foremanEmpl = doc.getForeman();
    BigDecimal amountInsurance = getAmountInsurance(docStorm);
    BigDecimal amountNotInsurance = getAmountNotInsurance(docStorm);

    InstructionsToForwarderModel model = new InstructionsToForwarderModel();
    model.setDocDate(LocalDateTime.now().format(formatter));
    model.setDocNumber(doc.getContractorOrderNumber() != null ? doc.getContractorOrderNumber() : TAB);
    model.setDateCalcStart(dateCalcStart != null ? dateCalcStart.format(formatter) : TAB);
    model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : TAB);
    model.setNote(docStorm.findNote());
    model.setTransportationType(doc.getTransportationType() != null ? doc.getTransportationType().getName() : TAB);
    model.setDeliveryTime(deliveryTime + " д.");
    model.setGovernmentContractNames(docStorm.getGovernmentContractNames());
    model.setInvoicesName(docStorm.findInvoicesNames());
    model.setTable(getTable(docId));
    model.setServices(getNotInsuarenceServices(docId, amountNotInsurance));
    model.setComment(docStorm.findShipmentInformation(", \n"));
    model.setInsuranceAmount(decimalFormatter.format(amountInsurance));
    model.setNotInsuranceAmount(decimalFormatter.format(amountNotInsurance));
    model.setTotalGrossAmount(decimalFormatter.format(docStorm.findTotalAmount().setScale(2, RoundingMode.HALF_UP)));
    model.setTotalGrossWeight(decimalFormatter.format(docStorm.findTotalGrossWeight().setScale(2, RoundingMode.HALF_UP)));
    model.setQtyPackages(docStorm.findTotalQtyPackages().toString());
    model.setCurrencyName(currency.getCodeEn());
    model.setShipmentName(docStorm.findShipmentNamesAndCOLs("\n"));
    model.setHasInsurance(amountInsurance.compareTo(BigDecimal.ZERO) > 0);
    model.setContractName(contract != null ? getContractName(contract, formatter) : TAB);
    model.setContractDate(contract != null && contract.getContractDate() != null ? contract.getContractDate().format(formatter) : TAB);
    model.setContractSiteName(contract != null && contract.getSite() != null && contract.getSite().getContractor() != null
            ? String.format("\"%s\"", contract.getSite().getContractor().getName())
            : TAB);
    model.setShipperName(shipper != null ? String.format("\"%s\"", shipper.getName()) : TAB);
    model.setShipperTaxpayerNumber(shipper != null ? shipper.getTaxpayerNumber() : TAB);
    model.setShipperLegalAddress(shipper != null ? getFullLegalAddress(shipper.getId()) : TAB);
    model.setShipperFullName(docStorm.findShipperContactShortFullName());
    model.setShipperPhone(shipperContact != null ? shipperContact.getPhone() : TAB);
    model.setShipperPosition(shipperContact != null ? shipperContact.getPosition() : TAB);
    model.setShipperEmail(shipperContact != null ? shipperContact.getEmail() : TAB);
    model.setShipperAddress(shipperAddress != null ? shipperAddress.getFullAddress() : TAB);
    model.setContractorName(contractor != null ? String.format("\"%s\"", contractor.getName()) : TAB);
    model.setReceiverLegalAddress(receiver != null ? getFullLegalAddress(receiver.getId()) : TAB);
    model.setReceiverNameAndTaxpayerNumber(docStorm.findRecieverNameAndTaxpayerNumber() != null ? docStorm.findRecieverNameAndTaxpayerNumber() : TAB);
    model.setReceiverFullName(docStorm.findReceiverContactShortFullName());
    model.setReceiverPhone(receiverContact != null ? receiverContact.getPhone() : TAB);
    model.setReceiverPosition(receiverContact != null ? receiverContact.getPosition() : TAB);
    model.setReceiverEmail(receiverContact != null ? receiverContact.getEmail() : TAB);
    model.setReceiverAddress(receiverAddress != null ? receiverAddress.getFullAddress() : TAB);
    model.setContractorFullName(docStorm.findContractorContactShortFullName() != null ? docStorm.findContractorContactShortFullName() : TAB);
    model.setContractorPhone(contractorContact != null ? contractorContact.getPhone() : TAB);
    model.setContractorEmail(contractorContact != null ? contractorContact.getEmail() : TAB);
    model.setContractorPosition(contractorContact != null ? contractorContact.getPosition() : TAB);
    model.setContractorSignatoryPosition(contractorSignatory != null ? contractorSignatory.getPosition() : TAB);
    model.setForemanSignatoryPosition(foremanSignatory != null ? foremanSignatory.getPosition() : TAB);
    model.setForemanFullName(docStorm.findEmployeeShortFullName());
    model.setForemanPhone(foremanUser != null && foremanUser.getPhone() != null ? foremanUser.getPhone() : TAB);
    model.setForemanEmail(foremanUser != null && foremanUser.getEmail() != null ? foremanUser.getEmail() : TAB);
    model.setForemanPosition(foremanEmpl != null && foremanEmpl.getPosition() != null ? foremanEmpl.getPosition() : TAB);
    model.setContractorSignatory(doc.getContractorsignatory() != null ? doc.getContractorsignatory().getStormSingleString() : TAB);
    model.setForemanSignatory(doc.getForemansignatory() != null ? doc.getForemansignatory().getStormSingleString() : TAB);
    model.setForemanMandate(foremanMandate != null ? getMandate(foremanMandate, formatter) : TAB);
    model.setContractorMandate(contractorMandate != null ? getMandate(contractorMandate, formatter) : TAB);
    model.setRouts(receiverCity != null && shipperCity != null ? String.format("%s - %s", shipperCity, receiverCity) : TAB);
    model.setLogisticOrdersAndProjects(getLogisticOrdersAndProjects(docStorm));

    data.add(model);

    return data;
  }

  private CurrencyEntity findCurrency(TransportationDocument docStorm) {
    SystemParams systemParams = SystemParams.obtainRO();
    Long currencyId;
    List<Long> logisticsOrderIds = docStorm.findLogisticsOrders().stream()
            .map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<LogisticsOrderInvoiceEntity> listInvoice = entityManager.createQuery(
                    "select e from LogisticsOrderInvoiceEntity e where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
            .setParameter("ids", logisticsOrderIds)
            .getResultList();
    List<Long> currs = listInvoice.stream()
            .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
            .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
    if (currs.size() == 1) {
      currencyId = currs.get(0);
    } else {
      currencyId = systemParams.currency_id;
    }
    return entityManager.find(CurrencyEntity.class, currencyId);
  }

  private String getContractName(ContractEntity contract, DateTimeFormatter formatter) {
    String code = contract.getCode() != null ? contract.getCode() : "";
    String contractType = contract.getContractClass() != null ? contract.getContractClass().getStormSingleString() : "";
    String date = contract.getContractDate() != null ? "от " + contract.getContractDate().format(formatter) + " г." : "";
    return String.format("%s %s %s", contractType, code, date);
  }

  private String getMandate(PowerOfAttorneyEntity mandate, DateTimeFormatter formatter) {
    String code = mandate.getCode();
    String date = mandate.getDateDocument() != null ? "от " + mandate.getDateDocument().format(formatter) + " г." : null;
    ClassifierEntity classifier = mandate.getClassifier();
    String documentType = classifier != null ? classifier.getName() : "";
    return String.format("%s %s %s", documentType, code, date);
  }

  private String getLogisticOrdersAndProjects(TransportationDocument docStorm) {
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

  private BigDecimal getAmountInsurance(TransportationDocument docStorm) {
    List<LeverageDocumentService> services = LeverageDocumentService.asList(LeverageDocumentService.class, null, "",
            new Search().eqUnquoted("document_id", docStorm.id));
    BigDecimal amount = BigDecimal.ZERO;
    for (LeverageDocumentService service : services) {
      ru.rightstep.scmo.models.scmo_mdm.Service serv = ru.rightstep.scmo.models.scmo_mdm.Service.findByID(ru.rightstep.scmo.models.scmo_mdm.Service.class, service.service_id);
      Boolean isIns = false;
      if (serv != null && serv.externalCols.containsKey("insurance")) {
        isIns = (Boolean) serv.externalCols.get("insurance");
      }
      if (isIns) {
        amount = amount.add(service.total_amount != null ? service.total_amount : BigDecimal.ZERO);
      }
    }
    return amount.setScale(2, RoundingMode.HALF_UP);
  }

  private BigDecimal getAmountNotInsurance(TransportationDocument docStorm) {
    List<LeverageDocumentService> services = LeverageDocumentService.asList(LeverageDocumentService.class, null, "",
            new Search().eqUnquoted("document_id", docStorm.id));
    BigDecimal amount = BigDecimal.ZERO;
    for (LeverageDocumentService service : services) {
      ru.rightstep.scmo.models.scmo_mdm.Service serv = ru.rightstep.scmo.models.scmo_mdm.Service.findByID(ru.rightstep.scmo.models.scmo_mdm.Service.class, service.service_id);
      Boolean isIns = false;
      if (serv != null && serv.externalCols.containsKey("insurance")) {
        isIns = (Boolean) serv.externalCols.get("insurance");
      }
      if (!isIns) {
        amount = amount.add(service.total_amount != null ? service.total_amount : BigDecimal.ZERO);
      }
    }
    return amount.setScale(2, RoundingMode.HALF_UP);
  }

  private String getDimensions(LeverageDocumentPackageEntity pack) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,###.##");
    BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    return String.format("%s x %s x %s", decimalFormatter.format(length), decimalFormatter.format(width), decimalFormatter.format(height));
  }

  private String getFullLegalAddress(Long contractorId) {
    ContractorAddressEntity address = entityManager.createQuery("select e from ContractorAddressEntity e " +
                    "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
            .setParameter("cId", contractorId)
            .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
            .getResultStream().findAny().orElse(null);
    return address != null ? address.getFullAddress() : null;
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

  private List<InstructionsToForwarderTableModel> getTable(Long docId) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    List<InstructionsToForwarderTableModel> table = new ArrayList<>();
    List<LeverageDocumentPackageEntity> packs = entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                    "where p.document.id =:docId", LeverageDocumentPackageEntity.class)
            .setParameter("docId", docId)
            .getResultList();

    for (LeverageDocumentPackageEntity pack : packs) {
      BigDecimal grossWeight = pack.getGrossWeight() != null ? pack.getGrossWeight().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
      InstructionsToForwarderTableModel row = new InstructionsToForwarderTableModel();
      Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
      Container container = Container.findByID(Container.class, containerId);
      row.setDimensions(getDimensions(pack));
      row.setContainerSSS(container != null ? container.presentAsSingleString() : null);
      row.setGrossWeight(decimalFormatter.format(grossWeight));
      row.setQtyPackages(pack.getCode());
      table.add(row);
    }

    if (table.isEmpty()) {
      table.add(new InstructionsToForwarderTableModel());
    }
    return table;
  }

  private List<InstructionsToForwarderServiceModel> getNotInsuarenceServices(Long docId, BigDecimal amountNotInsurance) {
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    List<InstructionsToForwarderServiceModel> table = new ArrayList<>();
    List<LeverageDocumentServiceEntity> services = entityManager.createQuery("select s from LeverageDocumentServiceEntity s " +
            "where s.document.id =:docId ", LeverageDocumentServiceEntity.class)
            .setParameter("docId", docId)
            .getResultList();
    int count = 0;
    for (LeverageDocumentServiceEntity serviceDoc : services) {
      LeverageDocumentService serviceDocStorm = LeverageDocumentService.findByID(LeverageDocumentService.class, serviceDoc.getId());
      Service2ContractEntity s2c = serviceDoc.getService2Contract();
      ServiceEntity serviceEnt = s2c !=null ? s2c.getService() : null;
      ru.rightstep.scmo.models.scmo_mdm.Service service = null;
      if (serviceEnt != null) {
        service = StormEntity.findByID(ru.rightstep.scmo.models.scmo_mdm.Service.class, serviceEnt.getId());
      }
      Boolean isIns = false;
      if (service != null && service.externalCols.containsKey("insurance")) {
        isIns = (Boolean) service.externalCols.get("insurance");
      }
      if (!isIns) {
        InstructionsToForwarderServiceModel serviceModel = new InstructionsToForwarderServiceModel();
        UnitMeasureEntity um = s2c != null ? s2c.getUnitmeasure() : null;
        CurrencyEntity currency = s2c != null && s2c.getContract() != null ? s2c.getContract().getCurrency() : null;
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

        serviceModel.setServiceName(serviceEnt != null ? serviceEnt.getStormSingleString() : null);
        serviceModel.setUnitmeasure(um != null ? um.getStormSingleString() : null);
        serviceModel.setQty(decimalFormatter.format(serviceDoc.getQty() != null ? serviceDoc.getQty() : BigDecimal.ZERO));
        serviceModel.setCurrencyCode(currency != null ? currency.getCodeEn() : null);
        serviceModel.setAmount(decimalFormatter.format(serviceDocStorm != null && serviceDocStorm.amount != null ? serviceDocStorm.amount : BigDecimal.ZERO));
        serviceModel.setTax(tax != null ? tax.getStormSingleString() : null);
        serviceModel.setTotalAmount(decimalFormatter.format(total_amount));
        serviceModel.setNumber(String.valueOf(++count));
        serviceModel.setAmountNotInsurance(decimalFormatter.format(amountNotInsurance));
        table.add(serviceModel);
      }
    }
    if (table.isEmpty()) {
      InstructionsToForwarderServiceModel serviceModel = new InstructionsToForwarderServiceModel();
      table.add(serviceModel);
    }
    return table;
  }
}
