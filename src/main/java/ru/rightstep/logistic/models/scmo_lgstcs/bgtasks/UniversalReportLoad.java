package ru.rightstep.logistic.models.scmo_lgstcs.bgtasks;

import org.apache.commons.lang3.StringUtils;
import ru.rightstep.core.bgtasks.BackgroundProcess;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.TransportationType;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityModal;
import ru.rightstep.scmo.storm.columnsearch.Search;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA_SPACE;

public class UniversalReportLoad extends BackgroundProcess<UniversalReportLoad.UniversalReportLoadConf> {

  @Override
  public void execute(UniversalReportLoadConf config, EntityManager em) throws Exception {

    int periodDays = 1;
    if (config != null) {
      periodDays = config.getPeriodDays();
    }

// Находим список id логистических заявок:
//      со статусом, не равным Выполнено
//     +со статусом, равным Выполнено и с датой изменения в диапазоне от Сегодня минус Период до Сегодня

    List<Long> completedStatusIds = Status.completedStatusIds();
    LocalDateTime endDate = LocalDateTime.now();
    LocalDateTime startDate = endDate.minus(periodDays, ChronoUnit.DAYS);
    IEmployeeService empService = Storm.getBean(IEmployeeService.class);
    StormResult res;
    Long rfTransServiceType_id = em.createQuery("select s.id from ServiceTypeEntity s where s.code =:codeRfTrans", Long.class)
            .setParameter("codeRfTrans", ServiceTypeEntity.Codes.RF_TRANSPORTATION)
            .getResultStream().findAny().orElse(null);
    Long internServiceType_id = em.createQuery("select s.id from ServiceTypeEntity s where s.code =:codeintern ", Long.class)
            .setParameter("codeintern", ServiceTypeEntity.Codes.INTERNATIONAL_TRANSPORTATION)
            .getResultStream().findAny().orElse(null);

    List<Long> loIds = em.createQuery("select lo.id from LogisticsOrderEntity lo " +
                    "where (lo.status.id not in (:stIds) and lo.createDate is not null) " +
                    "or (lo.status.id in (:stIds) and lo.createDate is not null and lo.updateDate between :startDate and :endDate) ", Long.class)
            .setParameter("stIds", completedStatusIds)
            .setParameter("endDate", endDate)
            .setParameter("startDate", startDate)
            .getResultList();

    double progress = 0;
    double percent = Math.ceil((100.0 / loIds.size()) * Math.pow(10, 2)) / Math.pow(10, 2);

    for (Long loId : loIds) {
      LogisticsOrder lo = LogisticsOrder.findByID(LogisticsOrder.class, loId);
      if (lo.str_code.endsWith("A") || lo.str_code.endsWith("А")) {
        continue;
      }
      // находим строки Витрины по id заявки.
      List<UniversalReportLine> lines = UniversalReportLine.asList(UniversalReportLine.class, null, "", new Search().eqUnquoted("logisticsorder_id", loId));

      // ищем строку заявки, если ее нет, то создаем новую
      UniversalReportLine loLine = lines.stream()
              .filter(line -> UniversalReportLine.OBJECT_TYPE.OR.name().equals(line.loObjectType))
              .findAny().orElse(new UniversalReportLine());

      List<JobLeverage> leverages = JobLeverage.asList(JobLeverage.class, null, "index", new Search().eqUnquoted("logisticsorder_id", loId));
      LogisticsOrderEntity loEnt = em.find(LogisticsOrderEntity.class, loId);
      List<TransportationLogViewEntity> leverageList = em
              .createQuery("select e from TransportationLogViewEntity e " +
                      "join fetch e.firstJobstep js " +
                      "where e.bomLevel > 1 and e.logisticsorder.id = :loId " +
                      "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
              .setParameter("loId", loId)
              .setParameter("type", LEVERAGE)
              .getResultList();
      Long firstDocId = leverageList.stream()
              .filter(lv -> lv.getIsFirstLeverage() && lv.getDocument() != null)
              .map(TransportationLogViewEntity::getDocument)
              .map(EntityBase::getId)
              .findAny().orElse(null);
      Long lastDocId = leverageList.stream()
              .filter(lv -> lv.getIsFinalLeverage() && lv.getDocument() != null)
              .map(TransportationLogViewEntity::getDocument)
              .map(EntityBase::getId)
              .findAny().orElse(null);
      LeverageDocument firstDoc = LeverageDocument.findByID(LeverageDocument.class, firstDocId);
      LeverageDocument lastDoc = LeverageDocument.findByID(LeverageDocument.class, lastDocId);
      List<LogisticsOrderPackagesEntity> packages = em
              .createQuery("select e from LogisticsOrderPackagesEntity e " +
                      "where e.logisticsOrder.id = :id", LogisticsOrderPackagesEntity.class)
              .setParameter("id", loId)
              .getResultList();
      Integer qty = packages.parallelStream()
              .map(LogisticsOrderPackagesEntity::getQty).filter(Objects::nonNull)
              .reduce(0, Integer::sum);
      BigDecimal total_gross_weight = packages.parallelStream()
              .map(LogisticsOrderPackagesEntity::getTotalGrossWeight).filter(Objects::nonNull)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal volume = packages.parallelStream()
              .map(LogisticsOrderPackagesEntity::getVolume).filter(Objects::nonNull)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal paid_weight = packages.parallelStream()
              .map(LogisticsOrderPackagesEntity::getPaidWeight).filter(Objects::nonNull)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal total_net_weight = packages.parallelStream()
              .map(LogisticsOrderPackagesEntity::getTotalNetWeight).filter(Objects::nonNull)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      String governmentContracts = loEnt.getGovernmentContracts() != null && !loEnt.getGovernmentContracts().isEmpty()
              ? loEnt.getGovernmentContracts().stream().map(EntityBase::getStormSingleString).filter(StringUtils::isNotBlank).collect(Collectors.joining(STR_COMMA_SPACE))
              : null;
      String colList = loEnt.getColList() != null ? loEnt.getColList().stream().filter(Objects::nonNull).distinct().map(EntityBase::getStormSingleString)
              .collect(Collectors.joining(", ")) : null;
//      String leader = loEnt.getLeader() != null && loEnt.getLeader().getPersonRole() != null ? loEnt.getLeader().getPersonRole().getStormSingleString() : null;
      SystemParams systemParams = SystemParams.obtainRO();
      BigDecimal productionTimeTotal = leverageList.stream()
              .map(l -> l.getFirstJobstep().getProductionTime()).filter(Objects::nonNull)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal completion_rate = null;
      if (productionTimeTotal.compareTo(BigDecimal.ZERO) != 0) {
        BigDecimal productionTimeCompleted = leverageList.stream()
                .map(TransportationLogViewEntity::getFirstJobstep)
                .filter(js -> js.getStatus() != null && js.getStatus().getIsCompleted())
                .map(JobStepEntity::getProductionTime).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        completion_rate = productionTimeCompleted.divide(productionTimeTotal, 2, RoundingMode.DOWN).multiply(NumbersHelper.ONE_HUNDRED);
      }
      List<LogisticsOrderInvoiceEntity> invoices = em
              .createQuery("select e from LogisticsOrderInvoiceEntity e " +
                      "where e.logisticsOrder.id = :id", LogisticsOrderInvoiceEntity.class)
              .setParameter("id", lo.getId())
              .getResultList();
      Long currencyId;
      BigDecimal cost_of_goods_bc = StormEntity.asList(LogisticsOrderInvoice.class, null, "",
                      new Search().eqUnquoted("logisticsorder_id", lo.getId())).stream()
              .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal cost_of_goods = StormEntity.asList(LogisticsOrderInvoice.class, null, "",
                      new Search().eqUnquoted("logisticsorder_id", lo.getId())).stream()
              .map(i -> i.total_amount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
      List<Long> currs = invoices.stream()
              .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
              .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
      if (currs.size() == 1) {
        currencyId = currs.get(0);
      } else {
        currencyId = systemParams.currency_id;
      }
      UserEntityBase economist = loEnt.getEconomist();
      MlmNodeEntity mlmNode = null;
      if (economist != null) {
        List<Long> economistIds = new ArrayList<>();
        economistIds.add(economist.getId());
        Map<Long, EmployeeEntity> economistEmplMap = empService.getEmployeeByUserMap(economistIds, em);
        if (economistEmplMap.containsKey(economist.getId()) && economistEmplMap.get(economist.getId()).getMlmNode() != null) {
          mlmNode = economistEmplMap.get(economist.getId()).getMlmNode();
        }
      }
      List<String> listDescription = new ArrayList<>();
      for (JobLeverage leverage : leverages) {
        if (StringUtils.isNotBlank(leverage.description)) {
          String description = loEnt.getCode() + ": " + leverage.description;
          if (!listDescription.contains(description)) {
            listDescription.add(description);
          }
        }
      }
      String description = !listDescription.isEmpty() ? listDescription.stream().collect(Collectors.joining(System.lineSeparator())) : null;
      LocalDateTime dateActualStartLO = leverageList.stream()
              .filter(lv -> lv.getIsFirstLeverage() && lv.getDocument() != null && lv.getDocument().getDateActualStart() != null)
              .map(lv -> lv.getDocument().getDateActualStart())
              .findAny().orElse(null);
      LocalDateTime dateActualEndLO = leverageList.stream()
              .filter(lv -> lv.getBomLevel() != null && lv.getBomLevel() == 2 && lv.getDocument() != null && lv.getDocument().getDateActualEnd() != null)
              .map(lv -> lv.getDocument().getDateActualEnd())
              .findAny().orElse(null);

      fillGeneralAttributes(loLine, lo, loEnt, qty, total_gross_weight, volume, paid_weight, total_net_weight, governmentContracts,
              colList, systemParams, completion_rate, cost_of_goods_bc, cost_of_goods, mlmNode, currencyId, em);

      Long firstDocTransId = null;
      for (JobLeverage lev : leverages) {
        if (lev.serviceType_id != null && (lev.serviceType_id.equals(rfTransServiceType_id) || lev.serviceType_id.equals(internServiceType_id))) {
          if (lev.transportationType_id != null) {
            TransportationType type = TransportationType.findByID(TransportationType.class, lev.transportationType_id);
            if (type.selfdelivery == null || !type.selfdelivery) {
              firstDocTransId = lev.document_id;
              break;
            }
          }
        }
      }
      LeverageDocument firstDocTrans = LeverageDocument.findByID(LeverageDocument.class, firstDocTransId);
      if (firstDocTrans != null) {
        loLine.waybill = firstDocTrans.waybill;
        loLine.dateWaybill = firstDocTrans.dateWaybill;
        loLine.contractorOrderNumber = firstDocTrans.contractorOrderNumber;
        loLine.contractorNotificationDate = firstDocTrans.contractorNotificationDate;
        loLine.contractor_id = firstDocTrans.contractor_id;
      }

      loLine.loObjectType = UniversalReportLine.OBJECT_TYPE.OR.name();
      loLine.number = 0;
      loLine.dateStart = firstDoc != null ? firstDoc.dateStart : null;
      loLine.dateCalcStart = firstDoc != null ? findDateCalcStartManual(firstDoc, em) : null;
      loLine.dateActualStart = dateActualStartLO;
      loLine.dateActualStartLO = dateActualStartLO;
      loLine.dateDue = lo.date_due;
      loLine.dateActualEndMan = lastDoc != null ? findDateActualEndMan(lastDoc, em) : null;
      loLine.dateActualEnd = dateActualEndLO;
      loLine.dateActualEndLO = dateActualEndLO;
      loLine.executionTime = loLine.dateDue != null && loLine.dateStart != null ? Math.toIntExact(ChronoUnit.DAYS.between(loLine.dateStart.toLocalDate(), loLine.dateDue.toLocalDate()) + 1) : null;
      loLine.executionTimeFact = loLine.dateActualEnd != null && loLine.dateActualStart != null ? Math.toIntExact(ChronoUnit.DAYS.between(loLine.dateActualStart.toLocalDate(), loLine.dateActualEnd.toLocalDate())) + 1 : null;
      loLine.shipperCountry_id = lo.shipper_address_id;
      loLine.shipper_id = lo.shipper_id;
      loLine.shipperAddress_id = lo.shipper_address_id;
      loLine.receiverCountry_id = lo.receiver_address_id;
      loLine.receiver_id = lo.receiver_id;
      loLine.receiverAddress_id = lo.receiver_address_id;

      res = loLine.save(true, true);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }

//      удаляем старые строки документов
      List<UniversalReportLine> oldDocLines = lines.stream()
              .filter(line -> !(UniversalReportLine.OBJECT_TYPE.OR.name().equals(line.loObjectType))).collect(Collectors.toList());
      for (UniversalReportLine oldDocLine : oldDocLines) {
        res = oldDocLine.delete(null, true, true, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }

      BigDecimal totalStoringArea = BigDecimal.ZERO;
      BigDecimal totalAmountBasicCurrency = BigDecimal.ZERO;
      for (JobLeverage leverage : leverages) {

        JobComponentLogisticEntity jcLogistic = em
                .createQuery("select e from JobComponentLogisticEntity e " +
                        "where e.jobcomponent.id = :id", JobComponentLogisticEntity.class)
                .setParameter("id", leverage.id)
                .getResultStream().findAny().orElse(null);
        Set<LeverageDocumentEntity> docs = jcLogistic != null ? jcLogistic.getDocuments() : Collections.EMPTY_SET;

        if (docs.isEmpty()) {
          UniversalReportLine docLine = createBaseDocLine(leverage);
          fillGeneralAttributes(docLine, lo, loEnt, qty, total_gross_weight, volume, paid_weight, total_net_weight, governmentContracts,
                  colList, systemParams, completion_rate, cost_of_goods_bc, cost_of_goods, mlmNode, currencyId, em);
          res = docLine.save(true, true);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        } else {
          for (LeverageDocumentEntity docEnt : docs) {
            UniversalReportLine docLine = createBaseDocLine(leverage);
            fillGeneralAttributes(docLine, lo, loEnt, qty, total_gross_weight, volume, paid_weight, total_net_weight, governmentContracts,
                    colList, systemParams, completion_rate, cost_of_goods_bc, cost_of_goods, mlmNode, currencyId, em);
            LeverageDocument doc = LeverageDocument.findByID(LeverageDocument.class, docEnt.getId());
            StoringDocument storingDoc = doc != null ? StoringDocument.findByID(StoringDocument.class, docEnt.getId()) : null;
            ShipmentDocument shippingDoc = doc != null ? ShipmentDocument.findByID(ShipmentDocument.class, docEnt.getId()) : null;
            Employee foreman = doc != null && doc.foreman_id != null ? Employee.findByID(Employee.class, doc.foreman_id) : null;
            String documentReceipt;
            LocalDateTime dateDocumentReceipt;
            LocalDateTime dateStart;
            LocalDateTime dateActualStart;
            LocalDateTime dateCalcStart;
            LocalDateTime dateDue;
            LocalDateTime dateActualEndMan;
            LocalDateTime dateActualEnd;
            String waybill = doc != null ? doc.waybill : null;
            String contractorOrderNumber = doc.contractorOrderNumber;
            LocalDateTime dateWaybill = null;
            if (storingDoc != null) {
              documentReceipt = storingDoc.documentReceipt;
              dateDocumentReceipt = storingDoc.dateDocumentReceipt;
              dateStart = doc.dateStart;
              dateActualStart = doc.dateActualStart;
              dateCalcStart = findDateCalcStartManual(doc, em);
              dateDue = null;
              dateActualEndMan = null;
              dateActualEnd = null;
              LeverageDocument parentDoc = LeverageDocument.findByID(LeverageDocument.class, doc.parentDocument_id);
              dateWaybill = parentDoc != null ? parentDoc.dateWaybill : null;
              if (waybill == null) {
                waybill = storingDoc.parentWaybill;
              }
              if (contractorOrderNumber == null) {
                contractorOrderNumber = storingDoc.parentContractorOrderNumber;
              }
            } else if (shippingDoc != null) {
              documentReceipt = shippingDoc.documentIssue;
              dateDocumentReceipt = shippingDoc.dateDocumentIssue;
              dateStart = null;
              dateActualStart = null;
              dateCalcStart = null;
              dateDue = doc.dateDue;
              dateActualEndMan = findDateActualEndMan(doc, em);
              dateActualEnd = doc.dateActualEnd;
              LeverageDocument parentDoc = LeverageDocument.findByID(LeverageDocument.class, doc.parentDocument_id);
              dateWaybill = parentDoc != null ? parentDoc.dateWaybill : null;
              if (waybill == null) {
                waybill = shippingDoc.parentWaybill;
              }
              if (contractorOrderNumber == null) {
                contractorOrderNumber = shippingDoc.parentContractorOrderNumber;
              }
            } else {
              documentReceipt = docEnt.getDocumentReceipt() != null ? docEnt.getDocumentReceipt() : docEnt.getDocumentIssue();
              dateDocumentReceipt = docEnt.getDateDocumentReceipt() != null ? docEnt.getDateDocumentReceipt() : docEnt.getDateDocumentIssue();
              dateStart = doc.dateStart;
              dateActualStart = doc.dateActualStart;
              dateCalcStart = findDateCalcStartManual(doc, em);
              dateDue = doc.dateDue;
              dateActualEndMan = findDateActualEndMan(doc, em);
              dateActualEnd = doc.dateActualEnd;
              dateWaybill = doc.dateWaybill;
            }

            docLine.loObjectType = findLoObjectType(docEnt);
            docLine.dateStart = dateStart;
            docLine.dateCalcStart = dateCalcStart;
            docLine.dateActualStart = dateActualStart;
            docLine.dateActualStartLO = dateActualStartLO;
            docLine.dateActualStartNotLO = dateActualStart;
            docLine.dateDue = dateDue;
            docLine.dateActualEndMan = dateActualEndMan;
            docLine.dateActualEnd = dateActualEnd;
            docLine.dateActualEndLO = dateActualEndLO;
            docLine.dateActualEndNotLO = dateActualEnd;
            docLine.executionTime = docLine.dateDue != null && docLine.dateStart != null ? Math.toIntExact(ChronoUnit.DAYS.between(docLine.dateStart.toLocalDate(), docLine.dateDue.toLocalDate()) + 1) : null;
            docLine.executionTimeFact = docLine.dateActualEnd != null && docLine.dateActualStart != null ? Math.toIntExact(ChronoUnit.DAYS.between(docLine.dateActualStart.toLocalDate(), docLine.dateActualEnd.toLocalDate())) + 1 : null;
            docLine.shipperCountry_id = doc.shipperCountry_id;
            docLine.shipper_id = doc.shipper_id;
            docLine.shipperAddress_id = doc.shipperAddress_id;
            docLine.receiverCountry_id = doc.receiverCountry_id;
            docLine.receiver_id = doc.receiver_id;
            docLine.receiverAddress_id = doc.receiverAddress_id;
            docLine.docStatus_id = doc.status_id;
            docLine.documentType = doc.documentType;
            docLine.docCode = doc.str_code;
            docLine.document_id = doc.id;
            docLine.docDate = doc.created_at;
            docLine.contract_id = doc.contract_id;

            docLine.waybill = waybill;
            docLine.dateWaybill = dateWaybill;
            docLine.contractorOrderNumber = contractorOrderNumber;
            docLine.contractorNotificationDate = doc.contractorNotificationDate;
            docLine.contractor_id = doc.contractor_id;

            docLine.transportationType_id = doc.transportationType_id;
            docLine.contractorNotification = doc.contractorNotification;
            docLine.inHouseExecution = doc.inHouseExecution;
            docLine.documentsReceived = docEnt.getReceiptDocuments();
            docLine.isClosed = doc.isClosed;
            docLine.shippingStockNode_id = doc.shippingStockNode_id;
            docLine.storingStockNode_id = doc.storingStockNode_id;
            docLine.keeper_id = doc.shipper_id;
            docLine.keeperAddress_id = doc.shipperAddress_id;
            docLine.documentReceipt = documentReceipt;
            docLine.dateDocumentReceipt = dateDocumentReceipt;
            docLine.description = description;
            docLine.foremanMlmnode_id = doc.foreman_mlmNode_id;
            docLine.storingArea = storingDoc != null ? storingDoc.storingArea : null;
            docLine.foremanContact = foreman != null ? foreman.getShortFullName() : null;
            if (docLine.storingArea != null) {
              totalStoringArea = totalStoringArea.add(docLine.storingArea);
            }
            docLine.totalAmountBasicCurrency = findTotalAmountBasicCurrency(doc, lo, em);
            if (docLine.totalAmountBasicCurrency != null) {
              totalAmountBasicCurrency = totalAmountBasicCurrency.add(docLine.totalAmountBasicCurrency);
            }
            docLine.costOfGoodsWithVAT = cost_of_goods;
            res = docLine.save(true, true);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res);
            }
          }
        }
      }
      loLine.storingArea = totalStoringArea;
      loLine.totalAmountBasicCurrency = totalAmountBasicCurrency;

      res = loLine.save(true, true);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }

      progress += percent;
      if (progress > 100) {
        progress = 99;
      }
      progressState.setPercent((int) progress);
    }
  }

  private UniversalReportLine createBaseDocLine(JobLeverage leverage) {
    UniversalReportLine docLine = new UniversalReportLine();

    docLine.keeperContract_id = leverage.contract_id;
    docLine.number = leverage.index;
    docLine.dateApprovalStart = leverage.date_approval_start;
    docLine.leverageStep_id = leverage.document_workflowStep_id;
    return docLine;
  }

  private void fillGeneralAttributes(UniversalReportLine line, LogisticsOrder lo, LogisticsOrderEntity loEnt, Integer qty, BigDecimal total_gross_weight,
                                     BigDecimal volume, BigDecimal paid_weight, BigDecimal total_net_weight, String governmentContracts,
                                     String colList, SystemParams systemParams, BigDecimal completion_rate, BigDecimal cost_of_goods_bc, BigDecimal cost_of_goods,
                                     MlmNodeEntity mlmNode, Long currencyId, EntityManager em) {
    line.logisticsorder_id = lo.id;
    line.dateReceive = lo.date_receive;
    line.logisticsorderType_id = lo.logisticsorder_type_id;
    line.orderRoute = loEnt.getRouterevision() != null ? loEnt.getRouterevision().getStormSingleString() : null;
    line.insurance_id = lo.insurance_id;
    line.completionRate = completion_rate;
    line.dateReadyToShip = lo.date_ready_to_ship;
    line.requestedDate = lo.requested_date;
    line.orderStep_id = lo.workflowStep_id;
    line.shipmentRF = lo.shipment_RF;
    line.shipmentAbroad = lo.shipment_abroad;
    line.customs = lo.customs;
    line.isChanged = lo.is_changed;
    line.deliveryBySupplier = lo.deliveryBySupplier;
    line.shipmentBySupplier = lo.shipmentBySupplier;
    line.storing = lo.storing;
    line.supplier_id = lo.supplier_id;
    line.supplierContract_id = lo.supplier_contract_id;
    line.incoterm_id = lo.incoterm_id;
    line.qty = qty;
    line.totalNetWeight = total_net_weight != null ? total_net_weight.setScale(3, RoundingMode.HALF_UP) : null;
    line.totalGrossWeight = total_gross_weight != null ? total_gross_weight.setScale(3, RoundingMode.HALF_UP) : null;
    line.volume = volume != null ? volume.setScale(3, RoundingMode.HALF_UP) : null;
    line.paidWeight = paid_weight != null ? paid_weight.setScale(3, RoundingMode.HALF_UP) : null;
    line.fragile = lo.fragile;
    line.proneToBroke = lo.prone_to_broke;
    line.doNotTilt = lo.do_not_tilt;
    line.hazardClass_id = lo.hazard_class_id;
    line.numberStackingTiers = lo.number_stacking_tiers;
    line.temperatureMin = lo.temperature_min;
    line.temperatureMax = lo.temperature_max;
    line.shipmentName = lo.shipment_name;
    line.costOfGoodsBasicCurrency = cost_of_goods_bc;
    line.costOfGoodsWithVAT = cost_of_goods;
    line.currency_id = currencyId;
    line.note = lo.note;
    line.costcenter_id = lo.costcenter_id;
    line.analyticalObject_id = lo.analytical_object_id;
    line.cashflowbidgetitem_id = lo.cashflowbidgetitem_id;
    line.fundingSource_id = lo.funding_source_id;
    line.governmentContracts = governmentContracts;
    line.deliveryObjective_id = lo.delivery_objective_id;
    line.goodsOwner_id = lo.goods_owner_id;
    line.companyCode = findCompanyCode(lo, em);
    line.programClassification_id = lo.programClassification_id;
    line.projectClassification_id = lo.projectClassification_id;
//    if (!loEnt.getColList().isEmpty()) {
//      List<Long> coIds = em.createQuery("select distinct e.customerorder.id from CustomerOrderLineEntity e " +
//                      "where e.id in (:ids)", Long.class)
//              .setParameter("ids", loEnt.getColList().stream().map(EntityBase::getId).collect(Collectors.toList()))
//              .getResultList();
//      if (coIds.size() == 1) {
//        line.customerorder_id = coIds.get(0);
//      }
//    }
    line.customerorderDesc = findProductionOrder(lo, em);
    line.colLists = colList;
    line.costReclaim = lo.cost_reclaim;
    line.customerMlmnode_id = lo.customer_mlmnode_id;
    line.customerContact_id = lo.customer_contact_id;
    line.plannerMlmnode_id = lo.planner_mlmnode_id;
    line.plannerContact_id = lo.planner_contact_id;
    line.economistMlmnode_id = mlmNode != null ? mlmNode.getId() : null;
    line.economist = loEnt.getEconomist() != null && loEnt.getEconomist().getPersonRole() != null ? loEnt.getEconomist().getPersonRole().getStormSingleString() : null;
    line.servicesCurrency_id = systemParams.currency_id;
  }

  protected String findCompanyCode(LogisticsOrder lo, EntityManager em) {
    return null;
  }

  protected BigDecimal findTotalAmountBasicCurrency(LeverageDocument doc, LogisticsOrder lo, EntityManager em) {
    LeverageDocumentEntity docEnt = em.find(LeverageDocumentEntity.class, doc.id);
    BigDecimal totalAmount = null;
    if (docEnt != null && docEnt.getLeverageDocumentPackages() != null) {
      totalAmount = docEnt.getLeverageDocumentPackages().stream()
        .filter(pck -> pck.getLogisticsOrder() != null && lo.getId().equals(pck.getLogisticsOrder().getId()))
        .map(LeverageDocumentPackageEntity::getTotalServicesAmountBasicCurrency).filter(Objects::nonNull)
        .reduce(BigDecimal::add).orElse(null);
    }
    return totalAmount;
  }

  protected LocalDateTime findDateCalcStartManual(LeverageDocument doc, EntityManager em) {
    return doc.dateActualStart;
  }

  protected LocalDateTime findDateActualEndMan(LeverageDocument doc, EntityManager em) {
    return null;
  }

  protected String findProductionOrder(LogisticsOrder lo, EntityManager em) {
    return null;
  }

  private String findLoObjectType(LeverageDocumentEntity doc) {
    String loObjectType = null;
    switch (doc.getDocumentType().name()) {
      case LeverageDocument.DOCUMENT_TYPE.CONST.TR:
        loObjectType = UniversalReportLine.OBJECT_TYPE.TR.name();
        break;
      case LeverageDocument.DOCUMENT_TYPE.CONST.SH:
        loObjectType = UniversalReportLine.OBJECT_TYPE.SH.name();
        break;
      case LeverageDocument.DOCUMENT_TYPE.CONST.ST:
        loObjectType = UniversalReportLine.OBJECT_TYPE.ST.name();
        break;
      case LeverageDocument.DOCUMENT_TYPE.CONST.MH:
        loObjectType = UniversalReportLine.OBJECT_TYPE.MH.name();
        break;
    }
    return loObjectType;
  }

  @Override
  public boolean isCanBeSelected() {
    return true;
  }

  @Override
  public Class<? extends StormEntityModal<?>> getConfigModalClass() {
    return UniversalReportLoadConfig.class;
  }

  public static class UniversalReportLoadConf {
    private int periodDays = 1; // период в днях

    public int getPeriodDays() {
      return periodDays;
    }

    public void setPeriodDays(int periodDays) {
      this.periodDays = periodDays;
    }
  }

  @Override
  public Class<UniversalReportLoadConf> getConfigClass() {
    return UniversalReportLoadConf.class;
  }

  @Override
  public boolean isShouldPersist() {
    return true;
  }
}
