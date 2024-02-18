package ru.rightstep.logistic.models.scmo_rpt.service.impl;

import org.springframework.stereotype.Service;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderModel;
import ru.rightstep.logistic.models.scmo_rpt.service.models.InstructionsToForwarderTableModel;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_rpt.ScmoReport;
import ru.rightstep.scmo.models.scmo_rpt.service.impl.AbstractReportDataService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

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
    LocalDateTime dateCalcStart = docStorm.findDateCalcStart();
    LocalDateTime dateCalcEnd = docStorm.findDateCalcEnd();
    long duration = dateCalcStart != null && dateCalcEnd != null ? Duration.between(dateCalcStart, dateCalcEnd).toMillis() : 0;
    String deliveryTime = String.format("%2d", TimeUnit.MILLISECONDS.toHours(duration) + 1);
    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", docId));
    CurrencyEntity currency = docStorm.findFinalCurrency();
    ContractEntity contract = doc.getContract();
    ContractorEntity shipper = doc.getShipper();
    ContractorEntity receiver = doc.getContractor();
    ContractorAddressEntity receiverAddress = doc.getReceiverAddress();
    ContractorContactEntity receiverContact = doc.getReceiverContact();
    ContractorContactEntity shipperContact = doc.getShipperContact();
    ContractorContactEntity contractorContact = doc.getContractorContact();
    ContractorAddressEntity shipperAddress = doc.getShipperAddress();
    UserEntity foreman = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
            entityManager.createQuery("select e from UserEntity e " +
                            "join fetch e.employee empl " +
                            "where empl.id =:id", UserEntity.class)
                    .setParameter("id", docStorm.foreman_id)
                    .getResultStream()
                    .findAny().orElse(null), null);

    InstructionsToForwarderModel model = new InstructionsToForwarderModel();
    model.setDocDate(doc.getCreateDate() != null ? doc.getCreateDate().format(formatter) : TAB);
    model.setDocNumber(doc.getCreateDate() != null ? doc.getCode() : TAB);
    model.setDateCalcStart(dateCalcStart != null ? dateCalcStart.format(formatter) : TAB);
    model.setDateCalcEnd(dateCalcEnd != null ? dateCalcEnd.format(formatter) : TAB);
    model.setNote(docStorm.findNote());
    model.setTransportationType(doc.getTransportationType() != null ? doc.getTransportationType().getName() : TAB);
    model.setDeliveryTime(deliveryTime + " ч.");
    model.setGovernmentContractNames(docStorm.getGovernmentContractNames());
    model.setInvoicesName(docStorm.findInvoicesNames());
    model.setTable(getTable(docId));
    model.setComment(docStorm.findShipmentInformation(", \n"));
