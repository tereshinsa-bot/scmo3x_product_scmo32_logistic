package ru.rightstep.logistic.models.scmo_ppm.service.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageAmountEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentPackage;
import ru.rightstep.logistic.models.scmo_ppm.service.VoucherLogisticService;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ServiceEntity;
import ru.rightstep.scmo.domain.entity.mlm.JobCalendarEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusService;
import ru.rightstep.scmo.models.scmo_mlm.JobTimesheet;
import ru.rightstep.scmo.models.scmo_mlm.service.JobCalendarService;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.models.scmo_ppm.VoucherType2Object;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA_SPACE;

/** Сервис для работы с Актами (модуль Логистика) */
@Service(VoucherLogisticServiceImpl.BEAN_NAME)
public class VoucherLogisticServiceImpl extends ServiceCommon implements VoucherLogisticService {

  public static final String BEAN_NAME = "VoucherLogisticService";

  @Autowired
  private StatusService statusService;

  @Autowired
  private IWorkflowService wfService;

  @Autowired
  private JobCalendarService jobCalendarService;



  /** Группировка строк Актов */
  protected static class VoucherLineAggregator {

    private Long bundle_id; //Пакет
    private Long document_id; //Документ исполнения
    private Long logisticsorder_id; //Логистическая заявка
    private Long serviceTypeForVoucher_id; //Вид услуги для Актов

    public VoucherLineAggregator() {
      super();
    }

    public VoucherLineAggregator(Long bundle_id, Long document_id, Long logisticsorder_id, Long serviceTypeForVoucher_id) {
      this.bundle_id = bundle_id;
      this.document_id = document_id;
      this.logisticsorder_id = logisticsorder_id;
      this.serviceTypeForVoucher_id = serviceTypeForVoucher_id;
    }

    public VoucherLineAggregator(VoucherLine voucherLine) {
      this.bundle_id = (Long) voucherLine.externalCols.get("bundle_id");
      this.document_id = (Long) voucherLine.externalCols.get("document_id");
      this.logisticsorder_id = (Long) voucherLine.externalCols.get("logisticsorder_id");
      this.serviceTypeForVoucher_id = voucherLine.serviceTypeForVoucher_id;
    }

    public VoucherLineAggregator(LeverageDocumentPackage documentPackage) {
      this.bundle_id = documentPackage.bundle_id;
      this.document_id = documentPackage.document_id;
      this.logisticsorder_id = documentPackage.logisticsorder_id;
    }

    @Override
    public boolean equals(Object o) {
      if (!(o instanceof VoucherLineAggregator)) return false;
      VoucherLineAggregator that = (VoucherLineAggregator) o;
      return Objects.equals(bundle_id, that.bundle_id) &&
        Objects.equals(document_id, that.document_id) &&
        Objects.equals(logisticsorder_id, that.logisticsorder_id) &&
        Objects.equals(serviceTypeForVoucher_id, that.serviceTypeForVoucher_id);
    }

    @Override
    public int hashCode() {
      return Objects.hash(bundle_id, document_id, logisticsorder_id, serviceTypeForVoucher_id);
    }

    public Long getBundle_id() {
      return bundle_id;
    }

    public Long getDocument_id() {
      return document_id;
    }

    public Long getLogisticsorder_id() {
      return logisticsorder_id;
    }

    public Long getServiceTypeForVoucher_id() {
      return serviceTypeForVoucher_id;
    }
  }


  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void syncMultipurposeHaulDocumentVoucherLines(Long documentId, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, documentId);
    if (document == null) {
      return;
    }
    if (document.getLeverageDocumentServices() != null && !document.getLeverageDocumentServices().isEmpty()) {
      List<ServiceEntity> brokenServices = document.getLeverageDocumentServices().stream()
        .filter(s
          -> s.getService2Contract() != null
          && s.getService2Contract().getService() != null
          && s.getService2Contract().getService().getServiceTypeForVoucher() == null)
        .map(s -> s.getService2Contract().getService())
        .collect(Collectors.toList());
      if (!brokenServices.isEmpty()) {
        String brokenServicesStr = brokenServices.stream()
          .map(EntityBase::getStormSingleString).filter(StringUtils::isNotBlank).distinct().collect(Collectors.joining(STR_COMMA_SPACE));
        String msg = String.format("Строки Акта создать нельзя, так как для услуг %s не указан Вид услуги для Актов.", brokenServicesStr);
        throw new ApplicationException(msg);
      }
    }

