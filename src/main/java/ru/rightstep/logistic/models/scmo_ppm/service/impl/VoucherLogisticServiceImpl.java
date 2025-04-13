package ru.rightstep.logistic.models.scmo_ppm.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocumentPackage;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_ppm.service.VoucherLogisticService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.models.scmo_ppm.VoucherType2Object;
import ru.rightstep.scmo.models.scmo_ppm.service.impl.VoucherServiceImpl;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;

/** Сервис для работы с Актами (модуль "Логистика") */
@Service(VoucherLogisticServiceImpl.BEAN_NAME)
@OverrideBean(VoucherServiceImpl.BEAN_NAME)
public abstract class VoucherLogisticServiceImpl extends VoucherServiceImpl implements VoucherLogisticService {

  public static final String BEAN_NAME = "VoucherLogisticService";


  /** Группировка строк Актов */
  protected static class VoucherLineAggregator {

    private Long bundle_id; //Пакет
    private Long document_id; //Документ исполнения
    private Long logisticsorder_id; //Логистическая заявка

    public VoucherLineAggregator() {
      super();
    }

    public VoucherLineAggregator(VoucherLine voucherLine) {
      this.bundle_id = (Long) voucherLine.externalCols.get("bundle_id");
      this.document_id = (Long) voucherLine.externalCols.get("document_id");
      this.logisticsorder_id = (Long) voucherLine.externalCols.get("logisticsorder_id");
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
        Objects.equals(logisticsorder_id, that.logisticsorder_id);
    }

    @Override
    public int hashCode() {
      return Objects.hash(bundle_id, document_id, logisticsorder_id);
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

    LogisticDefaults defaults = LogisticDefaults.obtainRO();
    Long logisticsServiceId = defaults != null ? defaults.logisticsService_id : null;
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
    Map<VoucherLineAggregator, List<LeverageDocumentPackage>> pckMap = StormEntity
      .asStream(LeverageDocumentPackage.class, usr, "", search)
      .collect(Collectors.groupingBy(VoucherLineAggregator::new));

    for (VoucherLineAggregator aggregator : pckMap.keySet()) {

      VoucherLine vline;
      if (vlineMap.containsKey(aggregator)) {
        vline = vlineMap.get(aggregator).get(0); //в списке д.б. только один элемент
        if (vline.voucher_id != null && !vline.voucher_status_isNew) {
          continue;
        }
      } else {
        vline = new VoucherLine();
      }

      List<LeverageDocumentPackage> pckList = pckMap.get(aggregator);

      LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, aggregator.getLogisticsorder_id());
      LeverageDocumentEntity doc = entityManager.find(LeverageDocumentEntity.class, aggregator.getDocument_id());
      BigDecimal totalServicesAmount = pckList.stream()
        .map(pck -> pck.totalServicesAmount).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal grossWeight = pckList.stream()
        .map(pck -> pck.total_gross_weight).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
      BigDecimal paidWeight = pckList.stream()
        .map(pck -> pck.paid_weight).filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

      vline.voucherType_id = voucherTypeId;
      vline.logisticsService_id = logisticsServiceId;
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
      }
    }
  }

}