//    model.setInsuranceAmount(docStorm.findAmountByInsurance(true).stripTrailingZeros().toPlainString());
    model.setInsuranceAmount(String.valueOf(0));
    model.setNotInsuranceAmount(docStorm.findAmountByService().setScale(2, RoundingMode.HALF_UP).toPlainString() + ", " + docStorm.findFinalCurrency().getName());
    model.setTotalGrossAmount(docStorm.findTotalAmount().toPlainString());
    model.setTotalGrossWeight(docStorm.findTotalGrossWeight().stripTrailingZeros().toPlainString());
    model.setQtyPackages(docStorm.findTotalQtyPackages().toString());
    model.setCurrencyName(currency.getName());
    model.setShipmentName(docStorm.findShipmentNames("\n"));
    model.setHasInsurance(docStorm.hasInsurance());
    model.setContractName(contract != null ? contract.getName() : TAB);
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
    model.setReceiverName(receiver != null ? String.format("\"%s\"", receiver.getName()) : TAB);
    model.setReceiverLegalAddress(receiver != null ? getFullLegalAddress(receiver.getId()) : TAB);
    model.setReceiverFullName(docStorm.findReceiverContactShortFullName());
    model.setReceiverPhone(receiverContact != null ? receiverContact.getPhone() : TAB);
    model.setReceiverPosition(receiverContact != null ? receiverContact.getPosition() : TAB);
    model.setReceiverEmail(receiverContact != null ? receiverContact.getEmail() : TAB);
    model.setReceiverAddress(receiverAddress != null ? receiverAddress.getFullAddress() : TAB);
    model.setContractorFullName(docStorm.findContractorContactShortFullName() != null ? docStorm.findContractorContactShortFullName() : TAB);
    model.setContractorPhone(contractorContact != null ? contractorContact.getPhone() : TAB);
    model.setContractorEmail(contractorContact != null ? contractorContact.getEmail() : TAB);
    model.setForemanFullName(docStorm.findEmployeeShortFullName());
    model.setForemanPhone(foreman.getPhone() != null ? foreman.getPhone() : TAB);
    model.setForemanEmail(foreman.getEmail() != null ? foreman.getEmail() : TAB);
    model.setContractorSignatory(doc.getContractorsignatory() != null ? doc.getContractorsignatory().getStormSingleString() : TAB);
    model.setForemanSignatory(doc.getForemansignatory() != null ? doc.getForemansignatory().getStormSingleString() : TAB);
    model.setForemanMandate(doc.getForemanmandate() != null ? doc.getForemanmandate().getStormSingleString() : TAB);
    model.setContractorMandate(doc.getContractormandate() != null ? doc.getContractormandate().getStormSingleString() : TAB);
    model.setRouts(docStorm.findRouteRevisions() != null ? docStorm.findRouteRevisions() : TAB);

    data.add(model);

    return data;
  }

  private String getDimensions(LeverageDocumentPackageEntity pack) {
    String length = pack.getDimLength() != null ? pack.getDimLength().stripTrailingZeros().toPlainString() : "";
    String width = pack.getDimWidth() != null ? pack.getDimWidth().stripTrailingZeros().toPlainString() : "";
    String height = pack.getDimHeight() != null ? pack.getDimHeight().stripTrailingZeros().toPlainString() : "";
    return String.format("%s * %s * %s", length, width, height);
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
    List<InstructionsToForwarderTableModel> table = new ArrayList<>();
    List<LeverageDocumentPackageEntity> packs = entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                    "where p.document.id =:docId", LeverageDocumentPackageEntity.class)
            .setParameter("docId", docId)
            .getResultList();
    LinkedList<LeverageDocumentPackageEntity> lst = new LinkedList<>(packs);
    while (!lst.isEmpty()) {
      LeverageDocumentPackageEntity pack = lst.poll();
      List<LeverageDocumentPackageEntity> packsLike = lst.stream()
              .filter(packInternal -> Objects.equals(packInternal.getContainer(), pack.getContainer()))
              .filter(packInternal -> Objects.equals(packInternal.getGrossWeight(), pack.getGrossWeight()))
              .filter(packInternal -> Objects.equals(packInternal.getDimHeight(), pack.getDimHeight()))
              .filter(packInternal -> Objects.equals(packInternal.getDimLength(), pack.getDimLength()))
              .filter(packInternal -> Objects.equals(packInternal.getDimWidth(), pack.getDimWidth()))
              .collect(Collectors.toList());

      lst.removeIf(packsLike::contains);
      packsLike.add(pack);
      int qty = packsLike.stream().map(LeverageDocumentPackageEntity::getQty).filter(Objects::nonNull).mapToInt(Integer::intValue).sum();

      InstructionsToForwarderTableModel row = new InstructionsToForwarderTableModel();
      Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
      Container container = Container.findByID(Container.class, containerId);
      row.setDimensions(getDimensions(pack));
      row.setContainerSSS(container != null ? container.presentAsSingleString() : null);
      row.setGrossWeight(pack.getGrossWeight() != null ? pack.getGrossWeight().stripTrailingZeros().toPlainString() : BigDecimal.ZERO.toPlainString());
      row.setQtyPackages(String.valueOf(qty));
      table.add(row);
    }
    return table;
  }
}