    Locale locale = HttpRequestHelper.getCurrentLocale();
//    LogisticDefaults defaults = LogisticDefaults.obtainRO();
//    Long logisticsServiceId = defaults != null ? defaults.logisticsService_id : null;
    MetaEntity me = MetaEntity.getForEntityClass(Bundle.class);
    assert me != null;
    Long voucherTypeId = VoucherType2Object.getVoucherTypeId(me.id);

    Search search = new Search()
      .eqUnquoted("document_id", documentId)
      .eqUnquoted("isObsolete", false);
    // Уже существующие строки Актов
    Map<VoucherLineAggregator, List<VoucherLine>> vlineMap = StormEntity
      .asStream(VoucherLine.class, usr, "", search)
      .collect(Collectors.groupingBy(VoucherLineAggregator::new));

    search = new Search().eqUnquoted("document_id", documentId);
    List<LeverageDocumentPackage> pcks = StormEntity.asList(LeverageDocumentPackage.class, usr, "", search);
    List<Long> pckIds = pcks.stream().map(StormEntity::getId).collect(Collectors.toList());
    Map<Long, List<LeverageDocumentPackageAmountEntity>> pckAmountMap = entityManager
      .createQuery("select e from LeverageDocumentPackageAmountEntity e " +
        "where e.documentPackage.id in (:pckIds)", LeverageDocumentPackageAmountEntity.class)
      .setParameter("pckIds", pckIds)
      .getResultStream()
      .collect(Collectors.groupingBy(e -> e.getDocumentPackage().getId()));

    Map<VoucherLineAggregator, List<LeverageDocumentPackage>> pckMap = pcks.stream()
      .filter(pck -> pckAmountMap.containsKey(pck.id))
      .flatMap(pck -> pckAmountMap.get(pck.id).stream()
        .filter(pckAmnt -> pckAmnt.getServiceTypeForVoucher() != null)
        .map(pckAmnt -> Pair.of(pck, pckAmnt.getServiceTypeForVoucher().getId()))
      )
      .collect(Collectors.groupingBy(pair -> {
          LeverageDocumentPackage pck = pair.getFirst();
          return new VoucherLineAggregator(pck.bundle_id, pck.document_id, pck.logisticsorder_id, pair.getSecond());
        },
        Collectors.mapping(Pair::getFirst, Collectors.toList())
      ));

    Map<Long, Long> stoppedVoucherMap = new HashMap<>(); //связь остановленных Актов для существующих строк с дочерними Актами

    for (VoucherLineAggregator aggregator : pckMap.keySet()) {

      VoucherLine vline;
      if (vlineMap.containsKey(aggregator)) {
        vline = vlineMap.get(aggregator).get(0); //в списке д.б. только один элемент
        if (vline.voucher_id != null && !vline.voucher_status_isNew && !vline.voucher_status_isStopped) {
          continue;
        }
        // Если Акт остановлен, создать дочерний
        createChildVoucher(vline, stoppedVoucherMap, usr);
      } else {
        vline = new VoucherLine();
      }

      List<LeverageDocumentPackage> pckList = pckMap.get(aggregator);

      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, aggregator.getLogisticsorder_id());
      BigDecimal totalServicesAmount = pckList.stream()
        .map(pck -> pckAmountMap.get(pck.id)).filter(Objects::nonNull)
        .flatMap(Collection::stream)
        .filter(pckAmnt
          -> pckAmnt.getServiceTypeForVoucher() != null
          && pckAmnt.getServiceTypeForVoucher().getId().equals(aggregator.getServiceTypeForVoucher_id()))
        .map(LeverageDocumentPackageAmountEntity::getTotalServicesAmount).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal grossWeight = pckList.stream()
        .map(pck -> pck.total_gross_weight).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal paidWeight = pckList.stream()
        .map(pck -> pck.paid_weight).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      int numberOfPackages = pckList.size();

      if (vline.voucher_id != null && vline.voucher_status_isStopped) {
        Long voucherId = vline.voucher_id;
        totalServicesAmount = totalServicesAmount.subtract(vline.totalServicesAmount);
        vline = new VoucherLine();
        vline.voucher_id = stoppedVoucherMap.get(voucherId);
      }

      vline.voucherType_id = voucherTypeId;
//      vline.logisticsService_id = logisticsServiceId;
      vline.serviceTypeForVoucher_id = aggregator.getServiceTypeForVoucher_id();
      vline.totalServicesAmount = totalServicesAmount;
      vline.contractor_id = document.getContractor() != null ? document.getContractor().getId() : null;
      vline.contract_id = document.getContract() != null ? document.getContract().getId() : null;
      vline.currency_id = document.getServicesCurrency() != null ? document.getServicesCurrency().getId() : null;
      vline.programClassification_id = lo.getProgramClassification() != null ? lo.getProgramClassification().getId() : null;
      vline.projectClassification_id = lo.getProjectClassification() != null ? lo.getProjectClassification().getId() : null;
      vline.costcenter_id = lo.getCostcenter() != null ? lo.getCostcenter().getId() : null;
      vline.fundingSource_id = lo.getFundingSource() != null ? lo.getFundingSource().getId() : null;
      vline.costReclaim = lo.getCostReclaim();
      vline.analyticalObject_id = lo.getAnalyticalObject() != null ? lo.getAnalyticalObject().getId() : null;
      vline.cashflowbidgetitem_id = lo.getCashflowbidgetitem() != null ? lo.getCashflowbidgetitem().getId() : null;
      vline.externalCols.put("document_id", aggregator.getDocument_id());
      vline.externalCols.put("logisticsorder_id", aggregator.getLogisticsorder_id());
      vline.externalCols.put("grossWeight", grossWeight);
      vline.externalCols.put("paidWeight", paidWeight);
      vline.externalCols.put("numberOfPackages", numberOfPackages);
      vline.externalCols.put("dateActualStart", document.getDateActualStart());
      vline.externalCols.put("dateActualEnd", document.getDateActualEnd());
      StormResult res = vline.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Удалить ставшие не актуальными строки Актов
    Set<VoucherLineAggregator> arrgs = vlineMap.keySet();
    arrgs.removeAll(pckMap.keySet());
    for (VoucherLineAggregator aggregator : arrgs) {
      VoucherLine vline = vlineMap.get(aggregator).get(0); //в списке д.б. только один элемент
      if (vline.voucher_id == null || vline.voucher_status_isNew) {
        StormResult res = vline.delete(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      } else if (vline.voucher_status_isStopped) {
        // Если Акт остановлен и нет дочернего, создать
        createChildVoucher(vline, stoppedVoucherMap, usr);
        Long childVoucherId = stoppedVoucherMap.get(vline.voucher_id);

        VoucherLine childVline = StormEntity.copyEntity(vline, new VoucherLine(), f -> true);
        childVline.voucher_id = childVoucherId;
        childVline.totalServicesAmount = childVline.totalServicesAmount.negate();
        StormResult res = childVline.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    // Вернуть остановленные исходные Акты на предыдущий шаг
    for (Long voucherId : stoppedVoucherMap.keySet()) {
      Long wfStepId = wfService.getPreviousStep(voucherId);
      if (wfStepId != null) {
        wfService.changeStep(VoucherEntity.class, voucherId, wfStepId, null, null, false, locale);
      }
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void syncBundleVoucherLines(Long bundleId, UserBase usr) {
    if (ScmoTools.isEmptyId(bundleId)) {
      return;
    }
    BundleEntity bundle = entityManager.find(BundleEntity.class, bundleId);
    if (bundle == null) {
      return;
    }
    List<ServiceEntity> brokenServices = new ArrayList<>();
    if (bundle.getServices() != null && !bundle.getServices().isEmpty()) {
      brokenServices = bundle.getServices().stream()
        .filter(s
          -> s.getService2Contract() != null
          && s.getService2Contract().getService() != null
          && s.getService2Contract().getService().getServiceTypeForVoucher() == null)
        .map(s -> s.getService2Contract().getService())
        .collect(Collectors.toList());
    }
    if (bundle.getDocuments() != null) {
      brokenServices.addAll(
        bundle.getDocuments().stream()
          .map(LeverageDocumentEntity::getLeverageDocumentServices).filter(Objects::nonNull)
          .flatMap(Collection::stream)
          .filter(s
            -> s.getService2Contract() != null
            && s.getService2Contract().getService() != null
            && s.getService2Contract().getService().getServiceTypeForVoucher() == null)
          .map(s -> s.getService2Contract().getService())
          .collect(Collectors.toList())
      );
    }
    if (!brokenServices.isEmpty()) {
      String brokenServicesStr = brokenServices.stream()
        .map(EntityBase::getStormSingleString).filter(StringUtils::isNotBlank).distinct().collect(Collectors.joining(STR_COMMA_SPACE));
      String msg = String.format("Строки Акта создать нельзя, так как для услуг %s не указан Вид услуги для Актов.", brokenServicesStr);
      throw new ApplicationException(msg);
    }

    Locale locale = HttpRequestHelper.getCurrentLocale();
//    LogisticDefaults defaults = LogisticDefaults.obtainRO();
//    Long logisticsServiceId = defaults != null ? defaults.logisticsService_id : null;
    MetaEntity me = MetaEntity.getForEntityClass(Bundle.class);
    assert me != null;
    Long voucherTypeId = VoucherType2Object.getVoucherTypeId(me.id);

    Search search = new Search()
      .eqUnquoted("bundle_id", bundleId)
      .eqUnquoted("isObsolete", false); //TODO после выполнения #18647 условие будет излишним, убрать
    // Уже существующие строки Актов
    Map<VoucherLineAggregator, List<VoucherLine>> vlineMap = StormEntity
      .asStream(VoucherLine.class, usr, "", search)
      .collect(Collectors.groupingBy(VoucherLineAggregator::new));

    search = new Search().eqUnquoted("bundle_id", bundleId);
    List<LeverageDocumentPackage> pcks = StormEntity.asList(LeverageDocumentPackage.class, usr, "", search);
    List<Long> pckIds = pcks.stream().map(StormEntity::getId).collect(Collectors.toList());
    Map<Long, List<LeverageDocumentPackageAmountEntity>> pckAmountMap = entityManager
      .createQuery("select e from LeverageDocumentPackageAmountEntity e " +
        "where e.documentPackage.id in (:pckIds)", LeverageDocumentPackageAmountEntity.class)
      .setParameter("pckIds", pckIds)
      .getResultStream()
      .collect(Collectors.groupingBy(e -> e.getDocumentPackage().getId()));

    Map<VoucherLineAggregator, List<LeverageDocumentPackage>> pckMap = pcks.stream()
      .filter(pck -> pckAmountMap.containsKey(pck.id))
      .flatMap(pck -> pckAmountMap.get(pck.id).stream()
        .filter(pckAmnt -> pckAmnt.getServiceTypeForVoucher() != null)
        .map(pckAmnt -> Pair.of(pck, pckAmnt.getServiceTypeForVoucher().getId()))
      )
      .collect(Collectors.groupingBy(pair -> {
          LeverageDocumentPackage pck = pair.getFirst();
          return new VoucherLineAggregator(pck.bundle_id, pck.document_id, pck.logisticsorder_id, pair.getSecond());
        },
        Collectors.mapping(Pair::getFirst, Collectors.toList())
      ));

    Map<Long, Long> stoppedVoucherMap = new HashMap<>(); //связь остановленных Актов для существующих строк с дочерними Актами

    for (VoucherLineAggregator aggregator : pckMap.keySet()) {

      VoucherLine vline;
      if (vlineMap.containsKey(aggregator)) {
        vline = vlineMap.get(aggregator).get(0); //в списке д.б. только один элемент
        if (vline.voucher_id != null && !vline.voucher_status_isNew && !vline.voucher_status_isStopped) {
          continue;
        }
        // Если Акт остановлен, создать дочерний
        createChildVoucher(vline, stoppedVoucherMap, usr);
      } else {
        vline = new VoucherLine();
      }

      List<LeverageDocumentPackage> pckList = pckMap.get(aggregator);

      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, aggregator.getLogisticsorder_id());
      LeverageDocumentEntity doc = entityManager.find(LeverageDocumentEntity.class, aggregator.getDocument_id());
      BigDecimal totalServicesAmount = pckList.stream()
        .map(pck -> pckAmountMap.get(pck.id)).filter(Objects::nonNull)
        .flatMap(Collection::stream)
        .filter(pckAmnt
          -> pckAmnt.getServiceTypeForVoucher() != null
          && pckAmnt.getServiceTypeForVoucher().getId().equals(aggregator.getServiceTypeForVoucher_id()))
        .map(LeverageDocumentPackageAmountEntity::getTotalServicesAmount).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal grossWeight = pckList.stream()
        .map(pck -> pck.total_gross_weight).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal paidWeight = pckList.stream()
        .map(pck -> pck.paid_weight).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      int numberOfPackages = pckList.size();

      if (vline.voucher_id != null && vline.voucher_status_isStopped) {
        Long voucherId = vline.voucher_id;
        totalServicesAmount = totalServicesAmount.subtract(vline.totalServicesAmount);
        vline = new VoucherLine();
        vline.voucher_id = stoppedVoucherMap.get(voucherId);
      }

      vline.voucherType_id = voucherTypeId;
//      vline.logisticsService_id = logisticsServiceId;
      vline.serviceTypeForVoucher_id = aggregator.getServiceTypeForVoucher_id();
      vline.totalServicesAmount = totalServicesAmount;
      vline.contractor_id = bundle.getContractor() != null ? bundle.getContractor().getId() : null;
      vline.contract_id = bundle.getContract() != null ? bundle.getContract().getId() : null;
      vline.currency_id = bundle.getServicesCurrency() != null ? bundle.getServicesCurrency().getId() : null;
      vline.programClassification_id = lo.getProgramClassification() != null ? lo.getProgramClassification().getId() : null;
      vline.projectClassification_id = lo.getProjectClassification() != null ? lo.getProjectClassification().getId() : null;
      vline.costcenter_id = lo.getCostcenter() != null ? lo.getCostcenter().getId() : null;
      vline.fundingSource_id = lo.getFundingSource() != null ? lo.getFundingSource().getId() : null;
      vline.costReclaim = lo.getCostReclaim();
      vline.analyticalObject_id = lo.getAnalyticalObject() != null ? lo.getAnalyticalObject().getId() : null;
      vline.cashflowbidgetitem_id = lo.getCashflowbidgetitem() != null ? lo.getCashflowbidgetitem().getId() : null;
      vline.externalCols.put("bundle_id", aggregator.getBundle_id());
      vline.externalCols.put("document_id", aggregator.getDocument_id());
      vline.externalCols.put("logisticsorder_id", aggregator.getLogisticsorder_id());
      vline.externalCols.put("contractorOrderNumber", bundle.getContractorOrderNumber());
      vline.externalCols.put("grossWeight", grossWeight);
      vline.externalCols.put("paidWeight", paidWeight);
      vline.externalCols.put("numberOfPackages", numberOfPackages);
      vline.externalCols.put("dateActualStart", doc.getDateActualStart());
      vline.externalCols.put("dateActualEnd", doc.getDateActualEnd());
      vline.externalCols.put("shipper_id", doc.getShipper() != null ? doc.getShipper().getId() : null);
      vline.externalCols.put("shipperAddress_id", doc.getShipperAddress() != null ? doc.getShipperAddress().getId() : null);
      vline.externalCols.put("receiver_id", doc.getReceiver() != null ? doc.getReceiver().getId() : null);
      vline.externalCols.put("receiverAddress_id", doc.getReceiverAddress() != null ? doc.getReceiverAddress().getId() : null);
      StormResult res = vline.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Удалить ставшие не актуальными строки Актов
    Set<VoucherLineAggregator> arrgs = vlineMap.keySet();
    arrgs.removeAll(pckMap.keySet());
    for (VoucherLineAggregator aggregator : arrgs) {
      VoucherLine vline = vlineMap.get(aggregator).get(0); //в списке д.б. только один элемент
      if (vline.voucher_id == null || vline.voucher_status_isNew) {
        StormResult res = vline.delete(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      } else if (vline.voucher_status_isStopped) {
        // Если Акт остановлен и нет дочернего, создать
        createChildVoucher(vline, stoppedVoucherMap, usr);
        Long childVoucherId = stoppedVoucherMap.get(vline.voucher_id);

        VoucherLine childVline = StormEntity.copyEntity(vline, new VoucherLine(), f -> true);
        childVline.voucher_id = childVoucherId;
        childVline.totalServicesAmount = childVline.totalServicesAmount.negate();
        StormResult res = childVline.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    // Вернуть остановленные исходные Акты на предыдущий шаг
    for (Long voucherId : stoppedVoucherMap.keySet()) {
      Long wfStepId = wfService.getPreviousStep(voucherId);
      if (wfStepId != null) {
        wfService.changeStep(VoucherEntity.class, voucherId, wfStepId, null, null, false, locale);
      }
    }
  }

  /** Создать дочерний Акт */
  protected void createChildVoucher(VoucherLine vline, Map<Long, Long> stoppedVoucherMap, UserBase usr) {
    if (vline.voucher_id != null && vline.voucher_status_isStopped && !stoppedVoucherMap.containsKey(vline.voucher_id)) {
      Voucher voucher = StormEntity.findByID(Voucher.class, vline.voucher_id);
      assert voucher != null;
      int codeNumber = getLastChildVoucherCodeNumber(voucher, entityManager) + 1;
      Voucher childVoucher = StormEntity.copyEntity(voucher, new Voucher(), f -> true);
      childVoucher.parentVoucher_id = voucher.id;
      childVoucher.str_code = voucher.str_code + "_" + codeNumber;
      childVoucher.status_id = statusService.getInitStatusId();
      if (childVoucher.workflowStep_workflow_id != null) {
        childVoucher.workflowStep_id = wfService.getFirstStep(childVoucher.workflowStep_workflow_id);
      }
      StormResult res = childVoucher.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      stoppedVoucherMap.put(voucher.id, childVoucher.id);
    }
  }

  private int getLastChildVoucherCodeNumber(Voucher voucher, EntityManager em) {
    return em
      .createQuery("select e.code from VoucherEntity e " +
        "where e.parentVoucher.id = :parentId and e.code is not null", String.class)
      .setParameter("parentId", voucher.id)
      .getResultStream()
      .filter(code -> code.matches(voucher.str_code + "_\\d+"))
      .map(item -> Integer.parseInt(item.split("_")[1]))
      .max(Integer::compareTo).orElse(0);
  }

  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  @Override
  public void deleteBundleVoucherLines(Long bundleId, UserBase usr) {
    if (ScmoTools.isEmptyId(bundleId)) {
      return;
    }

    Search search = new Search().eqUnquoted("bundle_id", bundleId);
    List<VoucherLine> vlines = StormEntity.asList(VoucherLine.class, usr, "", search);
    boolean hasVoucher = vlines.stream().anyMatch(vline -> vline.voucher_id != null);
    if (!hasVoucher) {
      for (VoucherLine vline : vlines) {
        StormResult res = vline.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
  }

  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  @Override
  public LocalDateTime calcPaymentDueDate(Voucher voucher, List<JobTimesheet> jobTimesheets) {
    if (voucher == null) {
      return null;
    }
    VoucherEntity voucherEn = null;
    if (ScmoTools.isNotEmptyId(voucher.id)) {
      voucherEn = entityManager.find(VoucherEntity.class, voucher.id);
    }
    LocalDateTime paymentDueDate = voucher.paymentDueDate;
    if (voucherEn == null ||
      !Objects.equals(voucher.voucherApprovalActualDate, voucherEn.getVoucherApprovalActualDate()) ||
      !Objects.equals(voucher.processingForeman_id, voucherEn.getProcessingForeman() != null ? voucherEn.getProcessingForeman().getId() : null)
    ) {
      paymentDueDate = null;
      if (voucher.voucherApprovalActualDate != null && voucher.processingForeman_id != null) {
        int actPayPer = 0;
        if (voucher.contract_id != null) {
          actPayPer = Optional.ofNullable(entityManager.find(ContractEntity.class, voucher.contract_id)).map(ContractEntity::getActPayPer).orElse(0);
        }
        if (jobTimesheets == null) {
          jobTimesheets = getJobTimesheetsOfEmployee(voucher.processingForeman_id);
        }
        paymentDueDate = calcDate(jobTimesheets, voucher.voucherApprovalActualDate, actPayPer);
      }
    }
    return paymentDueDate;
  }

  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  @Override
  public List<JobTimesheet> getJobTimesheetsOfEmployee(Long employeeId) {
    List<JobTimesheet> jobTimesheets = null;
    MlmNodeEntity mlmNode = Optional
      .ofNullable(JPAHelper.find(EmployeeEntity.class, employeeId, entityManager))
      .map(EmployeeEntity::getMlmNode).orElse(null);
    if (mlmNode != null) {
      JobCalendarEntity jobCalendar = mlmNode.getJobcalendarInh();
      if (jobCalendar != null) {
        jobTimesheets = jobCalendarService.getTimeSheet(jobCalendar.getId(), null, mlmNode.getId());
      }
    }
    return jobTimesheets;
  }

  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  @Override
  public LocalDateTime calcDate(List<JobTimesheet> jobTimesheets, LocalDateTime fromDate, int workdays) {
    if (jobTimesheets == null || fromDate == null) {
      return null;
    }
    return jobTimesheets.stream()
      .map(s -> s.date.toLocalDate())
      .filter(d -> d.isAfter(fromDate.toLocalDate()))
      .distinct().sorted()
      .limit(workdays)
      .max(LocalDate::compareTo).orElse(fromDate.toLocalDate()).atStartOfDay();
  }

}
